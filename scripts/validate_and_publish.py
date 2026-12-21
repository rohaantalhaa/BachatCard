#!/usr/bin/env python3
"""
DisCA / BachatCard Validator, Expiry Pruner, Manifest Bumper & Optional ntfy Notifier.
Safety gates:
- Validates discountPercent in [1, 90], non-negative cap/minSpend, required BankDeal fields
- Rejects placeholder/dummy deal IDs and malformed dates
- Prunes expired deals (validUntil < today)
- NEVER overwrites an existing non-empty live file with 0 deals
- Recomputes 64-char lowercase SHA-256 hashes & bumps version only when content changes
"""

from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import os
import sys
from pathlib import Path
from typing import Any

try:
    import requests
except ImportError:
    requests = None


REQUIRED_FIELDS = {
    "id",
    "merchantId",
    "merchantName",
    "category",
    "bank",
    "countryCode",
    "currencyCode",
    "eligibleNetworks",
    "eligibleTypes",
    "eligibleTiers",
    "discountPercent",
    "maxCapAmount",
    "minSpendAmount",
    "validDays",
    "orderTypes",
    "cities",
    "notes",
}

DUMMY_MARKERS = ("dummy", "placeholder", "example_deal", "lorem", "fake_deal", "mock_deal")


def parse_iso_date(value: Any) -> dt.date | None:
    if not isinstance(value, str) or not value.strip():
        return None
    try:
        return dt.date.fromisoformat(value.strip()[:10])
    except ValueError:
        return None


def validate_and_prune_deals(
    raw_deals: Any,
    today: dt.date,
    min_discount: int = 1,
    max_discount: int = 90,
) -> tuple[list[dict[str, Any]], int, int]:
    """Returns (valid_deals, rejected_count, expired_count)."""
    if not isinstance(raw_deals, list):
        return [], 1, 0

    valid: list[dict[str, Any]] = []
    rejected = 0
    expired = 0
    seen_ids: set[str] = set()

    for deal in raw_deals:
        if not isinstance(deal, dict):
            rejected += 1
            continue
        if not REQUIRED_FIELDS.issubset(deal.keys()):
            rejected += 1
            continue

        deal_id = str(deal.get("id", "")).strip()
        notes_lower = str(deal.get("notes", "")).lower()
        if not deal_id or deal_id in seen_ids:
            rejected += 1
            continue
        if any(m in deal_id.lower() or m in notes_lower for m in DUMMY_MARKERS):
            rejected += 1
            continue

        discount = deal.get("discountPercent")
        if not isinstance(discount, int) or isinstance(discount, bool) or not (min_discount <= discount <= max_discount):
            rejected += 1
            continue

        if not isinstance(deal.get("maxCapAmount"), (int, float)) or deal["maxCapAmount"] < 0:
            rejected += 1
            continue
        if not isinstance(deal.get("minSpendAmount"), (int, float)) or deal["minSpendAmount"] < 0:
            rejected += 1
            continue

        if "validFrom" in deal and deal["validFrom"] is not None:
            if parse_iso_date(deal["validFrom"]) is None:
                rejected += 1
                continue

        if "validUntil" in deal and deal["validUntil"] is not None:
            until_date = parse_iso_date(deal["validUntil"])
            if until_date is None:
                rejected += 1
                continue
            if until_date < today:
                expired += 1
                continue

        seen_ids.add(deal_id)
        valid.append(deal)

    return valid, rejected, expired


