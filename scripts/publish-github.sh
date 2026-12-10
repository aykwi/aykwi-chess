#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 - <<'CHECK'
from pathlib import Path
import json
import zipfile
metadata = json.loads(Path('patches-bundle.json').read_text())
index = json.loads(Path('patches-list.json').read_text())
bundle = Path('aykwi-chess-3.1.mpp')
assert bundle.is_file() and bundle.stat().st_size < 100 * 1024 * 1024
assert metadata['download_url'] == 'https://raw.githubusercontent.com/aykwi/aykwi-chess/main/' + bundle.name
assert index['version'] == metadata['version'] and index['patches']
with zipfile.ZipFile(bundle) as archive:
    assert 'classes.dex' in archive.namelist()
    assert 'Version: ' + metadata['version'] in archive.read('META-INF/MANIFEST.MF').decode()
CHECK
[[ "$(git remote get-url origin)" == "https://github.com/aykwi/aykwi-chess.git" ]]
git push -u origin main
printf '\nMorphe source: https://github.com/aykwi/aykwi-chess\n'
