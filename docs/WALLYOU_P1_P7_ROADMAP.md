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

## P8 — Search and personal discovery

- [x] Store search history locally on-device; no analytics or remote upload is involved.
- [x] Normalize whitespace, deduplicate case-insensitively and keep the newest query first.
- [x] Bound search history to 20 entries and each query to 100 characters.
- [x] Offer one-tap recent-search suggestions on providers that expose search.
- [x] Allow users to clear search history from the Explore screen.
- [x] Store recently viewed wallpapers locally, newest first, with duplicate promotion.
- [x] Add a dedicated Recent tab with reopen and clear actions.
- [x] Bound recently viewed history to 50 items and validate entries through the existing safe wallpaper codec.
- [x] Add instrumentation coverage for search-history and recently-viewed persistence, deduplication, limits and clearing.

Search history is intentionally excluded from portable backup by default because search terms can reveal personal interests. Recently viewed items are local-only in this iteration; users can favorite or add a wallpaper to a collection if they want it included in portable backup.

## Remaining roadmap backlog (not represented as completed)

The following ideas remain separate implementation tracks and must not be advertised as implemented merely because P0–P8 exist:

- Provider adapter extraction and per-provider health/availability diagnostics.
- Search filters for resolution, aspect ratio, orientation, dominant color, AMOLED and sort modes, only where provider APIs expose the required fields.
- Full download queue with pause/resume/cancel/retry and progress notifications.
- Dedicated local gallery/downloads browser with bulk selection and deletion.
- Crop/rotate/flip, contrast, saturation, temperature, hue, gamma, vignette, sharpen, pixelate and export-format editor pipeline.
- Calendar, location, charging, Wi-Fi, battery and time-of-day automation rules.
- Tasker/MacroDroid intents, Quick Settings tile, widgets and notification actions.
- Similarity recommendations, local image tagging and optional on-device inference.
- Creator pages, community collections, QR sharing and reporting workflows.
- OLED/dynamic-color and display-aware recommendations.
- Cross-device synchronization and optional cloud backup.
- Full accessibility, localization, tablet/foldable and multi-display validation.
- Shizuku diagnostic adapter as an optional backend; Android WallpaperManager remains the primary apply path.
- Expanded provider contract tests, network fault injection, performance benchmarks and physical-device OEM matrix.

These are explicitly **not complete** in this PR. Provider licensing, API capabilities, attribution and terms must be checked individually before enabling provider-specific features.


## P9 — Durable background downloads

- [x] Add WorkManager-backed one-time downloads that survive process death and reboot.
- [x] Require a connected network before the worker starts.
- [x] Deduplicate active downloads by a SHA-256-derived unique work name; the raw URL is not exposed in the work name.
- [x] Reject non-HTTP(S), hostless, user-info-bearing and oversized URLs before enqueueing.
- [x] Retry transient fetch/save failures with bounded exponential backoff.
- [x] Report worker progress and the resulting MediaStore URI through WorkManager output data.
- [x] Recycle worker-owned bitmaps after save.
- [x] Allow cancellation by the same stable URL-derived work name.
- [x] Keep the existing immediate download action for saving the currently edited bitmap; add a separate queue action for the original remote wallpaper.
- [x] Add JVM tests for URL validation and stable, non-reversible queue identifiers.

The queue currently handles original remote wallpapers. Pause/resume controls, a dedicated queue UI, notification actions, and exportable download history remain future work; WorkManager does not expose a true pause operation for arbitrary running workers. The existing direct save action remains the way to export the currently edited bitmap.


## P10 — Local resolution and orientation filters

- [x] Parse provider resolution metadata in common `width x height` and `width × height` forms.
- [x] Bound parsed dimensions to prevent unreasonable metadata values.
- [x] Filter portrait, landscape and square wallpapers locally.
- [x] Filter by HD, Full HD, QHD and UHD minimum pixel counts.
- [x] Preserve all wallpapers when no metadata filter is selected, including providers that omit resolution.
- [x] Show explicit empty-filter state and one-tap reset in Explore.
- [x] Add unit tests for parsing, bounds, orientation, pixel thresholds and unknown metadata.

These are client-side metadata filters, not provider-side search filters. They cannot discover wallpapers the provider did not return, and unknown resolution metadata is excluded only when the user activates a metadata-dependent filter.
