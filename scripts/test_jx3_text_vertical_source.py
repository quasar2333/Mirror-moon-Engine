"""Verify original font direction and vertical layout from read-only client sources."""
import unittest
from map_jx3_fonts import font_schemes, vertical_geometry
from jx3_ui_formats import read_layout
import test_jx3_text_source as gui
import test_jx3_text_spacing_source as engine


@unittest.skipUnless(gui.ROOT is not None, 'Original source sample unavailable')
class OriginalVerticalTextSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        gui.OriginalTextSourceTests.setUpClass()
        engine.OriginalTextSpacingSourceTests.setUpClass()
        cls.gui = gui.OriginalTextSourceTests()
        cls.engine = engine.OriginalTextSpacingSourceTests()

    def test_inherited_vertical_fonts_and_actual_martial_title(self):
        schemes = font_schemes(gui.ROOT)
        self.assertEqual(24, sum(v['vertical'] for v in schemes.values()))
        self.assertTrue(schemes['42']['vertical'])
        self.assertFalse(schemes['18']['vertical'])
        control = read_layout(gui.ROOT/'UI/Config/Default/NewSkillPanel.ini')['Text_QiXueName_22']
        self.assertEqual('42', control['FontScheme'])
        self.assertNotEqual('1', control.get('Vertical', '0'))
        self.assertEqual('22', control['Width'])
        self.assertEqual('92', control['Height'])

    def test_all_original_vertical_faces_have_uniform_em_advances(self):
        schemes = font_schemes(gui.ROOT)
        sources = {v['source'] for v in schemes.values() if v['vertical']}
        self.assertEqual(3, len(sources))
        for source in sources:
            advance, column = vertical_geometry(gui.ROOT/source)
            self.assertEqual(1, advance)
            self.assertGreaterEqual(column, 1)
        self.assertEqual(7.5, schemes['42']['verticalAdvance'])
        self.assertEqual(8, schemes['42']['columnWidth'])

    def test_native_font_init_keeps_vertical_bit_and_glyph_loader_uses_vertical_layout(self):
        self.engine.raw(0x180b91196, 'c1 e8 04')
        self.engine.raw(0x180b911a3, '88 87 98 08 00 00')
        self.engine.raw(0x180b916ed, '40 38 ae 98 08 00 00')
        self.engine.raw(0x180b916fb, '41 b8 14 02 01 00')
        self.engine.raw(0x180b9176d, '89 47 08')

    def test_control_or_font_direction_selects_vertical_metrics_in_single_line(self):
        self.gui.assertBytes(0x18011faaf, 'f6 81 2c 01 00 00 02')
        self.gui.assertBytes(0x18011fabb, '39 b3 2c 03 00 00')
        self.gui.assertBytes(0x18011fb64, 'f6 81 2c 01 00 00 02')
        self.gui.assertBytes(0x18011fb97, 'f3 0f 10 4b 2c')

    def test_multiline_vertical_fits_height_and_checks_width_after_appending_column(self):
        self.gui.assertBytes(0x1801211b8, 'f3 0f 10 4b 30')
        self.gui.assertBytes(0x18012138d, '41 ff c4')
        self.gui.assertBytes(0x180121390, 'f7 43 10 00 00 00 08')
        self.gui.assertBytes(0x18012139b, 'f3 0f 5c f8')
        self.gui.assertBytes(0x1801213a8, '41 0f 2f c4')

    def test_source_column_direction_has_a_distinct_left_to_right_origin(self):
        self.gui.assertBytes(0x180121595, '83 bb 30 03 00 00 00')
        self.gui.assertBytes(0x1801215b0, 'f3 0f 5c c8')
        self.gui.assertBytes(0x1801215b8, 'f3 45 0f 58 c2')
        self.gui.assertBytes(0x1801215bf, 'f3 41 0f 5c ca')
        self.gui.assertBytes(0x1801215c4, 'f3 0f 5c fe')


if __name__ == '__main__':
    unittest.main()
