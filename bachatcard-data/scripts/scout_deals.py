#!/usr/bin/env python3
"""
BachatCard Tier Scout Runner (Agents A, B, C).
- Respects enabled & system_paused flags in config/agents.json
- Rotates Gemini API key slots (#1 -> #2 -> #3) automatically on HTTP 429
- Stages verified deals in staged/deals_<cc>.json for Agent D (validator-publisher)
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path
from typing import Any

try:
    import requests
except ImportError:
    requests = None


def ordered_key_slots(preferred_slot: int, failover_slots: list[int]) -> list[str]:
    slots = [preferred_slot] + [s for s in failover_slots if s != preferred_slot]
    keys: list[str] = []
    for slot in slots:
        val = os.environ.get(f"GEMINI_API_KEY_{slot}", "").strip()
        if val:
            keys.append(val)
    return keys


def call_gemini_with_failover(
    prompt: str,
    model: str,
    key_candidates: list[str],
) -> list[dict[str, Any]]:
    if not key_candidates or requests is None:
        return []

    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    payload = {
        "contents": [{"parts": [{"text": prompt}]}],
        "generationConfig": {"responseMimeType": "application/json", "temperature": 0.2},
    }

    for key in key_candidates:
        try:
            resp = requests.post(
                url,
                params={"key": key},
                json=payload,
                timeout=25,
            )
            if resp.status_code == 429:
                # Failover immediately to next Gemini API key slot
                continue
            if not resp.ok:
                continue
            body = resp.json()
            text = (
                body.get("candidates", [{}])[0]
                .get("content", {})
                .get("parts", [{}])[0]
                .get("text", "[]")
            )
            parsed = json.loads(text)
            if isinstance(parsed, list):
                return parsed
        except Exception:
            continue
    return []


def main() -> int:
    parser = argparse.ArgumentParser(description="Run BachatCard tier scout agent.")
    parser.add_argument("--agent", required=True, choices=["tier1_scout", "tier2_scout", "tier3_scout"])
    parser.add_argument("--config", type=Path, default=Path("config/agents.json"))
    parser.add_argument("--data-dir", type=Path, default=Path("data"))
    parser.add_argument("--staged-dir", type=Path, default=Path("staged"))
    args = parser.parse_args()

    cfg = json.loads(args.config.read_text(encoding="utf-8"))
    agent_cfg = cfg.get("agents", {}).get(args.agent, {})

    if not agent_cfg.get("enabled", False) or agent_cfg.get("system_paused", False):
        print(f"Agent {args.agent} disabled or system_paused. Exiting cleanly.")
        return 0

    countries: list[str] = agent_cfg.get("countries", [])
    max_banks = int(agent_cfg.get("max_banks_per_run", 6))
    key_candidates = ordered_key_slots(
        int(agent_cfg.get("preferred_key_slot", 1)),
        list(agent_cfg.get("failover_slots", [2, 3])),
    )
    model = agent_cfg.get("model", "gemini-2.5-flash")

    args.staged_dir.mkdir(parents=True, exist_ok=True)
    updated: list[str] = []

    for cc in countries:
        existing_file = args.data_dir / f"deals_{cc.lower()}.json"
        existing_deals = []
        if existing_file.exists():
            try:
                existing_deals = json.loads(existing_file.read_text(encoding="utf-8"))
            except json.JSONDecodeError:
                existing_deals = []

        if not key_candidates:
            # No API keys configured: pass through existing valid deals so expiry pruner still runs
            (args.staged_dir / f"deals_{cc.lower()}.json").write_text(
                json.dumps(existing_deals, indent=2, ensure_ascii=False) + "\n",
                encoding="utf-8",
            )
            continue

        prompt = (
            f"Verify and refresh up to {max_banks} major bank card discounts for country={cc.upper()}. "
            f"Return JSON array matching BachatCard BankDeal schema with discountPercent in 1..90 "
            f"and validUntil in YYYY-MM-DD."
        )
        fresh = call_gemini_with_failover(prompt, model=model, key_candidates=key_candidates)
        if fresh:
            (args.staged_dir / f"deals_{cc.lower()}.json").write_text(
                json.dumps(fresh, indent=2, ensure_ascii=False) + "\n",
                encoding="utf-8",
            )
            updated.append(cc)

    github_output = os.environ.get("GITHUB_OUTPUT")
    if github_output:
        with open(github_output, "a", encoding="utf-8") as fh:
            fh.write(f"countries={','.join(updated)}\n")

    print(json.dumps({"agent": args.agent, "staged_countries": updated}))
    return 0


if __name__ == "__main__":
    sys.exit(main())
