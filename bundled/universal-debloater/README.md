# Universal Debloater — bundled Android library

A reusable native Android library for reviewing installed packages and disabling/restoring selected packages for the current Android user. It is not a standalone APK.

## Included

- Installed-package list with app label, package ID, system/user classification, enabled state and optional version.
- Search by label or package ID.
- All, System, User and Disabled filters.
- Protected-package policy; other system packages are explicitly marked for careful review.
- Confirmation dialog for every state change, with an additional warning for system apps.
- Background inventory and package operations; no work is performed on the Android main thread.
- GuardedDebloaterGateway fails closed unless the host reports Shizuku access as Ready.
- Gateway revalidates package existence, protected status and current enabled state immediately before a mutation.
- Disable/restore only. No APK uninstall, data wipe, bulk operation or arbitrary command execution.

## Host integration

The host owns Shizuku lifecycle, permission prompts, package visibility and the privileged backend. The library deliberately does not bundle a Shizuku provider or request broad permissions.

Implement the narrow backend using the host's existing authorized service:

~~~kotlin
val backend: DebloaterBackend = hostPackageBackend
val gateway: DebloaterGateway = GuardedDebloaterGateway(backend)
val view = UniversalDebloaterView(context, gateway) { message ->
    // Display a host snackbar or status message.
}
container.addView(view)

// When the host permanently removes this view:
view.dispose()
~~~

The backend must:
1. Return Ready only while the host Shizuku service is running and the required permission is granted.
2. Re-check service availability and permission for every privileged operation.
3. Return the installed package inventory for the intended Android user.
4. Revalidate the package identity and current user scope immediately before applying a state change.
5. Use a fixed typed enable/disable operation. Never expose arbitrary shell commands, accept command text from the UI, or interpolate unchecked user input.
6. Return a failure if the operation is unsupported or denied; do not report success optimistically.

The UI passes confirmedByUser=true only after the user taps the positive action in the confirmation dialog. The guarded gateway rejects calls without that confirmation.

## Safety boundaries

- Protected package names and Android provider/server namespaces cannot be changed through the library.
- Other system apps are not automatically safe; the UI marks them for review and warns before disabling.
- Disabling affects the current Android user. It does not uninstall the APK from the system image or erase app data.
- A disabled package can still be required for boot, calls, updates, emergency services, device management or OEM features.
- There is no bulk disable, permanent uninstall or data-clearing feature.
- Package protection is a conservative baseline, not a guarantee that every OEM-critical package is known. The host should add device/OEM-specific protections and provide recovery guidance.

## Build and tests

This repository root includes both :labs:systemui-tuner and :labs:universal-debloater as isolated Android library modules. No application or APK is produced.

Run:

~~~bash
gradle --no-daemon :labs:universal-debloater:testDebugUnitTest :labs:universal-debloater:assembleDebug
~~~

CI uses JDK 17, Gradle 8.13 and Android SDK 36. JVM tests cover package-name validation, protected package policy, fail-closed access, explicit confirmation, stale inventory and typed backend operations.

## Compatibility and limitations

- Minimum Android API: 26.
- The host is responsible for package visibility on modern Android versions and any manifest declarations required by its distribution model.
- Actual package operations depend on the host's Shizuku backend and device/OEM behavior.
- Device testing and a tested recovery procedure are required before production release.

## Licensing and provenance

Copyright 2026 Krishna Kumar. This first-party module is licensed under GPL-3.0-only; see the repository-root LICENSE. The implementation is newly authored for OmniShizuku-Labs; no upstream Universal Debloater source, branding, assets or binaries are included. See THIRD_PARTY_NOTICES.md.


## Host Shizuku adapter CI gate

The reusable workflow `.github/workflows/35-universal-debloater-host-integration.yml` is intended to run after the host application implements `DebloaterBackend`. It checks that the host contains a concrete adapter and focused adapter tests, runs the configured host Gradle unit-test task, and assembles the host app. It can be started manually from the Labs repository or called by a workflow in the host repository.

Example caller workflow in the host app (after this Labs workflow is merged to `main`):

~~~yaml
name: Universal Debloater host integration
on:
  pull_request:
    paths:
      - "app/**"
      - "build.gradle*"
      - "settings.gradle*"
      - ".github/workflows/**"

jobs:
  verify-debloater-adapter:
    uses: krishna3163/OmniShizuku-Labs/.github/workflows/35-universal-debloater-host-integration.yml@main
    with:
      host_repository: krishna3163/OmniShizuku
      host_ref: ${{ github.event.pull_request.head.sha }}
      host_gradle_root: .
      unit_test_task: :app:testDebugUnitTest
      assemble_task: :app:assembleDebug
      android_api_level: "36"
~~~

The gate deliberately fails until both a concrete `DebloaterBackend` implementation and focused tests exist. It validates compilation and host-side tests; it does **not** claim to simulate an authorized Shizuku Binder service. Physical-device validation must still cover service start/stop, permission grant/revocation, package inventory, disable/restore behavior and OEM recovery.
