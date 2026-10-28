"""Add every resolvable original PopupMenu sprite to a verified existing pack.

Existing pixels, fonts, layouts and animations are preserved byte for byte.
Missing source art is recorded rather than replaced. No original script executes.
"""
import argparse
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from map_jx3_backpack import mapping

SKIN = 'assets/mirror_moon_engine/ui/jx3_skin.json'
PROVENANCE = 'assets/mirror_moon_engine/ui/jx3_provenance.json'


def extend(source, original, output):
    source, original, output = Path(source), Path(original), Path(output)
    if output.exists():
        raise FileExistsError('Preserve the previous archive and use a new output path')
    with zipfile.ZipFile(original) as base:
        skin = json.loads(base.read(SKIN))
        provenance = json.loads(base.read(PROVENANCE))
        resolved = mapping(source, 'UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini',
                           skin['clientVersion'], 'popup')
        with tempfile.TemporaryDirectory(prefix='jx3-popup-') as directory:
            mini = Path(directory) / 'popup.zip'
            build_pack(source, resolved, mini)
            with zipfile.ZipFile(mini) as additions:
                added_skin = json.loads(additions.read(SKIN))
                added_provenance = json.loads(additions.read(PROVENANCE))
                sprite_names = []
                for name, sprite in added_skin['sprites'].items():
                    if name in skin['sprites']:
                        if skin['sprites'][name] != sprite:
                            raise ValueError('Existing source sprite differs: ' + name)
                    else:
                        skin['sprites'][name] = sprite
                        sprite_names.append(name)
                for key, identity in [('images', lambda row: (row['source'], row['sourceSha256'], row['textureSha256'])),
                                      ('originalLayouts', lambda row: (row['source'], row['sha256']))]:
                    seen = {identity(row) for row in provenance[key]}
                    for row in added_provenance[key]:
                        if identity(row) not in seen:
                            provenance[key].append(row)
                            seen.add(identity(row))
                provenance['mapping']['sprites'].update({name: resolved['sprites'][name] for name in sprite_names})
                provenance['mapping']['layouts'] = sorted(set(provenance['mapping']['layouts']) | set(resolved['layouts']))
                provenance['popupSourceCoverage'] = {
                    'addedSprites': sprite_names,
                    'unresolved': resolved['unresolvedOptionalReferences'],
                    'originalGameOrLuaExecuted': False,
                }
                extra_files = {}
                for name in additions.namelist():
                    if name in {SKIN, PROVENANCE} or not name.startswith('assets/'):
                        continue
                    data = additions.read(name)
                    if name in base.namelist():
                        if base.read(name) != data:
                            raise ValueError('Existing original asset differs: ' + name)
                    else:
                        extra_files[name] = data
                replacements = {SKIN: json.dumps(skin, ensure_ascii=False, separators=(',', ':')).encode(),
                                PROVENANCE: json.dumps(provenance, ensure_ascii=False, separators=(',', ':')).encode()}
                output.parent.mkdir(parents=True, exist_ok=True)
                with zipfile.ZipFile(output, 'w', compression=zipfile.ZIP_DEFLATED) as target:
                    for info in base.infolist():
                        target.writestr(info, replacements.get(info.filename, base.read(info.filename)))
                    for name, data in extra_files.items():
                        target.writestr(name, data)
    return {'archive': str(output), 'sha256': hashlib.sha256(output.read_bytes()).hexdigest(),
            'bytes': output.stat().st_size, 'addedSprites': sprite_names,
            'addedFiles': sorted(extra_files), 'unresolved': resolved['unresolvedOptionalReferences'],
            'unchangedOriginalPixelsFontsAndLayouts': True}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', required=True, type=Path)
    parser.add_argument('--base', required=True, type=Path)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--report', required=True, type=Path)
    args = parser.parse_args()
    result = extend(args.source, args.base, args.output)
    args.report.write_text(json.dumps(result, ensure_ascii=False, indent=2) + '\n')
    print(json.dumps({k: v for k, v in result.items() if k not in {'addedFiles'}}, ensure_ascii=False, indent=2))
