"""Embed original manufacturing group names and Lua-selected accordion frames."""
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
    source, previous, output = Path(source), Path(previous), Path(output)
    table = 'UI/Scheme/Case/CraftBelongName.txt'
    raw = (source / table).read_bytes()
    rows = list(csv.DictReader(io.StringIO(raw.decode('gb18030')), delimiter='\t'))
    groups = [dict(profession=int(row['ProfessionID']), id=int(row['BelongID']), name=row['BelongName']) for row in rows]
    mapped = dict(clientVersion='1.5.0.9976', sprites={}, layouts=[table],
            dynamicFrameSource='CraftManagePanelnew.UpdateParentStatus, statically decompiled; no Lua execution')
    for atlas_name, frames in [('Button2', [('group_title_hover', 22)]),
                              ('Button', [('group_open', 63), ('group_closed_hover', 68)])]:
        atlas_path = 'UI/Image/UItimate/UICommon/' + atlas_name + '.UITex'
        atlas = read_uitex(source / atlas_path)
        texture = Path(atlas_path).parent / atlas['texture']
        if not (source / texture).is_file():
            texture = texture.with_suffix('.dds')
        mapped['layouts'].append(atlas_path)
        for name, frame in frames:
            mapped['sprites']['craft/' + name] = dict(source=texture.as_posix(), rect=atlas['frames'][frame],
                    originalAtlas=atlas_path, originalFrame=frame)
    with tempfile.TemporaryDirectory(prefix='craft-groups-', dir=output.parent) as temp:
        small = Path(temp) / 'original.zip'
        build_pack(source, mapped, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as extra:
            manifest = PREFIX + 'ui/jx3_skin.json'
            catalog_path = PREFIX + 'ui/jx3_craft_professions.json'
            skin, added = json.loads(old.read(manifest)), json.loads(extra.read(manifest))
            assert not set(skin['sprites']) & set(added['sprites'])
            skin['sprites'].update(added['sprites'])
            catalog = json.loads(old.read(catalog_path))
            catalog.update(groups=groups, groupSource=table, groupSourceSha256=hashlib.sha256(raw).hexdigest())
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
            additions[PREFIX + 'ui/jx3_craft_group_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            replacements = {manifest: skin, catalog_path: catalog}
            with zipfile.ZipFile(output, 'x') as new:
                new.comment = old.comment
                for info in old.infolist():
                    data = json.dumps(replacements[info.filename], ensure_ascii=False, indent=2).encode() if info.filename in replacements else old.read(info.filename)
                    new.writestr(copy.copy(info), data)
                for name, data in additions.items():
                    new.writestr(name, data, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
            addedEntries=sorted(additions), groupCount=len(groups), groupSourceSha256=catalog['groupSourceSha256'],
            originalLuaExecuted=False, fullUiComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
