import tempfile
import struct
import unittest
from pathlib import Path
from map_jx3_fonts import font_schemes


def metric_font():
    tables = {b'head': bytearray(20), b'hhea': bytearray(12),
              b'vhea': bytearray(36), b'vmtx': bytearray(4)}
    struct.pack_into('>H', tables[b'head'], 18, 256)
    struct.pack_into('>hhhH', tables[b'hhea'], 4, 230, -58, 0, 259)
    struct.pack_into('>H', tables[b'vhea'], 34, 1)
    struct.pack_into('>H', tables[b'vmtx'], 0, 256)
    data = bytearray(struct.pack('>IHHHH', 0x10000, 4, 0, 0, 0))
    offset = 12 + len(tables) * 16
    for tag, body in tables.items():
        data.extend(struct.pack('>4sIII', tag, 0, offset, len(body)))
        offset += len(body)
    data.extend(b''.join(tables.values()))
    return data


class OriginalFontSchemeTest(unittest.TestCase):
    def test_legacy_scheme_size_does_not_override_loaded_face_and_colors_ignore_case(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            schemes = root / 'ui/scheme/elem'
            schemes.mkdir(parents=True)
            (root / 'ui/Font').mkdir()
            (root / 'ui/Font/original.ttf').write_bytes(metric_font())
            (schemes / 'fontlist.ini').write_text('[0]\nFile=\\UI\\FONT\\ORIGINAL.TTF\nSize=16\n', encoding='utf-8')
            (schemes / 'font.ini').write_text('[0]\nFontID=0\nSize=0\nColor=White\n[10]\nFontID=0\nSize=18\nColor=Yellow2\n', encoding='utf-8')
            (schemes / 'color.txt').write_text('name\tr\tg\tb\nwhite\t240\t240\t240\nyellow2\t240\t240\t0\n', encoding='utf-8')
            result = font_schemes(root)
            self.assertEqual(8, result['0']['height'])
            self.assertEqual(8, result['10']['height'])
            self.assertEqual(0xfff0f000 - (1 << 32), result['10']['color'])
            self.assertEqual('ui/Font/original.ttf', result['10']['source'])
            self.assertFalse(result['10']['vertical'])
            self.assertEqual(9, result['10']['providerSize'])
            self.assertEqual(9, result['10']['lineHeight'])
            self.assertEqual(7.5, result['10']['baseline'])
            self.assertEqual(8, result['10']['verticalAdvance'])

    def test_font_level_vertical_uses_the_original_vmtx_advance_and_rounded_maximum_width(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            schemes = root / 'ui/scheme/elem'
            schemes.mkdir(parents=True)
            (root / 'face.ttf').write_bytes(metric_font())
            (schemes / 'fontlist.ini').write_text('[6]\nFile=face.ttf\nSize=15\nVertical=1\n')
            (schemes / 'font.ini').write_text('[42]\nFontID=6\nSize=0\nColor=white\n')
            (schemes / 'color.txt').write_text('name\tr\tg\tb\nwhite\t255\t255\t255\n')
            result = font_schemes(root)['42']
            self.assertTrue(result['vertical'])
            self.assertEqual(7.5, result['verticalAdvance'])
            self.assertEqual(8, result['columnWidth'])
            self.assertEqual(8.4375, result['providerSize'])
            self.assertEqual(8.5, result['lineHeight'])
            self.assertEqual(7, result['baseline'])


if __name__ == '__main__':
    unittest.main()
