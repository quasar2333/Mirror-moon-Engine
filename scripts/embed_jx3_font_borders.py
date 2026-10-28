"""Bind original BorderSize/BorderColor schemes to real FreeType outline atlases."""
import argparse
import hashlib
import json
from pathlib import Path
import zipfile
from jx3_ui_formats import read_layout
from map_jx3_fonts import font_colors, font_schemes


def embed(source, previous, output):
    source, output = Path(source), Path(output)
    if output.exists():
        raise FileExistsError(output)
    styles = read_layout(source/'UI/Scheme/Elem/font.ini')
    colors, schemes = font_colors(source), font_schemes(source)
    skin = 'assets/mirror_moon_engine/ui/jx3_skin.json'
    native = 'assets/mirror_moon_engine/ui/jx3_native_fonts.json'
    additions, resolved = {}, {}
    with zipfile.ZipFile(previous) as old:
        definition = json.loads(old.read(skin))
        manifest = json.loads(old.read(native))
        for name, scheme in schemes.items():
            radius = int(styles[name].get('BorderSize', '0'))
            if radius == 0:
                continue
            if not 1 <= radius <= 4:
                raise ValueError('Original font border exceeds the source setter limit')
            entry = definition['fontSchemes'][name]
            provider_path = 'assets/mirror_moon_engine/font/'+entry['face'].split(':')[1]+'.json'
            provider = json.loads(old.read(provider_path))
            body = provider['providers'][0]
            raw = (source/scheme['source']).read_bytes()
            digest = hashlib.sha256(raw).hexdigest()
            file = 'mirror_moon_engine:'+digest+'.ttf'
            if body['file'] != file or old.read('assets/mirror_moon_engine/font/'+digest+'.ttf') != raw:
                raise ValueError('Outline would use a different original font')
            face = entry['face'].split(':')[1]+'_border'+str(radius)
            alias = 'mirror_moon_engine:'+face+'.ttf'
            descriptor = dict(manifest['faces'][file], source=file, border=radius)
            if alias in manifest['faces'] and manifest['faces'][alias] != descriptor:
                raise ValueError('Conflicting original outline descriptor')
            manifest['faces'][alias] = descriptor
            body['file'] = alias
            content = json.dumps(provider, ensure_ascii=False).encode()
            target = 'assets/mirror_moon_engine/font/'+face+'.json'
            if target in additions and additions[target] != content:
                raise ValueError('Conflicting original outline provider')
            additions[target] = content
            entry.update(borderFace='mirror_moon_engine:'+face, borderSize=radius,
                         borderColor=colors[styles[name]['BorderColor'].casefold()])
            resolved[name] = dict(radius=radius, color=styles[name]['BorderColor'], source=scheme['source'])
        patches = {skin: json.dumps(definition, ensure_ascii=False, indent=2).encode(),
                   native: json.dumps(manifest, indent=2).encode()}
        if set(additions) & set(old.namelist()):
            raise ValueError('Outline providers already exist')
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                new.writestr(info, patches.get(info.filename, old.read(info.filename)))
            for name, content in additions.items():
                new.writestr(name, content, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size,
                sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                changedEntries=sorted(patches), addedEntries=sorted(additions),
                schemes=resolved, originalFontArtLayoutBytesPreserved=True,
                projectionImplemented=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
