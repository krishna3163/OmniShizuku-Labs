# Bundled module architecture

## Decision

OmniShizuku uses **Option A: bundled modules**. Module source is compiled into the OmniShizuku APK at build time. There is no runtime marketplace download, package installer, DEX/JAR loading or separate companion APK.

## Source and build layout

This repository is the reviewed source of truth. The app repository pins a specific Labs commit as a Git submodule at `labs-modules/`.

For each reviewed module, the app's `settings.gradle` includes its source directory, for example:

```groovy
include ':labs:systemui-tuner'
project(':labs:systemui-tuner').projectDir = file('labs-modules/bundled/systemui-tuner')
```

The host app then adds a normal project dependency:

```groovy
dependencies {
    implementation project(':labs:systemui-tuner')
}
```

The module is compiled, resource-merged and packaged into the host APK. The module does not produce a separately installable APK. CI must check out submodules recursively and verify the pinned commit.

## Android module contract

- Use `com.android.library`, never `com.android.application`.
- Do not set `applicationId`, app signing configs, launcher activities or independent update flows.
- Use a unique Android `namespace` and keep public APIs narrow.
- Host-owned code provides navigation, module discovery, lifecycle, Shizuku connection and user consent.
- Modules expose feature screens/services through a documented host integration API; they must not create a second Shizuku service or bypass host authorization.
- Manifest permissions and components are reviewed centrally because Android library manifests are merged into the host app.
- Avoid duplicate providers, authorities, application classes and exported components.
- Each feature gets its own branch and PR; no feature is marked ready until it builds as a library and has tests.

## Security model

Shizuku is a privileged bridge, not a sandbox. A bundled module shares the host app's process/UID and merged manifest permissions. Therefore per-module enable/disable controls are host application policy, **not OS-level isolation**.

Every privileged action must pass through host-owned typed APIs with capability checks, explicit user consent, argument validation and audit-friendly error handling. Modules must not execute arbitrary shell scripts or commands, load downloaded code, or use reflection to bypass the host API. Disabling a module hides its entry points and prevents host dispatch; it cannot revoke permissions from Android independently of the host app.

## Lifecycle and UI

The Modules screen should read a compile-time registry. Each module can expose:
- enabled/disabled state;
- description, version, author and licence;
- required host capabilities and Android API range;
- Configure / Open actions;
- Disable / Enable actions.

Because code is bundled, there is no Download, install-progress bar, runtime package update or per-module APK uninstall. Feature updates ship through a normal OmniShizuku app update. Removing a module means removing its Gradle dependency and source integration in a reviewed app release.

## Migration from the old Labs Store

`store.json` currently contains legacy `COMPANION_APK` and `ADB_MODULE` entries, and the README previously described runtime fetching. Keep that catalogue unchanged during this foundation PR so the current app is not broken. The separate OmniShizuku integration PR must:
1. add the reviewed Labs submodule pinned to a commit;
2. include only ready Android library projects;
3. add a local compile-time registry and replace runtime Labs-store fetching for bundled features;
4. migrate each companion feature only after it is converted to a library and its manifest, permissions, dependencies and licences are audited;
5. retain or remove legacy ADB/companion entries explicitly, never silently relabel them as bundled.

## Licence and provenance

Every feature PR must identify the upstream repository and immutable commit, preserve the exact licence and notices, list local modifications, and audit bundled assets/dependencies separately. A repository-level licence label does not automatically cover every asset.
