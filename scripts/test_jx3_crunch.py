import hashlib
import io
import tempfile
import unittest
import zipfile
from pathlib import Path
from PIL import Image
from import_jx3_ui import build_pack
from jx3_crunch import decode, metadata, crc16


@unittest.skipUnless((Path(__file__).resolve().parent.parent / 'examples/acceptance/jx3-original-target-brackets.dds').is_file(), '原资源不上传；先在本机提取，缺素材时跳过而非通过')
class OriginalCrunchTextureTest(unittest.TestCase):
    fixture = Path(__file__).resolve().parent.parent / 'examples/acceptance/jx3-original-target-brackets.dds'

    def test_original_bitmap_keeps_colors_transparency_and_highest_resolution(self):
        raw = self.fixture.read_bytes()
        self.assertEqual((64, 64, 2), metadata(raw))
        image = decode(raw)
        self.assertEqual('b24e3e619e850555404060a9ff188ea0f0b2c452f66d76c3bd110595a6739ab9',
                         hashlib.sha256(image.tobytes()).hexdigest())
        self.assertEqual((0, 255), image.getchannel('A').getextrema())
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            (root / 'original.dds').write_bytes(raw)
            pack = root / 'original.zip'
            build_pack(root, {'clientVersion':'actual-1.5.0.9976-fixture',
                             'sprites':{'world/target_brackets':{'source':'original.dds'}}}, pack)
            with zipfile.ZipFile(pack) as archive:
                png = next(name for name in archive.namelist() if name.endswith('.png'))
                with Image.open(io.BytesIO(archive.read(png))) as converted:
                    self.assertEqual(image.tobytes(), converted.convert('RGBA').tobytes())

    def test_truncated_or_corrupt_source_is_rejected_before_native_transcode(self):
        raw = self.fixture.read_bytes()
        corrupt = bytearray(raw)
        corrupt[-10] ^= 1
        for value in (b'Hx', raw[:-1], bytes(corrupt), raw + b'extra'):
            with self.assertRaises(ValueError):
                metadata(value)

    def test_header_cannot_request_huge_images_cube_maps_or_bad_mipmap_offsets(self):
        raw = self.fixture.read_bytes()
        for offset, value in ((12, b'\xff\xff'), (17, b'\x06'), (18, b'\x03'),
                              (70, b'\xff\xff\xff\xff'), (19, b'\x00\x01')):
            corrupt = bytearray(raw)
            corrupt[offset:offset+len(value)] = value
            length = int.from_bytes(corrupt[2:4], 'big')
            corrupt[4:6] = crc16(corrupt[6:length]).to_bytes(2, 'big')
            with self.assertRaises(ValueError):
                metadata(bytes(corrupt))


if __name__ == '__main__':
    unittest.main()
