from pathlib import Path
import tempfile
import unittest

from read_jx3_snapshot import stored_relative_path


class SnapshotStagingTest(unittest.TestCase):
    def test_unicode_source_can_be_saved_without_any_non_ascii_filesystem_component(self):
        source = 'Data/source/player/M2/部件/Mdl/M2_player.mdl'
        relative = stored_relative_path(source, True)
        self.assertTrue(relative.as_posix().isascii())
        self.assertEqual(relative.parts[0], 'files')
        data = b'original binary model\x00\xff'
        with tempfile.TemporaryDirectory() as directory:
            output = Path(directory) / relative
            output.parent.mkdir(parents=True)
            output.write_bytes(data)
            self.assertEqual(output.read_bytes(), data)
        self.assertEqual(stored_relative_path(source), Path(source))

    def test_distinct_chinese_resource_paths_keep_separate_staging_files(self):
        one = stored_relative_path('Data/部件/模型.mdl', True)
        two = stored_relative_path('Data/部件/模型.mesh', True)
        three = stored_relative_path('Data/其他/模型.mdl', True)
        self.assertEqual(len({one, two, three}), 3)
        self.assertEqual(one, stored_relative_path('Data/部件/模型.mdl', True))

    def test_unsafe_paths_are_rejected_in_both_output_modes(self):
        for source in ['/absolute/model.mdl', '../model.mdl', 'Data/../model.mdl', 'C:/model.mdl']:
            for flat in (False, True):
                with self.subTest(source=source, flat=flat), self.assertRaises(ValueError):
                    stored_relative_path(source, flat)


if __name__ == '__main__':
    unittest.main()
