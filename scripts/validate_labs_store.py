#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 Krishna Kumar
# SPDX-License-Identifier: GPL-3.0-only
"""Validate OmniShizuku-Labs store.json, rebuild module zips if needed, and refresh GitHub stars with rate-limit backoff."""

from __future__ import annotations

import argparse
import json
import os
from pathlib import Path
import random
import sys
import time
import urllib.error
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parent.parent
STORE_PATH = ROOT / "store.json"
RETRY_STATUSES = {403, 429, 500, 502, 503, 504}


def fetch_json_with_backoff(url: str, max_attempts: int = 5) -> dict | list | None:
    headers = {
        "User-Agent": "OmniShizuku-Labs-Sync/1.0",
        "Accept": "application/vnd.github+json",
    }
    token = os.environ.get("GITHUB_TOKEN", "").strip()
    if token:
        headers["Authorization"] = f"Bearer {token}"

    for attempt in range(max_attempts):
        req = urllib.request.Request(url, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=20) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as err:
            if err.code in RETRY_STATUSES and attempt + 1 < max_attempts:
                retry_after = err.headers.get("Retry-After")
                delay = int(retry_after) if (retry_after and retry_after.isdigit()) else min(180, 10 * (2 ** attempt))
                delay += random.uniform(1.0, 4.0)
                print(f"[rate-limit] HTTP {err.code} on {url}; waiting {delay:.1f}s before retry {attempt + 1}/{max_attempts}")
                time.sleep(delay)
                continue
            print(f"[warn] HTTP {err.code} on {url}; skipping metadata refresh")
            return None
        except Exception as exc:
            if attempt + 1 < max_attempts:
                delay = min(60, 5 * (2 ** attempt))
                time.sleep(delay)
                continue
            print(f"[warn] Error fetching {url}: {exc}")
            return None
    return None


def rebuild_module_zip(module_dir: Path, out_zip: Path) -> None:
    out_zip.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out_zip, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        for file_path in sorted(module_dir.rglob("*")):
            if file_path.is_file():
                arcname = file_path.relative_to(module_dir).as_posix()
                zf.write(file_path, arcname=arcname)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--refresh-stars", action="store_true")
    args = parser.parse_args()

    systemui_dir = ROOT / "modules" / "systemui-tuner"
    if systemui_dir.is_dir():
        rebuild_module_zip(systemui_dir, ROOT / "zips" / "omnishizuku-systemui-tuner.zip")

    data = json.loads(STORE_PATH.read_text(encoding="utf-8-sig"))
    assert isinstance(data, list) and len(data) > 0, "store.json must be a non-empty list"

    seen_ids: set[str] = set()
    repo_cache: dict[str, dict | None] = {}
    for entry in data:
        entry_id = str(entry.get("id", "")).strip()
        assert entry_id, "Every store.json entry must have an id"
        assert entry_id not in seen_ids, f"Duplicate store id: {entry_id}"
        assert entry_id != "plugin.wallyou", "plugin.wallyou must remain omitted"
        seen_ids.add(entry_id)

        if args.refresh_stars:
            repo = str(entry.get("repo_full_name", "")).strip()
            if "/" in repo:
                if repo not in repo_cache:
                    repo_cache[repo] = fetch_json_with_backoff(f"https://api.github.com/repos/{repo}")
                    time.sleep(1.0)
                info = repo_cache[repo]
                if isinstance(info, dict) and isinstance(info.get("stargazers_count"), int):
                    entry["stars"] = max(int(entry.get("stars", 0)), int(info["stargazers_count"]))

    STORE_PATH.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Validated {len(data)} entries in store.json")
    return 0


if __name__ == "__main__":
    sys.exit(main())
