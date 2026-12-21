#!/usr/bin/env python3
"""Generate cdn/data/manifest.json matching DealsSyncManager.kt schema.

Standard library only (no external pip packages required).
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, List

SHARD_PATTERN = re.compile(r"^deals_([a-z0-9]+)\.json$", re.IGNORECASE)
REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_ASSETS_DIR = REPO_ROOT / "app" / "src" / "main" / "assets"
DEFAULT_CDN_DIR = REPO_ROOT / "cdn" / "data"


def sha256_hex(raw_bytes: bytes) -> str:
    return hashlib.sha256(raw_bytes).hexdigest().lower()


def sync_assets_to_cdn(assets_dir: Path, cdn_dir: Path, force_overwrite: bool = False) -> List[Path]:
    cdn_dir.mkdir(parents=True, exist_ok=True)
    copied: List[Path] = []
    for src in sorted(assets_dir.glob("deals_*.json")):
        if not SHARD_PATTERN.match(src.name):
            continue
        dst = cdn_dir / src.name
        if not force_overwrite and dst.exists():
            try:
                src_data = json.loads(src.read_text(encoding="utf-8"))
                dst_data = json.loads(dst.read_text(encoding="utf-8"))
                if isinstance(src_data, list) and len(src_data) == 0 and isinstance(dst_data, list) and len(dst_data) > 0:
                    print(f"Skipping {src.name}: refusing to overwrite {len(dst_data)} live CDN deals with empty asset")
                    continue
            except (OSError, json.JSONDecodeError):
                pass
        shutil.copy2(src, dst)
        copied.append(dst)
    return copied


def load_previous_manifest(manifest_path: Path) -> Dict:
    if not manifest_path.exists():
        return {}
    try:
        return json.loads(manifest_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return {}


def build_manifest(cdn_dir: Path, min_version: int = 1) -> Dict:
    manifest_path = cdn_dir / "manifest.json"
    prev_manifest = load_previous_manifest(manifest_path)
    prev_countries: Dict[str, Dict] = (
        prev_manifest.get("countries", {})
        if isinstance(prev_manifest.get("countries"), dict)
        else {}
    )

    now_iso = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    countries: Dict[str, Dict] = {}

    for shard_path in sorted(cdn_dir.glob("deals_*.json")):
        match = SHARD_PATTERN.match(shard_path.name)
        if not match:
            continue

        country_code = match.group(1).upper()
        raw_bytes = shard_path.read_bytes()
        text = raw_bytes.decode("utf-8")
        parsed_deals = json.loads(text)
        if not isinstance(parsed_deals, list):
            raise ValueError(f"{shard_path} must contain a JSON array of BankDeal objects")

        digest = sha256_hex(raw_bytes)
        prev_entry = prev_countries.get(country_code, {})
        prev_sha = str(prev_entry.get("sha256", "")).strip().lower()
        prev_version = int(prev_entry.get("version", 0) or 0)
        prev_updated_at = str(prev_entry.get("updatedAt", "")).strip()

        if prev_version > 0 and prev_sha == digest:
            version = max(prev_version, min_version)
            updated_at = prev_updated_at or now_iso
        elif prev_version > 0:
            version = max(prev_version + 1, min_version)
            updated_at = now_iso
        else:
            version = max(1, min_version)
            updated_at = now_iso

        countries[country_code] = {
            "version": version,
            "updatedAt": updated_at,
            "sha256": digest,
            "dealCount": len(parsed_deals),
            "url": shard_path.name,
        }

    return {
        "schemaVersion": 1,
        "generatedAt": now_iso,
        "countries": countries,
    }


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Generate cdn/data/manifest.json with SHA-256 hashes for DisCA/BachatCard."
    )
    parser.add_argument(
        "--assets-dir",
        type=Path,
        default=DEFAULT_ASSETS_DIR,
        help="Path to Android assets directory containing deals_*.json",
    )
    parser.add_argument(
        "--cdn-dir",
        type=Path,
        default=DEFAULT_CDN_DIR,
        help="Output CDN directory (default: cdn/data)",
    )
    parser.add_argument(
        "--sync-from-assets",
        action="store_true",
        help="Copy deals_*.json shards from app/src/main/assets/ into cdn/data/ before hashing",
    )
    parser.add_argument(
        "--min-version",
        type=int,
        default=1,
        help="Minimum shard version number (default: 1)",
    )
    args = parser.parse_args()

    if args.sync_from_assets:
        copied = sync_assets_to_cdn(args.assets_dir, args.cdn_dir)
        print(f"Synced {len(copied)} deal shards to {args.cdn_dir}")

    if not args.cdn_dir.exists():
        raise FileNotFoundError(f"CDN directory does not exist: {args.cdn_dir}")

    manifest = build_manifest(args.cdn_dir, min_version=args.min_version)
    output_path = args.cdn_dir / "manifest.json"
    output_path.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote {output_path} with {len(manifest['countries'])} shards")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
