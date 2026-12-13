# Device Experience Suite

SPDX-FileCopyrightText: 2026 Krishna Kumar  
SPDX-License-Identifier: GPL-3.0-only

## Scope

The Device Experience Suite is a first-party Android library of typed feature contracts and validation policies. It is a clean-room implementation. The named public repositories are behavioral inspiration only; this module does not import their source, assets, binaries, scripts, names, or UI.

## Feature map

| Inspiration category | First-party feature contract | Current status |
|---|---|---|
| GhostMode | Connectivity availability profiles | Policy model only; no radio/call manipulation |
| ColorBlendr | Material color profiles | Validation and typed profile |
| DarQ Reborn | Per-app dark-mode rules and schedules | Validation and typed rule |
| MicUp | Microphone processing controls | Consent-aware profile |
| SplitAudio / Separate App Sound | Per-app audio output routing | Typed route and validation |
| Spotify Ad Skipper | Media notification transport controls | Standard playback commands only; no ad/DRM bypass |
| Volume++ | Per-app volume profiles | Typed volume model and validation |
| Nothing Modes | Modes and routines | Bounded trigger/action model; no remote scripts |
| RootlessJamesDSP | Audio processing profile | Equalizer profile validation; DSP engine not included |
| GSplit | Split-screen launch layouts | Package and pane-ratio validation |

## Host integration contract

The host application remains responsible for:
- Shizuku binding and live authorization checks.
- Runtime microphone and media-projection permissions.
- Mapping typed requests to supported Android APIs or a reviewed privileged adapter.
- OEM/API-level capability checks and user-visible failure reporting.
- Explicit confirmation for disruptive connectivity and system changes.
- Reversible state capture and restoration where the platform supports it.

This library does not execute shell text, Python plugins, downloaded code, arbitrary intents, or remote automation payloads. It does not claim to disable emergency calling or bypass protected media capture. Unsupported APIs must return an explicit unsupported result rather than silently falling back to shell commands.

## Compatibility and limitations

The first milestone provides deterministic Kotlin policy logic and unit tests. It does not yet provide working OEM-specific audio routing, system-wide DSP, carrier/radio control, force-dark framework hooks, or a freeform window manager. Those require separate platform adapters, API-level research, permissions, and device/emulator validation. No production-ready claim should be made until those tests pass.

## Provenance and licensing

All implementation in this module is original first-party code under the Labs GPL-3.0-only license. No upstream source code or assets are included. Before any future dependency, algorithm, artwork, or code is introduced, review its exact license and preserve required notices. Feature names in this document describe compatibility goals, not affiliation or endorsement.
