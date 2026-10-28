"""Original desktop talent tables and static cost-function evidence; never execute client code."""
import csv
import hashlib
import io
import json
import os
from pathlib import Path
import struct
import unittest

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / 'src/main/resources/assets/mirror_moon_engine/ui/talents'


def table(raw):
    return list(csv.DictReader(io.StringIO(raw.decode('gb18030')), delimiter='\t'))


class TalentRulesSourceTest(unittest.TestCase):
    def test_all_four_resources_preserve_original_bytes_and_hashes(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        manifest = json.loads((RESOURCES / 'sources.json').read_text())
        self.assertFalse(manifest['originalGameStarted'])
        self.assertFalse(manifest['originalLuaExecuted'])
        self.assertEqual(4, len(manifest['files']))
        for row in manifest['files']:
            raw = (source / row['source']).read_bytes()
            self.assertEqual(raw, (RESOURCES / row['resource']).read_bytes(), row['source'])
            self.assertEqual(row['bytes'], len(raw))
            self.assertEqual(row['sha256'], hashlib.sha256(raw).hexdigest())

    def test_all_desktop_groups_retain_six_regular_three_mixed_and_native_colors(self):
        points = table((RESOURCES / 'ten_extra_point.tab').read_bytes())
        hearts = table((RESOURCES / 'main_kungfu_info.tab').read_bytes())
        self.assertEqual((288, 32), (len(points), len(hearts)))
        self.assertEqual(288, len({row['PointID'] for row in points}))
        self.assertEqual({'300'}, {row['CostTrain'] for row in points})
        self.assertNotIn('CostNothing', points[0])
        self.assertEqual(1920, sum(bool(row['SkillID' + str(i)]) for row in points for i in range(1, 13)))
        for heart in hearts:
            group = [row for row in points if row['KungFuID'] == heart['TalentGroup']]
            self.assertEqual(9, len(group))
            self.assertEqual(6, sum(row['Type'] != '3' for row in group))
            mixed = [row for row in group if row['Type'] == '3']
            self.assertEqual(3, len(mixed))
            arrays = [tuple(row['SkillID' + str(i)] for i in range(1, 13)) for row in mixed]
            self.assertEqual(arrays[0], arrays[1])
            self.assertEqual(arrays[0], arrays[2])
        mobile = table((RESOURCES / 'mobile_ten_extra_point.tab').read_bytes())
        self.assertEqual(132, len(mobile))
        self.assertEqual({'1'}, {row['CostNothing'] for row in mobile})
        self.assertEqual({'0'}, {row['CostTrain'] for row in mobile})

    def test_cost_binding_loader_and_mixed_fee_branches_match_the_exact_client_binary(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        manifest = json.loads((RESOURCES / 'sources.json').read_text())['binary']
        raw = (source.parent / 'client-read' / manifest['source']).read_bytes()
        self.assertEqual(manifest['bytes'], len(raw))
        self.assertEqual(manifest['sha256'], hashlib.sha256(raw).hexdigest())
        pe = struct.unpack_from('<I', raw, 0x3c)[0]
        sections = struct.unpack_from('<H', raw, pe + 6)[0]
        optional = struct.unpack_from('<H', raw, pe + 20)[0]
        image = struct.unpack_from('<Q', raw, pe + 48)[0]

        def offset(address):
            for index in range(sections):
                at = pe + 24 + optional + index * 40
                _, rva, size, start = struct.unpack_from('<IIII', raw, at + 8)
                if image + rva <= address < image + rva + size:
                    return start + address - image - rva
            raise AssertionError('Address outside original sections')

        # Native method registry associates this exact name with the Lua wrapper at +16.
        name = offset(0x1408514d8)
        self.assertEqual(b'GetChangeNewTalentCostTrain', raw[name:raw.index(b'\0', name)])
        self.assertEqual(0x140401210, struct.unpack_from('<Q', raw, offset(0x140a1a8b0) + 16)[0])
        call = offset(0x140401260)
        self.assertEqual(0xe8, raw[call])
        self.assertEqual(0x14034efe0, 0x140401260 + 5 + struct.unpack_from('<i', raw, call + 1)[0])
        # A nonzero target index is required; ordinary comparison, free flag and CostTrain load
        # are separate native branches. These are static byte checks, not a replacement evaluator.
        self.assertEqual(bytes.fromhex('837b2400'), raw[offset(0x14034f235):offset(0x14034f235) + 4])
        self.assertEqual(bytes.fromhex('394704'), raw[offset(0x14034f2a0):offset(0x14034f2a0) + 3])
        self.assertEqual(bytes.fromhex('4183781000'), raw[offset(0x14034f2a5):offset(0x14034f2a5) + 5])
        self.assertEqual(bytes.fromhex('418b400c'), raw[offset(0x14034f2ae):offset(0x14034f2ae) + 4])
        self.assertEqual(bytes.fromhex('4403e0'), raw[offset(0x14034f2b2):offset(0x14034f2b2) + 3])


if __name__ == '__main__':
    unittest.main()