def canonical_json_bytes(data: Any) -> bytes:
    return (json.dumps(data, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def send_ntfy_summary(topic: str, result_line: str, status_line: str, next_line: str) -> bool:
    if not topic or requests is None:
        return False
    body = f"Result: {result_line}\nStatus: {status_line}\nNext: {next_line}"
    try:
        resp = requests.post(
            f"https://ntfy.sh/{topic}",
            data=body.encode("utf-8"),
            headers={"Title": "DisCA Data Engine", "Tags": "bar_chart"},
            timeout=8,
        )
        return resp.ok
    except Exception:
        return False


def run_publish(
    staged_dir: Path,
    data_dir: Path,
    config_path: Path,
    today: dt.date | None = None,
    send_alert: bool = True,
) -> dict[str, Any]:
    today = today or dt.date.today()
    data_dir.mkdir(parents=True, exist_ok=True)
    config = json.loads(config_path.read_text(encoding="utf-8"))
    pub_cfg = config.get("agents", {}).get("validator_publisher", {})
    if not pub_cfg.get("enabled", True) or pub_cfg.get("system_paused", False):
        return {"bumped": [], "skipped": [], "expired_pruned": 0, "rejected": 0, "paused": True}

    gates = config.get("safety_gates", {})
    min_disc = int(gates.get("min_discount_percent", 1))
    max_disc = int(gates.get("max_discount_percent", 90))

    manifest_path = data_dir / "manifest.json"
    if manifest_path.exists():
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    else:
        manifest = {"schemaVersion": 1, "generatedAt": today.isoformat(), "countries": {}}

    countries_meta: dict[str, Any] = manifest.setdefault("countries", {})
    bumped: list[str] = []
    skipped_empty: list[str] = []
    total_expired = 0
    total_rejected = 0

    candidate_codes: set[str] = set()
    staged_map: dict[str, Path] = {}
    if staged_dir.exists():
        for p in sorted(staged_dir.glob("deals_*.json")):
            cc = p.stem.replace("deals_", "").lower()
            candidate_codes.add(cc)
            staged_map[cc] = p

    for p in sorted(data_dir.glob("deals_*.json")):
        cc = p.stem.replace("deals_", "").lower()
        candidate_codes.add(cc)

    for cc in sorted(candidate_codes):
        live_path = data_dir / f"deals_{cc}.json"
        source_path = staged_map.get(cc, live_path)
        if not source_path.exists():
            continue

        try:
            raw_deals = json.loads(source_path.read_text(encoding="utf-8"))
        except json.JSONDecodeError:
            skipped_empty.append(cc)
            continue

        valid_deals, rejected, expired = validate_and_prune_deals(
            raw_deals, today=today, min_discount=min_disc, max_discount=max_disc
        )
        total_rejected += rejected
        total_expired += expired

        existing_count = 0
        if live_path.exists():
            try:
                existing_parsed = json.loads(live_path.read_text(encoding="utf-8"))
                existing_count = len(existing_parsed) if isinstance(existing_parsed, list) else 0
            except json.JSONDecodeError:
                existing_count = 0

        # Safety gate: never overwrite existing non-empty live deals with 0 deals
        if not valid_deals and existing_count > 0:
            skipped_empty.append(cc)
            continue

        new_bytes = canonical_json_bytes(valid_deals)
        old_bytes = live_path.read_bytes() if live_path.exists() else b""
        file_changed = new_bytes != old_bytes

        if file_changed:
            live_path.write_bytes(new_bytes)
            bumped.append(cc)

        new_sha = hashlib.sha256(live_path.read_bytes()).hexdigest()
        prev_entry = countries_meta.get(cc.upper(), {})
        prev_ver = int(prev_entry.get("version", 0))
        next_ver = (prev_ver + 1) if file_changed or prev_ver == 0 else prev_ver

        countries_meta[cc.upper()] = {
            "version": next_ver,
            "updatedAt": dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
            if file_changed
            else prev_entry.get("updatedAt", f"{today.isoformat()}T00:00:00Z"),
            "sha256": new_sha,
            "dealCount": len(valid_deals),
            "url": f"deals_{cc}.json",
        }

    if bumped or not manifest_path.exists():
        manifest["generatedAt"] = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
        manifest_path.write_bytes(canonical_json_bytes(manifest))

    result_line = (
        f"Updated {', '.join(c.upper() for c in bumped)}" if bumped else "No deal changes (0 commits)"
    )
    status_line = f"Pruned {total_expired} expired, rejected {total_rejected}, protected {len(skipped_empty)} empty."
    next_line = "Next scheduled Tier 1 run at 03:00 UTC."

    if send_alert:
        topic = pub_cfg.get("ntfy_topic", "")
        send_ntfy_summary(topic, result_line, status_line, next_line)

    github_output = os.environ.get("GITHUB_OUTPUT")
    if github_output:
        with open(github_output, "a", encoding="utf-8") as fh:
            fh.write(f"commit_summary={result_line}\n")

    return {
        "bumped": bumped,
        "skipped": skipped_empty,
        "expired_pruned": total_expired,
        "rejected": total_rejected,
        "paused": False,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate staged deals and publish CDN manifest.")
    parser.add_argument("--staged-dir", type=Path, default=Path("staged"))
    parser.add_argument("--data-dir", type=Path, default=Path("cdn/data"))
    parser.add_argument("--config", type=Path, default=Path("config/agents.json"))
    parser.add_argument("--no-notify", action="store_true")
    args = parser.parse_args()

    summary = run_publish(
        staged_dir=args.staged_dir,
        data_dir=args.data_dir,
        config_path=args.config,
        send_alert=not args.no_notify,
    )
    print(json.dumps(summary, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
