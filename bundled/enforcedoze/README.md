# EnforceDoze

**Status:** clean-room policy core and host adapter contract; device integration pending.

This Android library defines a small, typed policy engine for screen-off idle scheduling. It models screen state, music playback and hotspot exceptions, bounded delay configuration, and package allowlist validation.

## Safety boundary

- No shell strings or arbitrary command execution are exposed.
- The library does not force Android Doze itself. A host adapter must implement `DozeBackend` using the host's authorized service and Android-version-specific APIs.
- The host must re-check Shizuku service state and permission for every privileged operation.
- Android owns Doze transitions and maintenance windows; OEM behavior varies.
- No Wi-Fi/mobile-data toggles are executed by this initial policy core.

## Build

`gradle :labs:enforcedoze:testDebugUnitTest :labs:enforcedoze:assembleDebug`

## Validation

Unit tests cover disabled state, screen-interactive deferral, music/hotspot exceptions, bounded delay, allowlist validation and fail-closed access. Physical device behavior is not yet validated.
