"""Resolve explicit GUI item aliases through original Item.txt and icon.txt rows."""
import csv
import hashlib
from pathlib import Path
from jx3_ui_formats import read_uitex


# Display aliases only. These do not import an original item's price, stats or use.
ITEMS = (
    (('egg',), 84, '鸡蛋', 83),
    (('paper',), 2558, '纸', 299),
    (('stone',), 8147, '石头', 198),
    (('book', 'writable_book', 'written_book'), 8301, '书籍', 92),
    (('bow',), 10012, '弓', 717),
    (('iron_ore', 'deepslate_iron_ore'), 14206, '铁矿石', 211),
    (('iron_sword',), 24754, '铁剑', 2470),
    (('stick',), 67107, '木棍', 29),
    (('gold_block',), 69698, '金块', 2489),
    (('apple',), 74127, '苹果', 5349),
    (('chicken',), 153819, '鸡肉', 179),
    (('carrot',), 155828, '胡萝卜', 1543),
    (('gold_ingot',), 157803, '金锭', 95),
    (('raw_copper', 'copper_ore', 'deepslate_copper_ore'), 159378, '铜矿', 200),
    (('raw_iron',), 159381, '铁矿', 202),
    (('bone',), 159530, '骨头', 559),
    (('cod', 'salmon'), 159531, '鱼肉', 168),
    (('coal',), 160709, '煤炭', 211),
    (('leather',), 164514, '皮革', 177),
    (('feather',), 250450, '羽毛', 77),
    (('porkchop',), 256478, '猪肉', 87),
    (('raw_gold', 'gold_ore', 'deepslate_gold_ore'), 284376, '金矿', 941),
)


def common_item_icons(source, files, mapping):
    source = Path(source)
    table = files['ui/scheme/case/item.txt']
    icon_table = files['ui/scheme/case/icon.txt']
    wanted = {str(item_id) for _, item_id, _, _ in ITEMS}
    with table.open(encoding='gb18030', newline='') as stream:
        rows = {}
        for row in csv.DictReader(stream, delimiter='\t'):
            if row['ItemID'] in wanted:
                if row['ItemID'] in rows:
                    raise ValueError('Duplicate original item ID')
                rows[row['ItemID']] = row
    with icon_table.open(encoding='gb18030', newline='') as stream:
        icons = {row['ID']: row for row in csv.DictReader(stream, delimiter='\t')}
    references = []
    mapping['itemSprites'] = {}
    for aliases, item_id, name, icon_id in ITEMS:
        row = rows.get(str(item_id))
        if row is None or row['Name'] != name or row['IconID'] != str(icon_id):
            raise ValueError('Original item identity changed: ' + str(item_id))
        icon = icons[str(icon_id)]
        logical = ('UI/Image/Icon/' + icon['FileName']).replace('\\', '/')
        atlas_path = files[logical.casefold()]
        atlas = read_uitex(atlas_path)
        texture_path = atlas_path.relative_to(source).parent / atlas['texture']
        texture = files.get(texture_path.as_posix().casefold())
        if texture is None:
            texture = files[texture_path.with_suffix('.dds').as_posix().casefold()]
        sprite = 'item/' + str(icon_id)
        frame = int(icon['Frame'])
        mapping['sprites'][sprite] = {
            'source': texture.relative_to(source).as_posix(), 'rect': atlas['frames'][frame],
            'originalAtlas': atlas_path.relative_to(source).as_posix(), 'originalFrame': frame,
            'originalIconID': icon_id, 'originalRole': 'Original Item.txt -> icon.txt -> UITex frame',
        }
        mapping['layouts'].append(atlas_path.relative_to(source).as_posix())
        for alias in aliases:
            mapping['itemSprites']['minecraft:' + alias] = sprite
        references.append({'itemId': item_id, 'name': name, 'iconId': icon_id,
                           'aliases': ['minecraft:' + alias for alias in aliases], 'sprite': sprite})
    # Keep the small original icon table verbatim. Record the 34 MiB Item.txt hash
    # and the exact selected rows instead of embedding the whole game item catalog.
    mapping['layouts'].append(icon_table.relative_to(source).as_posix())
    mapping['itemSpriteSources'] = {
        'itemTable': table.relative_to(source).as_posix(),
        'itemTableSHA256': hashlib.sha256(table.read_bytes()).hexdigest(),
        'iconTable': icon_table.relative_to(source).as_posix(),
        'iconTableSHA256': hashlib.sha256(icon_table.read_bytes()).hexdigest(),
        'rows': references,
    }
