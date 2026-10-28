"""New native font backend resources preserve every prior original UI asset."""
import hashlib
import json
import os
from pathlib import Path
import struct
import unittest
import zipfile
from map_jx3_fonts import font_schemes, font_geometry
import test_jx3_text_spacing_source as original

BASE = os.environ.get('JX3_FREETYPE_BASE_PACK')
PACK = os.environ.get('JX3_FREETYPE_PACK')
ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None


@unittest.skipUnless(BASE and PACK and ROOT, 'Both native font archives and original source required')
class FreeTypePackTests(unittest.TestCase):
    def test_previous_original_font_art_and_layout_bytes_are_preserved(self):
        with zipfile.ZipFile(BASE) as before, zipfile.ZipFile(PACK) as after:
            for name in before.namelist():
                self.assertEqual(before.read(name), after.read(name), name)
            additions = set(after.namelist()) - set(before.namelist())
            self.assertEqual(13, len(additions))
            self.assertTrue(all(n.startswith('assets/mirror_moon_engine/native/freetype/') or
                                n == 'assets/mirror_moon_engine/ui/jx3_native_fonts.json' for n in additions))

    def test_embedded_native_libraries_match_hashes_and_the_declared_cpu_architectures(self):
        expected = {'macos-x64', 'macos-arm64', 'windows-x64', 'windows-x86', 'windows-arm64',
                    'linux-x64', 'linux-arm32', 'linux-arm64'}
        with zipfile.ZipFile(PACK) as archive:
            runtime = json.loads(archive.read('assets/mirror_moon_engine/native/freetype/runtime.json'))
            self.assertEqual(expected, set(runtime['platforms']))
            for platform, entry in runtime['platforms'].items():
                data = archive.read('assets/mirror_moon_engine/'+entry['resource'])
                self.assertEqual(entry['sha256'], hashlib.sha256(data).hexdigest())
                if platform.startswith('windows'):
                    self.assertEqual(b'MZ', data[:2])
                    pe = struct.unpack_from('<I', data, 0x3c)[0]
                    self.assertEqual({'x64': 0x8664, 'x86': 0x14c, 'arm64': 0xaa64}[platform.split('-')[1]], struct.unpack_from('<H', data, pe+4)[0])
                elif platform.startswith('linux'):
                    self.assertEqual(b'\x7fELF', data[:4])
                    self.assertEqual({'x64': 62, 'arm32': 40, 'arm64': 183}[platform.split('-')[1]], struct.unpack_from('<H', data, 18)[0])
                else:
                    self.assertEqual(b'\xcf\xfa\xed\xfe', data[:4])
                    self.assertEqual(0x100000c if platform.endswith('arm64') else 0x1000007, struct.unpack_from('<I', data, 4)[0])
            self.assertIn(b'FreeType Project', archive.read('assets/mirror_moon_engine/native/freetype/notice.txt'))
            self.assertIn(b'The FreeType Project LICENSE', archive.read('assets/mirror_moon_engine/native/freetype/licenses/ftl.txt'))

    def test_native_font_manifest_is_bound_to_the_four_unchanged_original_faces(self):
        with zipfile.ZipFile(PACK) as archive:
            faces = json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_native_fonts.json'))['faces']
            self.assertEqual(4, len(faces))
            for scheme in font_schemes(ROOT).values():
                raw = (ROOT/scheme['source']).read_bytes()
                digest = hashlib.sha256(raw).hexdigest()
                self.assertEqual(raw, archive.read('assets/mirror_moon_engine/font/'+digest+'.ttf'))
                fields = faces['mirror_moon_engine:'+digest+'.ttf']
                self.assertEqual(digest, fields['sha256'])
                geometry = font_geometry(ROOT/scheme['source'])
                for key in ('units', 'ascent', 'descent'):
                    self.assertEqual(geometry[key], fields[key])

    def test_source_loads_rendered_glyphs_and_caches_integer_slot_advances(self):
        original.OriginalTextSpacingSourceTests.setUpClass()
        engine = original.OriginalTextSpacingSourceTests()
        engine.raw(0x180b916f4, 'b8 04 02 01 00')
        engine.raw(0x180b9174e, '8b 40 58')
        engine.raw(0x180b91761, '8b 40 5c')
        engine.raw(0x180b9198a, 'b8 00 02 01 00')
        engine.raw(0x180b91a2b, 'e8 10 e3 4d ff')


if __name__ == '__main__':
    unittest.main()
