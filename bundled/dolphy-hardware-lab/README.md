# Dolphy Hardware Lab

**Status:** clean-room local capability inventory and diagnostic core; interactive hardware tools and device validation pending.

The library inventories Android-declared hardware features:
- NFC, Bluetooth, BLE, infrared, USB host, Wi-Fi, GPS, camera and microphone.
- Accelerometer, gyroscope, magnetometer, proximity, light, barometer and step-counter sensors.

It produces structured reports and a summary of available, unavailable, permission-required and unknown capabilities. Probe failures are reported as unknown rather than crashing the scan.

## Safety and privacy boundary

- Platform inspection is local and does not collect device identifiers or sensor readings.
- No RF transmission, NFC tag writes, network scans, device pairing, remote control, data upload or plugin execution is included.
- Sensor presence checks query availability only; they do not register listeners or collect motion/environment data.
- A future interactive feature must request runtime permissions only after the user opens that feature and explain the purpose.
- Hardware presence does not guarantee OEM firmware support or operational compatibility.

## Build

`gradle :labs:dolphy-hardware-lab:testDebugUnitTest :labs:dolphy-hardware-lab:assembleDebug`

## Validation

Unit tests cover inventory completeness, failed probes, mismatched results, diagnostic findings and summary counts. Real hardware validation remains pending.
