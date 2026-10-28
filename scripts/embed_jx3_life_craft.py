"""Embed CraftPanel and its table-selected original icon states; never execute Lua."""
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
from map_jx3_backpack import mapping
from jx3_ui_formats import read_uitex

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    layout, table = 'UI/Config/Default/CraftPanel.ini', 'UI/Scheme/Case/craft.txt'
    mapped = mapping(source, layout, '1.5.0.9976', 'life_craft')
    if mapped['unresolvedOptionalReferences']:
        raise ValueError(mapped['unresolvedOptionalReferences'])
    mapped['layoutSources'] = {'life_craft': layout}
    mapped['layouts'] += ['UI/Config/Default/CraftPanel.lua', table]
    files = {p.relative_to(source).as_posix().lower(): p for p in source.rglob('*') if p.is_file()}
    def frame(alias, path, index):
        atlas_path = files[path.replace('\\', '/').lower()]
        atlas = read_uitex(atlas_path)
        logical = (atlas_path.relative_to(source).parent / atlas['texture']).as_posix()
        texture = files.get(logical.lower()) or files[str(Path(logical).with_suffix('.dds')).lower()]
        mapped['sprites']['life_craft/' + alias] = dict(source=texture.relative_to(source).as_posix(),
                rect=atlas['frames'][index], originalAtlas=atlas_path.relative_to(source).as_posix(), originalFrame=index)
        mapped['layouts'].append(atlas_path.relative_to(source).as_posix())
    raw = (source / table).read_bytes()
    rows = list(csv.DictReader(io.StringIO(raw.decode('gb18030')), delimiter='\t', quoting=csv.QUOTE_NONE))
    entries = []
    for row in rows:
        if row['ProfessionID'] == '0':
            continue
        ident = int(row['ProfessionID'])
        for field, state in [('IconNormal', 'normal'), ('IconOver', 'hover'), ('IconClick', 'pressed'), ('IconDisable', 'disabled')]:
            frame(f'profession_{ident}_{state}', row['ImagePath'], int(row[field]))
        entries.append(dict(id=ident, craftId=int(row['CraftID']), type=int(row['Type']), order=int(row['Order']),
                name=row['Name'], description=row['Desc']))
    # CraftPanel selects these dynamically; ordinary manufacturing/common and gathering rings.
    for alias, index in [('gather_normal', 8), ('gather_hover', 15), ('make_normal', 10), ('make_hover', 16)]:
        frame(alias, 'UI/Image/UICommon/NewCraft3.UITex', index)
    mapped['layouts'] = sorted(set(mapped['layouts']))
    catalog = dict(format=1, source=table, sourceSha256=hashlib.sha256(raw).hexdigest(), entries=entries)
    with tempfile.TemporaryDirectory(prefix='life-craft-', dir=output.parent) as temporary:
        small = Path(temporary) / 'original.zip'
        build_pack(source, mapped, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as extra:
            manifest = PREFIX + 'ui/jx3_skin.json'
            skin, added = json.loads(old.read(manifest)), json.loads(extra.read(manifest))
            assert not set(skin['sprites']) & set(added['sprites'])
            skin['sprites'].update(added['sprites']); skin['layouts'].update(added['layouts'])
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
            additions[PREFIX + 'ui/jx3_life_craft.json'] = json.dumps(catalog, ensure_ascii=False, indent=2).encode()
            additions[PREFIX + 'ui/jx3_life_craft_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                new.comment = old.comment
                for info in old.infolist():
                    data = json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == manifest else old.read(info.filename)
                    new.writestr(copy.copy(info), data)
                for name, data in additions.items():
                    new.writestr(name, data, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
            addedEntries=sorted(additions), entries=entries, originalLuaExecuted=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
