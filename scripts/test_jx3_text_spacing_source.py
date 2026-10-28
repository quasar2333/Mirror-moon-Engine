"""Read original glyph-gap arithmetic without running the engine."""
import configparser
import struct
import unittest
import test_jx3_text_source as original


@unittest.skipUnless(original.ROOT is not None, 'Original source sample unavailable')
class OriginalTextSpacingSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        original.OriginalTextSourceTests.setUpClass()
        cls.gui = original.OriginalTextSourceTests()
        cls.binary = (original.ROOT.parent/'client-read/bin/zhcn_hd/bin64/KG3DEngineDX11EX64.dll').read_bytes()
        b=cls.binary;pe=struct.unpack_from('<I',b,0x3c)[0];o=pe+24
        cls.base=struct.unpack_from('<Q',b,o+24)[0];st=o+struct.unpack_from('<H',b,pe+20)[0];cls.sections=[]
        for i in range(struct.unpack_from('<H',b,pe+6)[0]):
            _,rva,size,raw=struct.unpack_from('<IIII',b,st+i*40+8);cls.sections.append((rva,size,raw))
    def data(self,address,length):
        rva=address-self.base
        at=next(raw+rva-start for start,size,raw in self.sections if start<=rva<start+size)
        return self.binary[at:at+length]
    def raw(self,address,expected):
        b=bytes.fromhex(expected);self.assertEqual(b,self.data(address,len(b)))

    def test_text_extent_core_identity_and_gap_scale(self):
        name=b'KG3D_TextFormat::GetTextExtent\0'
        self.assertEqual(name,self.data(0x1821f3e28,len(name)))
        self.raw(0x180b90961,'44 0f 28 d3')
        self.raw(0x180b9097c,'f3 45 0f 59 d3')

    def test_first_glyph_skips_the_gap_and_later_glyphs_add_it(self):
        self.raw(0x180b90ae5,'85 db')
        self.raw(0x180b90ae7,'74 0a')
        self.raw(0x180b90ae9,'f3 41 0f 58 f2')
        self.raw(0x180b90aee,'f3 41 0f 58 fa')
        self.raw(0x180b90b30,'ff c3')

    def test_candidate_overflow_does_not_commit_the_glyph_to_the_fitted_prefix(self):
        self.raw(0x180b90b2e,'77 12')
        self.raw(0x180b90b36,'44 0f 28 ce')
        self.raw(0x180b90b3a,'44 0f 28 c7')
        self.raw(0x180b90b42,'41 89 5d 00')

    def test_original_font_spacing_field_is_scaled_and_horizontal_gap_is_rounded(self):
        self.assertEqual(bytes.fromhex('f3 0f 10 87 cc 05 00 00'),self.gui.data(0x18011e62a,8))
        self.assertEqual(bytes.fromhex('f3 0f 59 87 34 05 00 00'),self.gui.data(0x18011e632,8))
        self.assertEqual(bytes.fromhex('f3 0f 10 83 f4 02 00 00'),self.gui.data(0x18012082a,8))
        self.assertEqual(bytes.fromhex('f3 41 0f 58 c1'),self.gui.data(0x180120832,5))

    def test_real_illustration_gap_and_font_level_vertical_flags_are_distinct(self):
        root=original.ROOT
        def ini(path):
            result=configparser.RawConfigParser(strict=False,interpolation=None);result.optionxform=str
            result.read_string((root/path).read_text(encoding='gb18030'));return result
        ui=ini('UI/Config/Default/NewSkillPanel.ini')
        self.assertEqual('-1',ui['Text_IllustrateContent']['FontSpacing'])
        self.assertEqual('1',ui['Text_IllustrateContent']['MultiLine'])
        schemes=ini('UI/Scheme/Elem/font.ini');faces=ini('UI/Scheme/Elem/fontlist.ini')
        self.assertEqual('1',faces[schemes['42']['FontID']]['Vertical'])
        self.assertEqual('0',faces[schemes['18']['FontID']]['Vertical'])


if __name__ == '__main__':
    unittest.main()
