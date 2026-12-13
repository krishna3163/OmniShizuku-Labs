# ShizuTools Suite

**Status:** clean-room typed tool registry and policy core; host adapters and UI integration pending.

The initial library defines an original catalog and typed action model for:
- Audio profile levels (0–100 per supported stream).
- App suspension with explicit user confirmation.
- Display timeout validation.

## Safety boundary

- No arbitrary shell-command API is exposed.
- The host supplies `ShizuToolsBackend` and must re-check service state, permissions, package identity and Android API support for every operation.
- App suspension is treated as destructive and requires confirmation.
- This library does not claim that every action is supported on every OEM build.

## Build

`gradle :labs:shizutools-suite:testDebugUnitTest :labs:shizutools-suite:assembleDebug`

## Validation

Unit tests cover value bounds, package validation, confirmation requirements and fail-closed service access. Host integration and device testing remain pending.
