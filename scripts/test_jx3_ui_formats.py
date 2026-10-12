import struct
import tempfile
import unittest
from pathlib import Path
from jx3_ui_formats import read_uitex, state_frame


def atlas(frame=(0, 0, 0, 16, 16), group=(0, 100), version=2):
    header = b'UI' + bytes([version, 0]) + struct.pack('<5I', 16, 16, 1, 1, 0)
    filename = b'original.tga'.ljust(64, b'\0')
    prefix = struct.pack('<I', 0) if version == 2 else b''
    return header + filename + struct.pack('<5I', *frame) + prefix + struct.pack('<3I', 1, *group)


class OriginalMetadataTests(unittest.TestCase):
    def parse(self, data):
        with tempfile.TemporaryDirectory() as temporary:
            path = Path(temporary) / 'sample.uitex'
            path.write_bytes(data)
            return read_uitex(path)

    def test_original_group_maps_to_frame_and_preserves_duration(self):
        result = self.parse(atlas(group=(0, 73)))
        self.assertEqual(result['animationGroups'], [[{'frame': 0, 'duration': 73}]])
        self.assertEqual(state_frame(result, 0), 0)

    def test_v1_uses_its_original_group_offset_and_retains_timing(self):
        result = self.parse(atlas(group=(0, 73), version=1))
        self.assertEqual(result['version'], 1)
        self.assertEqual(result['frames'], [[0, 0, 16, 16]])
        self.assertEqual(result['animationGroups'], [[{'frame': 0, 'duration': 73}]])
        with self.assertRaises(ValueError):
            self.parse(atlas(version=1)[:-1])

    def test_invisible_original_placeholder_is_valid_metadata(self):
        result = self.parse(atlas(frame=(0, 0, 0, 0, 0)))
        self.assertEqual(result['frames'][0], [0, 0, 0, 0])

    def test_truncation_and_outside_frames_are_rejected(self):
        for data in [atlas()[:-1], atlas(frame=(0, 15, 0, 2, 16)), atlas(group=(1, 100))]:
            with self.assertRaises(ValueError):
                self.parse(data)

    def test_unverified_formats_and_extra_bytes_are_rejected(self):
        for data in [b'UI\x03\x00' + atlas()[4:], atlas() + b'\0', b'UI\x01\x00' + atlas()[4:]]:
            with self.assertRaises(ValueError):
                self.parse(data)


if __name__ == '__main__':
    unittest.main()
