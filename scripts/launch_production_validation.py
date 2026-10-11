#!/usr/bin/env python3
"""Launch the opt-in, reobfuscated fixture in an isolated installed Forge client.

Install Forge 1.20.1-47.4.10 into --game-dir first. This never edits a normal
Minecraft launcher profile or world. Runtime files live outside macOS /tmp.
"""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import uuid
import zipfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--game-dir', type=Path, default=Path.home()/'Library/Caches/MirrorMoonValidation/production-client')
parser.add_argument('--cache', type=Path, default=Path.home()/'Library/Caches/MirrorMoonBuild/caches')
parser.add_argument('--java', type=Path, default=Path(os.environ.get('JAVA_HOME', '/missing/JAVA_HOME'))/'bin/java')
parser.add_argument('--mode', choices=['uiMount', 'combatTarget', 'skillDeletion', 'mountVigor', 'skillQuickCast'], default='uiMount')
args = parser.parse_args()
workspace = Path(__file__).resolve().parents[1]
root, cache = args.game_dir.resolve(), args.cache.resolve()
forge_id = '1.20.1-forge-47.4.10'
vanilla = json.loads((root/'versions/1.20.1/1.20.1.json').read_text())
forge = json.loads((root/'versions'/forge_id/(forge_id+'.json')).read_text())

def allowed(rules):
    if not rules:
        return True
    value = False
    for rule in rules:
        match = not rule.get('features')
        actual = {'name': 'osx', 'arch': os.uname().machine, 'version': os.uname().release}
        # Mojang names the ARM JVM architecture aarch64.
        if actual['arch'] == 'arm64':
            actual['arch'] = 'aarch64'
        match = match and all(re.search(pattern, actual.get(key, '')) is not None for key, pattern in rule.get('os', {}).items())
        if match:
            value = rule['action'] == 'allow'
    return value

libraries = {}
for lib in vanilla['libraries'] + forge['libraries']:
    if allowed(lib.get('rules')):
        parts = lib['name'].split(':')
        libraries[(parts[0], parts[1], parts[3] if len(parts)>3 else '')] = lib
classpath = []
natives = root/'natives'
natives.mkdir(exist_ok=True)
for lib in libraries.values():
    artifact = lib.get('downloads', {}).get('artifact')
    if not artifact:
        continue
    target = root/'libraries'/artifact['path']
    if not target.exists():
        parts = lib['name'].split(':')
        matches = list((cache/'modules-2/files-2.1'/parts[0]/parts[1]/parts[2]).glob('*/'+target.name))
        if not matches:
            matches = list((cache/'forge_gradle').rglob(target.name))
        if not matches:
            raise RuntimeError('Missing installed/cached runtime library '+lib['name'])
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(matches[0], target)
    classpath.append(str(target))
    if 'natives-macos' in lib['name']:
        with zipfile.ZipFile(target) as archive:
            for name in archive.namelist():
                if name.endswith('.dylib'):
                    (natives/Path(name).name).write_bytes(archive.read(name))

values = {'version_name': forge_id, 'library_directory': str(root/'libraries'), 'classpath_separator': ':',
          'natives_directory': str(natives), 'launcher_name': 'MirrorMoonReleaseVerification', 'launcher_version': '1',
          'classpath': ':'.join(classpath), 'auth_player_name': 'ReleaseTester',
          'auth_uuid': uuid.uuid3(uuid.NAMESPACE_DNS, 'MirrorMoonReleaseVerification').hex,
          'game_directory': str(root), 'assets_root': str(cache/'forge_gradle/assets'), 'assets_index_name': '5',
          'auth_access_token': '0', 'clientid': '', 'auth_xuid': '', 'user_type': 'legacy', 'version_type': 'release'}

def arguments(items):
    result = []
    for item in items:
        if isinstance(item, dict):
            if not allowed(item.get('rules')):
                continue
            item = item['value']
        for value in item if isinstance(item, list) else [item]:
            result.append(re.sub(r'\$\{([^}]+)\}', lambda m: values[m.group(1)], value))
    return result

version = re.search(r'^mod_version=(.+)$', (workspace/'gradle.properties').read_text(), re.M).group(1)
source = workspace/'build/libs'/('mirror_moon_validation-'+version+'.jar')
if not source.is_file() or not args.java.is_file():
    raise RuntimeError('Build the production fixture and set JAVA_HOME to Java 17 first')
mods = root/'mods'
mods.mkdir(exist_ok=True)
for previous in mods.glob('mirror_moon*.jar'):
    previous.unlink()
shutil.copy2(source, mods/source.name)
(root.parent/'build').mkdir(exist_ok=True)
properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.expansion=true',
              '-DmirrorMoon.forms=customer', '-DmirrorMoon.productionValidation=true', '-DmirrorMoon.'+args.mode+'=true']
jvm = arguments(vanilla['arguments']['jvm']) + arguments(forge['arguments']['jvm'])
game = arguments(vanilla['arguments']['game']) + arguments(forge['arguments']['game']) + ['--width', '1440', '--height', '900']
print('Starting isolated production Forge with '+source.name, flush=True)
raise SystemExit(subprocess.call([str(args.java)] + properties + jvm + [forge['mainClass']] + game, cwd=root))
