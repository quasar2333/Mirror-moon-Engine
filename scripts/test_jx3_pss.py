import tempfile
import unittest
from pathlib import Path
import struct

from analyze_jx3_pss import inspect


@unittest.skipUnless((Path(__file__).resolve().parent.parent / 'examples/acceptance/jx3-original-target-brackets.pss').is_file(), '原资源不上传；先在本机提取，缺素材时跳过而非通过')
class OriginalParticleMetadataTest(unittest.TestCase):
    fixture = Path(__file__).resolve().parent.parent / 'examples/acceptance/jx3-original-target-brackets.pss'

    def test_original_section_table_and_dependencies_do_not_execute_particle_contents(self):
        value = inspect(self.fixture)
        self.assertEqual('195d1c788ce2b6bc429c56684270758846f0ec04598951a729df403b9a33d772', value['sha256'])
        self.assertEqual((7797, 3409), (value['primaryBytes'], value['unparsedTailBytes']))
        self.assertEqual([(0, 76, 137), (1, 213, 2308), (1, 2521, 2044),
                          (2, 4565, 1616), (2, 6181, 1616)],
                         [(s['kind'], s['offset'], s['bytes']) for s in value['sections']])
        self.assertEqual(6, len(value['resourceReferences']))
        self.assertEqual(2, sum('x_选中角色位置提示3_1.tga' in r['source'] for r in value['resourceReferences']))
        self.assertFalse(value['animationImplemented'])
        self.assertFalse(value['nativeMaterialImplemented'])

    def test_truncated_overlapping_out_of_bounds_or_unverified_containers_are_rejected(self):
        raw = self.fixture.read_bytes()
        variants = [b'PAR\0', raw[:75], raw[:7796]]
        for position, replacement in ((4, 123), (8, len(raw)+1), (12, 257),
                                       (16, 3), (20, 75), (24, 0), (24, len(raw)),
                                       (32, 214)):
            changed = bytearray(raw)
            struct.pack_into('<I', changed, position, replacement)
            variants.append(changed)
        with tempfile.TemporaryDirectory() as folder:
            source = Path(folder) / 'input.pss'
            for variant in variants:
                source.write_bytes(variant)
                with self.assertRaises(ValueError):
                    inspect(source)


if __name__ == '__main__':
    unittest.main()
