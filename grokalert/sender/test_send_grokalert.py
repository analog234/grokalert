#!/usr/bin/env python3
import json
import unittest

from send_grokalert import DEFAULT_TITLE, build_message, parse_args


class SendGrokalertTest(unittest.TestCase):
    def test_payload_is_data_only_and_high_priority(self):
        payload = build_message(
            token="abc",
            title=DEFAULT_TITLE,
            body="Wake up",
            source="Alarm 1",
            timestamp="2026-12-30T11:00:00Z",
        )
        message = payload["message"]
        self.assertEqual(message["token"], "abc")
        self.assertNotIn("notification", message)
        self.assertEqual(message["android"]["priority"], "HIGH")
        self.assertEqual(message["data"]["title"], "URGENT: CHECK YOUR AI AGENT!")
        self.assertEqual(message["data"]["body"], "Wake up")
        self.assertEqual(message["data"]["source"], "Alarm 1")
        self.assertTrue(all(isinstance(v, str) for v in message["data"].values()))

    def test_cli_defaults(self):
        args = parse_args(["--dry-run"])
        self.assertEqual(args.title, "URGENT: CHECK YOUR AI AGENT!")
        self.assertTrue(args.dry_run)

    def test_dry_run_json_roundtrip(self):
        payload = build_message("tok", DEFAULT_TITLE, "body", "Neon", "ts")
        encoded = json.dumps(payload)
        decoded = json.loads(encoded)
        self.assertEqual(decoded["message"]["data"]["source"], "Neon")


if __name__ == "__main__":
    unittest.main()
