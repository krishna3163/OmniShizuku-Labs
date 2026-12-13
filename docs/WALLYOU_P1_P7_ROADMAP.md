# WallYou P1–P7 Delivery Scope

This roadmap defines the post-P0 delivery phases for the standalone WallYou companion in `companion/plugin-wallyou`. The provider API remains `io.github.you-apps:wallpaper-apis`; WallYou's screens, settings, rotation policy, persistence and automation are maintained as first-party Labs code. No upstream WallYou application UI or implementation is vendored.

## P1 — Reliable wallpaper rotation

- [x] Validate and clamp persisted rotation interval and cache settings.
- [x] Deduplicate candidate URIs before selection.
- [x] Avoid immediately repeating the last wallpaper when shuffle has alternatives.
- [x] Advance sequential position only after a successful apply.
- [x] Avoid repeatedly selecting the same online provider and recently used image when alternatives exist.
- [x] Reuse the bounded Coil image loader for online rotation and history re-apply.
- [x] Prevent duplicate manual rotation work with unique WorkManager work.
- [x] Keep local content/file history entries while validating remote history URLs.
- [x] Add deterministic rotation policy unit tests.

## P2 — Personal wallpaper collections

- [x] Create and delete named collections.
- [x] Add/remove saved wallpapers, reject unsafe URLs and duplicate entries.
- [x] Persist collections across process restarts.
- [x] Enforce collection and item limits.
- [x] Add a dedicated Collections screen reachable from Explore.
- [x] Add all saved favorites to a chosen collection in one action.
- [x] Add Android persistence and validation tests.

## P3 — Offline library and download workflow

- [x] Save wallpaper images to the public Pictures/WallYou collection using MediaStore on modern Android.
- [x] Support downloaded-wallpaper and user-selected folder rotation sources.
- [x] Retain wallpaper application history and one-tap re-apply.
- [x] Expose Coil cache viewing and clearing controls.
- [x] Route history re-apply through the same validated image loader rather than reading unbounded response bodies.

## P4 — Image editor and reusable looks

- [x] Live blur, grayscale and brightness controls in the preview.
- [x] Apply edited output when saving or setting the wallpaper.
- [x] Release superseded and preview-owned bitmap allocations.
- [x] Save, persist, apply and delete named filter presets.
- [x] Clamp preset values and reject blank/duplicate names.
- [x] Add preset persistence tests.

## P5 — Smart rotation controls

- [x] Scheduled rotation with WorkManager and a minimum supported interval.
- [x] Home, Lock and Both target selection.
- [x] Gallery folder, downloaded, online provider and favorites-only sources.
- [x] Provider allow-list and Wi-Fi/mobile/all network filters.
- [x] Shuffle/sequential modes, recent-history avoidance and manual change.
- [x] Re-schedule when the user changes rotation settings.

## P6 — Backup and restore

- [x] Versioned JSON backup for favorites, collections, saved filter presets and rotation preferences.
- [x] Validate schema, counts, enums, values and nested wallpaper URLs before applying data.
- [x] Bound backup file reads and reject oversized or unsupported backups.
- [x] Restore rotation scheduling based on restored enabled state.
- [x] Exclude Android Storage Access Framework folder grants because those permissions are not portable; clear the old URI and use the downloaded source when restoring a folder-based profile.
- [x] Add full backup export/restore controls in Settings.
- [x] Add backup round-trip, invalid input and URI-grant tests.

## P7 — Quality and release readiness

- [x] Unit coverage for rotation policy and favorites codec.
- [x] Android instrumentation coverage for collections, filter presets, favorites persistence, backup/restore and bitmap ownership.
- [x] Compile the WallYou Android instrumentation test APK in the companion CI workflow.
- [x] Keep P0 provider, preview, pagination, download and apply behavior covered by existing regression checks.
- [ ] Physical-device validation of all provider APIs, SAF folder grants, MediaStore downloads, Home/Lock/Both application, WorkManager behavior under Doze/battery restrictions, and restore on a second installation.

## Acceptance boundary

P1–P7 code is considered implemented when the merged source and CI checks pass. P7's physical-device acceptance remains an explicit release gate; CI cannot prove OEM wallpaper behavior, provider uptime, Android background execution or cross-device SAF behavior. Do not label the plugin production-verified until that device matrix is completed.
