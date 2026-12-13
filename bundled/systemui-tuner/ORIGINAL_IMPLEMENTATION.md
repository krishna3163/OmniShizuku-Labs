# SystemUI Tuner — original implementation record

## Scope of this record

The guarded gateway and bidirectional settings codec introduced in this change were authored for OmniShizuku-Labs. Existing Android settings concepts and the general user-facing feature set were used as behavioral inspiration only. No upstream implementation files, APKs, artwork, logos, firmware, datasets or binary assets were imported by this change.

This record does not retroactively establish the provenance of files that were already present in the module before this change. Those earlier files and the legacy ADB ZIP remain subject to the repository's provenance review.

## New first-party implementation

- `GuardedSystemUiSettingsGateway.kt`: narrow host backend contract and authorization/consent/compatibility guard.
- `SystemUiSettingsCodec.kt`: strict typed encoding and decoding for the allow-listed Android settings supported by this feature.
- `SystemUiSettingsCodecTest.kt`: codec validation and round-trip tests.
- `GuardedSystemUiSettingsGatewayTest.kt`: fake-backend tests for access, permission, consent, unsupported settings and key/value allow-listing.
- `scripts/validate_systemui_tuner.py`: static security and provenance guardrails.
- `.github/workflows/32-systemui-tuner-validation.yml`: automated execution of the static guardrails.

## Design decisions

1. The feature accepts enum-backed settings only; callers cannot provide arbitrary Android setting keys.
2. The library never exposes a general shell-command API and never interpolates user-provided strings into commands.
3. The gateway fails closed until the host explicitly reports Shizuku access as ready.
4. Every write requires a setting-specific host consent check and an OEM support check.
5. Unknown OEM icon-blacklist tokens are preserved only when they pass a conservative token allow-list.
6. Resetting immersive mode deletes only the specific allow-listed policy key.
7. The host owns the privileged Shizuku implementation, user-facing authorization flow and device compatibility matrix.

## Remaining evidence

Before release, the maintainer must record the exact ownership/source history for the pre-existing library files, review the legacy module and ZIP separately, inspect the host backend implementation, and run Android compilation, unit tests and real-device/OEM tests. A passing static workflow is not legal clearance or proof of runtime compatibility.
