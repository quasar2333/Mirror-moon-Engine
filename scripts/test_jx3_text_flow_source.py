"""Verify original horizontal multiline rules by reading the client DLL and INI only."""
import configparser
import struct
import unittest
import test_jx3_text_source as original


@unittest.skipUnless(original.ROOT is not None, 'Original source sample unavailable')
class OriginalTextFlowSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        original.OriginalTextSourceTests.setUpClass()
        cls.source = original.OriginalTextSourceTests()

    def raw(self, address, expected):
        value = bytes.fromhex(expected)
        self.assertEqual(value, self.source.data(address, len(value)))

    def test_multiline_dispatch_and_original_function_identity(self):
        self.raw(0x18011f875, 'f7 43 10 00 00 20 00')
        self.raw(0x18011f88c, 'e8 1f 0f 00 00')
        name = b'UI::KItemText::FormatMultiLineHorizontal\0'
        self.assertEqual(name, self.source.data(0x1805b4858, len(name)))

    def test_spacing_and_font_height_round_with_half_then_floorf(self):
        self.raw(0x1801207c8, 'f3 0f 10 81 f0 02 00 00')
        self.raw(0x1801207f8, 'f3 41 0f 58 c1')
        self.raw(0x180120821, 'e8 17 ae 3b 00')
        self.raw(0x1801208ff, 'e8 4c 15 00 00')
        self.raw(0x180120904, 'f3 41 0f 58 c1')
        self.raw(0x180120909, 'e8 2f ad 3b 00')
        self.raw(0x180121ec7, 'ff 90 c8 01 00 00')

    def test_linefeed_and_postappend_height_limit_use_original_tolerance(self):
        self.assertEqual(b'\n\0\0\0', self.source.data(0x1805b4818, 4))
        self.raw(0x180120a0a, '66 83 3e 0a')
        self.raw(0x180120b59, '66 41 83 ff 0a')
        self.raw(0x180120b7d, 'f7 43 10 00 00 00 08')
        self.raw(0x180120b91, 'f3 0f 5c 43 30')
        self.assertAlmostEqual(.1, struct.unpack('<f', self.source.data(0x1805e6088, 4))[0])

    def test_block_alignment_subtracts_one_trailing_gap_before_centering(self):
        self.raw(0x180120c73, '0f 5b c0')
        self.raw(0x180120c76, 'f3 0f 59 d0')
        self.raw(0x180120c7e, 'f3 41 0f 58 c8')
        self.raw(0x180120ca7, 'f3 41 0f 58 d0')
        self.raw(0x180120cac, 'f3 41 0f 59 d1')
        self.raw(0x180120cb8, 'e8 80 a9 3b 00')
        self.raw(0x180120df1, '45 0f 4e c4')
        self.raw(0x180120ed8, 'e8 33 14 00 00')

    def test_closing_punctuation_table_and_martial_category_declaration(self):
        selectors = self.source.data(0x18011e280, 26)
        targets = struct.unpack('<II', self.source.data(0x18011e278, 8))
        accepted = [chr(0x21+i) for i, selector in enumerate(selectors) if targets[selector] == 0x11e244]
        self.assertEqual(['!', '%', ')', ',', '.', ':'], accepted)
        self.raw(0x18011e23a, 'b8 03 04 01 00')
        self.raw(0x18011e26e, '83 fa 20')
        ini = configparser.RawConfigParser(strict=False, interpolation=None)
        ini.optionxform = str
        ini.read_string((original.ROOT/'UI/Config/Default/NewSkillPanel.ini').read_text(encoding='gb18030'))
        row = ini['Text_KungFuName']
        self.assertEqual(('17', '81', '-2', '0', '1'), tuple(row[v] for v in ['Width', 'Height', 'RowSpacing', 'FontSpacing', 'MultiLine']))
        self.assertEqual('0', row.get('Vertical', '0'))


if __name__ == '__main__':
    unittest.main()
