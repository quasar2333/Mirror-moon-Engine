import json
import os
from pathlib import Path
import unittest
import zipfile
from jx3_ui_formats import read_layout
from map_jx3_fonts import font_colors


class FontProjectionSourceTest(unittest.TestCase):
    def test_every_nonzero_original_projection_is_preserved_with_its_exact_color(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        styles = read_layout(source / 'UI/Scheme/Elem/font.ini'); colors = font_colors(source)
        with zipfile.ZipFile(os.environ['JX3_PROJECTION_PACK']) as pack:
            skin = json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            actual = {name: value for name, value in skin['fontSchemes'].items() if value.get('projectionSize')}
            expected = {name: value for name, value in styles.items() if int(value.get('ProjectionSize', 0))}
            self.assertEqual(set(expected), set(actual)); self.assertEqual(149, len(actual))
            for name, style in expected.items():
                self.assertEqual(int(style['ProjectionSize']), actual[name]['projectionSize'])
                self.assertEqual(colors[style['ProjectionColor'].casefold()], actual[name]['projectionColor'])
            self.assertEqual(28, sum(bool(value.get('borderSize')) for value in actual.values()))
            self.assertEqual(121, sum(not value.get('borderSize') for value in actual.values()))

    def test_only_the_projection_metadata_changes(self):
        path = 'assets/mirror_moon_engine/ui/jx3_skin.json'
        with zipfile.ZipFile(os.environ['JX3_PROJECTION_BASE_PACK']) as old, zipfile.ZipFile(os.environ['JX3_PROJECTION_PACK']) as new:
            self.assertEqual(set(old.namelist()), set(new.namelist()))
            for name in old.namelist():
                if name != path:
                    self.assertEqual(old.read(name), new.read(name), name)
            before, after = json.loads(old.read(path)), json.loads(new.read(path))
            for style in after['fontSchemes'].values():
                style.pop('projectionSize', None); style.pop('projectionColor', None)
            self.assertEqual(before, after)

    def test_native_consumer_adds_size_to_both_axes_before_the_body(self):
        binary = Path(os.environ['JX3_NATIVE_BIN']) / 'KG3DEngineDX11EX64.dll'
        raw = binary.read_bytes()
        # Original instruction sequence is preserved as evidence, not executed.
        projection = bytes.fromhex('8b432441ffc689018b43300344f5008941048b44f504034330894108')
        body = bytes.fromhex('8b43204c8d6b588901')
        self.assertIn(projection, raw)
        self.assertIn(body, raw)
        offset = raw.index(projection)
        self.assertLess(raw.index(body, offset) - offset, 1024)
        # Native outline path clears projection color and size before the fallback projection branch.
        self.assertIn(bytes.fromhex('4489632c44896338'), raw)


if __name__ == '__main__':
    unittest.main()
