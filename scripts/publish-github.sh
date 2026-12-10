#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
repo=aykwi/aykwi-chess
tag=v3.1.0
account=$(gh api user --jq .login)
if [[ "$account" != aykwi ]]; then
  printf 'Expected GitHub account aykwi; got %s\n' "$account" >&2
  exit 1
fi
python3 - <<'PY'
from pathlib import Path
import hashlib
import json
base=Path('dist')
metadata=json.loads(Path('patches-bundle.json').read_text())
index=json.loads(Path('patches-list.json').read_text())
assert index['version']==metadata['version'] and index['patches'], 'Patch catalog index is missing or outdated'
for line in (base/'aykwi-chess-SHA256SUMS.txt').read_text().splitlines():
 expected,name=line.split('  ',1)
 assert hashlib.sha256((base/name).read_bytes()).hexdigest()==expected, name
print('Release checksums verified')
PY
if ! gh repo view "$repo" --json nameWithOwner >/dev/null 2>&1; then
  gh repo create "$repo" --public --description "Chess.com mod: Stockfish 19, AMOLED, Material You and Morphe patches"
fi
if git remote get-url origin >/dev/null 2>&1; then
  [[ "$(git remote get-url origin)" == "https://github.com/$repo.git" ]] || { printf 'Unexpected origin; stopping\n' >&2; exit 1; }
else
  git remote add origin "https://github.com/$repo.git"
fi
git push -u origin main
if git rev-parse "$tag" >/dev/null 2>&1; then
  git merge-base --is-ancestor "$tag^{commit}" HEAD || { printf 'Tag is not in this branch history; stopping\n' >&2; exit 1; }
else
  git tag -a "$tag" -m "aykwi Chess 3.1.0"
fi
git push origin "$tag"
if gh release view "$tag" --repo "$repo" --json isDraft > /tmp/aykwi-chess-release-state.json 2>/dev/null; then
  if ! python3 -c 'import json; assert json.load(open("/tmp/aykwi-chess-release-state.json"))["isDraft"]'; then
    gh release edit "$tag" --repo "$repo" --notes-file RELEASE.md
    printf 'Release description updated.\n'
    gh release view "$tag" --repo "$repo" --json url --jq .url
    exit 0
  fi
else
  gh release create "$tag" --repo "$repo" --draft --verify-tag --title "aykwi Chess 3.1.0" --notes-file RELEASE.md
fi
gh release upload "$tag" --repo "$repo" --clobber \
  dist/aykwi-chess-arm64.apk \
  dist/aykwi-chess-clone-arm64.apk \
  dist/aykwi-chess-3.1.mpp \
  dist/aykwi-chess-sources.zip \
  dist/aykwi-chess-SHA256SUMS.txt
gh api "repos/$repo/releases/tags/$tag" > /tmp/aykwi-chess-release-check.json
python3 - <<'PY'
import json,hashlib
from pathlib import Path
release=json.load(open('/tmp/aykwi-chess-release-check.json'))
assets={x['name']:x for x in release['assets']}
for local in Path('dist').iterdir():
 if local.name not in {'aykwi-chess-arm64.apk','aykwi-chess-clone-arm64.apk','aykwi-chess-3.1.mpp','aykwi-chess-sources.zip','aykwi-chess-SHA256SUMS.txt'}:continue
 remote=assets[local.name]
 assert remote['state']=='uploaded' and remote['size']==local.stat().st_size,local.name
 if remote.get('digest'): assert remote['digest']=='sha256:'+hashlib.sha256(local.read_bytes()).hexdigest(),local.name
print('All five release assets verified')
PY
gh release edit "$tag" --repo "$repo" --notes-file RELEASE.md --draft=false
printf '\nPublished: https://github.com/%s/releases/tag/%s\n' "$repo" "$tag"
