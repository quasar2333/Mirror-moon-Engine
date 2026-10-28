"""Original MessageBox image modes, pixels and ornament containment; no client Lua execution."""
import configparser
import hashlib
import io
import json
import os
from pathlib import Path
import unittest
import zipfile
from PIL import Image
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_uitex

PREFIX = 'assets/mirror_moon_engine/'


class MessageBackgroundSourceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        cls.pack = Path(os.environ['JX3_MESSAGE_PACK'])
        cls.raw = (cls.source / 'UI/Config/Default/MessageBox/MessageBox.ini').read_bytes()
        cls.layout = configparser.ConfigParser(strict=False)
        cls.layout.optionxform = str
        cls.layout.read_string(cls.raw.decode('gb18030'))

    def test_original_config_uses_nine_slice_and_separate_glass_not_a_flat_background(self):
        with zipfile.ZipFile(self.pack) as pack:
            skin = json.loads(pack.read(PREFIX + 'ui/jx3_skin.json'))
            path = 'assets/' + skin['layouts']['message_box'].replace(':', '/', 1)
            self.assertEqual(self.raw, pack.read(path))
        self.assertEqual('10', self.layout['Image_Bg']['ImageType'])
        self.assertEqual('255', self.layout['Image_Bg']['Alpha'])
        self.assertEqual('true,56,true,20', self.layout['Image_Bg']['StretchAnchorArgs'])
        self.assertEqual('16', self.layout['Image_BgPopUp_Glassmorphism']['ImageType'])
        for section in ['Image_Bg_OrnamentCenterUp', 'Image_Bg_OrnamentCenterDown']:
            self.assertEqual('1', self.layout[section]['AutoSize'])

    def test_all_three_frames_and_rgba_pixels_match_original_atlases(self):
        with zipfile.ZipFile(self.pack) as pack:
            skin = json.loads(pack.read(PREFIX + 'ui/jx3_skin.json'))
            for section in ['Image_Bg', 'Image_Bg_OrnamentCenterUp', 'Image_Bg_OrnamentCenterDown']:
                control = self.layout[section]
                source_atlas = self.source / control['Image'].replace('\\', '/')
                atlas = read_uitex(source_atlas)
                sprite = skin['sprites']['message_box/' + section.lower()]
                self.assertEqual(atlas['frames'][int(control['Frame'])], [sprite[k] for k in ['u', 'v', 'width', 'height']])
                with Image.open(source_atlas.parent / atlas['texture']) as original, Image.open(io.BytesIO(
                        pack.read('assets/' + sprite['texture'].replace(':', '/', 1)))) as imported:
                    self.assertEqual(original.size, imported.size)
                    self.assertEqual(original.convert('RGBA').tobytes(), imported.convert('RGBA').tobytes())

    def test_source_checks_both_ornament_corners_before_showing_them(self):
        raw = (self.source / 'UI/Config/Default/MessageBox.lua').read_bytes()
        reader = Reader(raw)
        reader.function()
        candidates = [i for i, row in enumerate(reader.prototypes) if {'PtInItem', 'Image_Bg_OrnamentCenterUp',
                'Image_Bg_OrnamentCenterDown'}.issubset(row['stringConstants'])]
        self.assertEqual(1, len(candidates))
        code, constants = reader.bytecode[candidates[0]]
        calls = []
        for instruction in code:
            operand = (instruction >> 14) & 511
            if instruction & 63 == 11 and operand & 256:
                calls.append(constants[operand & 255])
        self.assertEqual(4, calls.count('PtInItem'))
        with zipfile.ZipFile(self.pack) as pack:
            self.assertEqual(raw, pack.read(PREFIX + 'ui/source_layouts/' + hashlib.sha256(raw).hexdigest() + '.lua'))


if __name__ == '__main__':
    unittest.main()
