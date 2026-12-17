<!-- SPDX-FileCopyrightText: 2026 Krishna Kumar -->
<!-- SPDX-License-Identifier: GPL-3.0-only -->
# Compatibility

| Family | Recommended API | Notes |
|---|---|---|
| Google Pixel / AOSP | 31+ | Primary target for documented telephony controls; verify VoLTE/5G data manually |
| Samsung One UI | 31+ | IMS behavior varies by CSC/firmware; unsupported toggles disabled |
| Xiaomi HyperOS / MIUI | 31+ | Radio policy may reset after reboot |
| OnePlus OxygenOS | 31+ | Verify dual-SIM VoLTE registration |
| vivo / iQOO | 31+ | Some builds restrict non-system telephony commands |
| Legacy Android (8–11) | 26–30 | Limited inspection-focused mode |
