# Device Experience Suite

SPDX-FileCopyrightText: 2026 Krishna Kumar
SPDX-License-Identifier: GPL-3.0-only

## Scope

The Device Experience Suite is a first-party Android library with typed feature contracts, validation policies and narrow Android runtime adapters. The named public repositories are behavioral inspiration only; no upstream source, assets, binaries, scripts or UI are imported.

## Implemented in this milestone

| Feature | Implemented behavior | Boundary |
|---|---|---|
| Audio equalizer | Attaches Android Equalizer to a host-owned playback audio session, clamps band levels to device capability and releases the effect handle | Does not process another app's audio; device preamp control is explicitly unsupported |
| Microphone processing | Attaches available NoiseSuppressor, AcousticEchoCanceler and AutomaticGainControl effects to a host-owned AudioRecord session | Performs a live RECORD_AUDIO permission check; no hidden recording or cross-app microphone processing |
| Media controls | Discovers active MediaSession packages and sends PLAY, PAUSE, NEXT and PREVIOUS | Requires the host's enabled notification-listener component; no ad/DRM/subscription bypass |
| Display profiles | Validated Material color profile and per-app dark-mode schedule models | Actual system overlay / force-dark application requires a privileged, version-specific host adapter |
| Connectivity | Validated quiet/restore preference model with emergency-service invariant | No radio, carrier, call-blocking or emergency-call manipulation |
| Per-app audio route and volume | Typed, validated intent models | Android does not provide a general public API to route/mix arbitrary third-party app audio; host/OEM support is required |
| Modes and routines | Bounded typed trigger/action model with per-action validation | Trigger observation, persistence and scheduling remain host integration work |
| Split-screen | Public adjacent-task launch request for two launchable packages using FLAG_ACTIVITY_LAUNCH_ADJACENT | Android/OEM policy chooses the final arrangement; requested pane ratio cannot be forced through this public API |

## Host integration contract

The host application remains responsible for:
- Shizuku binding and live authorization checks for privileged operations.
- Declaring and enabling a NotificationListenerService component for media-session discovery.
- Requesting microphone permission before creating its own AudioRecord session.
- Supplying only audio session IDs created by its own playback/recording components.
- Mapping display, connectivity, app-routing and split-screen requests to supported Android APIs or reviewed privileged adapters.
- OEM/API-level capability checks, explicit consent, lifecycle cleanup and user-visible failure reporting.

This library does not execute shell text, Python plugins, downloaded code, arbitrary intents, or remote automation payloads. Unsupported APIs must return an explicit unsupported result rather than silently falling back to shell commands.

## Compatibility and limitations

The Android audio effect APIs are device-dependent. Equalizer, NoiseSuppressor, AcousticEchoCanceler and AutomaticGainControl may be unavailable or reject a session. Effects are attached only to sessions owned by the host process and must be closed when the corresponding audio session ends. MediaSessionManager requires notification-listener access and only exposes apps with active media sessions. Split-screen launch uses the public adjacent-task flag; the operating system may ignore adjacency or refuse the request, and the library cannot enforce the requested pane ratio.

The remaining system-wide and OEM-specific capabilities are not represented as completed merely because their policy models exist. No production-ready claim should be made until host navigation, Shizuku integration, API compatibility, automated tests and a real-device matrix pass.

## Provenance and licensing

All implementation in this module is original first-party code under the Labs GPL-3.0-only license. No upstream source code or assets are included. Before any future dependency, algorithm, artwork, or code is introduced, review its exact license and preserve required notices. Feature names in this document describe compatibility goals, not affiliation or endorsement.
