# SystemUI Tuner — bundled Android library

A host-embedded Android library port of the legacy SystemUI Tuner ADB module.

## What is included

- `SystemUiTunerView`: reusable native Android screen for clock seconds, battery percentage, status-bar icon visibility, immersive policy, and all three animation scales.
- Explicit confirmation before every write.
- Current-value refresh through a host-injected `SystemUiSettingsGateway`.
- Typed allow-listed setting identifiers and values; no arbitrary shell strings.
- Existing unknown/OEM icon-blacklist tokens are preserved when a known icon is changed.
- Calls to the gateway run on a worker thread, not the Android main thread.
- No Activity, application ID, launcher entry point, Shizuku provider, broad permissions, WebView bridge, shell script, ZIP installer, runtime download, or dynamic code loading.

## Host integration contract

The host embeds the screen:

```kotlin
val tunerView = SystemUiTunerView(context, authorizedGateway) { message ->
    // Show a host snackbar/toast if desired.
}
container.addView(tunerView)

// When the host permanently removes the view:
tunerView.dispose()
```

The host must implement `SystemUiSettingsGateway` using its central Shizuku service. It must:
1. Check Shizuku availability and permission before every read/write.
2. Gate writes behind the host's explicit user-consent flow.
3. Validate each setting/value pair and Android/OEM compatibility.
4. Use a safe settings API or strictly allow-listed command adapter; never interpolate user-provided shell text.
5. Treat a successful write as a write acknowledgement, not proof that SystemUI applied the setting.
6. Preserve the original value if offering rollback; never reset unrelated settings.

Gateway methods are synchronous and are invoked off the main thread. They must return a typed failure instead of throwing for expected platform/permission errors.

## Supported settings

| Area | Setting |
|---|---|
| Status bar | Clock seconds, battery percentage |
| Icon visibility | Battery, clock, alarm, Wi-Fi, mobile, Bluetooth, headset, location, NFC, hotspot, volume, cast, VPN, auto-rotate, DND |
| Immersive | Standard, full, hide status, hide navigation |
| Animations | Window, transition, animator duration; 0×, 0.5×, 1×, 1.5× |

## Compatibility and limitations

- Minimum API is 26. OEM support for individual Settings keys varies.
- `policy_control` and `icon_blacklist` are legacy/implementation-dependent settings; the host should detect unsupported devices and communicate that clearly.
- The library does not claim to control Quick Settings tiles, status-bar layout, notification behavior, or SystemUI restart behavior.
- Device validation is required before calling the feature production-ready.

## Legacy source

The original ADB module and ZIP remain unchanged as migration references under `modules/systemui-tuner/` and `zips/`. They are not packaged into this library.
