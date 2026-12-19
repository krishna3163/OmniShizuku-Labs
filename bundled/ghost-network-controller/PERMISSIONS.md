<!-- SPDX-FileCopyrightText: 2026 Krishna Kumar -->
<!-- SPDX-License-Identifier: GPL-3.0-only -->
# Permissions

Declared in `src/main/AndroidManifest.xml`:

- `android.permission.RECEIVE_BOOT_COMPLETED` — notifies host on reboot for recovery and schedule checks.
- `android.permission.ACCESS_NETWORK_STATE` — inspects mobile data connectivity state.
- `android.permission.READ_PHONE_STATE` — inspects SIM presence and carrier availability.
- `android.permission.POST_NOTIFICATIONS` — allows host to display status/recovery notifications on Android 13+.

No `INTERNET` permission, no launcher activity, and no exported broadcast receiver are declared.
