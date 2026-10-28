"""Embed original bank group strings and frame aliases without repainting any pixels."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import zipfile
from jx3_ui_formats import read_layout, read_uitex
from map_jx3_presets import original_root_strings

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    layout_path = files['ui/config/default/bigbankpanel.ini']
    layout = read_layout(layout_path)
    strings = original_root_strings(files['ui/string/string.lua'], {'BANK_FIXED', 'BIG_BANK'}, string_encoding='gb18030')
    atlas_path = files['ui/image/uitimate/uicommon/button.uitex']
    atlas = read_uitex(atlas_path)
    sources = [layout_path, files['ui/config/default/bigbankpanel.lua'], files['ui/string/string.lua'], atlas_path]
    proof = dict(originalLuaExecuted=False, strings=strings, arrowFrames=dict(open=63, open_hover=64, closed=67, closed_hover=68),
                 sources=[dict(path=p.relative_to(source).as_posix(), bytes=p.stat().st_size,
                               sha256=hashlib.sha256(p.read_bytes()).hexdigest()) for p in sources])
    with zipfile.ZipFile(previous) as old:
        manifest = PREFIX + 'ui/jx3_skin.json'
        skin = json.loads(old.read(manifest))
        for key, value in strings['fields'].items():
            if key in skin['originalTexts'] and skin['originalTexts'][key] != value:
                raise ValueError('Conflicting original bank string')
        skin['originalTexts'].update(strings['fields'])
        arrow = skin['sprites']['bank/image_check1']
        if [arrow['u'], arrow['v'], arrow['width'], arrow['height']] != atlas['frames'][67]:
            raise ValueError('Original bank arrow atlas identity changed')
        for name, frame in proof['arrowFrames'].items():
            x, y, width, height = atlas['frames'][frame]
            skin['sprites']['bank/group_' + name] = dict(arrow, u=x, v=y, width=width, height=height)
        if layout['Image_Bg_Compact1']['Frame'] != layout['Image_Bg']['Frame']:
            raise ValueError('Compact bank cell must reuse the verified original frame')
        skin['sprites']['bank/image_bg_compact1'] = copy.deepcopy(skin['sprites']['bank/image_bg'])
        extra = PREFIX + 'ui/jx3_bank_group_sources.json'
        if extra in old.namelist():
            raise ValueError('Bank group provenance already exists')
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
