# Universal Debloater — bundled Android library

A reusable native Android library for reviewing installed packages and disabling/restoring selected packages for the current Android user. It is not a standalone APK.

## Included

- Installed-package list with app label, package ID, system/user classification, enabled state and optional version.
- Search by label or package ID; All, System, User and Disabled filters.
- Protected-package policy; other system packages are marked for review and remain blocked by default.
- Confirmation dialog for every state change.
- Background inventory and package operations; no work is performed on the Android main thread.
- Guarded gateway fails closed unless the host reports Shizuku access as Ready.
- Gateway revalidates package existence, uniqueness, protected status and current enabled state immediately before mutation.
- Authorization is checked again after the fresh inventory read to reduce the permission-revocation race.
- Disable/restore only. No APK uninstall, data wipe, bulk operation, cross-user operation or arbitrary command execution.

## Host integration

The host owns Shizuku lifecycle, permission prompts, package visibility and the privileged backend. The library deliberately does not bundle a Shizuku provider or request broad permissions.

The backend must:
1. Return Ready only while the host Shizuku service is running and permission is granted.
2. Re-check service availability and permission for every privileged operation, immediately before the package-state change.
3. Return the inventory for the intended Android user.
4. Revalidate package identity and current-user scope immediately before applying a state change.
5. Use a fixed typed enable/disable operation. Never expose arbitrary shell commands or accept command text from the UI.
6. Return failure if the operation is unsupported or denied; never report success optimistically.

The UI passes confirmedByUser=true only after the positive confirmation action. The guarded gateway rejects calls without confirmation.

## Safety and recovery boundaries

- Protected package names and Android provider/server namespaces cannot be changed through the library.
- Other system apps are review-only and blocked by default; no UI switch silently weakens this protection.
- Disabling affects the current Android user. It does not uninstall the APK from the system image or erase app data.
- A disabled package can still be required for boot, calls, updates, emergency services, device management or OEM features.
- No bulk disable, permanent uninstall, data-clearing or cross-user operation is supported.
- The library cannot guarantee recovery from a disabled OEM-critical package. Before production use, the host must provide an independently accessible recovery path and device/OEM-specific protections.
- Package protection is a conservative baseline, not a guarantee that every OEM-critical package is known.

## Build and tests

Run:

~~~bash
gradle --no-daemon :labs:universal-debloater:testDebugUnitTest :labs:universal-debloater:assembleDebug
~~~

CI uses JDK 17, Gradle 8.13 and Android SDK 36. JVM tests cover package validation, protected package policy, fail-closed access, explicit confirmation, duplicate/stale inventory, authorization revocation and typed backend operations.

## Compatibility and limitations

- Minimum Android API: 26.
- The host is responsible for package visibility on modern Android versions and manifest declarations required by its distribution model.
- Actual package operations depend on the host's Shizuku backend and device/OEM behavior.
- Device testing and a tested recovery procedure are required before production release.

## Licensing and provenance

Copyright 2026 Krishna Kumar. This first-party module is licensed under GPL-3.0-only; see the repository-root LICENSE. The implementation is newly authored for OmniShizuku-Labs; no upstream Universal Debloater source, branding, assets or binaries are included. See THIRD_PARTY_NOTICES.md.

## Host Shizuku adapter CI gate

The reusable workflow .github/workflows/35-universal-debloater-host-integration.yml is intended to run after the host application implements DebloaterBackend. It checks for a concrete adapter and focused tests, runs the configured host Gradle unit-test task, and assembles the host app. It deliberately fails until both adapter and tests exist. It validates compilation and host-side tests; it does not simulate an authorized Shizuku Binder service. Physical-device validation must still cover service start/stop, permission grant/revocation, package inventory, disable/restore behavior and OEM recovery.
