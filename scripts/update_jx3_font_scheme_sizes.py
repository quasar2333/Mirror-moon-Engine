"""Use the FontID's loaded face size instead of the unused legacy scheme Size."""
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
    changed, additions = [], {}
    with zipfile.ZipFile(previous) as old:
        definition = json.loads(old.read(skin))
        if set(definition['fontSchemes']) != set(schemes):
            raise ValueError('Original font scheme identities differ')
        for name, scheme in schemes.items():
            entry = definition['fontSchemes'][name]
            original = dict(entry)
            font_hash = hashlib.sha256((Path(source) / scheme['source']).read_bytes()).hexdigest()
            raw_path = 'assets/mirror_moon_engine/font/' + font_hash + '.ttf'
            if old.read(raw_path) != (Path(source) / scheme['source']).read_bytes():
                raise ValueError('Original font bytes differ')
            provider_path = 'assets/mirror_moon_engine/font/' + entry['face'].split(':')[1] + '.json'
            provider = json.loads(old.read(provider_path))
            if provider['providers'][0]['file'] != 'mirror_moon_engine:' + font_hash + '.ttf':
                raise ValueError('FontID face differs from the imported font')
            face = 'jx3_' + font_hash[:16] + '_' + str(scheme['height']).replace('.', '_')
            target_path = 'assets/mirror_moon_engine/font/' + face + '.json'
            provider['providers'][0]['size'] = scheme['providerSize']
            if target_path in old.namelist():
                if json.loads(old.read(target_path)) != provider:
                    raise ValueError('Existing face has different provider parameters')
            else:
                content = json.dumps(provider).encode('utf-8')
                if target_path in additions and additions[target_path] != content:
                    raise ValueError('Conflicting FontID provider')
                additions[target_path] = content
            entry['face'] = 'mirror_moon_engine:' + face
            for key in ('height', 'color', 'vertical', 'lineHeight', 'ascent', 'baseline',
                        'verticalAdvance', 'columnWidth'):
                entry[key] = scheme[key]
            if entry != original:
                changed.append(name)
        patches = {skin: json.dumps(definition, ensure_ascii=False, indent=2).encode('utf-8')}
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                new.writestr(info, patches.get(info.filename, old.read(info.filename)))
            for name, content in additions.items():
                new.writestr(name, content, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size,
                sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                changedEntries=sorted(patches), addedEntries=sorted(additions),
                correctedSchemes=changed, originalFontFilesPreserved=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('previous', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    print(json.dumps(update(args.source, args.previous, args.output), indent=2))
