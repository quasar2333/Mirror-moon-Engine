"""Embed original teaching windows, their original icons and the statically read guide catalog."""
import argparse
import copy
import csv
import io
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from map_jx3_backpack import mapping
from map_jx3_skill_guide import catalog, captions
from jx3_ui_formats import read_uitex

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, output = Path(source), Path(output)
    if output.exists():
        raise FileExistsError(output)
    files = {p.relative_to(source).as_posix().lower(): p for p in source.rglob('*') if p.is_file()}
    guides = catalog(source)
    if guides['missingSkillMetadata']:
        raise ValueError('Missing original guide skill metadata')
    mapped = dict(clientVersion='1.5.0.9976', sprites={}, layouts=[], layoutSources={})
    original_captions = captions(source)
    windows = [('SkillIntroduce', 'skill_guide'), ('MobileSkillIntroduce', 'skill_guide_mobile'),
               ('MessageBox/MessageBox', 'message_box')]
    for name, prefix in windows:
        relative = 'UI/Config/Default/' + name + '.ini'
        window = mapping(source, relative, '1.5.0.9976', prefix)
        if window['unresolvedOptionalReferences']:
            raise ValueError(window['unresolvedOptionalReferences'])
        mapped['sprites'].update(window['sprites']); mapped['layouts'] += window['layouts']
        mapped['layoutSources'][prefix] = relative
    mapped['layouts'] += ['UI/Config/Default/' + name + '.lua' for name in ['SkillIntroduce', 'MobileSkillIntroduce', 'MessageBox', 'NewSkillPanel']]
    mapped['layouts'] += [item['source'] for item in guides['originalSources']]
    mapped['layouts'] += [item['source'] for item in original_captions['captionTables']]
    mapped['layouts'].append(original_captions['literalSource']['source'])
    mapped['captions'] = original_captions
    mask = files['ui/image/uitimate/uimask/mapmask3.tga']
    mapped['sprites']['skill_guide/icon_mask'] = dict(source=mask.relative_to(source).as_posix(), rect=[0, 0, 44, 44])
    icons = {int(row['ID']): row for row in csv.DictReader(io.StringIO((source / 'UI/Scheme/Case/icon.txt').read_bytes().decode('gb18030')), delimiter='\t')}
    mapped['layouts'].append('UI/Scheme/Case/icon.txt')
    for identity in sorted({skill['iconId'] for skill in guides['skills'].values() if skill['iconId']}):
        row = icons[identity]
        logical = ('ui/Image/Icon/' + row['FileName']).replace('\\', '/')
        atlas_path = files[logical.lower()]
        atlas = read_uitex(atlas_path)
        pixels = (Path(logical).parent / atlas['texture']).as_posix()
        pixel_file = files.get(pixels.lower()) or files[str(Path(pixels).with_suffix('.dds')).lower()]
        mapped['sprites']['guide_icon/' + str(identity)] = dict(source=pixel_file.relative_to(source).as_posix(),
                rect=atlas['frames'][int(row['Frame'])], originalAtlas=logical, originalFrame=int(row['Frame']))
        mapped['layouts'].append(atlas_path.relative_to(source).as_posix())
    mapped['layouts'] = sorted(set(mapped['layouts']))
    with tempfile.TemporaryDirectory(prefix='jx3-guide-', dir=output.parent) as temporary:
        small = Path(temporary) / 'guide.zip'; build_pack(source, mapped, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as controls:
            path = PREFIX + 'ui/jx3_skin.json'
            skin, addition = json.loads(old.read(path)), json.loads(controls.read(path))
            for name in set(skin['sprites']) & set(addition['sprites']):
                if skin['sprites'][name] != addition['sprites'][name]:
                    raise ValueError('Conflicting teaching alias: ' + name)
            skin['sprites'].update(addition['sprites']); skin['layouts'].update(addition['layouts'])
            skin['originalTexts'].update(original_captions['fields'])
            skin['skillGuideCatalog'] = 'mirror_moon_engine:ui/jx3_skill_guide.json'
            additions = {}
            for name in controls.namelist():
                if name in [path, 'pack.mcmeta']:
                    continue
                raw = controls.read(name)
                if name in old.namelist():
                    if ('/source_layouts/' in name or '/textures/' in name) and old.read(name) != raw:
                        raise ValueError('Conflicting original guide bytes: ' + name)
                else:
                    additions[name] = raw
            additions[PREFIX + 'ui/jx3_skill_guide.json'] = json.dumps(guides, ensure_ascii=False, indent=2).encode()
            additions[PREFIX + 'ui/jx3_skill_guide_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                new.comment = old.comment
                for info in old.infolist():
                    new.writestr(copy.copy(info), json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == path else old.read(info.filename))
                for name, raw in additions.items():
                    new.writestr(name, raw, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                addedEntries=sorted(additions), lessons=len(guides['lessons']),
                recommendations=len(guides['recommendations']), skills=len(guides['skills']),
                icons=sum(name.startswith('guide_icon/') for name in mapped['sprites']),
                originalLuaExecuted=False, fullUiComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
