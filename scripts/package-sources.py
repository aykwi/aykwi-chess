#!/usr/bin/env python3
"""Package corresponding sources, without proprietary APKs or signing keys."""
from pathlib import Path
import subprocess
import zipfile

root = Path(__file__).resolve().parents[1]
files = set()
for directory in ("src", "tests", "scripts", "patches", "vendor/stockfish/src", "vendor/stockfish/scripts"):
    files.update(path for path in (root / directory).rglob("*") if path.is_file() and "__pycache__" not in path.parts)
for name in ("README.md", "MORPHE.md", "FEATURES.md", "SETTINGS.md", "tools/Assemble.java", "tools/VerifyMorpheDex.java", "tools/GeneratePatchList.kt",
             "vendor/stockfish/Copying.txt", "vendor/stockfish/AUTHORS", "vendor/stockfish/README.md"):
    files.add(root / name)
for name in ("LICENSE", "NOTICE", "patches-list.json", "patches-bundle.json", "RELEASE.md"):
    if (root / name).is_file():
        files.add(root / name)
if (root / "morphe/.git").exists():
    upstream = subprocess.check_output(["git", "-C", str(root / "morphe"), "ls-files", "-z"]).decode().split("\0")
    files.update(root / "morphe" / name for name in upstream if name)
else:
    files.update(p for p in (root / "morphe").rglob("*") if p.is_file() and ".git" not in p.parts)
output = root / "dist/aykwi-chess-sources.zip"
with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
    for path in sorted(files):
        assert path.is_file(), path
        relative = path.relative_to(root)
        assert ".git" not in relative.parts and path.suffix not in (".jks", ".apk", ".apks")
        archive.write(path, "chess-stockfish/" + str(relative))
print(f"Packaged {len(files)} source files: {output}")
