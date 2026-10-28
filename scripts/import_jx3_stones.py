"""Preserve complete original rows for Genre 10 materials and their exact UI names."""
import argparse
import csv
import hashlib
import io
import json
from pathlib import Path


SOURCES = {
    'settings/item/Other.tab': 'cac1950c0f25789967b3716090e4c849de5b5388e16c8b6910268ecac0739825',
    'UI/Scheme/Case/Item.txt': 'e2fcf4a87a0f29e0534c92741da5fcf56a97158563c3ce2e5c5d71659f20cd68',
}


def selected_rows(source, relative, predicate):
    raw = (Path(source) / relative).read_bytes()
    digest = hashlib.sha256(raw).hexdigest()
    if digest != SOURCES[relative]:
        raise ValueError('Original stone source revision changed: ' + relative)
    # csv tracks physical lines, allowing quoted embedded newlines while each
    # selected record remains byte-for-byte identical to the original table.
    physical = raw.splitlines(keepends=True)
    reader = csv.DictReader(io.StringIO(raw.decode('gb18030'), newline=''), delimiter='\t')
    fields = reader.fieldnames
    if not fields or len(set(fields)) != len(fields):
        raise ValueError('Unexpected original stone table fields')
    cursor = reader.line_num
    selected = [b''.join(physical[:cursor])]
    rows, identities = [], set()
    for row in reader:
        end = reader.line_num
        record = b''.join(physical[cursor:end])
        cursor = end
        if None in row or any(value is None for value in row.values()):
            raise ValueError('Different original stone row width')
        if predicate(row):
            identity = row[fields[0]]
            if not identity.isascii() or not identity.isdigit() or identity in identities:
                raise ValueError('Duplicate original selected stone identity')
            identities.add(identity)
            selected.append(record)
            rows.append(row)
    result = b''.join(selected)
    return result, rows, {'path': relative, 'sourceBytes': len(raw), 'sourceSha256': digest,
                          'bytes': len(result), 'sha256': hashlib.sha256(result).hexdigest(),
                          'ids': sorted(map(int, identities))}


def bundle(source, output):
    other, items, other_proof = selected_rows(source, 'settings/item/Other.tab', lambda row: row['ID'] in {'0', '6413'} or row['Genre'] == '10')
    if len(items) != 108 or items[0]['ID'] != '0' or sum(row['Genre'] == '10' for row in items) != 106:
        raise ValueError('Original default row, 106 stones and the faulty diamond are required')
    ui_ids = {row['UiID'] for row in items if row['ID'] != '0'}
    names, display, ui_proof = selected_rows(source, 'UI/Scheme/Case/Item.txt', lambda row: row['ItemID'] in ui_ids)
    if {row['ItemID'] for row in display} != ui_ids:
        raise ValueError('Original stone display rows are incomplete')
    output = Path(output)
    other_proof['resource'], ui_proof['resource'] = 'other_stones.tab', 'stone_items.txt'
    manifest = {'format': 1, 'clientVersion': '1.5.0.9976', 'other': other_proof, 'ui': ui_proof,
                'originalGameStarted': False, 'originalLuaExecuted': False}
    output.mkdir(parents=True, exist_ok=True)
    (output / 'other_stones.tab').write_bytes(other)
    (output / 'stone_items.txt').write_bytes(names)
    (output / 'stones.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    return manifest


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', required=True, type=Path)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    print(json.dumps(bundle(args.source, args.output), ensure_ascii=False, indent=2))
