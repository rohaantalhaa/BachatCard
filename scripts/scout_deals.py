#!/usr/bin/env python3
"""
DisCA / BachatCard Live Tier Scout Runner (Agents A, B, C).
- Works with a SINGLE Gemini API key (GEMINI_API_KEY_1 or GEMINI_API_KEY); slots _2/_3 are optional failover.
- Uses Google Search grounding to verify live official bank card offers only.
- NEVER generates dummy, placeholder, or unverified offers.
- Stages validated JSON arrays in staged/deals_<cc>.json for validate_and_publish.py.
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import os
import re
import sys
from pathlib import Path
from typing import Any

try:
    import requests
except ImportError:
    requests = None

COUNTRY_META: dict[str, dict[str, str]] = {
    "pk": {"name": "Pakistan", "currency": "PKR", "banks": "HBL, Meezan Bank, Bank Alfalah, UBL, MCB, Standard Chartered, Faysal Bank, Askari Bank"},
    "in": {"name": "India", "currency": "INR", "banks": "HDFC Bank, ICICI Bank, SBI Card, Axis Bank, Kotak Mahindra"},
    "ae": {"name": "United Arab Emirates", "currency": "AED", "banks": "Emirates NBD, ADCB, FAB, Mashreq, HSBC UAE"},
    "sa": {"name": "Saudi Arabia", "currency": "SAR", "banks": "Al Rajhi Bank, SNB, Riyad Bank, SAB"},
    "sg": {"name": "Singapore", "currency": "SGD", "banks": "DBS, POSB, OCBC, UOB, Citi Singapore"},
    "my": {"name": "Malaysia", "currency": "MYR", "banks": "Maybank, CIMB, Public Bank, Hong Leong"},
    "id": {"name": "Indonesia", "currency": "IDR", "banks": "BCA, Mandiri, BNI, BRI"},
    "ph": {"name": "Philippines", "currency": "PHP", "banks": "BDO, BPI, Metrobank, UnionBank"},
    "bd": {"name": "Bangladesh", "currency": "BDT", "banks": "City Bank, BRAC Bank, EBL, DBBL"},
    "qa": {"name": "Qatar", "currency": "QAR", "banks": "QNB, Commercial Bank Qatar, Doha Bank"},
    "kw": {"name": "Kuwait", "currency": "KWD", "banks": "NBK, KFH, Gulf Bank"},
    "th": {"name": "Thailand", "currency": "THB", "banks": "Kasikornbank, SCB, Bangkok Bank"},
    "hk": {"name": "Hong Kong", "currency": "HKD", "banks": "HSBC HK, Hang Seng, Citi HK"},
    "bh": {"name": "Bahrain", "currency": "BHD", "banks": "NBB, BBK, BisB"},
    "om": {"name": "Oman", "currency": "OMR", "banks": "Bank Muscat, NBO, BankDhofar"},
    "us": {"name": "United States", "currency": "USD", "banks": "Chase, Amex, Capital One, Citi"},
    "gb": {"name": "United Kingdom", "currency": "GBP", "banks": "Barclays, Amex UK, Monzo, HSBC UK"},
    "ca": {"name": "Canada", "currency": "CAD", "banks": "TD, RBC, Scotiabank, Amex Canada"},
    "au": {"name": "Australia", "currency": "AUD", "banks": "CommBank, ANZ, Westpac, NAB"},
    "tr": {"name": "Turkey", "currency": "TRY", "banks": "Garanti BBVA, Is Bank, Akbank, Yapi Kredi"},
}

JSON_ARRAY_RE = re.compile(r"\[.*\]", re.DOTALL)


def ordered_key_slots(preferred_slot: int, failover_slots: list[int]) -> list[str]:
    """Collect deduplicated Gemini API keys. One key (GEMINI_API_KEY_1 or GEMINI_API_KEY) is enough."""
    seen: set[str] = set()
    keys: list[str] = []

    def add_key(raw: str) -> None:
        cleaned = raw.strip()
        if cleaned and cleaned not in seen:
            seen.add(cleaned)
            keys.append(cleaned)

    slots = [preferred_slot] + [s for s in failover_slots if s != preferred_slot]
    for slot in slots:
        add_key(os.environ.get(f"GEMINI_API_KEY_{slot}", ""))
    # Also accept a single unnumbered secret named GEMINI_API_KEY
    add_key(os.environ.get("GEMINI_API_KEY", ""))
    return keys


def extract_json_array(text: str) -> list[dict[str, Any]]:
    cleaned = text.strip()
    if cleaned.startswith("```"):
        cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned, flags=re.IGNORECASE)
        cleaned = re.sub(r"\s*```$", "", cleaned)
    try:
        parsed = json.loads(cleaned)
        return parsed if isinstance(parsed, list) else []
    except json.JSONDecodeError:
        match = JSON_ARRAY_RE.search(cleaned)
        if not match:
            return []
        try:
            parsed = json.loads(match.group(0))
            return parsed if isinstance(parsed, list) else []
        except json.JSONDecodeError:
            return []


def build_grounded_prompt(country_code: str, max_deals: int, today_iso: str) -> str:
    cc = country_code.lower()
    meta = COUNTRY_META.get(cc, {"name": cc.upper(), "currency": "USD", "banks": "major local banks"})
    return (
        f"Today's date is {today_iso}. Using Google Search, find up to {max_deals} CURRENTLY ACTIVE, "
        f"VERIFIABLE official bank debit/credit card dining, grocery, fuel, cinema, or shopping discount offers "
        f"in {meta['name']} ({cc.upper()}) from banks such as {meta['banks']}.\n\n"
        "STRICT HONESTY RULES:\n"
        "- ONLY include offers verified from live official bank/merchant pages in search results.\n"
        "- NEVER invent, guess, or include dummy/placeholder deals.\n"
        "- If you cannot verify an offer with certainty, omit it. Returning [] is better than fabricating.\n"
        "- Include the real source URL in notes or a `sourceUrl` field.\n"
        f"- validUntil MUST be YYYY-MM-DD and >= {today_iso}.\n\n"
        "Return ONLY a JSON array (no prose) where each element matches this exact schema:\n"
        "[\n"
        "  {\n"
        f'    "id": "unique_slug_{cc}_bank_merchant",\n'
        '    "merchantId": "lowercase_slug",\n'
        '    "merchantName": "Brand Name",\n'
        '    "category": "Dining|Grocery|Fuel|Cinema|Health|Online|Travel",\n'
        '    "bank": "Official Bank Name",\n'
        f'    "countryCode": "{cc.upper()}",\n'
        f'    "currencyCode": "{meta["currency"]}",\n'
        '    "eligibleNetworks": ["Visa", "Mastercard"],\n'
        '    "eligibleTypes": ["Credit", "Debit"],\n'
        '    "eligibleTiers": ["Gold", "Platinum", "Signature", "Infinite", "World"],\n'
        '    "discountPercent": 20,\n'
        '    "maxCapAmount": 1500,\n'
        '    "minSpendAmount": 1000,\n'
        '    "validDays": ["MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"],\n'
        '    "orderTypes": ["Dine-In", "Takeaway", "Delivery"],\n'
        '    "cities": ["All"],\n'
        '    "notes": "Verified concise terms & cap.",\n'
        '    "validUntil": "2027-03-31",\n'
        '    "sourceUrl": "https://official-bank-page.example/offer"\n'
        "  }\n"
        "]"
    )


def call_gemini_with_failover(
    prompt: str,
    model: str,
    key_candidates: list[str],
    country_code: str,
) -> list[dict[str, Any]]:
    if not key_candidates:
        print(f"[{country_code.upper()}] No GEMINI_API_KEY_1 / GEMINI_API_KEY found in environment.")
        return []
    if requests is None:
        print(f"[{country_code.upper()}] Python 'requests' package not installed.")
        return []

    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    payload = {
        "contents": [{"parts": [{"text": prompt}]}],
        "tools": [{"google_search": {}}],
        "generationConfig": {"temperature": 0.1},
    }

    for idx, key in enumerate(key_candidates, start=1):
        try:
            resp = requests.post(
                url,
                params={"key": key},
                json=payload,
                timeout=60,
            )
            if resp.status_code == 429:
                print(f"[{country_code.upper()}] Key slot #{idx} hit HTTP 429 rate limit; trying next key...")
                continue
            if not resp.ok:
                snippet = resp.text[:240].replace("\n", " ")
                print(f"[{country_code.upper()}] Key slot #{idx} failed HTTP {resp.status_code}: {snippet}")
                continue

            body = resp.json()
            candidates = body.get("candidates", [])
            if not candidates:
                print(f"[{country_code.upper()}] Key slot #{idx} returned 0 candidates.")
                return []

            parts = candidates[0].get("content", {}).get("parts", [])
            combined_text = "\n".join(p.get("text", "") for p in parts if isinstance(p, dict))
            deals = extract_json_array(combined_text)
            print(f"[{country_code.upper()}] Verified {len(deals)} candidate offers via key slot #{idx}.")
            return deals
        except Exception as exc:
            print(f"[{country_code.upper()}] Key slot #{idx} request error: {exc}")
            continue
    return []


def main() -> int:
    parser = argparse.ArgumentParser(description="Run DisCA/BachatCard grounded live tier scout agent.")
    parser.add_argument("--agent", required=True, choices=["tier1_scout", "tier2_scout", "tier3_scout"])
    parser.add_argument("--config", type=Path, default=Path("config/agents.json"))
    parser.add_argument("--data-dir", type=Path, default=Path("cdn/data"))
    parser.add_argument("--staged-dir", type=Path, default=Path("staged"))
    parser.add_argument("--require-key", action="store_true", help="Exit non-zero if no Gemini API key is configured.")
    args = parser.parse_args()

    cfg = json.loads(args.config.read_text(encoding="utf-8"))
    agent_cfg = cfg.get("agents", {}).get(args.agent, {})

    if not agent_cfg.get("enabled", False) or agent_cfg.get("system_paused", False):
        print(f"Agent {args.agent} is disabled or system_paused. Exiting cleanly.")
        return 0

    key_candidates = ordered_key_slots(
        int(agent_cfg.get("preferred_key_slot", 1)),
        list(agent_cfg.get("failover_slots", [2, 3])),
    )
    if not key_candidates:
        msg = (
            "No Gemini API key configured. Add a single repository secret named "
            "GEMINI_API_KEY_1 (or GEMINI_API_KEY) in GitHub -> Settings -> Secrets and variables -> Actions."
        )
        print(msg, file=sys.stderr)
        return 1 if args.require_key else 0

    print(f"Starting {args.agent} with {len(key_candidates)} API key(s) configured.")
    countries: list[str] = agent_cfg.get("countries", [])
    max_deals = int(agent_cfg.get("max_banks_per_run", 10))
    model = agent_cfg.get("model", "gemini-2.5-flash")
    today_iso = dt.date.today().isoformat()

    args.staged_dir.mkdir(parents=True, exist_ok=True)
    updated: list[str] = []

    for cc in countries:
        prompt = build_grounded_prompt(cc, max_deals=max_deals, today_iso=today_iso)
        fresh = call_gemini_with_failover(
            prompt=prompt,
            model=model,
            key_candidates=key_candidates,
            country_code=cc,
        )
        if fresh:
            out_path = args.staged_dir / f"deals_{cc.lower()}.json"
            out_path.write_text(json.dumps(fresh, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
            updated.append(cc.upper())

    github_output = os.environ.get("GITHUB_OUTPUT")
    if github_output:
        with open(github_output, "a", encoding="utf-8") as fh:
            fh.write(f"countries={','.join(updated)}\n")

    print(json.dumps({"agent": args.agent, "staged_countries": updated, "keys_available": len(key_candidates)}))
    return 0


if __name__ == "__main__":
    sys.exit(main())
