#!/usr/bin/env python3
"""Export the community catalog index from the actual Morphe bundle."""
import argparse
import os
from pathlib import Path
import subprocess

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--bundle", type=Path, default=root / "dist/aykwi-chess-3.1.mpp")
parser.add_argument("--output", type=Path, default=root / "patches-list.json")
args = parser.parse_args()
desktop = root / "tools/morphe-desktop.jar"
compiler = root / "tools/kotlin/kotlinc/bin/kotlinc"
for path in (desktop, compiler, args.bundle):
    if not path.is_file():
        parser.error(f"Missing file: {path}")
classes = root / "build/patch-index"
classes.mkdir(parents=True, exist_ok=True)
subprocess.run([
    str(compiler), "-no-stdlib", "-no-reflect", "-jvm-target", "17",
    "-classpath", str(desktop), "-d", str(classes),
    str(root / "tools/GeneratePatchList.kt"),
], check=True)
subprocess.run([
    "java", "-cp", os.pathsep.join(map(str, (desktop, classes))),
    "GeneratePatchListKt", str(args.bundle.resolve()), str(args.output.resolve()),
], check=True)
