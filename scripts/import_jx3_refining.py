"""Bundle the verified 9976 refining tables unchanged; never execute client scripts."""
import argparse
import hashlib
import json
from pathlib import Path


FILES = {
    'settings/item/EquipBoxStrengthInfo.tab': ('equip_box_strength.tab', '125dda76a797662c705926f0bab2e9489f81cb34c4107ffd381f4f345b93c26c'),
    'settings/item/EquipBoxEnchantInfo.tab': ('equip_box_enchant.tab', '1ad6e341cde368e9347157ded8ec4e790c82c01a8212753de2c23754e778d85f'),
    'settings/item/StrengthableAttrib.tab': ('strengthable_attrib.tab', 'b0f6603c4bf7f6a837adafb6372eb1f08a34a1a33bbad0b305207c71e2f1d456'),
    'settings/GameWorldConstList.ini': ('game_world_constants.ini', 'd0dcf5e6e59932d7295531d09ad82ab2cdf7dab5940e5e8463e46927c89df09b'),
    'UI/Scheme/Case/DiamondCost.txt': ('diamond_cost.txt', 'fb64f2a5837d9aa6357a73e9a80052aec5041c69ac3dcee49b39911ba6513226'),
    'settings/item/ValueToDiamond.tab': ('extraction_returns.tab', '0a75732d853a44b1c5b726c775af20280d758c65a5b74770ab8bcf6fe031ebd5'),
    'settings/item/Enchant.tab': ('socket_enchants.tab', '748a0645e68674689fe9b0c2245e9d733939c2ce000fd43c6afb65c6ab200e17'),
    'settings/item/DiamondSlotAttrChange.tab': ('socket_attribute_changes.tab', 'f0a2d33d0617825c67e2c327feaf83e12afa42b54b28e6cddcb646cfab7bcdc1'),
}


def bundle(source, output):
    source, output = Path(source), Path(output)
    verified = []
    for original, (name, expected) in FILES.items():
        raw = (source / original).read_bytes()
        digest = hashlib.sha256(raw).hexdigest()
        if expected is not None and digest != expected:
            raise ValueError('Original refining source revision changed: ' + original)
        limit = 4 * 1024 * 1024 if name == 'socket_enchants.tab' else 262144
        if not 1 <= len(raw) <= limit:
            raise ValueError('Original refining source exceeds the read limit')
        verified.append((name, raw, {'path': original, 'resource': name, 'sha256': digest, 'bytes': len(raw)}))
    output.mkdir(parents=True, exist_ok=True)
    for name, raw, _ in verified:
        (output / name).write_bytes(raw)
    manifest = {'format': 1, 'clientVersion': '1.5.0.9976', 'sources': [row for _, _, row in verified],
                'originalGameStarted': False, 'originalLuaExecuted': False}
    (output / 'sources.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    return manifest


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', required=True, type=Path)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    print(json.dumps(bundle(args.source, args.output), ensure_ascii=False, indent=2))
