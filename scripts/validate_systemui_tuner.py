#!/usr/bin/env python3
"""Static guardrails for the independently implemented SystemUI Tuner library."""
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
MODULE = ROOT / "bundled/systemui-tuner"
KOTLIN = MODULE / "src/main/kotlin/com/krishna/omnishizuku/modules/systemuituner"
REQUIRED = [
    KOTLIN / "SystemUiSettingsContract.kt",
    KOTLIN / "SystemUiSettingsCodec.kt",
    KOTLIN / "SystemUiTunerModule.kt",
    KOTLIN / "SystemUiTunerView.kt",
    KOTLIN / "GuardedSystemUiSettingsGateway.kt",
    MODULE / "src/test/kotlin/com/krishna/omnishizuku/modules/systemuituner/SystemUiSettingsCodecTest.kt",
    MODULE / "src/test/kotlin/com/krishna/omnishizuku/modules/systemuituner/GuardedSystemUiSettingsGatewayTest.kt",
]
errors = []
for path in REQUIRED:
    if not path.is_file():
        errors.append(f"Missing required implementation/test file: {path.relative_to(ROOT)}")

if not errors:
    contract = (KOTLIN / "SystemUiSettingsContract.kt").read_text()
    codec = (KOTLIN / "SystemUiSettingsCodec.kt").read_text()
    gateway = (KOTLIN / "GuardedSystemUiSettingsGateway.kt").read_text()
    view = (KOTLIN / "SystemUiTunerView.kt").read_text()
    tests = "\n".join(path.read_text() for path in REQUIRED if path.suffix == ".kt" and "/src/test/" in path.as_posix())

    checks = {
        "host gateway defaults to fail-closed Unconfigured": "SystemUiAccessState.Unconfigured" in contract,
        "typed setting values and allow-list exist": "enum class SystemUiSetting" in contract and "fun accepts(" in codec,
        "codec supports bidirectional parsing": "fun decode(" in codec and "fun encode(" in codec,
        "unknown OEM icon tokens are validated": "safeToken" in codec and "preservedUnknownSlots" in codec,
        "guarded gateway checks permission and consent": "hasShizukuPermission" in gateway and "hasUserConsent" in gateway,
        "guarded gateway checks OEM support": "backend.supports(setting)" in gateway,
        "view disables controls before host access is ready": "access !is SystemUiAccessState.Ready" in view,
        "codec and gateway unit tests exist": "@Test" in tests and "GuardedSystemUiSettingsGatewayTest" in tests,
    }
    for label, passed in checks.items():
        print(("PASS" if passed else "FAIL") + ": " + label)
        if not passed:
            errors.append(label)

    forbidden = ("Runtime.getRuntime().exec", "ProcessBuilder(", "DexClassLoader", "WebView(")
    for path in KOTLIN.glob("*.kt"):
        source = path.read_text()
        for token in forbidden:
            if token in source:
                errors.append(f"Forbidden dynamic execution pattern {token!r} in {path.name}")
        if "SPDX-License-Identifier: GPL-3.0-only" not in source:
            errors.append(f"Missing SPDX licence header: {path.name}")

if errors:
    for error in errors:
        print("ERROR:", error)
    sys.exit(1)
print("SystemUI Tuner static guardrails passed. Android compilation/device validation are separate checks.")
