"""Read original single-line Text flags/ellipsis/alignment without executing the DLL."""
import os
from pathlib import Path
import struct
import unittest

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None

@unittest.skipUnless(ROOT is not None,'Original source sample unavailable')
class OriginalTextSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.binary=(ROOT.parent/'client-read/bin/zhcn_hd/bin64/KGUIX64.dll').read_bytes()
        d=cls.binary;pe=struct.unpack_from('<I',d,0x3c)[0];opt=pe+24
        cls.base=struct.unpack_from('<Q',d,opt+24)[0]
        start=opt+struct.unpack_from('<H',d,pe+20)[0];cls.sections=[]
        for i in range(struct.unpack_from('<H',d,pe+6)[0]):
            size,rva,rawSize,raw=struct.unpack_from('<IIII',d,start+i*40+8)
            cls.sections.append((rva,rawSize,raw))
        cls.importRva=struct.unpack_from('<I',d,opt+120)[0]
    @classmethod
    def offset(cls,address):
        rva=address-cls.base
        return next(raw+rva-start for start,size,raw in cls.sections if start<=rva<start+size)
    def data(self,address,length):
        at=self.offset(address);return self.__class__.binary[at:at+length]
    def assertBytes(self,address,expected):
        raw=bytes.fromhex(expected);self.assertEqual(raw,self.data(address,len(raw)))

    def test_ini_loader_requests_show_all_default_one_and_auto_etc_zero(self):
        self.assertBytes(0x1800b9a7a,'41 b9 01 00 00 00')
        self.assertBytes(0x1800b941b,'45 33 c9')
        self.assertEqual(b'ShowAll\0',self.data(0x1805ab848,8))
        self.assertEqual(b'AutoEtc\0',self.data(0x1805ab7d8,8))

    def test_text_loader_binds_separate_show_all_and_auto_etc_flags(self):
        self.assertBytes(0x18011e6f0,'8b 87 d4 05 00 00')
        self.assertBytes(0x18011e701,'0f ba e9 1a')
        self.assertBytes(0x18011e878,'83 bf e0 05 00 00 00')
        self.assertBytes(0x18011e881,'81 4b 10 00 00 00 08')

    def test_show_all_uses_whole_string_path_before_width_limited_path(self):
        self.assertBytes(0x18011fa49,'f7 43 10 00 00 00 08')
        self.assertBytes(0x18011fa60,'0f 84 c3 00 00 00')
        self.assertBytes(0x18011fb16,'41 ff 92 d0 01 00 00')
        self.assertBytes(0x18011fb97,'f3 0f 10 4b 2c')
        self.assertBytes(0x18011fbe7,'41 ff 92 68 03 00 00')

    def test_ellipsis_is_one_u2026_and_replaces_last_fitted_glyph(self):
        self.assertBytes(0x1805a8c2c,'26 20 00 00')
        self.assertBytes(0x180122379,'c7 87 98 00 00 00 01 00 00 00')
        self.assertBytes(0x18011fcf3,'44 8d 78 ff')
        self.assertBytes(0x18011fc41,'f3 0f 5c 8d 90 01 00 00')
        self.assertBytes(0x18011fda3,'f3 0f 10 85 90 01 00 00')

    def test_alignment_uses_float_gap_half_factor_and_floorf_import(self):
        self.assertEqual(.5,struct.unpack('<f',self.data(0x1805e60a4,4))[0])
        self.assertBytes(0x18011fc49,'f3 41 0f 59 c8')
        self.assertBytes(0x18011fc55,'e8 e3 b9 3b 00')
        self.assertBytes(0x1804db63d,'ff 25 d5 c8 00 00')
        d=self.__class__.binary;at=self.offset(self.base+self.importRva);found=None
        while True:
            original,_,_,name,first=struct.unpack_from('<IIIII',d,at)
            if not name:break
            thunk=self.offset(self.base+(original or first));i=0
            while (entry:=struct.unpack_from('<Q',d,thunk+i*8)[0]):
                if self.base+first+i*8==0x1804e7f18:
                    start=self.offset(self.base+entry)+2;found=d[start:d.index(b'\0',start)].decode()
                i+=1
            at+=20
        self.assertEqual('floorf',found)

if __name__=='__main__':unittest.main()
