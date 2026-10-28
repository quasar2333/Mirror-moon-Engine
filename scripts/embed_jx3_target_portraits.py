"""Alias original NPC fallback portraits while preserving all existing image/font bytes."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import zipfile
from jx3_ui_formats import read_layout, read_uitex

PREFIX = 'assets/mirror_moon_engine/'
FRAMES = {'NPC_HUMANOID': 47, 'NPC_BEAST': 50, 'NPC_MECHANICAL': 52, 'NPC_UNDEAD': 54,
          'NPC_GHOST': 67, 'NPC_PLANT': 69, 'NPC_LEGENDARY': 60, 'NPC_CRITTER': 65,
          'NPC_OTHER': 47, 'NPC_FELLOW_PET': 47}


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    atlas = read_uitex(source / 'UI/Image/TargetPanel/Target.UITex')
    layout = read_layout(source / 'UI/Config/Default/Target12.ini')
    files = ['UI/Image/TargetPanel/Target.UITex', 'UI/Config/Default/Target12.ini',
             'UI/Config/Default/Target.lua', 'UI/Script/force.lua']
    proof = {'clientVersion': '1.5.0.9976', 'originalLuaExecuted': False,
             'speciesFrames': FRAMES, 'unknownSpeciesFrame': 64, 'missingNpcFrame': 47,
             'enemyOverride': {'onlyWhenFrame': 47, 'frame': 57},
             'control': layout['Image_Target'], 'alternatePortraitControl': layout['Image_NewTarget'],
             'sourceChildOrder': ['Image_Target', 'Image_NewTarget', 'Image_Health', 'Image_Mana', 'Handle_Name'],
             'sources': [{'path': name, 'sha256': hashlib.sha256((source / name).read_bytes()).hexdigest()} for name in files]}
    manifest = PREFIX + 'ui/jx3_skin.json'
    extra = PREFIX + 'ui/jx3_target_portrait_sources.json'
    with zipfile.ZipFile(previous) as old:
        skin = json.loads(old.read(manifest))
        base = skin['sprites']['target/image_tarbgl']
        if [base['textureWidth'], base['textureHeight']] != [atlas['width'], atlas['height']]:
            raise ValueError('Existing Target atlas does not match original UITex')
        for frame in sorted(set(FRAMES.values()) | {57, 64}):
            x, y, width, height = atlas['frames'][frame]
            skin['sprites']['target/portrait/npc_' + str(frame)] = dict(base, u=x, v=y, width=width, height=height)
        if extra in old.namelist():
            raise ValueError('Target portrait provenance already exists')
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                data = json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == manifest else old.read(info.filename)
                new.writestr(copy.copy(info), data)
            new.writestr(extra, json.dumps(proof, ensure_ascii=False, indent=2).encode(), compress_type=zipfile.ZIP_DEFLATED)
    return {'format': 1, 'archive': str(output), 'sha256': hashlib.sha256(output.read_bytes()).hexdigest(),
            'bytes': output.stat().st_size, 'clientVersion': '1.5.0.9976',
            'installation': 'embedded-in-mod-jar', 'containsOriginalFileBytes': True}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('source', 'previous', 'output'):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), indent=2))
