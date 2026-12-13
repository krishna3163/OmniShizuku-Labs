# OmniShizuku Labs

Development and verification workspace for features prepared as bundled Android libraries for [OmniShizuku](https://github.com/krishna3163/OmniShizuku).

> **Current limitation:** this is not the OmniShizuku host application. The root Gradle project builds and tests six isolated Android libraries: SystemUI Tuner, Universal Debloater, EnforceDoze, ShizuTools Suite, Dolphy Hardware Lab and Device Experience Suite. It does not build a host APK or prove privileged behavior on a real device.

## Architecture

- Feature modules are Android Gradle libraries (`com.android.library`) compiled into the host APK at build time.
- The host owns navigation, Shizuku binding, permissions, explicit consent, privileged-operation gateway and lifecycle.
- Modules expose narrow typed APIs; no arbitrary shell bridge, runtime APK installer, downloaded DEX/JAR, dynamic code loading or remote executable scripts.
- Bundled modules share the host process and UID. A module toggle is a host policy control, not an OS sandbox.
- Legacy `store.json`, `modules/` and `zips/` are migration references, not the target bundled distribution model. Do not silently convert their entries.
- Preserve upstream commit provenance, exact license texts, notices, asset licenses and attribution.

## Repository layout

| Path | Purpose |
|---|---|
| `bundled/<module-id>/` | Native Android library source |
| `bundled/modules.json` | Module registry and truthful status |
| `bundled/template/` | Library starter template |
| `companion/` | Standalone installable companion APK workspace (`plugin-core`, `plugin-debloater`, `plugin-enforcedoze`, `plugin-shizutools`, `plugin-wallyou`, `dolphy`) |
| `modules/<id>/`, `zips/` | Legacy ADB module source and ZIP artifacts |
| `store.json` | Legacy catalogue retained during migration |
| `scripts/` | Validation and maintenance scripts |
| `docs/` | Architecture, security and migration docs |
| `.github/workflows/` | Automated quality, security and maintenance checks |

## Module roadmap

The registry in [bundled/modules.json](bundled/modules.json) is authoritative.

| Feature | Required work |
|---|---|
| SystemUI Tuner | Native UI, typed settings contract and guarded gateway; Android/OEM device validation remains |
| Universal Debloater | Native library and guarded gateway are implemented; host adapter integration and device validation remain |
| EnforceDoze | Clean-room policy core and typed host adapter contract; privileged integration and device validation pending |
| ShizuTools Suite | Clean-room typed tool registry and action policy; host adapters and UI integration pending |
| Dolphy Hardware Lab | Clean-room local hardware inventory, diagnostics and PackageManager probe; hardware feature tests pending |
| Device Experience Suite | App-scoped night mode/scheduled dark mode, Material theme tokens, DND quiet profile, host-owned audio routing/volume, PCM software EQ, mic effects, MediaSession controls, typed routine persistence/dispatch and adjacent-task launch; host UI, OS event wiring and device validation pending |
| ShizuCallRecorder | Review upstream source, GPL-3.0 additional terms, minSdk, recording consent/lawfulness and compatibility |

A skeleton, interface, README or passing static check is not proof of a complete feature.

## WallYou roadmap

The post-P0 WallYou P1–P7 scope, implementation status and remaining device acceptance gate are documented in [docs/WALLYOU_P1_P7_ROADMAP.md](docs/WALLYOU_P1_P7_ROADMAP.md).

## Automated checks

Independent Actions workflows cover Python syntax, JSON validity, Markdown hygiene, YAML lint, GitHub Actions lint, ShellCheck, shell formatting, XML manifests, ZIP integrity, module registry consistency, legacy catalogue consistency, license/NOTICE inventory, secret scanning, dependency inventory, Android library conventions, manifest security review, dynamic-code-loading pattern detection, launcher-component policy, documentation links, large-file guard, OpenSSF Scorecard, CodeQL, stale issues/PRs, weekly health, source inventory, license-header review and release metadata.

### What CI cannot prove yet

Without the host application, a Shizuku-backed host adapter and an emulator/device matrix, Actions cannot prove real Shizuku authorization, SystemUI behavior, OEM compatibility, UI rendering, hardware functionality, audio routing, DSP behavior, connectivity behavior, split-screen support or background lifecycle correctness. Passing CI is not a substitute for manual security review or device testing.

## Local checks

Requirements: Git, Python 3.12+, JDK 17, Gradle 8.13 and Android SDK Platform 36. Run:

```bash
python3 -m compileall -q scripts
python3 scripts/validate_labs_store.py
python3 -m json.tool store.json >/dev/null
python3 -m json.tool bundled/modules.json >/dev/null
gradle :labs:systemui-tuner:testDebugUnitTest :labs:systemui-tuner:assembleDebug :labs:universal-debloater:testDebugUnitTest :labs:universal-debloater:assembleDebug :labs:enforcedoze:testDebugUnitTest :labs:enforcedoze:assembleDebug :labs:shizutools-suite:testDebugUnitTest :labs:shizutools-suite:assembleDebug :labs:dolphy-hardware-lab:testDebugUnitTest :labs:dolphy-hardware-lab:assembleDebug :labs:device-experience-suite:testDebugUnitTest :labs:device-experience-suite:assembleDebug
```

The root Gradle project includes six native libraries; it does not package an application.

### Standalone Companion APKs (`companion/`)

Standalone Android companion APKs extracted from the main `OmniShizuku` repository live under [companion/](companion/settings.gradle) so users can download and install them directly from OmniShizuku's Labs Plugin Store without bundling them into the core host APK. See [companion/NOTICE](companion/NOTICE) and [.github/workflows/build-companion-apks.yml](.github/workflows/build-companion-apks.yml).

```bash
cd companion
./gradlew :plugin-core:testDebugUnitTest :plugin-debloater:assembleDebug :plugin-enforcedoze:assembleDebug :plugin-shizutools:assembleDebug :plugin-wallyou:assembleDebug :dolphy:assembleDebug
```

## Contribution workflow

1. Open an issue with scope, upstream URL, source commit/tag, risks and acceptance criteria.
2. Create a focused branch: `feat/<module>-<change>`.
3. Record source provenance, exact license, copyright and asset/dependency notices.
4. Port into `bundled/<module-id>/`; retain legacy source until migration is reviewed.
5. Route privileged operations through a typed host gateway; add unit tests and compatibility notes.
6. Run local checks and review all required Actions.
7. Open a PR with behavior changes, manifest/permission changes, dependency/license inventory, test evidence and known limitations.
8. Do not mark production-ready until code review and required Android/device tests pass.

## Branch protection

Configure branch protection separately: require review and selected status checks, block force pushes, and dismiss stale approvals. Workflow files do not enable branch protection automatically. Review third-party action permissions and pinning before enabling automation on a production branch.

## Licensing and provenance

First-party Labs code is licensed under GPL-3.0-only, aligning with the OmniShizuku host repository. The root [LICENSE](LICENSE) applies only where no more specific third-party license notice exists; it does **not** relicense imported modules, legacy ZIPs, assets, or copied upstream code. Keep original copyright notices, exact license texts, attribution and NOTICE material. Items with unknown provenance or redistribution terms are not cleared for redistribution. See [docs/LICENSING.md](docs/LICENSING.md) for scope, the Universal Debloater dependency audit and release checklist, and [NOTICE](NOTICE) for attribution.

## Clean-room implementation policy

Universal Debloater, EnforceDoze, ShizuTools Suite, Dolphy Hardware Lab and Device Experience Suite are implemented as first-party Labs modules. Public open-source projects are used only to understand feature categories and expected behavior. No upstream source code, snippets, binaries, branding, artwork, data sets or documentation are intentionally vendored. Each module keeps a separate host-adapter boundary and tests; provenance remains `review_required` until maintainer attestation and dependency/data review are complete.
