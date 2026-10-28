import unittest

from jx3_texture_lods import candidates, select, TextureLevel


class OriginalTextureLevelTest(unittest.TestCase):
    def test_native_level_name_replaces_the_authoring_extension_and_retains_chinese_paths(self):
        path = r'data\source\player\F2\部件\f2裸体模型\f2_meta_face.tga'
        result = candidates(path, 2)
        self.assertEqual([
            TextureLevel('data/source/player/F2/部件/f2裸体模型/f2_meta_face.hdd2', 2),
            TextureLevel('data/source/player/F2/部件/f2裸体模型/f2_meta_face.hdd1', 1),
            TextureLevel('data/source/player/F2/部件/f2裸体模型/f2_meta_face.dds', 0),
            TextureLevel('data/source/player/F2/部件/f2裸体模型/f2_meta_face.tga', -1),
        ], result)

    def test_highest_present_original_level_wins_and_actual_source_case_is_preserved(self):
        present = ['Data/Body.dds', 'Data/BODY.hdd2', 'Data/Body.hdd4', 'Data/Body.tga']
        self.assertEqual(TextureLevel('Data/Body.hdd4', 4), select('data/body.tga', present))
        self.assertEqual(TextureLevel('Data/BODY.hdd2', 2), select('data/body.DDS', present, 3))

    def test_base_level_and_loose_original_are_only_selected_when_higher_entries_are_absent(self):
        self.assertEqual(TextureLevel('data/a.dds', 0), select('data/a.tga', ['data/a.dds', 'data/a.tga']))
        self.assertEqual(TextureLevel('data/a.tga', -1), select('data/a.tga', ['data/a.tga']))
        with self.assertRaises(FileNotFoundError):
            select('data/a.tga', ['data/other.hdd5'])

    def test_unverified_suffix_and_escaping_source_paths_are_rejected(self):
        for path in ['/data/a.tga', '../a.tga', 'data/../a.tga', 'C:/a.tga', 'data//a.tga', 'data/a\ntga',
                     'data/a.dds.hdd3', 'data/a.png', 'data/./a.tga']:
            with self.assertRaises(ValueError):
                candidates(path)
        for level in [-1, 9, True, 1.5]:
            with self.assertRaises(ValueError):
                candidates('data/a.dds', level)
        with self.assertRaises(ValueError):
            select('data/a.tga', ['../data/a.hdd2'])


if __name__ == '__main__':
    unittest.main()
