import copy
import json
import math
import os
from pathlib import Path
import struct
import tempfile
import unittest
import zipfile

from analyze_jx3_pss import inspect
from jx3_materials import inspect_materials, parse_instance
from import_jx3_ui import build_pack

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
GOLD = 'data/source/other/hd特效/其他/pss/x_选中角色ui_mb.pss'
CIRCLE = 'data/source/other/hd特效/其他/pss/T_提示圈圆_6尺红.pss'
FAN = 'data/source/other/hd特效/其他/pss/T_提示圈扇_6尺红.pss'


@unittest.skipUnless(ROOT is not None and (ROOT / GOLD).is_file(), '原素材保持本地；设置JX3_MATERIAL_RESOURCES后再做原文件回归，缺样本不算通过')
class OriginalMaterialReaderTest(unittest.TestCase):
    def block(self, relative=GOLD, index=1):
        p = ROOT / relative
        section = inspect(p)['sections'][index]
        return p.read_bytes()[section['offset']:section['offset'] + section['bytes']]

    def load(self, name):
        return (ROOT / name).read_bytes()

    def test_original_gold_layer_uses_exact_float_override_and_preserves_spaced_parameter_name(self):
        rows = inspect_materials(ROOT / GOLD, ROOT)
        self.assertEqual(2, len(rows))
        self.assertEqual((2, 316, 2308, 0), (rows[0]['headerVariant'], rows[0]['recordStart'], rows[0]['staticBytes'], rows[0]['uninterpretedSuffixBytes']))
        values = {v['name']: v for v in rows[0]['overrides']}
        self.assertEqual([180.0], values['通道UV旋转']['value'])
        self.assertEqual('00003443', values['通道UV旋转']['rawFloatHex'])
        self.assertIn('通道UV速度 ', values)
        self.assertNotIn('通道UV速度', values)
        constants = bytes.fromhex(rows[0]['originalConstantBufferHex'])
        self.assertEqual(180, struct.unpack_from('<f', constants, 96)[0])
        self.assertEqual([0, 0], list(struct.unpack_from('<2f', constants, 24)))
        self.assertFalse(rows[0]['shaderImplemented'])

    def test_original_circle_variant_has_twenty_extra_header_bytes_before_records(self):
        rows = inspect_materials(ROOT / CIRCLE, ROOT)
        self.assertEqual(6, len(rows))
        first = rows[0]
        self.assertEqual((3, 336, 1808), (first['headerVariant'], first['recordStart'], first['staticBytes']))
        values = {v['name']: v['value'] for v in first['overrides']}
        self.assertEqual([-90.0], values['UV旋转'])
        self.assertEqual([0.0, 0.0], values['UV速度'])
        self.assertAlmostEqual(.01, values['UV偏移'][1])
        self.assertTrue(first['constantBufferOffsetsVerified'])

    def test_material_suffix_is_retained_as_unimplemented_instead_of_ignored_or_executed(self):
        value = parse_instance(self.block(FAN, 9), self.load)
        self.assertEqual((2596, 756), (value['staticBytes'], value['uninterpretedSuffixBytes']))
        values = {v['name']: v['value'] for v in value['overrides']}
        self.assertEqual([50.0], values['亮度'])
        self.assertEqual([4.0, 1.0], values['通道UV缩放'])
        self.assertFalse(value['animationImplemented'])

    def test_observed_original_color_records_keep_four_float_components_without_clamping(self):
        found = []
        for p in sorted(ROOT.rglob('*.pss')):
            for material in inspect_materials(p, ROOT):
                found.extend(v for v in material['overrides'] if v['type'] == 'Color')
        self.assertGreater(len(found), 0)
        self.assertEqual({'BaseColor', '轮廓光强度&颜色'}, {v['name'] for v in found})
        for value in found:
            self.assertEqual(4, len(value['value']))
            self.assertEqual(struct.pack('<4f', *value['value']).hex(), value['rawFloatHex'])

    def test_all_locally_extracted_original_material_sections_resolve_names_types_and_boundaries(self):
        counts, variants = 0, set()
        for p in sorted(ROOT.rglob('*.pss')):
            for row in inspect_materials(p, ROOT):
                counts += 1
                variants.add(row['headerVariant'])
                self.assertEqual(152, row['uninterpretedRenderStateBytes'])
                self.assertTrue(all(math.isfinite(v) for item in row['effectiveParameters'] if item['type'] != 'Texture' for v in item['value']))
        self.assertEqual(230, counts)
        self.assertEqual({2, 3}, variants)

    def test_older_register_only_definitions_never_receive_invented_buffer_offsets(self):
        material = inspect_materials(ROOT / 'data/source/other/hd特效/其他/pss/J_角色箭头面向.pss', ROOT)[0]
        self.assertFalse(material['constantBufferOffsetsVerified'])
        self.assertIsNone(material['originalConstantBufferHex'])
        self.assertTrue(any(v['sourceOffset'] is None for v in material['effectiveParameters'] if v['type'] != 'Texture'))
        self.assertTrue(all(v['register'] for v in material['effectiveParameters']))

    def test_truncated_unsupported_overflow_and_definition_mismatch_are_rejected(self):
        raw = self.block()
        variants = [b'', raw[:315], raw[:-1]]
        for offset, value in ((0, 13), (4, 0), (4, len(raw)), (8, 1), (272, 4), (276, 65), (288, 1)):
            bad = bytearray(raw)
            struct.pack_into('<I', bad, offset, value)
            variants.append(bytes(bad))
        # The actual channel rotation is the first Float value at this offset.
        bad = bytearray(raw)
        struct.pack_into('<f', bad, 1356 + 260, math.nan)
        variants.append(bytes(bad))
        for bad in variants:
            with self.assertRaises(ValueError):
                parse_instance(bad, self.load)
        declaration = json.loads(self.load('data/source/other/hd特效/材质/标准双层.jsondef').decode('gb18030'))
        for mutation in ('duplicate', 'overlap', 'too_small', 'nonfinite'):
            changed = copy.deepcopy(declaration)
            if mutation == 'duplicate':
                changed['Param'].append(changed['Param'][0])
            elif mutation == 'overlap':
                next(v for v in changed['Param'] if v['Name'] == '颜色UV旋转')['Offset'] = 0
            elif mutation == 'too_small':
                changed['MaterialLocalParams Cbuffer Size'] = 4
            else:
                next(v for v in changed['Param'] if v['Name'] == '颜色UV旋转')['Value'] = math.inf
            encoded = json.dumps(changed, ensure_ascii=False).encode('gb18030')
            with self.assertRaises(ValueError):
                parse_instance(raw, lambda _: encoded)

    def test_importer_preserves_original_pss_and_declared_definition_and_rejects_unpreserved_or_unsafe_aliases(self):
        with tempfile.TemporaryDirectory() as folder:
            target = Path(folder)
            material = 'data/source/other/hd特效/材质/标准双层.jsondef'
            # This checks PSS/definition preservation, independently of the
            # separate missing-marker/CRN fixtures. Use actual available UI art.
            texture = next(p.relative_to(ROOT).as_posix() for p in ROOT.rglob('*')
                           if p.is_file() and p.relative_to(ROOT).as_posix().casefold()
                           == 'ui/image/uitimate/uicommon/panelbg.tga')
            mapping = {'clientVersion': 'actual-original-fixture',
                       'sprites': {'fixture/original_panel': {'source': texture}},
                       'layouts': [GOLD, material], 'particleSources': {'target/brackets': GOLD},
                       'materialDefinitionSources': {material: material}}
            pack = target / 'valid.zip'
            build_pack(ROOT, mapping, pack)
            with zipfile.ZipFile(pack) as archive:
                skin = json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
                for source, reference in ((GOLD, skin['particles']['target/brackets']),
                                          (material, skin['materialDefinitions'][material])):
                    self.assertEqual((ROOT / source).read_bytes(), archive.read('assets/' + reference.replace(':', '/', 1)))
            changed = copy.deepcopy(mapping)
            changed['particleSources']['target/brackets'] = 'not-preserved.pss'
            with self.assertRaises(ValueError):
                build_pack(ROOT, changed, target / 'unpreserved.zip')
            changed = copy.deepcopy(mapping)
            changed['materialDefinitionSources'] = {'../outside.jsondef': material}
            with self.assertRaises(ValueError):
                build_pack(ROOT, changed, target / 'unsafe.zip')
            self.assertFalse((target / 'unsafe.zip').exists())


if __name__ == '__main__':
    unittest.main()
