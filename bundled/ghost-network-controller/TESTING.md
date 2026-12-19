<!-- SPDX-FileCopyrightText: 2026 Krishna Kumar -->
<!-- SPDX-License-Identifier: GPL-3.0-only -->
# Testing

Automated JVM unit and contract tests live under `src/test/kotlin/com/krishna/omnishizuku/modules/ghostnetwork/`:

- `GhostNetworkControllerTest` — transactional activation/restore, consent guard, Shizuku denial, rollback on failure, emergency path blocking, SIM replacement pause, reboot recovery, immutable original snapshot, legacy OEM rejection.
- `NetworkPresetCatalogTest` — 7 built-in profiles, duplicate/export/import round-trip, shell injection rejection, schema version & size enforcement, OEM filtering.
- `ScheduleAndAutomationTest` — overnight windows, conflict detection, automation enable/caller/replay/timer precedence, log redaction, statistics tracking.

Run via Gradle:

```sh
gradle :labs:ghost-network-controller:testDebugUnitTest :labs:ghost-network-controller:assembleDebug
```

## Real-Device Manual Test Checklist

1. Verify Shizuku permission denied and granted flows.
2. Confirm LTE/5G data behavior with Wi-Fi disabled.
3. Verify emergency calling remains unaffected.
4. Test single-SIM and dual-SIM switching and reboot recovery.
5. Verify manual Restore Original Settings returns network mode and VoLTE state identically.
