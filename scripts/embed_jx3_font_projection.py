"""Preserve original ProjectionSize/ProjectionColor metadata; glyph pixels and atlases stay unchanged."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import zipfile
from jx3_ui_formats import read_layout
from map_jx3_fonts import font_colors


def embed(source, previous, output):
    source, output = Path(source), Path(output)
    if output.exists():
        raise FileExistsError(output)
    styles = read_layout(source / 'UI/Scheme/Elem/font.ini')
    colors = font_colors(source)
    path = 'assets/mirror_moon_engine/ui/jx3_skin.json'
    with zipfile.ZipFile(previous) as old:
        skin = json.loads(old.read(path))
        resolved = {}
        for name, style in styles.items():
            size = int(style.get('ProjectionSize', '0'))
            if size == 0:
                continue
            if not 1 <= size <= 4:
                raise ValueError('Original projection size exceeds the setter limit')
            color = colors[style['ProjectionColor'].casefold()]
            skin['fontSchemes'][name].update(projectionSize=size, projectionColor=color)
            resolved[name] = dict(size=size, color=style['ProjectionColor'])
        with zipfile.ZipFile(output, 'x') as new:
            new.comment = old.comment
            for info in old.infolist():
                new.writestr(copy.copy(info), json.dumps(skin, ensure_ascii=False, indent=2).encode() if info.filename == path else old.read(info.filename))
    return dict(archive=str(output), bytes=output.stat().st_size,
                sha256=hashlib.sha256(output.read_bytes()).hexdigest(), changedEntries=[path],
                projectedSchemes=resolved, originalFontArtLayoutBytesPreserved=True,
                nativeEvidence='build/ui-port/ui52-font-projection-findings.json', fullUiComplete=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
