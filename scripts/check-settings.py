#!/usr/bin/env python3
"""Check navigation ownership and every literal backend UI contract against the pinned DEX."""
from pathlib import Path
import importlib.util,re,zipfile,subprocess,json
root=Path(__file__).resolve().parents[1]
(root / "analysis").mkdir(exist_ok=True)
spec=importlib.util.spec_from_file_location('dex',root/'scripts/check-linkage.py');module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
with zipfile.ZipFile(root/'tools/kazexor-1.80.0.mpp') as z:dex=module.Dex(z.read('extensions/chess.mpe'))
base='Lapp/zaxor/extension/chess/'
contracts=set();constants=set()
for file in ('SettingsPages.java','SettingsSecurity.java','SettingsData.java','FeatureIntegration.java'):
 source=(root/'src/dev/chess/stockfish'/file).read_text()
 values=dict(re.findall(r'(?:final )?String (\w+)\s*=\s*"([^"]+)"',source))
 for t,m in re.findall(r'\b(?:call|bool|number|text|flag)\(\s*"([\w.$]+)"\s*,\s*"(\w+)"',source):contracts.add((t,m))
 for v,m in re.findall(r'\b(?:call|bool|number|text)\(\s*([A-Z_]+)\s*,\s*"(\w+)"',source):
  if v in values:contracts.add((values[v],m))
 for t,g,s in re.findall(r'\b(?:toggle|slider|choice)\(ui,\s*"[^"]+",\s*"([\w.$]+)",\s*"(\w+)",\s*"(\w+)"',source):contracts.update(((t,g),(t,s)))
 for t,f in re.findall(r'(?:constant|strings)\(\s*"([\w.$]+)"\s*,\s*"(\w+)"',source):constants.add((t,f))
for suffix in ('Ratings','Chat','League','Clocks','Identity'):contracts.update((('x0r.ZenMode','hide'+suffix),('x0r.ZenMode','setHide'+suffix)))
for t,m in [('x0r.BiometricAppLock',x) for x in ('enabled','hasPin','recentsShieldEnabled')]:contracts.add((t,m))
for t,m in [('home.HomeLayout',x) for x in ('tileOrder','hiddenTiles','hiddenSections','setTileHidden','setSectionHidden','setTileOrder')]+[('home.HomeTabs',x) for x in ('order','shownTabs','save')]:contracts.add((t,m))
missing=[]
for t,m in sorted(contracts):
 owner=base+t.replace('.','/')+';'
 if not any(v[0]==owner and v[1]==m for v in dex.defined_methods):missing.append((t,m))
for t,f in sorted(constants):
 if not any(v[0]==base+t.replace('.','/')+';' and v[1]==f for v in dex.defined_fields):missing.append((t,f))
assert not missing,missing
# No render/style classes from upstream may be used by our UI.
ui_files=['FullSettings.java','SettingsPages.java','SettingsSecurity.java','SettingsData.java','SettingsControls.java','SettingsPanel.java']
for name in ui_files:
 source=(root/'src/dev/chess/stockfish'/name).read_text()
 for forbidden in ('StudioComponents','StudioThemeEngine','ChessX0RStudioPages','featureRow','renderHome','renderGameReview','Proxy.newProxyInstance','Настроить','openPgnStudyVaultDialog'):
  assert forbidden not in source,(name,forbidden)
features=(root/'morphe/extensions/chess/src/main/java/app/zaxor/extension/chess/Features.java').read_text()
values=dict(re.findall(r'public static final String (\w+) = "([^"]+)"',features))
expected=[values[name] for name in re.findall(r'new Feature\((\w+)',features)]
output=root/'analysis/settings-expected-features.txt';output.write_text('\n'.join(expected)+'\n')
classes=root/'build/settings-tests';classes.mkdir(parents=True,exist_ok=True)
subprocess.run(['javac','--release','8','-Xlint:-options','-d',str(classes),str(root/'src/dev/chess/stockfish/SettingsCatalog.java'),str(root/'tests/SettingsCatalogTest.java')],check=True)
subprocess.run(['java','-cp',str(classes),'dev.chess.stockfish.SettingsCatalogTest',str(output)],check=True)
(root/'analysis/settings-api-contracts.json').write_text(json.dumps({'methods':sorted(contracts),'constants':sorted(constants)},indent=2))
print(f'PASS: {len(contracts)} backend methods, {len(constants)} constants, no upstream UI calls')
