# OmniShizuku-Labs

Development source for features that are compiled into [OmniShizuku](https://github.com/krishna3163/OmniShizuku).

**Distribution model: bundled Android library modules.** Feature code is developed and reviewed here, then pinned into the OmniShizuku Gradle build as source. The host app compiles the modules into its own APK. There is no runtime module download, dynamic code loading, or separate companion APK in the target architecture.

## Repository layout

- `bundled/<module-id>/` — Android Gradle library modules (source compiled into the host APK).
- `bundled/modules.json` — build-time module registry and implementation status.
- `docs/bundled-module-architecture.md` — integration, lifecycle, security and migration rules.
- `store.json` — legacy Labs catalogue retained during migration; it is not the target distribution mechanism.
- `modules/<id>/` and `zips/` — legacy ADB module packages. They are not bundled Android libraries and must not be treated as executable runtime plugins.

## Module development rules

1. Every bundled feature must be an Android library (`com.android.library`), not an Android application.
2. Do not declare an `applicationId`, launcher activity or independent app signing configuration in a bundled feature.
3. The host owns navigation, Shizuku binding, user consent, permission checks and lifecycle.
4. A module may request capabilities, but every privileged operation must go through host-owned APIs and explicit user consent.
5. No downloaded DEX/JAR/APK/native code, arbitrary scripts or dynamic code execution.
6. Preserve upstream licence files, copyright notices, asset licences and immutable source provenance.
7. Each feature is developed on its own branch and proposed as a separate pull request.

## Integration workflow

The app repository will pin this repository at a reviewed commit as a Git submodule under `labs-modules/`. Its Gradle settings will include selected projects from `labs-modules/bundled/`, and the host app will depend on them using normal Gradle project dependencies. This compiles their code and resources into the host APK at build time.

The existing `store.json` and ADB ZIP workflows are legacy compatibility paths while the app integration is migrated. Do not add new companion-APK entries as a substitute for bundled modules.
