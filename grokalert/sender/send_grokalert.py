#!/usr/bin/env python3
"""Send a high-priority data-only FCM HTTP v1 alarm to GROKALERT."""

from __future__ import annotations

import argparse
import json
import os
import sys
from datetime import datetime, timezone
from typing import Any

DEFAULT_TITLE = "URGENT: CHECK YOUR AI AGENT!"
DEFAULT_SOURCE = "GROKALERT"
FCM_SCOPE = "https://www.googleapis.com/auth/firebase.messaging"


def utc_now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def build_message(
    token: str,
    title: str,
    body: str,
    source: str,
    timestamp: str,
) -> dict[str, Any]:
    """Build a data-only FCM HTTP v1 payload. No notification key, so onMessageReceived runs."""
    return {
        "message": {
            "token": token,
            "data": {
                "title": title,
                "body": body,
                "source": source,
                "timestamp": timestamp,
            },
            "android": {
                "priority": "HIGH",
                "ttl": "120s",
                "direct_boot_ok": True,
            },
        }
    }


def load_access_token(service_account_path: str) -> tuple[str, str]:
    try:
        from google.auth.transport.requests import Request
        from google.oauth2 import service_account
    except ImportError as exc:
        raise SystemExit(
            "Missing google-auth. Install sender deps with: pip install -r sender/requirements.txt"
        ) from exc

    credentials = service_account.Credentials.from_service_account_file(
        service_account_path,
        scopes=[FCM_SCOPE],
    )
    credentials.refresh(Request())
    project_id = credentials.project_id
    if not project_id:
        raise SystemExit("Service account JSON is missing project_id")
    if not credentials.token:
        raise SystemExit("Failed to obtain a Google access token")
    return credentials.token, project_id


def send_fcm(project_id: str, access_token: str, payload: dict[str, Any]) -> dict[str, Any]:
    try:
        import requests
    except ImportError as exc:
        raise SystemExit(
            "Missing requests. Install sender deps with: pip install -r sender/requirements.txt"
        ) from exc

    url = f"https://fcm.googleapis.com/v1/projects/{project_id}/messages:send"
    response = requests.post(
        url,
        headers={
            "Authorization": f"Bearer {access_token}",
            "Content-Type": "application/json; charset=UTF-8",
        },
        data=json.dumps(payload),
        timeout=30,
    )
    try:
        body = response.json()
    except ValueError:
        body = {"raw": response.text}
    if response.status_code >= 400:
        raise SystemExit(
            f"FCM send failed ({response.status_code}): {json.dumps(body, indent=2)}"
        )
    return body


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Send an urgent GROKALERT push alarm via FCM HTTP v1.",
    )
    parser.add_argument(
        "--service-account",
        default=os.environ.get("GOOGLE_APPLICATION_CREDENTIALS", ""),
        help="Path to Firebase service account JSON (or set GOOGLE_APPLICATION_CREDENTIALS)",
    )
    parser.add_argument(
        "--token",
        default=os.environ.get("GROKALERT_FCM_TOKEN", ""),
        help="Device FCM registration token (or set GROKALERT_FCM_TOKEN)",
    )
    parser.add_argument("--title", default=DEFAULT_TITLE, help="Alert title")
    parser.add_argument("--body", default="", help="Short summary of the urgent event")
    parser.add_argument("--source", default=DEFAULT_SOURCE, help="Source bot name, e.g. Alarm 1")
    parser.add_argument(
        "--timestamp",
        default="",
        help="Optional timestamp string. Defaults to current UTC time.",
    )
    parser.add_argument(
        "--project-id",
        default=os.environ.get("GROKALERT_FIREBASE_PROJECT_ID", ""),
        help="Override Firebase project id (defaults to the service account project_id)",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Print the FCM payload without sending it",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    timestamp = args.timestamp.strip() or utc_now()
    payload = build_message(
        token=args.token.strip() or "DEVICE_FCM_TOKEN",
        title=args.title,
        body=args.body,
        source=args.source,
        timestamp=timestamp,
    )

    if args.dry_run:
        print(json.dumps(payload, indent=2))
        return 0

    if not args.token.strip():
        raise SystemExit("Device token required: pass --token or set GROKALERT_FCM_TOKEN")
    if not args.service_account.strip():
        raise SystemExit(
            "Service account required: pass --service-account or set GOOGLE_APPLICATION_CREDENTIALS"
        )
    if not os.path.isfile(args.service_account):
        raise SystemExit(f"Service account file not found: {args.service_account}")

    payload = build_message(
        token=args.token.strip(),
        title=args.title,
        body=args.body,
        source=args.source,
        timestamp=timestamp,
    )
    access_token, project_id = load_access_token(args.service_account)
    if args.project_id.strip():
        project_id = args.project_id.strip()

    result = send_fcm(project_id, access_token, payload)
    print(json.dumps(result, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
