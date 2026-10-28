"""Preserve UISetting_BuffList controls, captions and literal desktop defaults; never execute Lua."""
import argparse
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from jx3_ui_formats import read_layout
from map_jx3_backpack import mapping
from read_jx3_headtop import literal_tables

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, output = Path(source), Path(output)
    if output.exists():
        raise FileExistsError(output)
    relative = 'UI/Config/Default/UISetting.ini'
    layout = read_layout(source / relative)
    def descendant(name, ancestor):
        visited = set()
        while name in layout and name not in visited:
            if name == ancestor:
                return True
            visited.add(name)
            name = layout[name].get('._Parent', '')
        return False
    sections = {name for name in layout if descendant(name, 'WndScroll_BuffList') or descendant(name, 'HI_BuffList')}
    mapped = mapping(source, relative, '1.5.0.9976', 'buff_settings')
    mapped['sprites'] = {key: value for key, value in mapped['sprites'].items() if value['originalSection'] in sections}
    unresolved = [row for row in mapped['unresolvedOptionalReferences'] if row['section'] in sections]
    if unresolved:
        raise ValueError(unresolved)
    lua = 'UI/Config/Default/UISetting_BuffList.lua'
    strings = ['UI/Scheme/Case/String.txt', 'UI/Scheme/Case/string_UISetting.txt']
    captions = {}
    for path in strings:
        for row in (source / path).read_bytes().decode('gb18030').splitlines()[1:]:
            cells = row.split('\t', 2)
            if len(cells) == 3:
                captions[cells[0]] = cells[2]
    labels = {name: captions.get(layout[name]['$Text'], layout[name]['$Text']) for name in sections
              if layout[name].get('._WndType') == 'Text' and '$Text' in layout[name]}
    mapped['layouts'] = sorted(set(mapped['layouts']) | {lua, *strings})
    definition = dict(format=1, tables=literal_tables(source / lua, ['checks', 'scrolls']), labels=labels,
                      sourceSha256=hashlib.sha256((source / lua).read_bytes()).hexdigest())
    with tempfile.TemporaryDirectory(prefix='jx3-buff-settings-', dir=output.parent) as temporary:
        mini = Path(temporary) / 'controls.zip'
        build_pack(source, mapped, mini)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(mini) as controls:
            names = set(old.namelist())
            skin_path = PREFIX + 'ui/jx3_skin.json'
            skin = json.loads(old.read(skin_path))
            added_skin = json.loads(controls.read(skin_path))
            if set(skin['sprites']) & set(added_skin['sprites']):
                raise ValueError('Buff settings already embedded')
            skin['sprites'].update(added_skin['sprites'])
            skin['layouts'].update(added_skin['layouts'])
            additions = {}
            for name in controls.namelist():
                if name == skin_path or name == 'pack.mcmeta':
                    continue
                if name in names:
                    if ('/source_layouts/' in name or '/textures/' in name) and old.read(name) != controls.read(name):
                        raise ValueError('Preserved original asset differs: ' + name)
                    continue
                additions[name] = controls.read(name)
            additions[PREFIX + 'ui/jx3_buff_settings.json'] = json.dumps(definition, ensure_ascii=False, indent=2).encode()
            additions[PREFIX + 'ui/jx3_buff_settings_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                for info in old.infolist():
                    new.writestr(info, json.dumps(skin, ensure_ascii=False, separators=(',', ':')).encode() if info.filename == skin_path else old.read(info.filename))
                for name, data in additions.items():
                    new.writestr(name, data, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                changedEntries=[skin_path], addedEntries=sorted(additions), sprites=len(mapped['sprites']), originalLuaExecuted=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
