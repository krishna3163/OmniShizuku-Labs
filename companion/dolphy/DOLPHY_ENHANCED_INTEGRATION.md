# Dolphy Enhanced → OmniShizuku-Labs Integration Record

## Source & Target

- **Upstream source**: `https://github.com/cameleonnbss/dolphy-enhanced.git` (`main` @ `0d1ebd6caf9a21042fb037ca51d916a495ec9a3d`, `v3.9-enhanced`, `versionCode 39`)
- **Target module**: `companion/dolphy` (`applicationId "com.krishna.omnishizuku.plugin.dolphy"`, namespace `com.droid.dolphy`)
- **License**: GNU General Public License v3.0 (GPL-3.0). Both repositories carry byte-for-byte identical `LICENSE` files (`35,149` bytes, Git blob `f288702d2fa16d3cdf0035b15a9fcbc552cd88e7`). Original author attributions and package headers are preserved.

## Integration Summary

`companion/dolphy` already integrates the original Dolphy Enhanced architecture and source tree (`com.droid.dolphy`, Flipper-IRDB assets, Shizuku helper, Python/Chaquopy runtime, JS/Rhino runtime, DEX plugin loader, HID/BLE/NFC/IR/Wi-Fi/QR modules) with OmniShizuku host integration (`DolphyHost.kt`, `ACTION_LAB_PLUGIN` manifest metadata, `PluginStore`, Material 3 theme adaptation, and English translations).

This sync brings `companion/dolphy` up to `dolphy-enhanced` `v3.9-enhanced` without overwriting OmniShizuku-specific host integration or English localization:

### 1. Reused Verbatim from `dolphy-enhanced`

**USB IR & core fixes**
- `src/main/java/com/droid/dolphy/UsbIrCodecs.kt` (new)
- `src/main/java/com/droid/dolphy/UsbIrDialogActivity.kt` (new; registered non-exported translucent activity in `AndroidManifest.xml`)
- `src/main/java/com/droid/dolphy/UsbIrManager.kt` (updated to v3.9; backwards-compatible with `IrBackend.kt` and `MainActivity.kt`)
- `src/main/java/com/droid/dolphy/HexUtils.kt` (updated with overflow fix)
- `src/main/java/com/droid/dolphy/IrWidgetRuntime.kt` (adds `IR_JAMMER_CATEGORY`, fixes `isActive` / `self` coroutine race, exposes `internal fun normalizeSearch`)
- `src/main/java/com/droid/dolphy/nfc/NfcTagAnalyzer.kt` (replaces corrupted UTF-8 replacement characters with clean UTF-8 original)
- `src/main/res/values/usb_ir_strings.xml` (new)
- `src/main/res/values-pt-rBR/usb_ir_strings.xml` (new, mapped from upstream `values-pt/usb_ir_strings.xml`)

**Missing core modules & AI plugin generator**
- `src/main/java/com/droid/dolphy/IrPackStore.kt`
- `src/main/java/com/droid/dolphy/LanguageCatalog.kt`
- `src/main/java/com/droid/dolphy/network/OuiDatabase.kt`
- `src/main/java/com/droid/dolphy/network/WordlistGenerator.kt`
- `src/main/java/com/droid/dolphy/network/WordlistStore.kt`
- `src/main/java/com/droid/dolphy/nfc/CardCatalog.kt`
- `src/main/java/com/droid/dolphy/nfc/RootNfcHelper.kt`
- `src/main/java/com/droid/dolphy/plugin/ai/AiModuleProvider.kt`
- `src/main/java/com/droid/dolphy/plugin/ai/AiModuleScreen.kt`
- `src/main/res/values/ai_module_strings.xml` (15 `ai_*` strings extracted verbatim from upstream `res/values/strings.xml`)

**Assets**
- `src/main/assets/ir_jammer/IRjammer.ir`
- `src/main/assets/nfc/cards.json`
- `src/main/assets/oui/manufacturers.json`
- `src/main/assets/wordlists/{common.txt,manifest.json,router_defaults.txt}`

