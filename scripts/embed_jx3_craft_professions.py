"""Preserve craft.txt and embed its five manufacturing illustrations, without running Lua."""
import argparse
import copy
import csv
import hashlib
import io
import json
from pathlib import Path
import tempfile
import zipfile
from PIL import Image
from import_jx3_ui import build_pack

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    table = 'UI/Scheme/Case/craft.txt'
    raw_table = (source / table).read_bytes()
    rows = list(csv.DictReader(io.StringIO(raw_table.decode('gb18030')), delimiter='\t', quoting=csv.QUOTE_NONE))
    mapped = dict(clientVersion='1.5.0.9976', sprites={}, layouts=[table])
    professions = []
    for row in rows:
        if row['Type'] != '2':
            continue
        logical = row['ReceipePanelBg']
        relative = 'UI/' + str(Path(logical).with_suffix('.dds')).split('/', 1)[1]
        texture = source / relative
        with Image.open(texture) as image:
            size = image.size
        alias = 'craft/profession_' + row['ProfessionID'] + '_theme'
        mapped['sprites'][alias] = dict(source=relative, rect=[0, 0, *size], originalLogicalTexture=logical)
        professions.append(dict(id=int(row['ProfessionID']), craftId=int(row['CraftID']),
                name=row['Name'], theme=alias, originalOrder=int(row['Order'])))
    assert {p['id'] for p in professions} == {4, 5, 6, 7, 15}
    catalog = dict(format=1, clientVersion=mapped['clientVersion'], source=table,
            sourceSha256=hashlib.sha256(raw_table).hexdigest(), professions=professions, originalRows=rows,
            ordering='File order, as CraftManagePanelnew.InitCraftList; only manufacturing Type=2 displayed.')
    additions = {}
    with tempfile.TemporaryDirectory(prefix='craft-professions-', dir=output.parent) as temp:
        small = Path(temp) / 'original.zip'
        build_pack(source, mapped, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as extra:
            manifest = PREFIX + 'ui/jx3_skin.json'
            skin, added = json.loads(old.read(manifest)), json.loads(extra.read(manifest))
            assert not set(skin['sprites']) & set(added['sprites'])
            skin['sprites'].update(added['sprites'])
            for name in extra.namelist():
                if name in [manifest, 'pack.mcmeta']:
                    continue
                raw = extra.read(name)
                if name in old.namelist():
                    if ('/textures/' in name or '/source_layouts/' in name) and old.read(name) != raw:
                        raise ValueError('Original asset conflict: ' + name)
                else:
                    additions[name] = raw
            additions[PREFIX + 'ui/jx3_craft_professions.json'] = json.dumps(catalog, ensure_ascii=False, indent=2).encode()
            additions[PREFIX + 'ui/jx3_craft_profession_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                new.comment = old.comment
                for info in old.infolist():
                    raw = json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == manifest else old.read(info.filename)
                    new.writestr(copy.copy(info), raw)
                for name, raw in additions.items():
                    new.writestr(name, raw, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
            addedEntries=sorted(additions), professions=professions, sourceSha256=catalog['sourceSha256'],
            originalLuaExecuted=False, fullUiComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
