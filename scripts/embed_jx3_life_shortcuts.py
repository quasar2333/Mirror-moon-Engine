"""Add craft.txt IconID objects used by CraftPanel Hand_Pick and ActionBar."""
import argparse
import copy
import csv
import hashlib
import io
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from jx3_ui_formats import read_uitex

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    files = {p.relative_to(source).as_posix().lower(): p for p in source.rglob('*') if p.is_file()}
    def rows(relative):
        return list(csv.DictReader(io.StringIO((source / relative).read_bytes().decode('gb18030')),
                                   delimiter='\t', quoting=csv.QUOTE_NONE))
    crafts = {int(row['ProfessionID']): row for row in rows('UI/Scheme/Case/craft.txt')}
    icons = {int(row['ID']): row for row in rows('UI/Scheme/Case/icon.txt')}
    mapped = dict(clientVersion='1.5.0.9976', sprites={}, layouts=['UI/Scheme/Case/craft.txt',
                  'UI/Scheme/Case/icon.txt'], layoutSources={})
    for identity in sorted({int(crafts[p]['IconID']) for p in [4, 5, 6, 7, 15]}):
        row = icons[identity]
        logical = ('UI/Image/Icon/' + row['FileName']).replace('\\', '/')
        atlas_path = files[logical.lower()]
        atlas = read_uitex(atlas_path)
        pixels = (Path(logical).parent / atlas['texture']).as_posix()
        texture = files.get(pixels.lower()) or files[str(Path(pixels).with_suffix('.dds')).lower()]
        mapped['sprites']['life_craft/shortcut_' + str(identity)] = dict(
            source=texture.relative_to(source).as_posix(), rect=atlas['frames'][int(row['Frame'])],
            originalAtlas=atlas_path.relative_to(source).as_posix(), originalFrame=int(row['Frame']))
        mapped['layouts'].append(atlas_path.relative_to(source).as_posix())
    with tempfile.TemporaryDirectory(prefix='life-shortcuts-', dir=output.parent) as temporary:
        small = Path(temporary) / 'original.zip'
        build_pack(source, mapped, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as extra:
            manifest = PREFIX + 'ui/jx3_skin.json'
            skin, added = json.loads(old.read(manifest)), json.loads(extra.read(manifest))
            assert not set(skin['sprites']) & set(added['sprites'])
            skin['sprites'].update(added['sprites'])
            catalog_path = PREFIX + 'ui/jx3_life_craft.json'
            catalog = json.loads(old.read(catalog_path))
            for entry in catalog['entries']:
                entry['iconId'] = int(crafts[entry['id']]['IconID'])
            replacements = {manifest: json.dumps(skin, ensure_ascii=False, indent=2).encode(),
                            catalog_path: json.dumps(catalog, ensure_ascii=False, indent=2).encode()}
            additions = {}
            for name in extra.namelist():
                if name in [manifest, 'pack.mcmeta']:
                    continue
                data = extra.read(name)
                if name in old.namelist():
                    if ('/textures/' in name or '/source_layouts/' in name) and old.read(name) != data:
                        raise ValueError('Original asset conflict: ' + name)
                else:
                    additions[name] = data
            additions[PREFIX + 'ui/jx3_life_shortcuts_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as target:
                target.comment = old.comment
                for info in old.infolist():
                    target.writestr(copy.copy(info), replacements.get(info.filename, old.read(info.filename)))
                for name, data in additions.items():
                    target.writestr(name, data, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size,
                sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                sprites=mapped['sprites'], originalLuaExecuted=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
