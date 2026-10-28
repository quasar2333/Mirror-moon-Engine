"""Embed the original recipe confirmation, book icon and captions; never execute client Lua."""
import argparse
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from map_jx3_backpack import mapping
from map_jx3_presets import original_root_strings
from jx3_ui_formats import read_layout, read_uitex

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, output = Path(source), Path(output)
    if output.exists():
        raise FileExistsError(output)
    relative = 'UI/Config/Default/RecipeOpenSure.ini'
    layout = read_layout(source / relative)
    mapped = mapping(source, relative, '1.5.0.9976', 'recipe_open')
    for unresolved in mapped['unresolvedOptionalReferences']:
        if layout[unresolved['section']].get('LockShowAndHide') != '1':
            raise ValueError(unresolved)
    mapped['layoutSources'] = {'recipe_open': relative}
    mapped['layouts'] += ['UI/Config/Default/RecipeOpenSure.lua', 'UI/Config/Default/NewSkillPanel.lua', 'UI/String/String.lua']
    captions = original_root_strings(source / 'UI/String/String.lua',
            {'NEW_SKILL_RECIPE_OPEN', 'NEW_SKILL_RECIPE_OPEN_TIP', 'NEW_SKILL_RECIPE_OPEN_CURRENT_EXAMPRINT'}, string_encoding='gb18030')
    mapped['captions'] = {'fields': captions['fields']}
    atlas = 'UI/Image/Icon/System/BookAndLetter/recipebook04.UITex'
    mapped['layouts'].append(atlas)
    mapped['sprites']['recipe_icon/245'] = dict(source='UI/Image/Icon/System/BookAndLetter/recipebook04.dds',
            rect=read_uitex(source / atlas)['frames'][0], originalAtlas=atlas, originalFrame=0)
    with tempfile.TemporaryDirectory(prefix='jx3-recipes-', dir=output.parent) as directory:
        mini = Path(directory) / 'controls.zip'
        build_pack(source, mapped, mini)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(mini) as controls:
            names = set(old.namelist())
            skin_path = PREFIX + 'ui/jx3_skin.json'
            skin = json.loads(old.read(skin_path))
            additions_skin = json.loads(controls.read(skin_path))
            skin['sprites'].update(additions_skin['sprites'])
            skin['layouts'].update(additions_skin['layouts'])
            skin.setdefault('originalTexts', {}).update(captions['fields'])
            additions = {}
            for name in controls.namelist():
                if name in (skin_path, 'pack.mcmeta'):
                    continue
                if name in names:
                    if ('/source_layouts/' in name or '/textures/' in name) and old.read(name) != controls.read(name):
                        raise ValueError('Original bytes changed: ' + name)
                else:
                    additions[name] = controls.read(name)
            additions[PREFIX + 'ui/jx3_recipe_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                for info in old.infolist():
                    new.writestr(info, json.dumps(skin, ensure_ascii=False, separators=(',', ':')).encode() if info.filename == skin_path else old.read(info.filename))
                for name, data in additions.items():
                    new.writestr(name, data, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                addedEntries=sorted(additions), sprites=len(mapped['sprites']), originalLuaExecuted=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
