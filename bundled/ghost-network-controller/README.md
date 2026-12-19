<!-- SPDX-FileCopyrightText: 2026 Krishna Kumar -->
<!-- SPDX-License-Identifier: GPL-3.0-only -->
# Ghost Network Controller

Clean-room OmniShizuku Labs bundled library (`:labs:ghost-network-controller`) implementing a safety-first cellular call availability controller, preset catalog, transactional backup/recovery engine, scheduler, automation validator, diagnostics reporter, and local statistics tracker.

## Emergency Calling Notice

Emergency calling must remain available. Cellular call and LTE/5G data behavior varies by manufacturer, Android version, modem firmware, and carrier IMS implementation. This module never promises that incoming cellular calls can be suppressed while mobile data remains active on every device, and it blocks any operation flagged as interfering with emergency calling paths.

## Documentation

- [Architecture](ARCHITECTURE.md)
- [Feature Matrix](FEATURE_MATRIX.md)
- [Compatibility](COMPATIBILITY.md)
- [Permissions](PERMISSIONS.md)
- [Security](SECURITY.md)
- [Testing](TESTING.md)
- [Changelog](CHANGELOG.md)
