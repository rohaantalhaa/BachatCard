#!/usr/bin/env python3
import datetime as dt
import json
import tempfile
import unittest
from pathlib import Path

import sys
sys.path.insert(0, str(Path(__file__).parent))
import validate_and_publish as vp


class ValidateAndPublishTests(unittest.TestCase):
    def _sample_deal(self, deal_id="d1", discount=25, valid_until="2027-12-31"):
        return {
            "id": deal_id,
            "merchantId": "kfc",
            "merchantName": "KFC",
            "category": "Dining",
            "bank": "Meezan Bank",
            "countryCode": "PK",
            "currencyCode": "PKR",
            "eligibleNetworks": ["Visa"],
            "eligibleTypes": ["Debit"],
            "eligibleTiers": ["Platinum"],
            "discountPercent": discount,
            "maxCapAmount": 1000,
            "minSpendAmount": 500,
            "validDays": ["MON", "FRI"],
            "orderTypes": ["Dine-In"],
            "cities": ["All"],
            "notes": "Sample deal",
            "validUntil": valid_until,
        }

    def test_prunes_expired_and_rejects_invalid_discount(self):
        deals = [
            self._sample_deal("valid_1", discount=30, valid_until="2027-05-01"),
            self._sample_deal("expired_1", discount=20, valid_until="2025-01-01"),
            self._sample_deal("bad_disc", discount=95, valid_until="2027-05-01"),
        ]
        valid, rejected, expired = vp.validate_and_prune_deals(deals, today=dt.date(2026, 12, 17))
        self.assertEqual(len(valid), 1)
        self.assertEqual(valid[0]["id"], "valid_1")
        self.assertEqual(expired, 1)
        self.assertEqual(rejected, 1)

    def test_zero_deal_safety_gate_protects_existing_file(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            staged = root / "staged"
            data = root / "data"
            cfg = root / "agents.json"
            staged.mkdir()
            data.mkdir()

            existing_deal = self._sample_deal("keep_me", discount=25, valid_until="2027-12-31")
            (data / "deals_pk.json").write_text(json.dumps([existing_deal]), encoding="utf-8")
            (staged / "deals_pk.json").write_text("[]", encoding="utf-8")
            cfg.write_text(json.dumps({"agents": {"validator_publisher": {"enabled": True, "system_paused": False}}}), encoding="utf-8")

            summary = vp.run_publish(staged, data, cfg, today=dt.date(2026, 12, 17), send_alert=False)
            self.assertIn("pk", summary["skipped"])
            saved = json.loads((data / "deals_pk.json").read_text(encoding="utf-8"))
            self.assertEqual(len(saved), 1)
            self.assertEqual(saved[0]["id"], "keep_me")


if __name__ == "__main__":
    unittest.main()
