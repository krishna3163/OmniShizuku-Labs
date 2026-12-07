# OmniShizuku-Labs

Official Labs feature & plugin store for [OmniShizuku](https://github.com/krishna3163/OmniShizuku).

OmniShizuku automatically fetches `store.json` from this repository so new Labs plugins, ADB modules, and updates appear directly inside the app's **Labs** tab and **Labs Store** without requiring a core app release.

## Structure
- `store.json` — Curated Labs plugin & ADB module catalog consumed by OmniShizuku (`LabsPluginStoreCatalog` & `LabPluginManager`).
- `modules/<id>/` — Source files for lightweight ADB Module WebUI plugins (`module.prop`, `webroot/index.html`, `action.sh`).
- `zips/` — Packaged installable `.zip` archives for ADB Module plugins.
- `.github/workflows/daily-labs-sync.yml` — Validates `store.json`, checks `.zip` integrity, refreshes repository metadata with rate-limit retry, and keeps the store in sync daily.
