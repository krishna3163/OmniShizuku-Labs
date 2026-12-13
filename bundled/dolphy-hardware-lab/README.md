# Dolphy Hardware Lab

**Status:** clean-room local hardware capability inventory and diagnostic core; platform probes and interactive tools pending.

This library models NFC, Bluetooth, BLE, infrared, USB host, Wi-Fi, GPS, camera and microphone capability availability. Probe failures are reported as unknown rather than crashing the scan.

## Safety and privacy boundary

- Initial implementation performs local capability inspection only.
- No RF transmission, NFC tag writes, network scans, device pairing, remote control, data upload or plugin execution is included.
- A future platform probe must request permissions only when a user opens the relevant feature and must explain why they are needed.
- Hardware presence does not guarantee OEM firmware support or operational compatibility.

## Build

`gradle :labs:dolphy-hardware-lab:testDebugUnitTest :labs:dolphy-hardware-lab:assembleDebug`

## Validation

Unit tests cover complete inventory generation, failed probes, mismatched results and diagnostic findings. Real hardware validation remains pending.
