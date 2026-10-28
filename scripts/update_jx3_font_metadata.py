"""Add verified font direction/geometry to an existing complete embedded archive."""
import argparse
import hashlib
import json
from pathlib import Path
import zipfile
from map_jx3_fonts import font_schemes


def update(source, previous, output):
    output = Path(output)
    if output.exists():
        raise FileExistsError(output)
    schemes = font_schemes(source)
    key = 'assets/mirror_moon_engine/ui/jx3_skin.json'
    with zipfile.ZipFile(previous) as old:
        definition = json.loads(old.read(key))
        if set(definition['fontSchemes']) != set(schemes):
            raise ValueError('Font scheme identities differ from the original source')
        for name, scheme in schemes.items():
            entry = definition['fontSchemes'][name]
            if entry['height'] != scheme['height'] or entry['color'] != scheme['color']:
                raise ValueError('Font scheme size/color differs from the original source')
            provider = json.loads(old.read('assets/mirror_moon_engine/font/' + entry['face'].split(':')[1] + '.json'))['providers'][0]
            raw = (Path(source) / scheme['source']).read_bytes()
            if old.read('assets/mirror_moon_engine/font/' + provider['file'].split(':')[1]) != raw:
                raise ValueError('Font face differs from the original source')
            entry.update(vertical=scheme['vertical'], verticalAdvance=scheme.get('verticalAdvance', 0),
                         columnWidth=scheme.get('columnWidth', 0))
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                new.writestr(info, json.dumps(definition, ensure_ascii=False, indent=2).encode('utf-8')
                             if info.filename == key else old.read(info.filename))
    return {'archive': str(output), 'bytes': output.stat().st_size,
            'sha256': hashlib.sha256(output.read_bytes()).hexdigest(),
            'verticalSchemes': sum(v['vertical'] for v in schemes.values()),
            'changedEntries': [key]}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('previous', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    print(json.dumps(update(args.source, args.previous, args.output), indent=2))
