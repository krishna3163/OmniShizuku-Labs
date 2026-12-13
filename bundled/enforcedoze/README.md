# EnforceDoze

**Status:** clean-room policy engine and host adapter contract; privileged host/device integration remains pending.

EnforceDoze models safe conditions for requesting an idle operation: the feature must be enabled, the screen must be non-interactive, the device must be unplugged and stationary, and configured music/hotspot exceptions must not be active. A bounded delay can be scheduled after those conditions are met.

## Safety and platform boundaries

- This module does not claim to force Android into Doze. Android owns Doze transitions, motion handling and maintenance windows.
- A host adapter must implement `DozeBackend` using an explicitly authorized service. It must re-check Shizuku authorization on every operation.
- The controller cancels stale scheduled requests when disabled or when a preservation/defer condition becomes active.
- Immediate idle requests cancel any pending delayed request first; cancellation failure prevents the immediate request.
- No arbitrary shell strings, network toggles, Wi-Fi/mobile-data controls or background persistence service are included.
- OEM power management may differ. Device-specific behavior must be validated separately.

## Backend contract

Implementations must provide:
- `accessState()`: return READY only while the host service is currently authorized.
- `scheduleIdle(seconds)`: schedule one bounded, cancellable request.
- `cancelScheduledIdle()`: cancel any pending request and report failure if cancellation cannot be confirmed.
- `requestIdleMode()`: perform only the documented, authorized host operation.
- `updatePackageAllowlist(packages)`: validate and apply package exemptions without silently widening privileges.

## Build and tests

`gradle :labs:enforcedoze:testDebugUnitTest :labs:enforcedoze:assembleDebug`

Unit tests cover charging/motion deferral, screen state, media/hotspot preservation, input validation, stale schedule cancellation, operation ordering, backend failures and exceptions. Physical-device/OEM validation is not claimed.
