"""Embed the original 9976 manufacturing window; source Lua is data, never executed."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from PIL import Image
from import_jx3_ui import build_pack
from map_jx3_backpack import mapping

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    if output.exists():
        raise FileExistsError(output)
    layout = 'UI/Config/Default/CraftManagePanelnew.ini'
    mapped = mapping(source, layout, '1.5.0.9976', 'craft')
    # FromTextureFile reads an entire image, not a UITex frame. The current
    # original package stores this logical TGA as DDS, independently of atlases.
    direct = {'Image_C_theme', 'Image_theme'}
    unresolved = [r for r in mapped['unresolvedOptionalReferences'] if r['section'] not in direct]
    if unresolved:
        raise ValueError(unresolved)
    texture = source / 'UI/Image/UICommon/pengren.dds'
    with Image.open(texture) as image:
        size = image.size
    for section in direct:
        mapped['sprites']['craft/' + section.lower()] = dict(source=texture.relative_to(source).as_posix(),
                rect=[0, 0, *size], originalSection=section, originalLogicalTexture='ui/Image/UICommon/pengren.tga')
    mapped['layoutSources'] = {'craft': layout}
    mapped['layouts'] += ['UI/Config/Default/CraftManagePanelnew.lua']
    mapped['unresolvedOptionalReferences'] = []
    with tempfile.TemporaryDirectory(prefix='craft-', dir=output.parent) as temporary:
        small = Path(temporary) / 'controls.zip'
        build_pack(source, mapped, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as controls:
            path = PREFIX + 'ui/jx3_skin.json'
            skin, addition = json.loads(old.read(path)), json.loads(controls.read(path))
            assert not set(skin['sprites']) & set(addition['sprites'])
            skin['sprites'].update(addition['sprites']); skin['layouts'].update(addition['layouts'])
            atlas_path = 'assets/minecraft/atlases/blocks.json'
            atlas = json.loads(old.read(atlas_path))
            recipe_texture = skin['sprites']['recipe_icon/245']['texture']
            source_row = {'type': 'minecraft:single', 'resource': recipe_texture.removesuffix('.png').replace(':textures/', ':')}
            if source_row not in atlas['sources']:
                atlas['sources'].append(source_row)
            additions = {}
            for name in controls.namelist():
                if name in [path, 'pack.mcmeta']:
                    continue
                raw = controls.read(name)
                if name in old.namelist():
                    if ('/textures/' in name or '/source_layouts/' in name) and old.read(name) != raw:
                        raise ValueError('Original asset conflict: ' + name)
                else:
                    additions[name] = raw
            additions[PREFIX + 'ui/jx3_crafting_sources.json'] = json.dumps(mapped, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as new:
                new.comment = old.comment
                for info in old.infolist():
                    raw = json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == path else \
                            json.dumps(atlas, indent=2).encode() if info.filename == atlas_path else old.read(info.filename)
                    new.writestr(copy.copy(info), raw)
                for name, raw in additions.items():
                    new.writestr(name, raw, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                addedEntries=sorted(additions), sprites=len(mapped['sprites']), originalLuaExecuted=False,
                layout=layout, layoutSha256=mapped['layoutSha256'], fullUiComplete=False,
                adaptation='Minecraft workstation recipes and item requirements, original manufacturing frame; default original cooking illustration retained, profession-specific art dispatch not implemented.')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
