"""Preserve the embedded original pack and add the original single/mixed confirmation labels."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import zipfile
from map_jx3_presets import original_root_strings

PREFIX = 'assets/mirror_moon_engine/'
KEYS = {'NEW_SKILL_SELECT_TALENT', 'NEW_SKILL_SELECT_TALENT_NO_COST',
        'NEW_MIX_SKILL_SELECT_TALENT', 'NEW_MIX_SKILL_SELECT_TALENT_NO_COST'}


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    labels = original_root_strings(source / 'UI/String/String.lua', KEYS, string_encoding='gb18030')
    manifest = PREFIX + 'ui/jx3_skin.json'
    extra = PREFIX + 'ui/jx3_talent_choice_sources.json'
    raw = (source / labels['source']).read_bytes()
    with zipfile.ZipFile(previous) as old:
        if old.read(PREFIX + 'ui/source_layouts/' + hashlib.sha256(raw).hexdigest() + '.lua') != raw:
            raise ValueError('Original choice string source changed')
        if extra in old.namelist():
            raise ValueError('Choice source provenance already exists')
        skin = json.loads(old.read(manifest))
        for key, value in labels['fields'].items():
            if key in skin['originalTexts'] and skin['originalTexts'][key] != value:
                raise ValueError('Conflicting original choice label')
        skin['originalTexts'].update(labels['fields'])
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                new.writestr(copy.copy(info), json.dumps(skin, ensure_ascii=False, indent=2).encode()
                             if info.filename == manifest else old.read(info.filename))
            new.writestr(extra, json.dumps(labels, ensure_ascii=False, indent=2).encode(), compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                installation='embedded-in-mod-jar', originalLuaExecuted=False, fullUiComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
