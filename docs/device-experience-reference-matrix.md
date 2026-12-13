# Device Experience Reference Matrix

SPDX-FileCopyrightText: 2026 Krishna Kumar  
SPDX-License-Identifier: GPL-3.0-only

This matrix records the feature categories requested for clean-room development. It is not a statement that upstream code is reused or that every feature is already operational.

| Public reference | Feature category studied | Planned first-party boundary |
|---|---|---|
| https://github.com/Foxlape/GhostMode | Connectivity availability and call privacy | User-visible connectivity profiles; emergency calls are never blocked |
| https://github.com/Mahmud0808/ColorBlendr | Material You color customization | Typed color profiles; host adapter owns supported settings |
| https://github.com/Arora-Sir/DarQ-Reborn | Per-app force-dark controls | Per-app rule model; framework/OEM support reported honestly |
| https://github.com/papergray/MicUp | Microphone processing | Permission-gated effect profile; no hidden recording |
| https://github.com/monarchsofchaos004-gif/splitaudio | Split audio routing | Per-app output route model |
| https://github.com/Ziadzero0/SeparateAppSound | Per-app output routing and volume | Route and volume policies |
| https://github.com/sihooney/spotify-ad-skipper | Playback notification automation | Standard media-session controls only; no ad, subscription, DRM, or access-control circumvention |
| https://github.com/noel-digital-fan/volume_plus_plus | Volume panel and app-level mixing | Per-app volume model; system overlay remains host-owned |
| https://github.com/Dvorinka/Nothing_Modes | Modes and routines | Bounded, typed trigger/action graph; no arbitrary scripts |
| https://github.com/timschneeb/RootlessJamesDSP | System-wide audio processing | EQ/profile contract; DSP implementation and capture limitations separately reviewed |
| https://github.com/Salat39/GSplit | Freeform split-screen layouts | Package-scoped launch plan; OEM and Android restrictions enforced |

All implementations are to be written independently. The matrix records inspiration and feature intent only. It does not grant permission to copy source code, artwork, trademarks, or documentation.
