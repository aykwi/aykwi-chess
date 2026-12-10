#!/usr/bin/env python3
"""Patch the board and settings DEX files, preserve resources and sign all APKs."""
import hashlib
import os
from pathlib import Path
import re
import shutil
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
sdk = Path(os.environ.get("ANDROID_SDK_ROOT", os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk"))))
if not (sdk / "platforms/android-36/android.jar").is_file():
    sdk = Path(os.environ.get("ANDROID_HOME", str(Path.home() / "Android/Sdk")))
bt = sdk / "build-tools/35.0.0"
android = sdk / "platforms/android-36/android.jar"
build = ROOT / "build"
dist = ROOT / "dist"
build.mkdir(exist_ok=True)
dist.mkdir(exist_ok=True)

def run(*args):
    subprocess.run([str(a) for a in args], check=True)

def patch_once(path, anchor, replacement):
    text = path.read_text()
    if replacement in text:
        return
    if text.count(anchor) != 1:
        raise RuntimeError(f"Unexpected APK: patch anchor count in {path}")
    path.write_text(text.replace(anchor, replacement, 1))

source = ROOT / "decompiled/apktool"
if not (source / "apktool.yml").exists():
    run("java", "-jar", "tools/apktool.jar", "d", "-f", "-p", "tools/framework", "-o", source, "original/apks/base.apk")

smali = source / "smali_classes3/com/chess"
anchor = "    invoke-super {v1}, Lcom/chess/Hilt_MainApplication;->onCreate()V"
patch_once(smali / "MainApplication.smali", anchor, anchor + "\n\n    invoke-static {v1}, Ldev/chess/stockfish/StockfishBridge;->initialize(Landroid/content/Context;)V")
anchor = "    invoke-virtual {p0, p3}, Lcom/squareup/moshi/k;->fromJson(Ljava/lang/String;)Ljava/lang/Object;"
patch_once(smali / "analysis/enginelocal/PositionAnalysis.smali", anchor,
    "    invoke-static {p3}, Ldev/chess/stockfish/StockfishBridge;->transform(Ljava/lang/String;)Ljava/lang/String;\n\n"
    "    move-result-object p3\n\n" + anchor)

# The app already converts PV moves to native, orientation-aware arrows.
# Turn suggestions on at analysis entry; leave the original live-game guard and
# settings switch intact rather than changing the shared AssistanceSetup getter.
hints = source / "smali_classes3/dev/chess/stockfish/AnalysisHints.smali"
hints.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(ROOT / "patches/AnalysisHints.smali", hints)
for relative, store_register, result_register in (
    ("features/analysis/standalone/StandaloneAnalysisViewModel.smali", "v6", "v6"),
    ("features/analysis/standalonev2/StandaloneAnalysisViewModelV2.smali", "v4", "v0"),
):
    anchor = (f"    invoke-interface {{{store_register}}}, Lcom/chess/settings/a;->e()Lcom/chess/settings/AssistanceSetup;\n\n"
              f"    move-result-object {result_register}")
    patch_once(smali / relative, anchor, anchor +
        f"\n\n    invoke-static {{{result_register}}}, Ldev/chess/stockfish/AnalysisHints;->enable(Lcom/chess/settings/AssistanceSetup;)Lcom/chess/settings/AssistanceSetup;\n\n"
        f"    move-result-object {result_register}")

for relative in (
    "features/analysis/standalone/StandaloneAnalysisViewModel$special$$inlined$combine$9$1$1.smali",
    "features/analysis/standalonev2/StandaloneAnalysisViewModelV2$special$$inlined$combine$3$1$1.smali",
):
    path = smali / relative
    text = path.read_text()
    if "Ldev/chess/stockfish/NativeArrows;->fromPaths" not in text:
        start = text.index("    iget-object v0, v9, Lcom/chess/analysis/enginelocal/PositionAnalysis$a;->c:Ljava/util/List;")
        end = text.index("    :goto_7", start) + len("    :goto_7")
        # Keep the coroutine, settings/stale-position checks and outer catch ranges.
        replacement = """    iget-object v0, v9, Lcom/chess/analysis/enginelocal/PositionAnalysis$a;->c:Ljava/util/List;

    invoke-static {v0, v11}, Ldev/chess/stockfish/NativeArrows;->fromPaths(Ljava/util/List;Lcom/chess/chessboard/variants/e;)Ljava/util/List;

    move-result-object v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :try_start_3
    goto :goto_7

    :cond_a
    move-object v0, v8

    :goto_7"""
        path.write_text(text[:start] + replacement + text[end:])

anchor = "    invoke-static {v2, v4, v3, v5}, Lcom/chess/chessboard/vm/movesinput/z;->a(Lcom/chess/chessboard/vm/movesinput/z;Ljava/lang/Integer;Ljava/lang/Float;I)Lcom/chess/chessboard/vm/movesinput/z;"
patch_once(smali / "features/analysis/standalone/z.smali", anchor, anchor.replace("Lcom/chess/chessboard/vm/movesinput/z;->a", "Ldev/chess/stockfish/NativeArrows;->preserveStyle"))
anchor = "    iget-object v4, p0, Lcom/chess/features/analysis/ui/chessboard/b;->e:Landroid/graphics/Paint;\n\n    invoke-static {v1, p1, v2, v3, v4}, Lcom/chess/chessboard/view/painters/canvaslayers/w;->a(Lcom/chess/chessboard/vm/movesinput/z;Landroid/graphics/Canvas;ZFLandroid/graphics/Paint;)V"
patch_once(smali / "features/analysis/ui/chessboard/b.smali", anchor, anchor.replace("Lcom/chess/chessboard/view/painters/canvaslayers/w;->a", "Ldev/chess/stockfish/NativeArrows;->draw"))

# Draw the global overlay AFTER the board's own children, without adding touch
# targets or changing game/network state. Both board implementations use ViewGroup.
for relative, renderer in (("chessboard/view/ChessBoardView.smali", "drawLegacy"), ("chessboard/v2/ChessBoardView.smali", "drawModern")):
    path = smali / relative
    text = path.read_text()
    if "Ldev/chess/stockfish/GlobalOverlay;" not in text:
        if ".method protected dispatchDraw(" in text or ".method public dispatchDraw(" in text:
            raise RuntimeError(f"Unexpected existing draw override: {path}")
        text += f"""

.method protected dispatchDraw(Landroid/graphics/Canvas;)V
    .locals 0
    invoke-super {{p0, p1}}, Landroid/view/ViewGroup;->dispatchDraw(Landroid/graphics/Canvas;)V
    invoke-static {{p0, p1}}, Ldev/chess/stockfish/GlobalOverlay;->{renderer}(Landroid/view/View;Landroid/graphics/Canvas;)V
    return-void
.end method
"""
        path.write_text(text)

settings = source / "smali_classes4/com/chess/features/settings/main/SettingsFragment.smali"
anchor = "    return-object p1"
patch_once(settings, anchor, "    invoke-static {p1}, Ldev/chess/stockfish/SettingsPanel;->wrap(Landroid/view/View;)Landroid/view/View;\n\n    move-result-object p1\n\n" + anchor)

# Minimal version-specific API models are compile-only: NEVER put them in the APK.
api_classes = build / "apk-api-classes"
api_classes.mkdir(exist_ok=True)
run("javac", "--release", "8", "-Xlint:-options", "-cp", android, "-d", api_classes, *sorted((ROOT / "tests/apk-api").rglob("*.java")))
run("jar", "cf", build / "apk-api.jar", "-C", api_classes, ".")

classes = build / "bridge-classes"
classes.mkdir(exist_ok=True)
run("javac", "--release", "8", "-encoding", "UTF-8", "-cp", f"{android}{os.pathsep}{build / 'apk-api.jar'}", "-d", classes, *sorted((ROOT / "src").rglob("*.java")))
run("jar", "cf", build / "bridge.jar", "-C", classes, ".")
dex = build / "bridge-dex"
dex.mkdir(exist_ok=True)
run(bt / "d8", "--min-api", "28", "--lib", android, "--classpath", build / "apk-api.jar", "--output", dex, build / "bridge.jar")
run("javac", "-cp", "tools/apktool.jar", "-d", build, "tools/Assemble.java")
run("java", "-Xmx2g", "-cp", f"{build}{os.pathsep}tools/apktool.jar", "Assemble", source / "smali_classes3", build / "classes3.dex")
run("java", "-Xmx2g", "-cp", f"{build}{os.pathsep}tools/apktool.jar", "Assemble", source / "smali_classes4", build / "classes4.dex")

key = build / "local-test.jks"
if not key.exists():
    run("keytool", "-genkeypair", "-keystore", key, "-storepass", "android", "-keypass", "android", "-alias", "local-test", "-keyalg", "RSA", "-keysize", "2048", "-validity", "3650", "-dname", "CN=Local Chess Stockfish Test")

engine = ROOT / "vendor/stockfish/stockfish-android-arm64-universal"
expected = "ebb24051aa4a222b4daaf049b882ecf1163d370c128fe02316602643f4d5e426"
if hashlib.sha256((ROOT / "tools/stockfish-android-arm64.tar.gz").read_bytes()).hexdigest() != expected:
    raise RuntimeError("Stockfish archive digest does not match the official release")

for original in sorted((ROOT / "original/apks").glob("*.apk")):
    raw = build / (original.stem + "-unsigned.apk")
    aligned = build / (original.stem + "-aligned.apk")
    replacements = {}
    if original.name == "base.apk":
        replacements["classes3.dex"] = build / "classes3.dex"
        replacements["classes4.dex"] = build / "classes4.dex"
        with zipfile.ZipFile(original) as apk:
            indices = [int(m.group(1) or "1") for name in apk.namelist() if (m := re.fullmatch(r"classes(\d*)\.dex", name))]
        replacements[f"classes{max(indices) + 1}.dex"] = dex / "classes.dex"
        replacements["assets/stockfish/Copying.txt"] = ROOT / "vendor/stockfish/Copying.txt"
        replacements["assets/stockfish/README.md"] = ROOT / "vendor/stockfish/README.md"
    elif original.name == "split_config.arm64_v8a.apk":
        replacements["lib/arm64-v8a/libstockfish.so"] = engine
    with zipfile.ZipFile(original) as src, zipfile.ZipFile(raw, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as dst:
        for entry in src.infolist():
            if re.match(r"META-INF/.*\.(SF|RSA|DSA|EC)$", entry.filename, re.I) or entry.filename == "META-INF/MANIFEST.MF":
                continue
            data = replacements.pop(entry.filename, None)
            dst.writestr(entry, Path(data).read_bytes() if data else src.read(entry))
        for name, path in replacements.items():
            info = zipfile.ZipInfo(name, (2026, 12, 8, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = (0o100755 if name.endswith(".so") else 0o100644) << 16
            dst.writestr(info, path.read_bytes())
    run(bt / "zipalign", "-f", "-P", "16", "4", raw, aligned)
    signed = dist / original.name
    run(bt / "apksigner", "sign", "--ks", key, "--ks-pass", "pass:android", "--key-pass", "pass:android", "--out", signed, aligned)
    run(bt / "apksigner", "verify", "--verbose", signed)
    run(bt / "zipalign", "-c", "-P", "16", "4", signed)

with zipfile.ZipFile(dist / "chess-stockfish.apks", "w", compression=zipfile.ZIP_STORED) as bundle:
    for original in sorted((ROOT / "original/apks").glob("*.apk")):
        path = dist / original.name
        bundle.write(path, path.name)
with (dist / "SHA256SUMS").open("w") as sums:
    for path in sorted(dist.iterdir()):
        if path.suffix in (".apk", ".apks"):
            sums.write(hashlib.sha256(path.read_bytes()).hexdigest() + "  " + path.name + "\n")
print("Built and verified:", dist / "chess-stockfish.apks")
run("python3", ROOT / "scripts/build-single.py")
