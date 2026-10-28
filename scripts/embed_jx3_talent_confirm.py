"""Add the original one-click talent confirmation text without changing existing UI resources."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import zipfile
from map_jx3_presets import original_root_strings

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    source, previous, output = Path(source), Path(previous), Path(output)
    labels = original_root_strings(source / 'UI/String/String.lua',
            {'SKILL_TEACH_CONFIRM_QIXUE', 'SKILL_RECIPE_TEACH_CONFIRM_QIXUE'}, string_encoding='gb18030')
    with zipfile.ZipFile(previous) as old:
        manifest = PREFIX + 'ui/jx3_skin.json'
        skin = json.loads(old.read(manifest))
        original = (source / labels['source']).read_bytes()
        path = PREFIX + 'ui/source_layouts/' + hashlib.sha256(original).hexdigest() + '.lua'
        if old.read(path) != original:
            raise ValueError('Original confirmation string source changed')
        for key, value in labels['fields'].items():
            if key in skin['originalTexts'] and skin['originalTexts'][key] != value:
                raise ValueError('Conflicting original talent confirmation')
        skin['originalTexts'].update(labels['fields'])
        extra = PREFIX + 'ui/jx3_talent_confirm_sources.json'
        if extra in old.namelist():
            raise ValueError('Talent confirmation provenance already exists')
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                new.writestr(copy.copy(info), json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == manifest else old.read(info.filename))
            new.writestr(extra, json.dumps(labels, ensure_ascii=False, indent=2).encode(), compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                installation='embedded-in-mod-jar', originalLuaExecuted=False, fullUiComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
