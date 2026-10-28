"""Add source backpack group aliases/text; preserve every original image/font byte."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import zipfile
from jx3_ui_formats import read_uitex
from map_jx3_presets import original_root_strings

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    strings = original_root_strings(files['ui/string/string.lua'], {'BAG1'}, string_encoding='gb18030')
    atlas_path = files['ui/image/uitimate/uicommon/button.uitex']
    atlas = read_uitex(atlas_path)
    originals = [files[name] for name in ['ui/config/default/bigbagpanel.ini', 'ui/config/default/bigbagpanel.lua', 'ui/string/string.lua']]
    originals.append(atlas_path)
    proof = dict(originalLuaExecuted=False, strings=strings,
                 arrowFrames=dict(open=63, open_hover=64, closed=67, closed_hover=68),
                 capacityFontScheme=213, itemFontScheme=15, viewportBottom=60,
                 sources=[dict(path=p.relative_to(source).as_posix(), bytes=p.stat().st_size,
                               sha256=hashlib.sha256(p.read_bytes()).hexdigest()) for p in originals])
    with zipfile.ZipFile(previous) as old:
        manifest = PREFIX + 'ui/jx3_skin.json'
        skin = json.loads(old.read(manifest))
        for key, value in strings['fields'].items():
            if key in skin['originalTexts'] and skin['originalTexts'][key] != value:
                raise ValueError('Conflicting original backpack string')
        skin['originalTexts'].update(strings['fields'])
        arrow = skin['sprites']['backpack/bag_arrow_open']
        if [arrow['u'], arrow['v'], arrow['width'], arrow['height']] != atlas['frames'][63]:
            raise ValueError('Original backpack arrow atlas changed')
        for state, frame in proof['arrowFrames'].items():
            x, y, width, height = atlas['frames'][frame]
            skin['sprites']['backpack/group_' + state] = dict(arrow, u=x, v=y, width=width, height=height)
        extra = PREFIX + 'ui/jx3_backpack_group_sources.json'
        if extra in old.namelist():
            raise ValueError('Backpack group provenance already exists')
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                data = json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == manifest else old.read(info.filename)
                new.writestr(copy.copy(info), data)
            new.writestr(extra, json.dumps(proof, ensure_ascii=False, indent=2).encode(), compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                installation='embedded-in-mod-jar', originalLuaExecuted=False, fullUiComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
