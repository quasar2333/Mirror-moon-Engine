import csv
import io
import os
from pathlib import Path
import tempfile
import unittest
from import_jx3_stones import bundle, SOURCES
from map_jx3_stones import stone_artwork
from import_jx3_ui import png_bytes


ROOT = Path(os.environ.get('JX3_MATERIAL_RESOURCES', '/nonexistent-original-client'))
REPOSITORY = Path(__file__).resolve().parent.parent


@unittest.skipUnless((ROOT / 'settings/item/Other.tab').is_file(), 'Requires actual original stone source files')
class OriginalStoneSourceTest(unittest.TestCase):
    def test_bundled_default_and_material_rows_are_original_byte_spans(self):
        packaged = REPOSITORY / 'src/main/resources/assets/mirror_moon_engine/ui/refining'
        with tempfile.TemporaryDirectory() as temporary:
            output = Path(temporary)
            manifest = bundle(ROOT, output)
            for name in ['other_stones.tab', 'stone_items.txt', 'stones.json']:
                self.assertEqual((packaged / name).read_bytes(), (output / name).read_bytes(), name)
            rows = list(csv.DictReader(io.StringIO((output / 'other_stones.tab').read_bytes().decode('gb18030')), delimiter='\t'))
            self.assertEqual(108, len(rows))
            self.assertEqual('0', rows[0]['ID'])
            self.assertTrue(all(row['Genre'] == '10' or row['ID'] == '6413' for row in rows[1:]))
            self.assertEqual(108, len(manifest['other']['ids']))
            self.assertEqual(62, len(manifest['ui']['ids']))

    def test_all_original_stone_icons_resolve_and_decode_without_an_art_substitution(self):
        result = stone_artwork(ROOT)
        self.assertEqual((107, 62, 54), (result['items'], result['displayRows'], result['icons']))
        for name, row in result['sprites'].items():
            self.assertEqual('stone/' + str(row['originalIconID']), name)
            _, _, width, height, _ = png_bytes(ROOT / row['source'])
            self.assertEqual([0, 0, width, height], row['rect'])
            self.assertEqual((48, 48), (width, height))
            self.assertTrue((ROOT / row['originalAtlas']).is_file())

    def test_wrong_source_revision_never_writes_a_partial_material_bundle(self):
        with tempfile.TemporaryDirectory() as temporary:
            source, output = Path(temporary) / 'source', Path(temporary) / 'output'
            for name in SOURCES:
                path = source / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes((ROOT / name).read_bytes())
            path = source / 'settings/item/Other.tab'
            path.write_bytes(path.read_bytes() + b'\r\n')
            with self.assertRaisesRegex(ValueError, 'revision changed'):
                bundle(source, output)
            self.assertFalse(output.exists())


if __name__ == '__main__':
    unittest.main()
