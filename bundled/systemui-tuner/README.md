# SystemUI Tuner (bundled library)

This is the first build-time library port of the legacy SystemUI Tuner ADB module.

## Scope of this PR

- Converts the feature into an Android Gradle library (com.android.library).
- Defines module metadata and a typed, allow-listed settings contract.
- Retains no WebView JavaScript bridge, shell script, ZIP installer, runtime download, or executable payload.
- Declares no Android permissions, exported components, providers, launcher activity, or application ID.

## Host integration still required

OmniShizuku must implement SystemUiSettingsGateway using its central Shizuku service and authorization layer, then provide the feature UI/navigation entry point. This PR deliberately does not perform privileged operations itself. Until that host adapter and UI are implemented and tested, this module is not feature-complete and must not be advertised as an operational tuner.

The host must:
1. Check module enablement and Shizuku availability.
2. Obtain explicit user consent before each privileged write.
3. Validate setting/value pairs and reject unsupported Android/OEM combinations.
4. Read current values before offering a change and show clear failure states.
5. Restore only values changed by the feature; never blindly reset unrelated user settings.

## Supported setting identifiers

- Secure: clock seconds, battery percentage, status-bar icon blacklist.
- Global: immersive policy and the three animation scales.

Animation scale choices are restricted to 0.0x, 0.5x, 1.0x and 1.5x. Status-bar slots and immersive modes are enums; arbitrary shell fragments cannot be passed through this contract.

## Compatibility notes

SystemUI setting keys are not uniformly supported across Android versions and OEM builds. A successful settings write does not guarantee that SystemUI applies the value. The host must surface unsupported or ignored settings rather than claiming universal support.

## Legacy source

The original ADB module remains under modules/systemui-tuner/ and its ZIP remains under zips/ during migration. Those legacy files are not included as executable resources in this library.
