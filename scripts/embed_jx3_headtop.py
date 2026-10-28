"""Preserve original head-top controls, text and literal Lua settings without execution."""
import argparse
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from jx3_ui_formats import read_layout
from map_jx3_backpack import mapping
from map_jx3_fonts import font_geometry
from read_jx3_headtop import tables

PREFIX = 'assets/mirror_moon_engine/'
LABELS = ('Text_HeadTop', 'Text_CaptionTitle', 'Text_Size', 'Text_B',
          'Text_CaptionTitle3', 'Text_PHHeightT', 'Text_PHWidthT', 'Text_ph', 'Text_PHPercent')


def embed(source, previous, output):
    source, output = Path(source), Path(output)
    if output.exists():
        raise FileExistsError(output)
    relative = 'UI/Config/Default/UISetting.ini'
    layout = read_layout(source/relative)
    def descendant(name, ancestor):
        seen = set()
        while name in layout and name not in seen:
            if name == ancestor:
                return True
            seen.add(name)
            name = layout[name].get('._Parent', '')
        return False
    mapped = mapping(source, relative, '1.5.0.9976', 'headtop')
    sections = {name for name in layout if descendant(name, 'WndContainer_HeadTop') or descendant(name, 'HI_HeadTop')}
    mapped['sprites'] = {key: value for key, value in mapped['sprites'].items() if value['originalSection'] in sections}
    unresolved = [item for item in mapped['unresolvedOptionalReferences'] if item['section'] in sections]
    if unresolved:
        raise ValueError(unresolved)
    lua = 'UI/Config/Default/UISetting_HeadTop.lua'
    strings = ['UI/Scheme/Case/String.txt', 'UI/Scheme/Case/string_UISetting.txt']
    captions = {}
    for relative_strings in strings:
        for row in (source/relative_strings).read_bytes().decode('gb18030').splitlines()[1:]:
            cells = row.split('\t', 2)
            if len(cells) == 3:
                captions[cells[0]] = cells[2]
    labels = {section: captions[layout[section]['$Text']] for section in LABELS}
    mapped['layouts'] = sorted(set(mapped['layouts']) | {lua, *strings, 'UI/Config/Default/UISetting.lua'})
    raw_font = (source/'UI/Font/fzht_GBK.ttf').read_bytes()
    font_hash = hashlib.sha256(raw_font).hexdigest()
    font = dict(font_geometry(source/'UI/Font/fzht_GBK.ttf'), sha256=font_hash,
                file='mirror_moon_engine:'+font_hash+'.ttf')
    definition = dict(format=1, tables=tables(source/lua), labels=labels, font=font)
    with tempfile.TemporaryDirectory(prefix='jx3-headtop-', dir=output.parent) as temporary:
        small = Path(temporary)/'controls.zip'
        build_pack(source, mapped, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as controls:
            if old.read(PREFIX+'font/'+font_hash+'.ttf') != raw_font:
                raise ValueError('Original caption font differs from the embedded font')
            skin_path = PREFIX+'ui/jx3_skin.json'
            skin = json.loads(old.read(skin_path))
            addition_skin = json.loads(controls.read(skin_path))
            if set(skin['sprites']) & set(addition_skin['sprites']):
                raise ValueError('Head-top aliases already exist')
            skin['sprites'].update(addition_skin['sprites'])
            additions = {}
            for name in controls.namelist():
                if name == skin_path or name == 'pack.mcmeta':
                    continue
                if name in old.namelist():
                    # Generic import provenance belongs to its parent archive.
                    if '/source_layouts/' in name or '/textures/' in name:
                        if old.read(name) != controls.read(name):
                            raise ValueError('Conflicting preserved original asset')
                    continue
                additions[name] = controls.read(name)
            additions[PREFIX+'ui/jx3_headtop.json'] = json.dumps(definition, ensure_ascii=False, indent=2).encode()
            additions[PREFIX+'ui/jx3_headtop_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                new.comment = old.comment
                for info in old.infolist():
                    new.writestr(info, json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == skin_path else old.read(info.filename))
                for name, content in additions.items():
                    new.writestr(name, content, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size,
                sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                changedEntries=[skin_path], addedEntries=sorted(additions), sprites=len(mapped['sprites']),
                controlsConnected=['Scroll_Size', 'Scroll_Boder', 'Scroll_PHHeight', 'Scroll_PHWidth', 'Scroll_PH', 'CheckBox_PHPercent'],
                originalLuaExecuted=False, fullHeadTopSettingsComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
