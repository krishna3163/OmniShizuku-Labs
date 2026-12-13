# Licensing and provenance policy

SPDX-License-Identifier: GPL-3.0-only

## First-party Labs code

Original source authored for OmniShizuku-Labs by the repository maintainer is licensed under **GNU GPL version 3 only (GPL-3.0-only)**, unless a file or directory contains a more specific license notice. This choice aligns the Labs-authored code with the GPL-3.0 license used by the OmniShizuku host repository.

The canonical license text is the repository-root [LICENSE](../LICENSE). Source files identify their applicable terms with SPDX headers. Copyright notices must not be removed.

## Third-party and imported material

The root GPL-3.0-only license is **not a relicensing of third-party works**. It does not replace or override the original license of imported repositories, copied source files, ZIP modules, binaries, fonts, icons, screenshots, documentation, datasets, or other assets.

In particular, do not assume that every item in the legacy `modules/`, `zips/`, or `store.json` catalogue is GPL-3.0-only. Each imported item must be reviewed independently. Keep its original copyright notices, exact license text, attribution, required NOTICE material, source URL, upstream version/commit and any modification notes with that item.

If provenance or redistribution permission cannot be established, mark the item **NOT CLEARED FOR REDISTRIBUTION** and do not package, mirror, or redistribute it until the rights holder's terms are verified or permission is obtained. A public GitHub URL alone is not permission to copy or redistribute source.

## Universal Debloater audit (PR #7)

The Universal Debloater files in `bundled/universal-debloater/` were newly authored for this Labs implementation. The PR patch contains no copied upstream implementation, third-party images, icons, or vendored source. The module declares no third-party runtime library dependencies; it uses Android framework APIs and Java/Kotlin standard-library APIs.

Its Gradle file applies the Android Library and Kotlin Android plugins but does not pin their versions or declare their resolved versions. Those plugin versions are supplied by the eventual host Gradle build and must be recorded/scanned as part of the host release dependency inventory. This module-level audit does not certify the host's complete dependency graph.

## SystemUI Tuner audit

The legacy `modules/systemui-tuner/` metadata identifies its author as `OmniShizuku`, and `store.json` declares GPL-3.0 for the corresponding entry. The module now carries its own complete GPL-3.0 license text, SPDX headers and a third-party notice. Its generated ZIP is rebuilt from that directory by `scripts/validate_labs_store.py`; the existing `daily-labs-sync.yml` workflow runs that script on pushes to `main`, so the next successful main-branch sync will regenerate the archive with the license and notice included.

The native `bundled/systemui-tuner/` port also carries GPL-3.0-only SPDX headers and a third-party notice. No third-party source, media assets or runtime library dependencies are declared in either implementation. The legacy WebUI and shell adapter are project-attributed source; they should still receive human review before any new redistribution because they expose privileged shell operations.

## Catalog references that are not vendored source

The current `store.json` references external projects such as `kitsumed/ShizuCallRecorder`, and records license identifiers for catalog entries. These are references, not proof that every upstream version or asset is cleared for redistribution. No ShizuCallRecorder source or binary is vendored in this Labs tree. Before importing it, verify the exact upstream tag/commit, complete license text, any additional terms, notices, assets and dependencies; do not infer permission from the catalog field alone.

## Release checklist

Before publishing a source archive, APK, AAB, ZIP, or other distribution:

1. Generate a complete inventory of all shipped files and dependencies.
2. Verify each third-party component's upstream repository, exact version/commit, license identifier and full license text.
3. Preserve all upstream copyright, attribution and NOTICE files; record modifications.
4. Confirm GPL-3.0 obligations for first-party/derivative code and provide corresponding source where required.
5. Exclude every item whose license or provenance is unknown or incompatible until it is cleared.
6. Re-run license, dependency and source-inventory checks against the exact release artifact.

This document records a repository maintenance audit; it is not a legal opinion or a guarantee that every legacy artifact is cleared for redistribution.
