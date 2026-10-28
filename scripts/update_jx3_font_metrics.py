"""Correct STB em normalization and native line metrics without replacing original fonts."""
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
    skin = 'assets/mirror_moon_engine/ui/jx3_skin.json'
    patches, verified = {}, set()
    with zipfile.ZipFile(previous) as old:
        definition = json.loads(old.read(skin))
        if set(definition['fontSchemes']) != set(schemes):
            raise ValueError('Original font scheme identities differ')
        for name, scheme in schemes.items():
            entry = definition['fontSchemes'][name]
            if any(entry[key] != scheme[key] for key in ('height', 'color', 'vertical')):
                raise ValueError('Original font size/color/orientation differs')
            path = 'assets/mirror_moon_engine/font/' + entry['face'].split(':')[1] + '.json'
            provider = json.loads(old.read(path))
            font = provider['providers'][0]
            raw_path = 'assets/mirror_moon_engine/font/' + font['file'].split(':')[1]
            if raw_path not in verified:
                if old.read(raw_path) != (Path(source) / scheme['source']).read_bytes():
                    raise ValueError('Original font bytes differ')
                verified.add(raw_path)
            font['size'] = scheme['providerSize']
            content = json.dumps(provider).encode('utf-8')
            if path in patches and patches[path] != content:
                raise ValueError('Shared font face has inconsistent metrics')
            patches[path] = content
            for key in ('lineHeight', 'ascent', 'baseline', 'verticalAdvance', 'columnWidth'):
                entry[key] = scheme[key]
        path = 'assets/mirror_moon_engine/font/' + definition['backpackFont'].split(':')[1] + '.json'
        provider = json.loads(old.read(path))
        if hashlib.sha256((Path(source)/schemes['0']['source']).read_bytes()).hexdigest() not in provider['providers'][0]['file']:
            raise ValueError('Default font is not the original scheme0 face')
        provider['providers'][0]['size'] = schemes['0']['providerSize']
        patches[path] = json.dumps(provider).encode('utf-8')
        patches[skin] = json.dumps(definition, ensure_ascii=False, indent=2).encode('utf-8')
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                new.writestr(info, patches.get(info.filename, old.read(info.filename)))
    return {'archive': str(output), 'bytes': output.stat().st_size,
            'sha256': hashlib.sha256(output.read_bytes()).hexdigest(),
            'changedEntries': sorted(patches), 'originalFontFilesPreserved': len(verified)}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('previous', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    print(json.dumps(update(args.source, args.previous, args.output), indent=2))
