"""Embed original BigBagPanel maximize/restore frames without changing image/font bytes."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import zipfile
from jx3_ui_formats import read_uitex

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    path = source / 'UI/Image/UICommon/ExteriorBox3.UITex'
    atlas = read_uitex(path)
    arrows = read_uitex(source / 'UI/Image/UItimate/UICommon/Button.UITex')
    states = ['normal', 'hover', 'pressed', 'disabled']
    proof = dict(originalLuaExecuted=False, normalGroups=list(range(28, 32)), restoreGroups=list(range(32, 36)),
                 normalFrames=[34, 35, 36, 37], restoreFrames=[39, 40, 41, 42],
                 runtimePosition=['width-66', 15], originalSize=[22, 22],
                 groupAnimations=atlas['animationGroups'][28:36],
                 sourceSha256=hashlib.sha256(path.read_bytes()).hexdigest(),
                 minimumNormalWidth=594, minimumCompactWidth=575, maximumWidth=1124, minimumHeight=624,
                 verticalAndHorizontalStep=22, perfectWidthStep=45, minimumAspectRatio=.618,
                 normalFoldedMaxFirstExpands=True, foldLevelLatch=30)
    manifest = PREFIX + 'ui/jx3_skin.json'
    extra = PREFIX + 'ui/jx3_backpack_max_sources.json'
    with zipfile.ZipFile(previous) as old:
        skin = json.loads(old.read(manifest))
        base = skin['sprites']['backpack/btn_max_normal']
        for prefix, frames in [('max', proof['normalFrames']), ('restore', proof['restoreFrames'])]:
            for state, frame in zip(states, frames):
                x, y, width, height = atlas['frames'][frame]
                skin['sprites']['backpack/btn_' + prefix + '_' + state] = dict(base, u=x, v=y, width=width, height=height)
        arrow = skin['sprites']['backpack/group_closed']
        for state, frame in [('unavailable', 66), ('unavailable_hover', 67)]:
            x, y, width, height = arrows['frames'][frame]
            skin['sprites']['backpack/group_' + state] = dict(arrow, u=x, v=y, width=width, height=height)
        if extra in old.namelist():
            raise ValueError('Backpack max provenance already exists')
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
