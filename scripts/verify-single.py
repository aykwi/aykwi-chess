#!/usr/bin/env python3
"""Validate merged payload, Android metadata and stable resource IDs without installing."""
import os
from pathlib import Path
import re
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
sdk = Path(os.environ.get("ANDROID_SDK_ROOT", os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk"))))
if not (sdk / "build-tools/35.0.0/aapt").is_file():
    sdk = Path(os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk")))
bt = sdk / "build-tools/35.0.0"
apk = ROOT / "dist/chess-stockfish-arm64.apk"

def output(*args):
    return subprocess.check_output([str(arg) for arg in args], text=True)

manifest = output(bt / "aapt", "dump", "xmltree", apk, "AndroidManifest.xml")
for marker in ("requiredSplitTypes", "splitTypes", "isSplitRequired", "splits.required", "uses-split", "com.android.vending.splits"):
    assert marker not in manifest, f"Split dependency remains: {marker}"
assert re.search(r"extractNativeLibs.*0xffffffff", manifest), "Native executables must be extracted"
badging = output(bt / "aapt", "dump", "badging", apk)
assert "package: name='com.chess'" in badging
assert "sdkVersion:'28'" in badging
assert "native-code: 'arm64-v8a'" in badging
cert = output(bt / "apksigner", "verify", "--print-certs", apk)
base_cert = output(bt / "apksigner", "verify", "--print-certs", ROOT / "dist/base.apk")
assert re.search(r"certificate SHA-256 digest: (\w+)", cert)[1] == re.search(r"certificate SHA-256 digest: (\w+)", base_cert)[1]
subprocess.run([str(bt / "zipalign"), "-c", "-P", "16", "4", str(apk)], check=True)
resource_pattern = r"spec resource (0x[0-9a-f]+) ([^: ]+:[^: ]+):"
resources = set(re.findall(resource_pattern, output(bt / "aapt", "dump", "resources", apk)))
checked = 0
with zipfile.ZipFile(apk) as merged:
    assert merged.testzip() is None
    for name in ("base.apk", "split_config.arm64_v8a.apk", "split_config.xxhdpi.apk"):
        with zipfile.ZipFile(ROOT / "dist" / name) as src:
            for entry in src.namelist():
                if entry == "res/xml/splits0.xml":
                    continue  # APKEditor removes this obsolete split dependency.
                if entry.startswith(("lib/", "assets/", "res/")) or re.fullmatch(r"classes\d*\.dex", entry):
                    assert entry in merged.namelist(), f"Missing payload: {entry}"
                    assert src.read(entry) == merged.read(entry), f"Payload changed: {entry}"
                    checked += 1
        original_resources = set(re.findall(resource_pattern, output(bt / "aapt", "dump", "resources", ROOT / "dist" / name)))
        # Removing the split XML resource is expected; all application IDs must stay stable.
        missing = {entry for entry in original_resources - resources if entry[1] != "com.chess:xml/splits0"}
        assert not missing, f"Resource IDs lost/renamed: {missing}"
print(f"PASS: {checked} DEX/native/asset/resource payload entries unchanged; original resource IDs preserved; split requirements removed; extracted ARM64 libraries enabled; Android 9+ metadata valid; same signer; ZIP and alignment valid.")
