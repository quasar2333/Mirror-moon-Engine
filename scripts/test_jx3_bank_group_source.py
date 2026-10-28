"""Check bank grouping against the local original client; no original Lua is executed."""
import json
import os
import hashlib
import struct
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout, read_uitex
from map_jx3_presets import original_root_strings

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
REPO = Path(__file__).resolve().parents[1]


@unittest.skipUnless(ROOT is not None, 'Original client remains local; missing source is an explicit skip')
class BankGroupSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.files = {p.relative_to(ROOT).as_posix().casefold(): p for p in ROOT.rglob('*') if p.is_file()}
        cls.reader = Reader(cls.files['ui/config/default/bigbankpanel.lua'].read_bytes())
        cls.reader.function()
        assert cls.reader.offset == len(cls.reader.data)
        cls.layout = read_layout(cls.files['ui/config/default/bigbankpanel.ini'])

    def test_source_templates_have_different_normal_and_compact_heights(self):
        self.assertEqual(('45', '45'), tuple(self.layout['Handle_Mode'][k] for k in ['Width', 'Height']))
        self.assertEqual(('45', '40'), tuple(self.layout['Handle_Compact_Mod'][k] for k in ['Width', 'Height']))
        self.assertEqual('5', self.layout['Handle_Bag']['RowSpacing'])
        self.assertEqual('25', self.layout['Text_Bag']['Height'])
        self.assertEqual('10', self.layout['Image_BgBag']['ImageType'])
        self.assertEqual('11', self.layout['Image_Bg1']['ImageType'])

    def test_original_update_size_uses_35_for_both_open_and_closed_backgrounds(self):
        index = next(i for i, p in enumerate(self.reader.prototypes) if p['definition'] == 'UpdateSize')
        code, constants = self.reader.bytecode[index]
        self.assertEqual([12, 28], [code[i] & 63 for i in [224, 225]])
        self.assertEqual(35, constants[((code[224] >> 14) & 511) & 255])
        self.assertEqual(1, code[234] & 63)
        self.assertEqual(35, constants[code[234] >> 14])
        self.assertEqual([4, 4], [code[i] & 63 for i in [181, 183]])
        self.assertEqual([6, 9], [(code[i] >> 23) & 511 for i in [181, 183]])

    def test_original_names_and_all_four_group_arrow_states_are_preserved(self):
        labels = original_root_strings(self.files['ui/string/string.lua'], {'BANK_FIXED', 'BIG_BANK'}, string_encoding='gb18030')
        self.assertEqual({'BANK_FIXED': '固定仓库', 'BIG_BANK': '储物箱'}, labels['fields'])
        proto = next(p for p in self.reader.prototypes if p['definition'] == 'UpdateBagCheckImgState')
        self.assertEqual([63, 64, 68, 67], proto['numberConstants'])
        archive = REPO / json.loads((REPO / 'handoff/jx3/embedded-ui-reference.json').read_text())['archive']
        with zipfile.ZipFile(archive) as z:
            skin = json.loads(z.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            atlas = read_uitex(self.files['ui/image/uitimate/uicommon/button.uitex'])
            for state, frame in [('open', 63), ('open_hover', 64), ('closed', 67), ('closed_hover', 68)]:
                sprite = skin['sprites']['bank/group_' + state]
                self.assertEqual(atlas['frames'][frame], [sprite[k] for k in ['u', 'v', 'width', 'height']])
                self.assertEqual(skin['sprites']['bank/image_check1']['texture'], sprite['texture'])
            self.assertEqual(labels['fields'], {k: skin['originalTexts'][k] for k in labels['fields']})

    def test_previous_images_fonts_and_all_other_resources_are_byte_exact(self):
        previous = REPO / 'local-jx3/jx3-ui-9976-runtime-talent-choices-v68-staging.zip'
        current = REPO / 'local-jx3/jx3-ui-9976-runtime-bank-groups-v69-staging.zip'
        manifest = 'assets/mirror_moon_engine/ui/jx3_skin.json'
        with zipfile.ZipFile(previous) as a, zipfile.ZipFile(current) as b:
            for name in a.namelist():
                if name != manifest:
                    self.assertEqual(a.read(name), b.read(name), name)
            self.assertEqual({'assets/mirror_moon_engine/ui/jx3_bank_group_sources.json'}, set(b.namelist()) - set(a.namelist()))

    def test_native_box_right_bottom_enum_and_measured_extent_branch(self):
        binary = ROOT.parent / 'client-read/bin/zhcn_hd/bin64/KGUIX64.dll'
        data = binary.read_bytes()
        self.assertEqual('226c347df8cd49db7b3e5a76ed5233257e9c0eb9ad0a09643328207cdc4b86d4', hashlib.sha256(data).hexdigest())
        pe = struct.unpack_from('<I', data, 0x3c)[0]
        optional = pe + 24
        section_count = struct.unpack_from('<H', data, pe + 6)[0]
        optional_size = struct.unpack_from('<H', data, pe + 20)[0]
        sections = [struct.unpack_from('<IIII', data, optional + optional_size + i * 40 + 8) for i in range(section_count)]
        def raw(rva):
            return next(offset + rva - start for _, start, length, offset in sections if start <= rva < start + length)
        pointer, value = struct.unpack_from('<QQ', data, 0x65ee60)
        self.assertEqual(b'RIGHT_BOTTOM\0', data[raw(pointer - 0x180000000):raw(pointer - 0x180000000) + 13])
        self.assertEqual(8, value)
        self.assertEqual(0x103558, struct.unpack_from('<I', data, raw(0x1037b0) + 4 * (value - 1))[0])
        self.assertEqual(bytes.fromhex('f30f5c8c24a8000000'), data[raw(0x10356c):raw(0x10356c) + 9])
        self.assertEqual(bytes.fromhex('f30f5c8424a0000000'), data[raw(0x103575):raw(0x103575) + 9])


if __name__ == '__main__':
    unittest.main()
