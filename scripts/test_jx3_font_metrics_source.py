"""Original em/line metrics and Minecraft's different TTF normalization."""
import os
from pathlib import Path
import unittest
import zipfile
from map_jx3_fonts import font_geometry, font_schemes
from jx3_ui_formats import read_layout
import test_jx3_text_source as gui
import test_jx3_text_spacing_source as engine

MC_JAR = Path(os.environ['JX3_MINECRAFT_JAR']) if os.environ.get('JX3_MINECRAFT_JAR') else None


@unittest.skipUnless(gui.ROOT and MC_JAR, 'Original source and mapped Minecraft JAR required')
class OriginalFontMetricsSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        gui.OriginalTextSourceTests.setUpClass()
        engine.OriginalTextSpacingSourceTests.setUpClass()
        cls.gui = gui.OriginalTextSourceTests()
        cls.engine = engine.OriginalTextSpacingSourceTests()

    def test_original_faces_have_different_em_and_line_spans(self):
        expected = {'fzht_GBK.ttf': (230, -58, 288), 'fzxk.ttf': (228, -59, 287),
                    'FangZhengKaiTi-GBK.ttf': (221, -57, 278), 'fzjz.ttf': (229, -71, 325)}
        for name, values in expected.items():
            geometry = font_geometry(gui.ROOT/'UI/Font'/name)
            self.assertEqual(256, geometry['units'])
            self.assertEqual(values, tuple(geometry[k] for k in ('ascent', 'descent', 'line')))

    def test_provider_size_preserves_the_original_em_advance(self):
        schemes = font_schemes(gui.ROOT)
        for scheme in schemes.values():
            geometry = font_geometry(gui.ROOT/scheme['source'])
            normalized_em = scheme['providerSize'] * geometry['units'] / (geometry['ascent'] - geometry['descent'])
            self.assertAlmostEqual(scheme['height'], normalized_em)
        self.assertEqual(8.4375, schemes['18']['providerSize'])

    def test_real_legacy_scheme_sizes_do_not_replace_the_loaded_fontid(self):
        folder = gui.ROOT/'UI/Scheme/Elem'
        styles = read_layout(folder/'font.ini')
        faces = read_layout(folder/'fontlist.ini')
        schemes = font_schemes(gui.ROOT)
        different = []
        for name, scheme in schemes.items():
            style = styles[name]
            size = int(faces[style['FontID']]['Size'])
            self.assertEqual(size/2, scheme['height'], name)
            if int(style.get('Size', '0')) not in (0, size):
                different.append(name)
        self.assertEqual(58, len(different))
        self.assertEqual(7.5, schemes['10']['height'])
        self.assertEqual(schemes['18']['providerSize'], schemes['51']['providerSize'])

    def test_set_font_scheme_reads_fontid_and_separate_style_fields(self):
        self.gui.assertBytes(0x18011f12c, '48 c1 e7 06')
        self.gui.assertBytes(0x18011f146, '8b 0f')
        self.gui.assertBytes(0x18011f16c, '89 8b fc 02 00 00')
        self.gui.assertBytes(0x18011f178, '48 63 47 10')
        self.gui.assertBytes(0x18011f222, '0f b7 57 08')
        self.gui.assertBytes(0x18011f24f, '0f b7 57 0c')
        self.gui.assertBytes(0x18011f266, 'f3 0f 5f 57 3c')

    def test_original_line_height_baseline_and_vertical_advance_are_distinct(self):
        scheme = font_schemes(gui.ROOT)['18']
        self.assertEqual((7.5, 8.5, 6.73828125, 7, 7.5, 8), tuple(scheme[k] for k in
                         ('height', 'lineHeight', 'ascent', 'baseline', 'verticalAdvance', 'columnWidth')))

    def test_native_init_ceils_ascender_and_line_height_into_separate_fields(self):
        self.engine.raw(0x180b9104a, 'f3 0f 59 35 1a 1b 72 01')
        self.engine.raw(0x180b9108c, '0f bf 48 6a')
        self.engine.raw(0x180b91098, '83 c0 3f')
        self.engine.raw(0x180b910a7, '89 47 54')
        self.engine.raw(0x180b910b1, '0f bf 48 6e')
        self.engine.raw(0x180b910ba, '83 c0 3f')
        self.engine.raw(0x180b910c9, '89 47 50')

    def test_kgui_loader_uses_size_and_face_index_then_global_font_scaling(self):
        self.assertEqual(b'Size\0', self.gui.data(0x1805e2d34, 5))
        self.assertEqual(b'FaceIndex\0', self.gui.data(0x1805e2d40, 10))
        self.gui.assertBytes(0x1801f5422, '44 8b 4b f8')
        self.gui.assertBytes(0x1801f5431, '8b 43 fc')
        self.gui.assertBytes(0x1801f544a, 'f3 0f 59 46 48')

    def test_minecraft_provider_really_uses_pixel_height_not_em_size(self):
        with zipfile.ZipFile(MC_JAR) as jar:
            provider = jar.read('com/mojang/blaze3d/font/TrueTypeGlyphProvider.class')
            glyph = jar.read('com/mojang/blaze3d/font/TrueTypeGlyphProvider$Glyph.class')
        self.assertIn(b'stbtt_ScaleForPixelHeight', provider)
        self.assertIn(b'stbtt_GetFontVMetrics', provider)
        self.assertIn(b'bearingY', glyph)
        self.assertIn(b'oversample', glyph)


if __name__ == '__main__':
    unittest.main()
