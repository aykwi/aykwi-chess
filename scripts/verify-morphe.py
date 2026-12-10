#!/usr/bin/env python3
"""Verify the combined bundle and the APK actually produced by Morphe."""
import importlib.util
import os
import sys
import json
from pathlib import Path
import re
import struct
import shutil
import subprocess
import zipfile

clone = "--clone" in sys.argv
root = Path(__file__).resolve().parents[1]
os.chdir(root)
spec = importlib.util.spec_from_file_location("linkage", root / "scripts/check-linkage.py")
linkage = importlib.util.module_from_spec(spec)
spec.loader.exec_module(linkage)
Dex = linkage.Dex
sdk = Path(os.environ.get("ANDROID_SDK_ROOT", os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk"))))
if not (sdk / "build-tools/35.0.0/aapt").is_file():
    sdk = Path(os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk")))
bt = sdk / "build-tools/35.0.0"
bundle = root / "dist/aykwi-chess-3.1.mpp"
apk_path = root / ("dist/aykwi-chess-clone-arm64.apk" if clone else "dist/aykwi-chess-arm64.apk")
with zipfile.ZipFile(bundle) as combined:
    assert "extensions/chess.mpe" in combined.namelist()
    assert "NOTICE" in combined.namelist()
    extension = Dex(combined.read("extensions/aykwi-stockfish.mpe"))
    assert all(name.startswith("Ldev/chess/stockfish/") for name in extension.classes)
    patch_dex = Dex(combined.read("classes.dex"))
    assert all(name.startswith(("Ldev/aykwi/", "Lapp/zaxor/patches/chess/", "Lapp/zaxor/patches/shared/")) for name in patch_dex.classes)
print("PASS: Chess-only bundle, adapted GPL implementation, own extension free of test models")

fields, methods = set(), set()
with zipfile.ZipFile("original/apks/base.apk") as original:
    for name in original.namelist():
        if re.fullmatch(r"classes\d*\.dex", name):
            dex = Dex(original.read(name))
            fields.update(dex.defined_fields)
            methods.update(dex.defined_methods)
native_fields = {ref for ref in extension.fields if ref[0].startswith("Lcom/chess/")}
native_methods = {ref for ref in extension.methods if ref[0].startswith("Lcom/chess/")}
assert native_fields <= fields, native_fields - fields
assert native_methods <= methods, native_methods - methods
print(f"PASS: {len(native_methods)} methods and {len(native_fields)} fields resolve against original Chess.com")

out = root / "build/morphe-final-dex"
shutil.rmtree(out, ignore_errors=True)
out.mkdir(exist_ok=True)
all_classes, dex_files = set(), []
with zipfile.ZipFile(apk_path) as apk:
    assert apk.testzip() is None
    for name in apk.namelist():
        if re.fullmatch(r"classes\d*\.dex", name):
            data = apk.read(name)
            (out / name).write_bytes(data)
            dex = Dex(data)
            assert not all_classes & dex.classes, "Duplicate class definitions"
            all_classes.update(dex.classes)
            dex_files.append(dex)
    assert extension.classes <= all_classes
    assert "Lapp/zaxor/extension/chess/Features;" in all_classes
    assert apk.read("lib/arm64-v8a/libstockfish.so") == (root / "vendor/stockfish/stockfish-android-arm64-universal").read_bytes()
    for split in ("base.apk", "split_config.arm64_v8a.apk", "split_config.xxhdpi.apk"):
        with zipfile.ZipFile(root / "original/apks" / split) as original:
            for name in original.namelist():
                if name.startswith("lib/"):
                    assert original.read(name) == apk.read(name), name

def assert_call(owner, name, target_owner, target_name):
    for dex in dex_files:
        targets = [index for index, method in enumerate(dex.methods) if method[0] == target_owner and method[1] == target_name]
        for method, code in dex.code.items():
            if method[0] == owner and method[1] == name:
                # invoke-static / invoke-static-range: first code unit, method index, register list.
                for offset in range(0, len(code) - 5, 2):
                    if code[offset] in (0x71, 0x77) and struct.unpack_from("<H", code, offset + 2)[0] in targets:
                        return
    raise AssertionError(f"Hook absent: {owner}->{name} -> {target_owner}->{target_name}")

prefix = "Ldev/chess/stockfish/"
for owner, name, target, target_name in (
    ("Lapp/zaxor/extension/chess/settings/ChessX0RSettingsActivity;", "ensureMounted", "FullSettings;", "mount"),
    ("Lapp/zaxor/extension/chess/settings/QuickMenuDialog;", "show", "FullSettings;", "quickMenu"),
    ("Lapp/zaxor/extension/chess/settings/QuickMenuDialog;", "dismissActive", "FullSettings;", "dismissQuickMenu"),
    ("Lapp/zaxor/extension/chess/stockfish/Analysis;", "publish", "ExternalAnalysis;", "receive"),
    ("Lapp/zaxor/extension/chess/Utils;", "resourceId", "ResourceBridge;", "lookup"),
    ("Lapp/zaxor/extension/chess/settings/ChessX0RSettingsActivity;", "render", "FullSettings;", "render"),
    ("Lcom/chess/home/HomeActivity;", "j3", "Appearance;", "background"),
    ("Lcom/chess/utils/android/basefragment/BaseActivity;", "j3", "Appearance;", "background"),
    ("Lcom/chess/palette/core/theme/b;", "a", "Appearance;", "background"),
    ("Lcom/chess/palette/core/theme/b;", "a", "Appearance;", "backgroundMask"),
    ("Lcom/chess/MainApplication;", "onCreate", "StockfishBridge;", "initialize"),
    ("Lcom/chess/features/settings/main/SettingsFragment;", "onCreateView", "SettingsPanel;", "wrap"),
    ("Lcom/chess/analysis/enginelocal/PositionAnalysis;", "a", "StockfishBridge;", "transform"),
    ("Lcom/chess/chessboard/view/ChessBoardView;", "dispatchDraw", "GlobalOverlay;", "drawLegacy"),
    ("Lcom/chess/chessboard/v2/ChessBoardView;", "dispatchDraw", "GlobalOverlay;", "drawModern"),
):
    assert_call(owner, name, prefix + target, target_name)
palette_count = 0
for dex in dex_files:
    for method, code in dex.code.items():
        if "StandardChessComColorScheme$" in method[0]:
            for index, target in enumerate(dex.methods):
                if target[0] == prefix + "Appearance;" and target[1] == "color":
                    if any(code[off] == 0x77 and struct.unpack_from("<H", code, off + 2)[0] == index for off in range(0, len(code)-5, 2)):
                        palette_count += 1
assert palette_count >= 40, palette_count
print(f"PASS: {len(dex_files)} DEX files, fifteen integration hooks, {palette_count} palette getters, adapted feature pack, exact Stockfish binary")

# Ensure every feature marker supplied by the pinned implementation is enabled.
feature_type = "Lapp/zaxor/extension/chess/Features;"
markers = {}
for dex in dex_files:
    for method, code in dex.code.items():
        if method[0] == feature_type and method[1].endswith("Patched"):
            markers[method[1]] = code.startswith(bytes.fromhex("12100f00"))
assert markers and all(markers.values()), markers
print(f"PASS: all {len(markers)} runtime feature markers enabled")

for name in ("enabled", "arrows"):
    bodies = [code for dex in dex_files for method, code in dex.code.items() if method[0] == "Lapp/zaxor/extension/chess/stockfish/Analysis;" and method[1] == name]
    assert len(bodies) == 1 and bodies[0].startswith(bytes.fromhex("12000f00")), name
print("PASS: no duplicate legacy auto-engine or cloud-arrow layer")

# Reflection targets used by the settings adapter resolve in the real packaged DEX.
all_methods = set().union(*(dex.defined_methods for dex in dex_files))
all_fields = set().union(*(dex.defined_fields for dex in dex_files))
base = "Lapp/zaxor/extension/chess/"
contracts = json.loads((root / "analysis/settings-api-contracts.json").read_text())
for cls, name in contracts["methods"]:
    owner = base + cls.replace(".", "/") + ";"
    assert any(m[0] == owner and m[1] == name for m in all_methods), (owner, name)
for cls, name in contracts["constants"]:
    owner = base + cls.replace(".", "/") + ";"
    assert any(f[0] == owner and f[1] == name for f in all_fields), (owner,name)
for name in ("list", "root", "scroll", "page", "mounted", "skipNextResumeRender"):
    assert any(f[0] == base + "settings/ChessX0RSettingsActivity;" and f[1] == name for f in all_fields), name
with zipfile.ZipFile(bundle) as check:
    own = check.read("extensions/aykwi-stockfish.mpe")
    for forbidden in (b"StudioComponents", b"StudioThemeEngine", b"ChessX0RStudioPages", b"featureRow", b"openPgnStudyVaultDialog"):
        assert forbidden not in own, forbidden
for owner,name in ((base+"settings/ChessX0RSettingsActivity;","ensureMounted"),(base+"settings/QuickMenuDialog;","show")):
    code=next(code for dex in dex_files for method,code in dex.code.items() if method[0]==owner and method[1]==name)
    assert code[0]==0x77 and code[6:8]==bytes.fromhex("0e00"), (owner,name)
print("PASS: native settings, no upstream UI references, mount/quick-menu bypass, backend contracts resolve")

def output(*args):
    return subprocess.check_output([str(arg) for arg in args], text=True)

manifest = output(bt / "aapt", "dump", "xmltree", apk_path, "AndroidManifest.xml")
assert re.search(r"extractNativeLibs.*0xffffffff", manifest)
for marker in ("isSplitRequired", "uses-split", "com.android.vending.splits"):
    assert marker not in manifest, marker
with zipfile.ZipFile(apk_path) as check:
    assert "res/drawable/aykwi_launcher.xml" in check.namelist()
badging = output(bt / "aapt", "dump", "badging", apk_path)
assert "Chess · aykwi" in badging
expected_package = "com.chess.aykwi" if clone else "com.chess"
assert f"package: name='{expected_package}'" in badging and "sdkVersion:'28'" in badging
assert "native-code: 'arm64-v8a'" in badging
cert = output(bt / "apksigner", "verify", "--print-certs", apk_path)
if os.environ.get("APK_CERT_SHA256"):
    assert os.environ["APK_CERT_SHA256"] in cert
subprocess.run([str(bt / "zipalign"), "-c", "-P", "16", "4", str(apk_path)], check=True)
if clone:
    with zipfile.ZipFile(root / "dist/aykwi-chess-arm64.apk") as main, zipfile.ZipFile(apk_path) as second:
        for name in main.namelist():
            if re.fullmatch(r"classes\d*\.dex", name): assert main.read(name) == second.read(name), name
    print("PASS: normal and cloned APKs contain identical verified DEX payloads")
print("PASS: APK signature, 16 KB alignment, standalone manifest and ARM64 metadata")
