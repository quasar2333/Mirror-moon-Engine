"""Replace the generic progress layout with the original OTActionBar and its template table."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from map_jx3_backpack import mapping
from jx3_ui_formats import read_layout, read_uitex

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, output = Path(source), Path(output)
    if output.exists():
        raise FileExistsError(output)
    relative = 'UI/Config/Default/OTActionBar.ini'
    table = 'UI/Scheme/Case/skill_ot_action.tab'
    mapped = mapping(source, relative, '1.5.0.9976', 'cast')
    if mapped['unresolvedOptionalReferences']:
        raise ValueError(mapped['unresolvedOptionalReferences'])
    mapped['layoutSources'] = {'cast': relative}
    mapped['layouts'] += ['UI/Config/Default/OTActionBar.lua', table]
    layout = read_layout(source / relative)
    files = {p.relative_to(source).as_posix().lower(): p for p in source.rglob('*') if p.is_file()}
    mapped['animations'] = {}
    for name, item in layout.items():
        if item.get('._WndType') != 'Animate':
            continue
        atlas_path = item['Image'].replace('\\', '/')
        atlas = read_uitex(files[atlas_path.lower()])
        pixels = (Path(atlas_path).parent / atlas['texture']).as_posix()
        pixel_file = files.get(pixels.lower()) or files[str(Path(pixels).with_suffix('.dds')).lower()]
        timeline = []
        alias = 'cast/' + name.lower()
        for index, frame in enumerate(atlas['animationGroups'][int(item['Group'])]):
            key = alias + '_' + str(index)
            mapped['sprites'][key] = dict(source=pixel_file.relative_to(source).as_posix(),
                    rect=atlas['frames'][frame['frame']], originalAtlas=atlas_path,
                    originalFrame=frame['frame'], originalSection=name)
            timeline.append(dict(sprite=key, durationMillis=frame['duration']))
        mapped['animations'][alias] = {'frames': timeline}
    with tempfile.TemporaryDirectory(prefix='jx3-cast-', dir=output.parent) as temporary:
        small = Path(temporary) / 'controls.zip'
        build_pack(source, mapped, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as controls:
            path = PREFIX + 'ui/jx3_skin.json'
            skin = json.loads(old.read(path))
            addition = json.loads(controls.read(path))
            old_layout = skin['layouts']['cast']
            skin['sprites'].update(addition['sprites'])
            skin['animations'].update(addition['animations'])
            skin['layouts']['cast'] = addition['layouts']['cast']
            skin['castStylesTable'] = 'mirror_moon_engine:ui/source_layouts/' + hashlib.sha256((source / table).read_bytes()).hexdigest() + '.tab'
            additions = {}
            for name in controls.namelist():
                if name in [path, 'pack.mcmeta']:
                    continue
                raw = controls.read(name)
                if name in old.namelist():
                    if ('/source_layouts/' in name or '/textures/' in name) and old.read(name) != raw:
                        raise ValueError('Conflicting original bytes: ' + name)
                else:
                    additions[name] = raw
            additions[PREFIX + 'ui/jx3_castbar_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                new.comment = old.comment
                for info in old.infolist():
                    new.writestr(copy.copy(info), json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == path else old.read(info.filename))
                for name, raw in additions.items():
                    new.writestr(name, raw, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size,
                sha256=hashlib.sha256(output.read_bytes()).hexdigest(), previousCastLayout=old_layout,
                changedEntries=[path], addedEntries=sorted(additions),
                sprites=len(mapped['sprites']), animations=len(mapped['animations']),
                originalLuaExecuted=False, projectionImplemented=False, fullUiComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
