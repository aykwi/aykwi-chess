#!/usr/bin/env python3
"""Check that unrelated APK entries are byte-identical and injected DEX has valid checksums."""
import hashlib
from pathlib import Path
import re
import struct
import zipfile
import zlib

root = Path(__file__).resolve().parents[1]
report = []
for original in sorted((root / "original/apks").glob("*.apk")):
    with zipfile.ZipFile(original) as src, zipfile.ZipFile(root / "dist" / original.name) as dst:
        assert dst.testzip() is None
        changed, added = [], sorted(set(dst.namelist()) - set(src.namelist()))
        count = 0
        for name in src.namelist():
            if re.match(r"META-INF/.*\.(SF|RSA|DSA|EC)$", name, re.I) or name in ("META-INF/MANIFEST.MF", "stamp-cert-sha256"):
                continue
            assert name in dst.namelist(), f"Missing {name}"
            if src.read(name) != dst.read(name): changed.append(name)
            else: count += 1
        assert sorted(changed) == (["classes3.dex", "classes4.dex"] if original.name == "base.apk" else []), changed
        expected = {"classes9.dex", "assets/stockfish/Copying.txt", "assets/stockfish/README.md"} if original.name == "base.apk" else {"lib/arm64-v8a/libstockfish.so"} if "arm64" in original.name else set()
        added_payload = {name for name in added if not name.startswith("META-INF/")}
        assert added_payload == expected, added_payload
        for name in dst.namelist():
            if re.fullmatch(r"classes\d*\.dex", name):
                data = dst.read(name)
                assert data[:4] == b"dex\n"
                assert struct.unpack_from("<I", data, 32)[0] == len(data)
                assert struct.unpack_from("<I", data, 8)[0] == zlib.adler32(data[12:]) & 0xffffffff
                assert data[12:32] == hashlib.sha1(data[32:]).digest()
        report.append(f"{original.name}: {count} original entries identical; changed={changed}; added={sorted(added_payload)}; DEX checksums valid")
with zipfile.ZipFile(root / "dist/chess-stockfish.apks") as bundle:
    assert sorted(bundle.namelist()) == sorted(p.name for p in (root / "original/apks").glob("*.apk"))
    for name in bundle.namelist(): assert bundle.read(name) == (root / "dist" / name).read_bytes()
report.append("Split bundle matches verified APK files byte for byte.")
print("\n".join(report))
