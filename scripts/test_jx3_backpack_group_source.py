"""Validate original backpack group geometry/typography without running original Lua."""
import json
import os
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout, read_uitex
from map_jx3_presets import original_root_strings

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
REPO = Path(__file__).resolve().parents[1]


@unittest.skipUnless(ROOT is not None, 'Requires the local original client')
class BackpackGroupSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.layout = read_layout(ROOT / 'UI/Config/Default/BigBagPanel.ini')
        cls.reader = Reader((ROOT / 'UI/Config/Default/BigBagPanel.lua').read_bytes())
        cls.reader.function()
        assert cls.reader.offset == len(cls.reader.data)

    def test_original_background_box_and_caption_keep_distinct_extents(self):
        d = self.layout
        self.assertEqual(('42', '42'), tuple(d['Image_Bg'][k] for k in ['Width', 'Height']))
        self.assertEqual(('1', '1', '40', '40'), tuple(d['Box'][k] for k in ['Left', 'Top', 'Width', 'Height']))
        self.assertEqual(('81', '25'), tuple(d['Text_Bag1'][k] for k in ['Width', 'Height']))
        self.assertEqual(('45', '45'), tuple(d['Handle_Mode'][k] for k in ['Width', 'Height']))
        self.assertEqual('5', d['Handle_Bag_Normal']['RowSpacing'])
        self.assertEqual('0', d['Handle_Bag_Compact']['RowSpacing'])
        self.assertEqual('10', d['Image_BgB1']['ImageType'])

    def test_source_update_size_captures_sixty_pixel_footer_and_original_widths(self):
        root, constants = self.reader.bytecode[0]
        self.assertEqual((1, 27, 60), (root[90] & 63, (root[90] >> 6) & 255, constants[root[90] >> 14]))
        self.assertEqual((0, 27), (root[170] & 63, (root[170] >> 23) & 511))
        code, k = self.reader.bytecode[next(i for i, p in enumerate(self.reader.prototypes) if p['definition'] == 'UpdateSize')]
        self.assertEqual((4, 5), (code[243] & 63, (code[243] >> 23) & 511))
        self.assertEqual(13, k[((code[173] >> 14) & 511) & 255])
        self.assertEqual(43, k[((code[196] >> 14) & 511) & 255])
        self.assertEqual(40, k[code[213] >> 14])
        self.assertEqual((105, 3), (k[((code[183] >> 14) & 511) & 255], k[code[184] >> 14]))

    def test_original_capacity_font_differs_from_item_overtext_font(self):
        fonts = {}
        for name in ['OnFrameCreate', 'UpdateCompact', 'UpdateANormalBigBag']:
            i = next(i for i, p in enumerate(self.reader.prototypes) if p['definition'] == name)
            code, constants = self.reader.bytecode[i]
            found = []
            for pc, word in enumerate(code):
                c = (word >> 14) & 511
                if word & 63 == 11 and c & 256 and constants[c & 255] == 'SetOverTextFontScheme':
                    found.extend(constants[w >> 14] for w in code[pc + 1:pc + 4] if w & 63 == 1)
            fonts[name] = found
        # SetOverTextFontScheme takes the over-text index first, then its actual font scheme.
        self.assertEqual({'OnFrameCreate': [0, 213], 'UpdateCompact': [0, 15], 'UpdateANormalBigBag': [0, 15]}, fonts)

    def test_new_aliases_use_original_pixels_and_preserve_previous_archive(self):
        previous = REPO / 'local-jx3/jx3-ui-9976-runtime-bank-groups-v69-staging.zip'
        current = REPO / 'local-jx3/jx3-ui-9976-runtime-backpack-groups-v70-staging.zip'
        manifest = 'assets/mirror_moon_engine/ui/jx3_skin.json'
        with zipfile.ZipFile(previous) as a, zipfile.ZipFile(current) as b:
            for name in a.namelist():
                if name != manifest:
                    self.assertEqual(a.read(name), b.read(name), name)
            self.assertEqual({'assets/mirror_moon_engine/ui/jx3_backpack_group_sources.json'}, set(b.namelist()) - set(a.namelist()))
            skin = json.loads(b.read(manifest))
            atlas = read_uitex(ROOT / 'UI/Image/UItimate/UICommon/Button.UITex')
            for state, frame in [('open', 63), ('open_hover', 64), ('closed', 67), ('closed_hover', 68)]:
                sprite = skin['sprites']['backpack/group_' + state]
                self.assertEqual(atlas['frames'][frame], [sprite[k] for k in ['u', 'v', 'width', 'height']])
            strings = original_root_strings(ROOT / 'UI/String/String.lua', {'BAG1'}, string_encoding='gb18030')
            self.assertEqual(strings['fields']['BAG1'], skin['originalTexts']['BAG1'])


if __name__ == '__main__':
    unittest.main()
