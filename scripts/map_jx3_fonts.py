"""Resolve original font.ini schemes at the adapter's half-size design canvas."""
from pathlib import Path
import math
import struct
from jx3_ui_formats import read_layout


def font_schemes(root):
    root = Path(root).resolve()
    files = {p.relative_to(root).as_posix().casefold(): p for p in root.rglob('*') if p.is_file()}
    styles = read_layout(files['ui/scheme/elem/font.ini'])
    faces = read_layout(files['ui/scheme/elem/fontlist.ini'])
    colors = font_colors(root)
    schemes = {}
    geometry = {}
    for name, fields in styles.items():
        if not name.isdecimal() or 'FontID' not in fields:
            continue
        face = faces[fields['FontID']]
        source = files[face['File'].replace('\\', '/').lstrip('/').casefold()]
        # KItemText::SetFontScheme selects the loaded FontID. Scheme Size is a
        # legacy field; it is not a per-control override of fontlist.ini Size.
        size = int(face['Size'])
        schemes[name] = {'source': source.relative_to(root).as_posix(), 'height': size / 2,
                         'color': colors[fields['Color'].casefold()], 'vertical': face.get('Vertical', '0') == '1'}
        if source not in geometry:
            geometry[source] = font_geometry(source)
        metrics = geometry[source]
        units, ascent, descent = metrics['units'], metrics['ascent'], metrics['descent']
        schemes[name].update(providerSize=size * (ascent - descent) / units / 2,
                             lineHeight=math.ceil(size * metrics['line'] / units) / 2,
                             ascent=size * ascent / units / 2,
                             baseline=math.ceil(size * ascent / units) / 2,
                             verticalAdvance=size * metrics['vertical'] / units / 2 if metrics['vertical'] else 0,
                             columnWidth=math.ceil(size * metrics['column'] / units) / 2)
    return schemes


def vertical_geometry(source):
    """Original vertical faces have uniform vmtx advances; retain their actual em ratios."""
    metrics = font_geometry(source)
    if not metrics['vertical']:
        raise ValueError('Original face has no vertical metric table')
    return metrics['vertical'] / metrics['units'], metrics['column'] / metrics['units']


def font_geometry(source):
    """Read native em/line metrics separately from STB's ascent-minus-descent size."""
    data = Path(source).read_bytes()
    count = struct.unpack_from('>H', data, 4)[0]
    tables = {data[at:at + 4]: struct.unpack_from('>II', data, at + 8)
              for at in range(12, 12 + count * 16, 16)}
    units = struct.unpack_from('>H', data, tables[b'head'][0] + 18)[0]
    ascent, descent, gap, maximum = struct.unpack_from('>hhhH', data, tables[b'hhea'][0] + 4)
    if not units or ascent <= descent or ascent <= 0 or ascent - descent + gap <= 0:
        raise ValueError('Invalid original font line metrics')
    if b'OS/2' in tables and struct.unpack_from('>H', data, tables[b'OS/2'][0] + 62)[0] & 0x80:
        raise ValueError('Original face requires separate USE_TYPO_METRICS handling')
    advances = set()
    if b'vhea' in tables and b'vmtx' in tables:
        metrics = struct.unpack_from('>H', data, tables[b'vhea'][0] + 34)[0]
        advances = {struct.unpack_from('>H', data, tables[b'vmtx'][0] + index * 4)[0]
                    for index in range(metrics)}
    if len(advances) > 1 or (advances and not next(iter(advances))):
        raise ValueError('Original vertical face requires nonuniform glyph metrics')
    return dict(units=units, ascent=ascent, descent=descent, line=ascent - descent + gap,
                column=maximum, vertical=next(iter(advances)) if advances else 0)


def font_colors(root):
    root = Path(root).resolve()
    source = next(p for p in root.rglob('*') if p.is_file()
                  and p.relative_to(root).as_posix().casefold() == 'ui/scheme/elem/color.txt')
    result = {}
    for line in source.read_bytes().decode('gb18030').splitlines()[1:]:
        fields = line.split('\t')
        if len(fields) >= 4 and all(value.isdecimal() for value in fields[1:4]):
            red, green, blue = map(int, fields[1:4])
            result[fields[0].casefold()] = (0xff000000 | red << 16 | green << 8 | blue) - (1 << 32)
    return result
