#!/usr/bin/env python3
"""Build the independent aykwi Chess Morphe bundle with its offline engine."""
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import time
import zipfile

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
BUILD = ROOT / "build/morphe"
BUILD.mkdir(parents=True, exist_ok=True)
(ROOT / "dist").mkdir(exist_ok=True)
sdk = Path(os.environ.get("ANDROID_SDK_ROOT", os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk"))))
if not (sdk / "platforms/android-36/android.jar").is_file():
    sdk = Path(os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk")))
android = sdk / "platforms/android-36/android.jar"
bt = sdk / "build-tools/35.0.0"
desktop = ROOT / "tools/morphe-desktop.jar"
upstream = ROOT / "tools/kazexor-1.80.0.mpp"
assert hashlib.sha256(upstream.read_bytes()).hexdigest() == "edb90e72371744349ef475bf61f8c8e23972ba283010b905608f5864d5218850"
assert hashlib.sha256(desktop.read_bytes()).hexdigest() == "21f8c7a3f92a809d1d0f1927e6cd132eb3c0b5cc044341f55a3892ae90254628"

def run(*args):
    subprocess.run([str(arg) for arg in args], check=True)

for directory in ("api", "extension", "extension-dex", "patch-classes", "patch-dex"):
    shutil.rmtree(BUILD / directory, ignore_errors=True)

api = BUILD / "api"
api.mkdir(exist_ok=True)
run("javac", "--release", "8", "-Xlint:-options", "-cp", android, "-d", api, *sorted((ROOT / "tests/apk-api").rglob("*.java")))
run("jar", "cf", BUILD / "api.jar", "-C", api, ".")
extension = BUILD / "extension"
extension.mkdir(exist_ok=True)
run("javac", "--release", "8", "-Xlint:-options", "-encoding", "UTF-8", "-cp", f"{android}{os.pathsep}{BUILD / 'api.jar'}", "-d", extension, *sorted((ROOT / "src").rglob("*.java")))
run("jar", "cf", BUILD / "extension.jar", "-C", extension, ".")
extension_dex = BUILD / "extension-dex"
extension_dex.mkdir(exist_ok=True)
run(bt / "d8", "--min-api", "28", "--lib", android, "--classpath", BUILD / "api.jar", "--output", extension_dex, BUILD / "extension.jar")

patches = BUILD / "patch-classes"
patches.mkdir(exist_ok=True)
run(ROOT / "tools/kotlin/kotlinc/bin/kotlinc", "-no-stdlib", "-no-reflect", "-jvm-target", "17", "-module-name", "aykwi_chess_patches",
    "-classpath", f"{desktop}{os.pathsep}{upstream}", "-d", patches,
    *sorted((ROOT / "patches").rglob("*.kt")))
# Retain only Chess JVM patch classes and its runtime extension, never other apps.
with zipfile.ZipFile(upstream) as upstream_zip:
    for name in upstream_zip.namelist():
        if (name.startswith("app/zaxor/patches/chess/") or name.startswith("app/zaxor/patches/shared/")) and name.endswith(".class") and not name.startswith("app/zaxor/patches/chess/stockfish/Engines"):
            path = patches / name
            if path.exists(): continue
            path.parent.mkdir(parents=True,exist_ok=True); path.write_bytes(upstream_zip.read(name))
    upstream_extension = upstream_zip.read("extensions/chess.mpe")
run("jar", "cf", BUILD / "patch-addon.jar", "-C", patches, ".")
patch_dex = BUILD / "patch-dex"
patch_dex.mkdir(exist_ok=True)
run(bt / "d8", "--min-api", "26", "--lib", android, "--classpath", desktop, "--output", patch_dex, BUILD / "patch-addon.jar")

output = ROOT / "dist/aykwi-chess-3.1.mpp"
manifest = (
    "Manifest-Version: 1.0\r\nName: aykwi Chess\r\n"
    "Description: aykwi Chess with adapted GPL board, review, study and privacy features\r\n"
    "Version: 3.1.0\r\n"
    f"Timestamp: {int(time.time() * 1000)}\r\n"
    "Source: https://github.com/aykwi\r\nAuthor: aykwi\r\n"
    "Contact: https://t.me/wwast3land\r\nWebsite: https://aykwi.com\r\n"
    "License: GPLv3\r\nPatcher-Version: 2.7.0\r\n\r\n"
)
with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as dst:
    dst.writestr("META-INF/MANIFEST.MF", manifest.encode())
    dst.writestr("engine/stockfish-arm64", (ROOT / "vendor/stockfish/stockfish-android-arm64-universal").read_bytes())
    dst.writestr("extensions/chess.mpe", upstream_extension)
    dst.writestr("LICENSE", (ROOT / "vendor/stockfish/Copying.txt").read_bytes())
    for path in sorted(patches.rglob("*")):
        if path.is_file(): dst.writestr(str(path.relative_to(patches)), path.read_bytes())
    for path in sorted(patch_dex.glob("classes*.dex")): dst.writestr(path.name, path.read_bytes())
    dst.writestr("extensions/aykwi-stockfish.mpe", (extension_dex / "classes.dex").read_bytes())
    dst.writestr("NOTICE", (ROOT / "morphe/NOTICE").read_bytes() + b"\nAdapted for aykwi Chess 3.0. Based on KazeXor 1.80.0 (GPL-3.0). Own engine, theme integration and settings hub by aykwi. Source: https://github.com/k4z3x0r/kazexor-patches/tree/162342fc76c7b36a6956154d08568f52895548a3\n")
run("python3", ROOT / "scripts/generate-patches-list.py", "--bundle", output)
print("Built Morphe bundle:", output)
print("SHA-256:", hashlib.sha256(output.read_bytes()).hexdigest())
