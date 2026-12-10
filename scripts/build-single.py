#!/usr/bin/env python3
"""Merge the current patched split bundle into a standalone ARM64 APK."""
import hashlib
import os
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
sdk = Path(os.environ.get("ANDROID_SDK_ROOT", os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk"))))
if not (sdk / "build-tools/35.0.0/apksigner").is_file():
    sdk = Path(os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk")))
bt = sdk / "build-tools/35.0.0"
editor = ROOT / "tools/APKEditor.jar"
assert hashlib.sha256(editor.read_bytes()).hexdigest() == "a9cd40df818845456be6d696de6110c89edf4b0a0580cb83438ed6b25a366e67", "Unexpected APKEditor JAR"

def run(*args):
    subprocess.run([str(arg) for arg in args], check=True)

raw = ROOT / "build/standalone-unsigned.apk"
aligned = ROOT / "build/standalone-aligned.apk"
signed = ROOT / "dist/chess-stockfish-arm64.apk"
run("java", "-Xmx2g", "-jar", editor, "m", "-i", ROOT / "dist/chess-stockfish.apks", "-o", raw, "-f", "-extractNativeLibs", "true", "-validate-modules")
run(bt / "zipalign", "-f", "-P", "16", "4", raw, aligned)
run(bt / "apksigner", "sign", "--ks", ROOT / "build/local-test.jks", "--ks-pass", "pass:android", "--key-pass", "pass:android", "--v4-signing-enabled", "false", "--out", signed, aligned)
run(bt / "apksigner", "verify", "--verbose", signed)
run(bt / "zipalign", "-c", "-P", "16", "4", signed)
with (ROOT / "dist/SHA256SUMS").open("w") as sums:
    for path in sorted((ROOT / "dist").iterdir()):
        if path.suffix in (".apk", ".apks"):
            sums.write(hashlib.sha256(path.read_bytes()).hexdigest() + "  " + path.name + "\n")
print("Standalone APK:", signed)
