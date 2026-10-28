"""Resolve native equipment identities and artwork without evaluating game code.

Keep missing source joins explicit. In particular, an internal designer name is
not a substitute for an absent Item.txt display row, and a similarly named atlas
is not a substitute for a missing original path.
"""
import csv
import hashlib
from pathlib import Path
from jx3_ui_formats import read_uitex


TABLES = {6: 'settings/item/Custom_Weapon.tab', 7: 'settings/item/Custom_Armor.tab',
          8: 'settings/item/Custom_Trinket.tab'}
ITEMS = 'UI/Scheme/Case/Item.txt'
ICONS = 'UI/Scheme/Case/icon.txt'


def records(path, identity):
    with Path(path).open(encoding='gb18030', newline='') as stream:
        reader = csv.DictReader(stream, delimiter='\t')
        if not reader.fieldnames or reader.fieldnames[0] != identity or len(set(reader.fieldnames)) != len(reader.fieldnames):
            raise ValueError('Unexpected original table fields')
        seen = set()
        for row in reader:
            if None in row or any(value is None for value in row.values()):
                raise ValueError('Different original row width')
            key = row[identity]
            if not key.isascii() or not key.isdigit() or int(key) > 1_000_000 or key in seen:
                raise ValueError('Invalid or duplicate original identity')
            seen.add(key)
            yield row


def equipment_artwork(source):
    source = Path(source)
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    identities, table_rows, sources = set(), {}, []
    for table, relative in TABLES.items():
        path = files[relative.casefold()]
        count = 0
        for row in records(path, 'ID'):
            count += 1
            if row['ID'] != '0' and row['UiID']:
                identities.add(row['UiID'])
        table_rows[str(table)] = count
        sources.append({'table': table, 'path': relative, 'sha256': hashlib.sha256(path.read_bytes()).hexdigest(),
                        'bytes': path.stat().st_size, 'rows': count})
    ui_path = files[ITEMS.casefold()]
    ui = {row['ItemID']: row for row in records(ui_path, 'ItemID') if row['ItemID'] in identities}
    sources.append({'table': 'ui', 'path': ITEMS, 'sha256': hashlib.sha256(ui_path.read_bytes()).hexdigest(),
                    'bytes': ui_path.stat().st_size})
    icon_ids = {row['IconID'] for row in ui.values() if row['IconID'] and row['IconID'] != '0'}
    icons = {row['ID']: row for row in records(files[ICONS.casefold()], 'ID') if row['ID'] in icon_ids}
    sprites, layouts, unresolved = {}, set(), []
    for identity in sorted(icon_ids, key=int):
        icon = icons.get(identity)
        if icon is None:
            unresolved.append({'iconId': int(identity), 'reason': 'missing-icon-row'})
            continue
        relative = ('UI/Image/Icon/' + icon['FileName']).replace('\\', '/')
        path = files.get(relative.casefold())
        if path is None:
            unresolved.append({'iconId': int(identity), 'reason': 'missing-original-atlas', 'path': relative})
            continue
        atlas = read_uitex(path)
        original = path.relative_to(source)
        image = original.parent / atlas['texture']
        texture = files.get(image.as_posix().casefold()) or files.get(image.with_suffix('.dds').as_posix().casefold())
        if texture is None:
            unresolved.append({'iconId': int(identity), 'reason': 'missing-original-texture', 'path': image.as_posix()})
            continue
        frame = int(icon['Frame'])
        if not 0 <= frame < len(atlas['frames']):
            raise ValueError('Native equipment frame leaves its actual atlas')
        sprites['equipment/' + identity] = {
            'source': texture.relative_to(source).as_posix(), 'rect': atlas['frames'][frame],
            'originalAtlas': original.as_posix(), 'originalFrame': frame, 'originalIconID': int(identity),
            'originalRole': 'Custom equipment UiID -> Item.txt IconID -> icon.txt -> original UITex frame'}
        layouts.add(original.as_posix())
    return {'sourceDataTables': sources, 'tableRows': table_rows, 'uiIdentities': len(identities),
            'resolvedUiIdentities': len(ui), 'missingUiIdentities': sorted(identities - ui.keys(), key=int),
            'iconCount': len(icon_ids), 'sprites': sprites, 'layouts': sorted(layouts),
            'unresolvedIcons': unresolved, 'originalGameStarted': False, 'originalLuaExecuted': False}