**Official plugin examples (`companion/dolphy/plugin-examples/`)**
1. `ble_asset_pack.dolphyplugin` — `__id__="ble_asset_pack"` (permissions: `ble_spam`, `bluetooth`, `download`, `files`, `infrared`)
2. `ble_scanner_dex_md3e.dolphyplugin` — `__id__="ble_scanner_dex_md3e"` (permissions: `bluetooth`, `dex`; embeds `com.dolphy.examples.ble.BleAnalyzer`, SHA-256 `7d4adbe2adfcdbe52bedbb9dd517d3ff09559a574fe699d4ffa6b8e08603c054`)
3. `integration_hooks.dolphyplugin` — `__id__="integration_hooks"` (hooks: `ir_*`, `other/ir_*`, `infrared.transmit`; provides `integration.echo`)
4. `radio_lab.dolphyplugin` — `__id__="radio_lab"` (Bluetooth & Wi-Fi diagnostics)
5. `wifi_scanner_md3e.dolphyplugin` — `__id__="wifi_scanner_md3e"` (permissions: `wifi`)
6. `dex-source/com/dolphy/examples/ble/BleAnalyzer.java`, `README.md`, `.gitignore`

**Unit tests (`companion/dolphy/src/test/java/`)**
- `com/droid/dolphy/HexUtilsTest.kt`
- `com/droid/dolphy/IrPackStoreTest.kt`
- `com/droid/dolphy/LanguageCatalogTest.kt`
- `com/droid/dolphy/SourceEncodingTest.kt`
- `com/droid/dolphy/UsbIrCodecsTest.kt`
- `com/droid/dolphy/UsbIrManagerLogicTest.kt`
- `com/droid/dolphy/network/WordlistGeneratorTest.kt`

### 2. Adapted / Preserved OmniShizuku-Labs Files

- `FlipperWidgetProvider.kt` — converted from Windows-1251 (`cp1251`) to strict UTF-8 (preserving existing logic).
- `build.gradle` — added `testOptions { unitTests.isReturnDefaultValues = true }` so Android-stubbed unit tests execute cleanly.
- `AndroidManifest.xml` — registered `.UsbIrDialogActivity` (`exported="false"`, `excludeFromRecents="true"`, translucent theme) while preserving `ACTION_LAB_PLUGIN` metadata and `DolphyFileProvider`.
- Intentionally preserved without overwrite: `DolphyHost.kt`, `plugin/store/*`, `provider/DolphyFileProvider.kt`, `tvcast/{DlnaTransport,DolphyCastOptionsProvider,HttpByteRange,TvCastScreen,TvCastViewModel,VideoServer}.kt`, `chat/{ChatScreen,ChatWire,DolphyChatManager}.kt`, `AppTheme.kt`, `AppearanceScreens.kt`, `BluetoothPermissionGate.kt`, `IrRepository.kt`, `SettingsScreens.kt`, `SpamViewModel.kt`, `plugin/PluginManager.kt` (`autoSafeModeOnCrash` & MIME sniffing), `plugin/model/PluginModels.kt` (English constants), `plugin/model/UiNode.kt`, `plugin/js/JsPluginSession.kt`, `plugin/python/PythonPluginSession.kt`, `plugin/python/PythonUiParser.kt`, `python/dolphy_runtime.py`.
- `ShizukuHelper.kt` — identical to upstream (0 diff lines).

### 3. Intentionally Skipped / Superseded Upstream Files

- `com/tutozz/blespam/*` (10 files) — dead legacy duplicate with zero references in upstream `dolphy-enhanced/app/src/main/java/`.
- `bluetooth/whisperpair/ui/theme/*`, `ui/theme/Color.kt`, `ui/theme/Theme.kt` — superseded by OmniShizuku's `DolphyTheme` / `AppTheme.kt`.
- `tvcast/SmartTvCastScreen.kt` — superseded by OmniShizuku's full DLNA/Cast stack.
- `chat/DolphyChatScreens.kt`, `chat/GlobalChatScreen.kt` — superseded by `chat/ChatScreen.kt`.
- `About.kt`, `UsageConsentScreen.kt`, `nfc/ui/CardCatalogScreen.kt` — standalone/superseded UI screens (`SettingsScreens.kt` owns settings/about inside OmniShizuku Labs).

## Verification

- Local static checks passed:
  - Strict UTF-8 decoding with zero `U+FFFD` replacement characters across all Kotlin and Java sources under `companion/dolphy/src/`.
  - XML well-formedness and UTF-8 checks passed for `AndroidManifest.xml` and all `res/values*/*.xml` files (including `usb_ir_strings.xml` and `ai_module_strings.xml`).
  - JSON syntax validation passed for `assets/nfc/cards.json`, `assets/oui/manufacturers.json`, and `assets/wordlists/manifest.json`.
- Full Gradle compilation and JUnit execution (`./gradlew :dolphy:testDebugUnitTest :dolphy:assembleDebug --no-daemon`) run via GitHub Actions workflow `.github/workflows/build-companion-apks.yml` (Android SDK/Gradle are not installed in the authoring sandbox).
