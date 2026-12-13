# Runtime module format — draft v1

Runtime modules are downloadable **data packages**, not APKs. They contain a manifest and static assets only. The host app implements every privileged operation and owns consent.

## Layout

```
<module-id>/
  module.json
  assets/       # optional static images and resources
  LICENSE
  NOTICE        # when required
```

No DEX, JAR, APK, native library, ELF binary, shell/PowerShell/Python script, or arbitrary command payload is permitted. A ZIP is transport only and is never executed.

See [the JSON Schema](../schemas/runtime-module.schema.json) and [the sample manifest](../runtime-modules/systemui-tuner/module.json). Every module declares SemVer, host/API compatibility, licence, upstream repository and immutable 40-character commit SHA.

## Host security gate before production

1. Pin an Ed25519 catalogue public key in OmniShizuku; verify detached signatures over canonical catalogue bytes.
2. Verify each package signature and SHA-256 before extraction. Reject unknown keys and unsigned packages.
3. Extract atomically into app-private storage; reject absolute paths, `..`, symlinks, duplicate paths, oversized files and ZIP bombs.
4. Validate schema, compatibility, licence and capability requests.
5. Never load downloaded DEX/JAR/APK/native libraries or execute package-provided scripts or commands.
6. Show each requested capability and obtain explicit user consent. The host enforces an app-owned allow-list on every operation and supports revoke, disable, rollback and cleanup.
7. Treat Shizuku as a privileged bridge, not a sandbox.

Signing keys must stay outside Git. Define key rotation and revocation before release. CI validation in this PR is not a production trust root.

## Existing content

The current `modules/systemui-tuner` includes `action.sh`; it remains a legacy ADB module and is deliberately not accepted as a v1 runtime package. It must be redesigned as typed host operations first. Existing `COMPANION_APK` catalogue entries remain unchanged.

Preserve upstream copyright and licence files. Verify asset/dependency licences individually, record immutable source commits and document modifications before importing code.
