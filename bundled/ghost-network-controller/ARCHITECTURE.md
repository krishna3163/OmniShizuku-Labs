<!-- SPDX-FileCopyrightText: 2026 Krishna Kumar -->
<!-- SPDX-License-Identifier: GPL-3.0-only -->
# Architecture

Ghost Network Controller is an original `com.android.library` module under `com.krishna.omnishizuku.modules.ghostnetwork`. It was designed independently for OmniShizuku Labs and shares zero source code, assets, or class layouts with external reference projects.

## Package Layout

- `core/` — Immutable domain models and host-owned adapter contracts (`PrivilegedCommandGateway`, `TelephonyInspector`, `SnapshotStore`, `SessionRecorder`, `GhostNetworkEventListener`).
- `domain/` — `GhostNetworkController` transactional state machine enforcing consent, emergency-call guards, capability checks, snapshot commit-on-verify, and automatic rollback.
- `execution/` — `AllowlistedCommandEngine` providing concurrency locking, timeout bounds, provider selection (`SHIZUKU`, `ROOT`, `ADB_LOCAL`, `UNAVAILABLE`), and value validation.
- `sim/` — `SimAndOemRegistry` for single/dual/eSIM classification, SIM swap detection, and OEM capability matrix.
- `presets/` — `NetworkPresetCatalog` with 7 built-in profiles, custom preset CRUD, duplicate, preview diff, and strict untrusted JSON import/export.
- `recovery/` — `SnapshotRecoveryManager` with SHA-256 snapshot integrity verification, immutable original snapshot protection, reboot detection, and drift assessment.
- `diagnostics/` — `DiagnosticsReporter` and `LogSanitizer` (redacts IMEI/IMSI/ICCID/phone numbers).
- `scheduling/` — `ScheduleManager` supporting daily, weekday, custom, and overnight windows plus conflict detection.
- `automation/` — `AutomationDispatcher` validating `TURN_ON`, `TURN_OFF`, `TOGGLE`, `GET_STATUS`, `RESTORE`, and `RUN_DIAGNOSTICS` with caller allowlisting, replay protection, and timer bounds.
- `statistics/` — `LocalStatisticsTracker` for local-only session history and 7-day duration buckets.
- `workprofile/` — `WorkProfileProbe` honoring Android managed-profile boundaries.
- `ui/` — Host-renderable Material 3 state models and OmniShizuku dark/yellow accent design tokens.
- `receiver/` — Non-exported `GhostNetworkStateReceiver` forwarding boot and clock-change events to the host.
