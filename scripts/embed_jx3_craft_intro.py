"""Embed CraftIntroduce's original pages, literal descriptions and table-selected art."""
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
    files = {p.relative_to(source).as_posix().lower(): p for p in source.rglob('*') if p.is_file()}
    layout = 'UI/Config/Default/CraftIntroduce.ini'
    table = 'UI/Scheme/Case/CraftIntroduce.txt'
    mapped = mapping(source, layout, '1.5.0.9976', 'craft_intro')
    if mapped['unresolvedOptionalReferences']:
        raise ValueError(mapped['unresolvedOptionalReferences'])
    mapped['layoutSources'] = {'craft_intro': layout}
    mapped['layouts'] += ['UI/Config/Default/CraftIntroduce.lua', table,
                          'UI/Scheme/Case/craft.txt', 'UI/Scheme/Case/string_TeachingPanel.txt']

    def rows(path):
        return list(csv.DictReader(io.StringIO(files[path.lower()].read_bytes().decode('gb18030')),
                                   delimiter='\t', quoting=csv.QUOTE_NONE))

    def frame(alias, path, index):
        atlas_path = files[path.replace('\\', '/').lower()]
        atlas = read_uitex(atlas_path)
        logical = (atlas_path.relative_to(source).parent / atlas['texture']).as_posix()
        texture = files.get(logical.lower()) or files[str(Path(logical).with_suffix('.dds')).lower()]
        if index < 0:
            raise ValueError('This catalog uses original UITex frames only')
        mapped['sprites']['craft_intro/' + alias] = dict(source=texture.relative_to(source).as_posix(),
            rect=atlas['frames'][index], originalAtlas=atlas_path.relative_to(source).as_posix(), originalFrame=index)
        mapped['layouts'].append(atlas_path.relative_to(source).as_posix())
        return 'craft_intro/' + alias

    crafts = {int(row['ProfessionID']): row for row in rows('UI/Scheme/Case/craft.txt')}
    entries, aliases = [], []
    for row in rows(table):
        ident = int(row['id'])
        if ident == 0:
            continue
        native = crafts.get(ident)
        if native is None:
            # 9976's help table retains mount ID300 while craft.txt names it250.
            # Reuse the uniquely identical named original label, never another craft's icon.
            matches = [item for item in crafts.values() if item['Name'] == row['name']]
            if len(matches) != 1:
                raise ValueError('Unresolved original craft name: ' + row['name'])
            native = matches[0]
            aliases.append(dict(helpId=ident, craftId=int(native['ProfessionID']), reason='unique original Name match'))
        products = []
        names, descriptions = row['product_names'].split('|'), row['product_descs'].split('|')
        for i, value in enumerate(row['product_image_frames'].split('|')):
            products.append(dict(name=names[i], description=descriptions[i] if i < len(descriptions) else '',
                sprite=frame(f'product_{ident}_{i}', row['product_image_path'], int(value))))
        entries.append(dict(id=ident, type=int(row['type']), name=row['name'], typeName=row['type_name'],
            description=row['desc'], related=int(native['RelateProfessionID'] or 0), products=products,
            icon=frame(f'icon_{ident}', row['icon_path'], int(row['icon_frame'])),
            background=frame(f'background_{ident}', row['image_bg'], int(row['image_bg_frame'])),
            title=frame(f'title_{ident}', row['image_title'], int(row['image_title_frame'])),
            category=frame(f'category_{ident}', row['image_type'], int(row['image_type_frame'])),
            nameSprite=frame(f'name_{ident}', native['ImagePath'], int(native['NameFrame']))))
    assert len(entries) == 12 and len({e['id'] for e in entries}) == 12
    mapped['layouts'] = sorted(set(mapped['layouts']))
    catalog = dict(format=1, source=table, sourceSha256=hashlib.sha256(files[table.lower()].read_bytes()).hexdigest(),
                   strings={r['ID']: r['String'] for r in rows('UI/Scheme/Case/string_TeachingPanel.txt')},
                   sourceAliases=aliases, entries=entries)
    with tempfile.TemporaryDirectory(prefix='craft-intro-', dir=output.parent) as temporary:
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
            additions[PREFIX + 'ui/jx3_craft_intro.json'] = json.dumps(catalog, ensure_ascii=False, indent=2).encode()
            additions[PREFIX + 'ui/jx3_craft_intro_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                new.comment = old.comment
                for info in old.infolist():
                    data = json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == manifest else old.read(info.filename)
                    new.writestr(copy.copy(info), data)
                for name, data in additions.items():
                    new.writestr(name, data, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                addedEntries=sorted(additions), sourceAliases=aliases, originalLuaExecuted=False, entries=len(entries))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
