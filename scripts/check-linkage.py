#!/usr/bin/env python3
"""Resolve the injected DEX's Chess.com field/method references against ORIGINAL DEX definitions.
Also proves that compile-only API/test models were not packaged into the APK.
"""
from pathlib import Path
import re
import struct
import zipfile

ROOT = Path(__file__).resolve().parents[1]

class Dex:
    def __init__(self, data):
        self.data = data
        def table(offset, size):
            count, start = struct.unpack_from("<II", data, offset)
            return [start + i * size for i in range(count)]
        strings = []
        for entry in table(56, 4):
            start = struct.unpack_from("<I", data, entry)[0]
            _, start = self.uleb(start)
            strings.append(data[start:data.index(b"\0", start)].decode("utf-8", errors="replace"))
        types = [strings[struct.unpack_from("<I", data, entry)[0]] for entry in table(64, 4)]
        protos = []
        for entry in table(72, 12):
            _, result, parameters = struct.unpack_from("<III", data, entry)
            args = []
            if parameters:
                count = struct.unpack_from("<I", data, parameters)[0]
                args = [types[struct.unpack_from("<H", data, parameters + 4 + i * 2)[0]] for i in range(count)]
            protos.append("(" + "".join(args) + ")" + types[result])
        self.fields = []
        for entry in table(80, 8):
            owner, kind, name = struct.unpack_from("<HHI", data, entry)
            self.fields.append((types[owner], strings[name], types[kind]))
        self.methods = []
        for entry in table(88, 8):
            owner, proto, name = struct.unpack_from("<HHI", data, entry)
            self.methods.append((types[owner], strings[name], protos[proto]))
        self.classes, self.defined_fields, self.defined_methods = set(), set(), set()
        self.code = {}
        for entry in table(96, 32):
            self.classes.add(types[struct.unpack_from("<I", data, entry)[0]])
            start = struct.unpack_from("<I", data, entry + 24)[0]
            if not start:
                continue
            counts = []
            for _ in range(4):
                count, start = self.uleb(start)
                counts.append(count)
            for group, count in enumerate(counts):
                index = 0
                for _ in range(count):
                    delta, start = self.uleb(start)
                    index += delta
                    _, start = self.uleb(start)  # access flags
                    if group < 2:
                        self.defined_fields.add(self.fields[index])
                    else:
                        code_offset, start = self.uleb(start)
                        self.defined_methods.add(self.methods[index])
                        if code_offset:
                            size = struct.unpack_from("<I", data, code_offset + 12)[0]
                            self.code[self.methods[index]] = data[code_offset + 16:code_offset + 16 + size * 2]

    def uleb(self, offset):
        value, shift = 0, 0
        while True:
            byte = self.data[offset]
            offset += 1
            value |= (byte & 127) << shift
            if byte < 128:
                return value, offset
            shift += 7

def verify():
    fields, methods = set(), set()
    with zipfile.ZipFile(ROOT / "original/apks/base.apk") as apk:
        for name in apk.namelist():
            if re.fullmatch(r"classes\d*\.dex", name):
                dex = Dex(apk.read(name))
                fields.update(dex.defined_fields)
                methods.update(dex.defined_methods)
    with zipfile.ZipFile(ROOT / "dist/base.apk") as apk:
        injected = Dex(apk.read("classes9.dex"))
    assert all(name.startswith("Ldev/chess/stockfish/") for name in injected.classes), "API/test classes leaked into APK"
    native_fields = {field for field in injected.fields if field[0].startswith("Lcom/chess/")}
    native_methods = {method for method in injected.methods if method[0].startswith("Lcom/chess/")}
    assert not native_fields - fields, f"Missing native fields: {native_fields - fields}"
    assert not native_methods - methods, f"Missing native methods: {native_methods - methods}"
    print(f"PASS: {len(native_methods)} native method references and {len(native_fields)} native field references match original DEX definitions; all {len(injected.classes)} injected classes are dev.chess.stockfish; no API/test models packaged.")

if __name__ == "__main__":
    verify()
