"""Correct the chat search atlas binding using the shipped magnifier frames.

The 9976 INI selects tab background frames 4..6. The supplied live-game reference
shows a magnifier. Frames 0..3 in the same original ChatPanel atlas supply its
normal/hover/selected/disabled artwork; no texture pixels are synthesized.
"""
import hashlib
import json
from pathlib import Path
import zipfile
from jx3_ui_formats import read_uitex

def repair(root, archive, output):
    atlas = read_uitex(root / 'UI/Image/UItimate/UICommon/ChatPanel.UITex')
    frames = {'': 0, '_normal': 0, '_hover': 1, '_checked': 2,
              '_checked_hover': 1, '_disabled': 3}
    changes = {}
    with zipfile.ZipFile(archive) as source, zipfile.ZipFile(output, 'w') as target:
        name = 'assets/mirror_moon_engine/ui/jx3_skin.json'
        skin = json.loads(source.read(name))
        for prefix in ['chat', 'chat_recent']:
            for state, index in frames.items():
                key = prefix + '/checkbox_search' + state
                if key not in skin['sprites']:
                    continue
                sprite = skin['sprites'][key]
                changes[key] = {'before': [sprite[n] for n in ['u', 'v', 'width', 'height']], 'originalFrame': index}
                for field, value in zip(['u', 'v', 'width', 'height'], atlas['frames'][index]):
                    sprite[field] = value
                changes[key]['after'] = atlas['frames'][index]
        for entry in source.infolist():
            target.writestr(entry, json.dumps(skin, ensure_ascii=False, indent=2).encode() if entry.filename == name else source.read(entry))
    return changes

if __name__ == '__main__':
    import argparse
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--archive', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    changes = repair(args.source, args.archive, args.output)
    print(json.dumps({'output': str(args.output), 'sha256': hashlib.sha256(args.output.read_bytes()).hexdigest(), 'bytes': args.output.stat().st_size, 'changes': changes}, indent=2))
