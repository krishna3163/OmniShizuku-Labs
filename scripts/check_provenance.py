#!/usr/bin/env python3
"""Validate provenance metadata and fail closed for release candidates."""
from __future__ import annotations
import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "provenance" / "manifest.json"
ALLOWED = {"approved", "review_required", "external_reference_only", "blocked"}
REQUIRED = {"id", "paths", "origin", "source_url", "upstream_revision",
            "copyright_holder", "license", "license_text",
            "redistribution_status", "evidence", "reviewed_by", "reviewed_on"}
DISTRIBUTION_ROOTS = ("bundled", "modules", "zips")
BINARY_SUFFIXES = {".apk", ".aab", ".aar", ".jar", ".class", ".dex", ".so",
                   ".dll", ".exe", ".zip", ".7z", ".rar", ".png", ".jpg",
                   ".jpeg", ".webp", ".gif", ".ttf", ".otf", ".woff",
                   ".woff2", ".mp3", ".wav", ".mp4", ".pdf", ".bin",
                   ".dat", ".db", ".sqlite", ".img", ".fw"}

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", choices=("repository", "release"), default="repository")
    mode = parser.parse_args().mode
    if not MANIFEST.is_file():
        print("ERROR: provenance/manifest.json is missing")
        return 1
    try:
        data = json.loads(MANIFEST.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        print(f"ERROR: cannot read manifest: {exc}")
        return 1
    errors, warnings = [], []
    if data.get("schema_version") != 1 or not isinstance(data.get("entries"), list):
        errors.append("Invalid manifest schema")
    entries = data.get("entries", [])
    ids, covered = set(), set()
    for index, entry in enumerate(entries):
        if not isinstance(entry, dict):
            errors.append(f"Entry {index} is not an object")
            continue
        missing = REQUIRED - entry.keys()
        if missing:
            errors.append(f"Entry {index} missing fields: {', '.join(sorted(missing))}")
            continue
        entry_id = entry["id"]
        if not isinstance(entry_id, str) or not re.fullmatch(r"[a-z0-9][a-z0-9-]*", entry_id):
            errors.append(f"Entry {index} has invalid id")
        elif entry_id in ids:
            errors.append(f"Duplicate id: {entry_id}")
        else:
            ids.add(entry_id)
        status = entry["redistribution_status"]
        if status not in ALLOWED:
            errors.append(f"{entry_id}: invalid status {status!r}")
        if not isinstance(entry["paths"], list):
            errors.append(f"{entry_id}: paths must be an array")
            continue
        for raw in entry["paths"]:
            if not isinstance(raw, str) or not raw or raw.startswith("/") or ".." in Path(raw).parts:
                errors.append(f"{entry_id}: unsafe path {raw!r}")
                continue
            path = ROOT / raw
            if not path.exists():
                errors.append(f"{entry_id}: mapped path does not exist: {raw}")
            else:
                covered.add(raw)
        if status == "approved":
            if not str(entry["reviewed_by"]).strip() or not str(entry["reviewed_on"]).strip():
                errors.append(f"{entry_id}: approved requires reviewer and date")
            if any(x in str(entry["upstream_revision"]).upper() for x in ("RECORD_", "NOT_PINNED", "UNKNOWN")):
                errors.append(f"{entry_id}: approved entry has placeholder revision")
            if any(x in str(entry["copyright_holder"]).upper() for x in ("REQUIRES_", "UNKNOWN", "UNVERIFIED")):
                errors.append(f"{entry_id}: approved entry has unverified rights holder")
        elif status == "review_required":
            warnings.append(f"{entry_id}: not cleared for redistribution")
        elif status == "blocked":
            warnings.append(f"{entry_id}: explicitly blocked")
        elif status == "external_reference_only" and entry["paths"]:
            errors.append(f"{entry_id}: external_reference_only cannot map vendored paths")
    for root_name in DISTRIBUTION_ROOTS:
        root = ROOT / root_name
        if not root.exists():
            continue
        for item in root.rglob("*"):
            if not item.is_file():
                continue
            rel = item.relative_to(ROOT).as_posix()
            if rel in {"bundled/modules.json", "bundled/README.md"}:
                continue
            if not any(rel == p or rel.startswith(p.rstrip("/") + "/") for p in covered):
                errors.append(f"Unmapped distributable file: {rel}")
    for root_name in DISTRIBUTION_ROOTS:
        root = ROOT / root_name
        if not root.exists():
            continue
        for item in root.rglob("*"):
            if item.is_file() and item.suffix.lower() in BINARY_SUFFIXES:
                rel = item.relative_to(ROOT).as_posix()
                if not any(rel == p or rel.startswith(p.rstrip("/") + "/") for p in covered):
                    errors.append(f"Binary/asset has no provenance mapping: {rel}")
    if mode == "release":
        for entry in entries:
            if isinstance(entry, dict) and entry.get("redistribution_status") != "approved":
                errors.append(f"Release blocked: {entry.get('id', '<unknown>')} is not approved")
    print(f"Provenance mode: {mode}; entries: {len(entries)}")
    for warning in warnings:
        print(f"REVIEW: {warning}")
    for error in errors:
        print(f"ERROR: {error}")
    if errors:
        print(f"FAILED: {len(errors)} issue(s)")
        return 1
    if warnings:
        print(f"PASS WITH REVIEW ITEMS: {len(warnings)} item(s) remain uncleared.")
    else:
        print("PASS: all mapped entries are approved.")
    if mode == "repository":
        print("Metadata validation is not legal clearance.")
    return 0

if __name__ == "__main__":
    sys.exit(main())
