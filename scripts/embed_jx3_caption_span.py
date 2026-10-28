"""Preserve original caption settings and add the source Span label to the embedded UI."""
import argparse
import hashlib
import json
from pathlib import Path
import zipfile
from jx3_ui_formats import read_layout

PREFIX = 'assets/mirror_moon_engine/'
CAPTIONS = ['data/public/caption.ini', 'data/public/caption_ui.ini', 'data/public/captionTextureSlot.ini']


def embed(source, previous, output):
    source, output = Path(source), Path(output)
    if output.exists():
        raise FileExistsError(output)
    labels = {}
    for relative in ['UI/Scheme/Case/String.txt', 'UI/Scheme/Case/string_UISetting.txt']:
        for line in (source/relative).read_bytes().decode('gb18030').splitlines()[1:]:
            row = line.split('\t', 2)
            if len(row) == 3:
                labels[row[0]] = row[2]
    key = read_layout(source/'UI/Config/Default/UISetting.ini')['Text_SpanT']['$Text']
    additions, sources = {}, []
    for relative in CAPTIONS:
        raw = (source/relative).read_bytes()
        digest = hashlib.sha256(raw).hexdigest()
        entry = PREFIX+'ui/source_layouts/'+digest+'.ini'
        additions[entry] = raw
        sources.append(dict(path=relative, bytes=len(raw), sha256=digest, entry=entry))
    additions[PREFIX+'ui/jx3_caption_sources.json'] = json.dumps(
        dict(format=1, sources=sources, originalGameStarted=False, originalLuaExecuted=False,
             scope='Span name-text spacing only; full native distance/fade/HP style remains pending'),
        ensure_ascii=False, indent=2).encode()
    head_path = PREFIX+'ui/jx3_headtop.json'
    with zipfile.ZipFile(previous) as old:
        head = json.loads(old.read(head_path))
        head['labels']['Text_SpanT'] = labels[key]
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                new.writestr(info, json.dumps(head, ensure_ascii=False, indent=2).encode()
                             if info.filename == head_path else old.read(info.filename))
            for entry, raw in additions.items():
                if entry in old.namelist():
                    if old.read(entry) != raw:
                        raise ValueError('Conflicting original caption bytes')
                    continue
                new.writestr(entry, raw, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size,
                sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                changedEntries=[head_path], addedEntries=sorted(additions),
                sources=sources, originalLuaExecuted=False, fullGoalComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
