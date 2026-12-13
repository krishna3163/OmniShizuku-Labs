# Device Experience Suite

SPDX-FileCopyrightText: 2026 Krishna Kumar
SPDX-License-Identifier: GPL-3.0-only

## Scope

The Device Experience Suite is a first-party Android library with typed feature contracts, validation policies and Android runtime adapters. The 11 named public repositories are behavioral inspiration only; no upstream source, assets, binaries, scripts or UI are imported.

## Runtime capabilities

| Feature category | Implemented behavior | Honest platform boundary |
|---|---|---|
| Material color profiles | Validates and resolves app-local ARGB/saturation tokens for the host's Material theme | Does not recolor Android SystemUI, quick settings or other apps; host UI must consume the returned tokens |
| Per-app dark mode | Applies night mode to the host app with UiModeManager on Android 12+; persists scheduled start/end rules and schedules daily inexact alarms; recalculates after boot/time/timezone changes | Cannot force-dark arbitrary third-party apps; alarms may be deferred by Android power management |
| Connectivity / GhostMode-style quieting | Applies Android Priority Do Not Disturb filter and persists and restores the previously observed interruption filter across process restarts | This is notification quieting, not call blocking, airplane mode or radio control. Previous filter is in-memory; no guarantee that calls are unreachable or emergency behavior changes |
| Microphone processing | Attaches available NoiseSuppressor, AcousticEchoCanceler and AutomaticGainControl to a host-owned AudioRecord session after a live RECORD_AUDIO check | Only the host's own recording pipeline; OEM effects may be unavailable |
| Per-app audio routing | Enumerates output devices and routes a host-owned AudioTrack to speaker, wired, USB or supported Bluetooth output | Android public APIs cannot reroute arbitrary third-party app audio; package must equal host package |
| Per-app volume | Sets volume on a host-owned AudioTrack | Does not change another package's volume or global system stream volume |
| Audio DSP / JamesDSP-style processing | Software peaking equalizer and preamp over host-owned interleaved float PCM, plus Android playback Equalizer adapter | No system-wide audio capture/interception; caller must integrate processor in its own playback pipeline |
| Media controls | Discovers active MediaSession packages and sends PLAY, PAUSE, NEXT and PREVIOUS | Requires host NotificationListenerService access; does not skip ads or bypass DRM, subscriptions or access controls |
| Modes and routines | Persists bounded typed routines, validates HH:mm-HH:mm time windows (including overnight ranges), dispatches matching time windows and exposes next-boundary calculation; AndroidRoutineEventMonitor observes Wi-Fi, Bluetooth, charging and headphone connection events | Host owns monitor lifecycle, schedules the returned next time boundary and executes allow-listed typed actions; no arbitrary scripts or background polling |
| Split-screen | Requests adjacent-task launch for two installed launchable packages | Android/OEM decides final layout; pane ratio cannot be forced and launch may be denied |

## Host integration contract

The host application remains responsible for:
- Navigation, onboarding and user-facing controls.
- Declaring/enabling a NotificationListenerService and opening the exposed notification-listener settings intent.
- Guiding users to Notification Policy Access before applying DND quieting; the adapter exposes the matching settings intent.
- Requesting BLUETOOTH_CONNECT at runtime on Android 12+ before expecting Bluetooth routine events.
- Guiding users to Notification Policy Access before applying DND quieting.
- Requesting RECORD_AUDIO before creating its own AudioRecord session.
- Supplying AudioTrack/AudioRecord objects and PCM buffers owned by the host process.
- Owning AndroidRoutineEventMonitor lifecycle, calling routine dispatch from observed OS events, scheduling time-window boundaries, and mapping typed routine actions to explicitly approved host features.
- Capability checks, error display, lifecycle cleanup and API/OEM compatibility testing.

Shizuku is not required for the app-local adapters in this module. If a future privileged implementation is added, it must be a separately reviewed typed adapter with live authorization checks. This library does not execute shell text, Python plugins, downloaded code, arbitrary intents or remote executable payloads.

## Compatibility and limitations

The module minimum is Android API 26. App night mode requires API 31. Audio routing uses AudioTrack preferred-device support from API 23 and is therefore available at the module's API 26 minimum. Audio effects are device-dependent and must be released when their session ends. MediaSessionManager requires notification-listener access and only exposes active sessions. Scheduled dark-mode alarms use Android's inexact idle scheduling API and can be deferred. Adjacent-task launch and all audio output selection remain subject to system/OEM policy.

## Validation status

CI compiles the Android library and runs JVM unit tests. These tests do not prove actual hardware DSP quality, microphone effect availability, Bluetooth routing, DND policy behavior, alarm delivery under Doze, OEM split-screen behavior or host UI integration. A real-device matrix and host-app integration are still required before production-ready status.

## Provenance and licensing

All implementation in this module is original first-party code under the Labs GPL-3.0-only license. No upstream source code or assets are included. Before any future dependency, algorithm, artwork or code is introduced, review its exact license and preserve required notices. Feature names in this document describe compatibility goals, not affiliation or endorsement.
