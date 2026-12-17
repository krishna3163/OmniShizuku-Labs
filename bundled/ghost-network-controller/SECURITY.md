<!-- SPDX-FileCopyrightText: 2026 Krishna Kumar -->
<!-- SPDX-License-Identifier: GPL-3.0-only -->
# Security

- Zero ads, analytics, tracking, or background telemetry.
- Zero unrestricted shell execution; imported preset JSON is treated as untrusted data and restricted to `AllowedOperationType` entries with bounded alphanumeric values.
- Explicit user consent is mandatory before activating privileged operations.
- Original configuration snapshots are integrity-checked with SHA-256 and never overwritten by modified state.
- `LogSanitizer` redacts IMEI, IMSI, ICCID, and phone numbers prior to log storage and export.
- `GhostNetworkStateReceiver` is explicitly `android:exported="false"`.
- No dynamic code loading (`DexClassLoader`, `PathClassLoader`, `InMemoryDexClassLoader`).
