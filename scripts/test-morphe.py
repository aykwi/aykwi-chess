#!/usr/bin/env python3
"""Apply the combined bundle to the original split archive, never to a patched APK."""
import os
import sys
from pathlib import Path
import subprocess

clone = "--clone" in sys.argv
root = Path(__file__).resolve().parents[1]
os.chdir(root)
source = root / "build/morphe/input.apks"
if not source.exists():
    source.parent.mkdir(parents=True, exist_ok=True)
    os.link(root / "original/chess.zip", source)
sdk = Path(os.environ.get("ANDROID_SDK_ROOT", os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk"))))
if not (sdk / "build-tools/35.0.0/dexdump").is_file():
    sdk = Path(os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk")))
subprocess.run([
    "java", "-Xmx2g", "-jar", "tools/morphe-desktop.jar", "patch", str(source),
    "--patches", "dist/aykwi-chess-3.1.mpp", "--exclusive",
    "--enable", "aykwi Chess",
    *(["--enable", "Clone aykwi Chess"] if clone else []),
    "--out", "dist/aykwi-chess-clone-arm64.apk" if clone else "dist/aykwi-chess-arm64.apk", "--temporary-files-path", str(root / "build/morphe-run"),
    "--keystore", "build/local-test.jks", "--keystore-entry-alias", "local-test",
    "--keystore-password", "android", "--keystore-entry-password", "android",
    "--validate", "--result-file", "analysis/morphe-clone-result.json" if clone else "analysis/morphe-result.json",
], check=True)
