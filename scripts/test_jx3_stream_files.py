import hashlib
import os
from pathlib import Path
import struct
import unittest
import zlib

from fetch_jx3_stream_files import decode_record, location, version_map

ROOT = Path(os.environ['JX3_STREAM_RECORDS']) if os.environ.get('JX3_STREAM_RECORDS') else None
GOLD_HEADER = bytes.fromhex('9c01e70300552801000000004a0700004a070000300a')
ARROW_HEADER = bytes.fromhex('9c01e70300a80c01000000007806000066060000320a')
COMPACT_DDS_HEADER = bytes.fromhex('d408e703008934010000000038ab0000bf560000320a')


class StreamMetadataTest(unittest.TestCase):
    def test_native_directory_position_yields_only_the_required_record_range(self):
        self.assertEqual((412, 999, '000.dat', 19420416, 2048, 1866, 1866), location(GOLD_HEADER))

    def test_unsupported_compression_or_unbounded_lengths_are_rejected(self):
        for raw in [b'', GOLD_HEADER[:-1]]:
            with self.assertRaises(ValueError): location(raw)
        for offset, value in [(12, 0), (16, 0), (12, 33 * 1024 * 1024)]:
            raw = bytearray(GOLD_HEADER)
            struct.pack_into('<I', raw, offset, value)
            with self.assertRaises(ValueError): location(raw)
        raw = bytearray(GOLD_HEADER)
        raw[20] = 0x31
        with self.assertRaises(ValueError): location(raw)

    def test_truncated_duplicate_and_path_injected_version_tags_are_rejected(self):
        valid = struct.pack('<II', 412, 10) + b'1.0.0.2323'
        self.assertEqual({412: '1.0.0.2323'}, version_map(valid))
        for raw in [valid[:-1], valid + valid, struct.pack('<II', 1, 7) + b'../data', b'\0']:
            with self.assertRaises(ValueError): version_map(raw)


@unittest.skipUnless(ROOT is not None and (ROOT / 'target-stream-record.bin').is_file(),
                     'Original private CDN record is required; skipped source checks are not a pass')
class OriginalStreamRecordsTest(unittest.TestCase):
    def test_original_gold_record_matches_the_handoff_source_sha256(self):
        data = decode_record((ROOT / 'target-stream-record.bin').read_bytes(), GOLD_HEADER)
        self.assertEqual('d69b0d5aa957c0c1d3a17afe0012bb9441d2b6d496a328c3bddc6616ff5113ee', hashlib.sha256(data).hexdigest())

    def test_original_compressed_arrow_matches_the_handoff_source_sha256(self):
        data = decode_record((ROOT / 'arrow60-stream-record.bin').read_bytes(), ARROW_HEADER)
        self.assertEqual('f5edfaa30fe10a3fac82ada94a75c57ebe64b4baaf43185fe8f6a24ab10b54dc', hashlib.sha256(data).hexdigest())

    def test_corrupted_storage_crc_md5_version_and_payload_boundaries_are_rejected(self):
        original = (ROOT / 'target-stream-record.bin').read_bytes()
        variants = [original[:-1]]
        bad = bytearray(original);bad[100] ^= 1;variants.append(bad)
        bad = bytearray(original);bad[23] ^= 1
        struct.pack_into('<I', bad, 4, zlib.crc32(bad[12:39]))
        struct.pack_into('<I', bad, 0, zlib.crc32(bad[12:1905]));variants.append(bad)
        bad = bytearray(original);bad[4] ^= 1;variants.append(bad)
        bad = bytearray(original);bad[20] ^= 1;variants.append(bad)
        bad = bytearray(original);bad[22] = 8;variants.append(bad)
        for raw in variants:
            with self.assertRaises(ValueError): decode_record(raw, GOLD_HEADER)


@unittest.skipUnless(ROOT is not None and (ROOT / 'model52-first-texture-stream-record.bin').is_file(),
                     'Original compacted DDS record is required; skipped source checks are not a pass')
class CompactedOriginalStreamRecordTest(unittest.TestCase):
    def test_registered_older_content_in_a_newer_container_retains_original_dds_bytes(self):
        record = (ROOT / 'model52-first-texture-stream-record.bin').read_bytes()
        data = decode_record(record, COMPACT_DDS_HEADER, {22, 2260})
        self.assertEqual(b'DDS ', data[:4])
        self.assertEqual(43832, len(data))
        self.assertEqual('408750ddbd4e4445963a69196e8288c00898fc0aaa2fc9d108b9592468a73789', hashlib.sha256(data).hexdigest())
        with self.assertRaisesRegex(ValueError, 'version mismatch'):
            decode_record(record, COMPACT_DDS_HEADER)

    def test_unregistered_or_newer_content_versions_are_rejected_even_with_repaired_crcs(self):
        record = (ROOT / 'model52-first-texture-stream-record.bin').read_bytes()
        with self.assertRaisesRegex(ValueError, 'version mismatch'):
            decode_record(record, COMPACT_DDS_HEADER, {2260})
        changed = bytearray(record);struct.pack_into('<H', changed, 20, 2261)
        struct.pack_into('<I', changed, 4, zlib.crc32(changed[12:39]))
        struct.pack_into('<I', changed, 0, zlib.crc32(changed[12:39 + struct.unpack_from('<I', changed, 16)[0]]))
        with self.assertRaisesRegex(ValueError, 'version mismatch'):
            decode_record(changed, COMPACT_DDS_HEADER, {2260, 2261})

    def test_metadata_crc_is_required_even_when_content_crc_still_matches(self):
        changed = bytearray((ROOT / 'model52-first-texture-stream-record.bin').read_bytes());changed[4] ^= 1
        with self.assertRaisesRegex(ValueError, 'header CRC mismatch'):
            decode_record(changed, COMPACT_DDS_HEADER, {22, 2260})


if __name__ == '__main__':
    unittest.main()
