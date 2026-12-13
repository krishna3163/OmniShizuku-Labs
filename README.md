# OmniShizuku Labs

Development and verification workspace for features prepared as bundled Android libraries for [OmniShizuku](https://github.com/krishna3163/OmniShizuku).

> **Current limitation:** this repository is a Labs scaffold, not yet a standalone Android Gradle project. CI currently performs repository, metadata, source, security and packaging checks. It does not claim to build an APK or prove behavior on a real device.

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
| `modules/<id>/`, `zips/` | Legacy ADB module source and ZIP artifacts |
| `store.json` | Legacy catalogue retained during migration |
| `scripts/` | Validation and maintenance scripts |
| `docs/` | Architecture, security and migration docs |
| `.github/workflows/` | Automated quality, security and maintenance checks |

## Module roadmap

The registry in [bundled/modules.json](bundled/modules.json) is authoritative.

| Feature | Required work |
|---|---|
| SystemUI Tuner | Native UI, typed settings contract, host gateway, Android/OEM device validation |
| Universal Debloater | Convert app-only code to library; use host privileged gateway |
| EnforceDoze | Library conversion; audit services, receivers and background lifecycle |
| ShizuTools Suite | Library conversion; modularize tools and audit manifest/dependencies |
| Dolphy Hardware Lab | Audit exported components, cleartext/network behavior, hardware permissions and licenses |
| ShizuCallRecorder | Review upstream source, GPL-3.0 additional terms, minSdk, recording consent/lawfulness and compatibility |

A skeleton, interface, README or passing static check is not proof of a complete feature.

## Automated checks

Independent Actions workflows cover Python syntax, JSON validity, Markdown hygiene, YAML lint, GitHub Actions lint, ShellCheck, shell formatting, XML manifests, ZIP integrity, module registry consistency, legacy catalogue consistency, license/NOTICE inventory, secret scanning, dependency inventory, Android library conventions, manifest security review, dynamic-code-loading pattern detection, launcher-component policy, documentation links, large-file guard, OpenSSF Scorecard, CodeQL, stale issues/PRs, weekly health, source inventory, license-header review and release metadata.

### What CI cannot prove yet

Without a reproducible root Gradle build, emulator/device matrix and host gateway, Actions cannot prove Android compilation, Shizuku authorization, SystemUI behavior, OEM compatibility, hardware functionality, UI rendering, call-recording lawfulness or background lifecycle correctness. Static scanners can produce findings requiring human review. Passing CI is not a substitute for manual security review or device testing.

## Local checks

Requirements: Git and Python 3.12+. Run:

```bash
python3 -m compileall -q scripts
python3 scripts/validate_labs_store.py
python3 -m json.tool store.json >/dev/null
python3 -m json.tool bundled/modules.json >/dev/null
```

No `./gradlew assemble` command is documented until a root Gradle wrapper, settings and build files exist.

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
