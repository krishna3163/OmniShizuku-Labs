# SystemUI Tuner — bundled Android library

A host-embedded Android library port of the legacy SystemUI Tuner ADB module.

## What is included

- `SystemUiTunerView`: reusable native Android screen for clock seconds, battery percentage, status-bar icon visibility, immersive policy, and all three animation scales.
- Explicit confirmation before every write.
- Current-value refresh through a host-injected `SystemUiSettingsGateway`.
- Typed allow-listed setting identifiers and values; no arbitrary shell strings.
- `GuardedSystemUiSettingsGateway`: checks Shizuku availability, permission, per-setting consent and OEM support before every operation.
- `SystemUiSettingsBackend`: narrow host adapter contract exposing only enum-backed Settings table/key pairs.
- Bidirectional codec for reading and writing typed values, including preservation of unknown OEM icon tokens.
- Unit tests for codec validation, authorization gates, consent, unsupported settings and reset behavior.
- Existing unknown/OEM icon-blacklist tokens are preserved when a known icon is changed.
- Calls to the gateway run on a worker thread, not the Android main thread.
- No Activity, application ID, launcher entry point, Shizuku provider, broad permissions, WebView bridge, shell script, ZIP installer, runtime download, or dynamic code loading.

## Host integration contract

The host embeds the screen after constructing the guarded gateway:

The host should implement `SystemUiSettingsBackend` using its existing central Shizuku service and inject it through `GuardedSystemUiSettingsGateway`:
```kotlin
val backend: SystemUiSettingsBackend = hostShizukuSettingsBackend
val gateway: SystemUiSettingsGateway = GuardedSystemUiSettingsGateway(backend)
val tunerView = SystemUiTunerView(context, gateway) { message ->
    // Show a host snackbar/toast if desired.
}
container.addView(tunerView)

// When the host permanently removes the view:
tunerView.dispose()
```

The backend must:
1. Report Shizuku availability and permission accurately.
2. Check the user's consent for the specific setting before writing.
3. Report whether each setting is supported on the current Android/OEM build.
4. Read/write only the supplied enum-backed table and key. Do not expose arbitrary command execution or interpolate user input into shell text.
5. Treat a successful write as a write acknowledgement, not proof that SystemUI applied the setting.
6. Delete/reset only the supplied key when the value is null; never reset unrelated settings.

`SystemUiSettingsGateway.accessState()` defaults to `Unconfigured`. The screen keeps all controls disabled until the host gateway explicitly reports `Ready`; an old adapter that has not implemented access-state reporting fails closed.

Backend methods are synchronous and are invoked off the main thread. The guarded gateway maps permission, unsupported-setting and platform exceptions to typed failures.

## Supported settings

| Area | Setting |
|---|---|
| Status bar | Clock seconds, battery percentage |
| Icon visibility | Battery, clock, alarm, Wi-Fi, mobile, Bluetooth, headset, location, NFC, hotspot, volume, cast, VPN, auto-rotate, DND |
| Immersive | Standard, full, hide status, hide navigation |
| Animations | Window, transition, animator duration; 0×, 0.5×, 1×, 1.5× |

## Tests

Run the standalone library checks from the repository root with `gradle :labs:systemui-tuner:testDebugUnitTest :labs:systemui-tuner:assembleDebug`. The root Gradle project includes this feature and the Universal Debloater library; it does not create a host application or APK. The repository does not include a Gradle wrapper, so use an installed Gradle 8.13 distribution.

## Compatibility and limitations

- Minimum API is 26. OEM support for individual Settings keys varies.
- `policy_control` and `icon_blacklist` are legacy/implementation-dependent settings; the host should detect unsupported devices and communicate that clearly.
- The library does not claim to control Quick Settings tiles, status-bar layout, notification behavior, or SystemUI restart behavior.
- Device validation is required before calling the feature production-ready.

## Licensing and provenance

Copyright 2026 Krishna Kumar. This first-party library is licensed under GPL-3.0-only; see the repository-root [LICENSE](../../LICENSE). The legacy ADB module carries a separate license copy so its generated ZIP can retain the required terms. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Legacy source

The original ADB module remains under `modules/systemui-tuner/`. Its ZIP is rebuilt from that directory by `scripts/validate_labs_store.py`, so the module's LICENSE and attribution notice are included in the generated archive.
