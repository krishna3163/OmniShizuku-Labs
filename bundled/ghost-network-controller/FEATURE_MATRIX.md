<!-- SPDX-FileCopyrightText: 2026 Krishna Kumar -->
<!-- SPDX-License-Identifier: GPL-3.0-only -->
# Feature Matrix

| Capability | Status | Notes |
|---|---|---|
| Host-owned execution gateway (Shizuku / Root / ADB) | Implemented (contract) | No duplicate Shizuku manager |
| Transactional activate/restore with rollback | Implemented & unit tested | Snapshot committed only after verification |
| Emergency calling safety guard | Implemented & unit tested | Blocks operations touching emergency paths |
| Single-SIM / Dual-SIM / eSIM model & swap detection | Implemented & unit tested | Per-SIM fingerprints |
| 7 built-in OEM presets + custom CRUD + JSON import/export | Implemented & unit tested | Pure-Kotlin strict allowlist parser |
| Scheduling (overnight windows + conflict detection) | Implemented & unit tested | Reboot-aware host hook via receiver |
| Automation validation & replay protection | Implemented & unit tested | 6 actions, timer precedence `until > seconds > minutes` |
| Diagnostics & PII-redacted command logs | Implemented & unit tested | Redacts long IDs and phone numbers |
| Local statistics (7-day chart buckets) | Implemented & unit tested | No telemetry or network access |
| Work Profile boundary probe | Implemented | Read/trigger only within authorized APIs |
| Compose UI screens, QS Tile, Widget, Notifications | Host integration pending | State models and design tokens provided in `ui/` |
| Real-device telephony verification | Pending hardware test | Requires OEM/carrier matrix validation |
