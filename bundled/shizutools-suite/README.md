# ShizuTools Suite

**Status:** clean-room typed tool registry and policy core; host adapters, UI and device validation pending.

The library exposes typed, bounded operations for:
- Audio profile levels (0–100 per supported stream).
- App suspension and restoration (suspension requires explicit confirmation).
- Display timeout (15–86,400 seconds).
- Screen brightness (1–100 percent; zero/automatic mode is intentionally outside this action).
- Ringer mode (silent requires explicit confirmation).
- Rotation lock.

## Safety boundary

- No arbitrary shell-command API is exposed.
- The host supplies `ShizuToolsBackend` and must re-check live Shizuku service authorization, target identity, Android API support and OEM restrictions for every operation.
- The controller fails closed if service-state verification or backend execution throws.
- App suspension and silent ringer mode require explicit user confirmation. Restoration and non-silent ringer changes do not.
- Catalog entries describe supported action contracts, not a promise that every device/OEM supports each operation.
- This module does not implement a Shizuku Binder adapter or user interface.

## Build

`gradle :labs:shizutools-suite:testDebugUnitTest :labs:shizutools-suite:assembleDebug`

## Validation

Unit tests cover bounds, package validation, confirmation policy, unique catalog identifiers, service authorization failures and backend exceptions. Host integration and physical-device testing remain pending.
