"""Resolve original Genre 10 icon identities without substituting Minecraft materials."""
from pathlib import Path
from jx3_ui_formats import read_uitex
from map_jx3_equipment import records


def stone_artwork(source, *, colored=False):
    source = Path(source)
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    genre = '11' if colored else '10'
    stones = [row for row in records(source / 'settings/item/Other.tab', 'ID')
              if row['Genre'] == genre or not colored and row['ID'] == '6413']
    wanted = {row['UiID'] for row in stones}
    display = {row['ItemID']: row for row in records(source / 'UI/Scheme/Case/Item.txt', 'ItemID') if row['ItemID'] in wanted}
    if set(display) != wanted:
        raise ValueError('Original stone UI identities are incomplete')
    wanted_icons = {row['IconID'] for row in display.values()}
    icons = {row['ID']: row for row in records(source / 'UI/Scheme/Case/icon.txt', 'ID') if row['ID'] in wanted_icons}
    if set(icons) != wanted_icons:
        raise ValueError('Original stone icon identities are incomplete')
    sprites, layouts = {}, set()
    for identity, icon in icons.items():
        logical = ('UI/Image/Icon/' + icon['FileName']).replace('\\', '/')
        path = files[logical.casefold()]
        atlas = read_uitex(path)
        image = path.relative_to(source).parent / atlas['texture']
        texture = files.get(image.as_posix().casefold()) or files.get(image.with_suffix('.dds').as_posix().casefold())
        if texture is None:
            raise FileNotFoundError('Original stone texture is missing: ' + image.as_posix())
        frame = int(icon['Frame'])
        if not 0 <= frame < len(atlas['frames']):
            raise ValueError('Original stone frame is outside its atlas')
        sprites['stone/' + identity] = {'source': texture.relative_to(source).as_posix(), 'rect': atlas['frames'][frame],
                'originalAtlas': path.relative_to(source).as_posix(), 'originalFrame': frame, 'originalIconID': int(identity),
                'originalRole': 'Other.tab Genre ' + genre + ' -> UiID -> Item.txt IconID -> icon.txt -> original UITex frame'}
        layouts.add(path.relative_to(source).as_posix())
    return {'sprites': sprites, 'layouts': sorted(layouts), 'items': len(stones), 'displayRows': len(display),
            'icons': len(icons), 'originalGameStarted': False, 'originalLuaExecuted': False}
