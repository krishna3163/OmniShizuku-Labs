# Universal Debloater — bundled Android library

Host-embedded library for inspecting installed packages and disabling/restoring selected apps. It does not produce a standalone APK.

## Features
- Native screen with package search and All / System / User / Disabled filters.
- Host-provided package inventory, package name, label, type, enabled state and version.
- Protected core-package policy and caution labels for other system apps.
- Explicit confirmation before every state change.
- Disable/restore only: no APK deletion, data wipe, bulk action or arbitrary shell input.
- Background package scan and operations; host-injected gateway.

## Host integration
The host implements DebloaterGateway using its existing authorized Shizuku service. It must check Shizuku permission on every call, revalidate package identity, and execute only the typed enable/disable operation. Never accept arbitrary commands from UI text.

For a shell-backed adapter, construct commands only from the validated package name and fixed operations (pm disable-user --user 0 / pm enable). Prefer a typed package-management API where available.

    val view = UniversalDebloaterView(context, debloaterGateway) { message ->
        // Show a host snackbar or status message.
    }
    container.addView(view)
    view.dispose() // when permanently removed

## Safety
- Protected packages are non-actionable in the library.
- Other system apps require explicit confirmation and carry a warning.
- Disabling a system app can break device features, boot flows, updates or OEM functions.
- Disable affects the current Android user; it does not remove the APK from the system partition or erase app data.
- No irreversible uninstall or bulk-debloat feature is included.
- The host must provide device-specific validation and its own authorization checks.

## Build
- com.android.library; namespace com.krishna.omnishizuku.modules.universaldebloater.
- Minimum API 26; compile SDK 37.
- No Activity, launcher component, applicationId, provider, receiver, Shizuku provider or broad manifest permission.
- This repository has no root Gradle wrapper/build, so Android compilation must be verified after inclusion in the host Gradle project.

## Licensing and provenance

Copyright 2026 Krishna Kumar. This first-party module is licensed under GPL-3.0-only; see the repository-root [LICENSE](../../../LICENSE). No third-party source, images, icons or runtime library dependencies were added in this implementation. Build-plugin versions are supplied by the host build and must be audited there before release. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for the module inventory.
