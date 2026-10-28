"""Preserve the original Genre 11 rows and their display records without rewriting source bytes."""
import argparse
import json
from pathlib import Path
from import_jx3_stones import selected_rows


def bundle(source, output):
    other, items, other_proof = selected_rows(source, 'settings/item/Other.tab',
                                            lambda row: row['ID'] == '0' or row['Genre'] == '11')
    if len(items) != 8742 or items[0]['ID'] != '0':
        raise ValueError('Original default row and 8741 colored stones are required')
    wanted = {row['UiID'] for row in items if row['ID'] != '0'}
    names, display, ui_proof = selected_rows(source, 'UI/Scheme/Case/Item.txt', lambda row: row['ItemID'] in wanted)
    if {row['ItemID'] for row in display} != wanted:
        raise ValueError('Original colored stone display rows are incomplete')
    other_proof['resource'], ui_proof['resource'] = 'other_colored_stones.tab', 'colored_stone_items.txt'
    manifest = {'format': 1, 'clientVersion': '1.5.0.9976', 'other': other_proof, 'ui': ui_proof,
                'originalGameStarted': False, 'originalLuaExecuted': False}
    output = Path(output)
    output.mkdir(parents=True, exist_ok=True)
    (output / other_proof['resource']).write_bytes(other)
    (output / ui_proof['resource']).write_bytes(names)
    (output / 'colored_stones.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    return manifest


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', required=True, type=Path)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    proof = bundle(args.source, args.output)
    print(json.dumps({key: {field: value for field, value in row.items() if field != 'ids'}
                      for key, row in proof.items() if isinstance(row, dict)}, ensure_ascii=False, indent=2))
