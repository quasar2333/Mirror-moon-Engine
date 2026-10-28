import csv
import io
import os
from pathlib import Path
import tempfile
import unittest
from import_jx3_colored_stones import bundle
from map_jx3_stones import stone_artwork
from import_jx3_ui import png_bytes

ROOT = Path(os.environ.get('JX3_MATERIAL_RESOURCES', '/nonexistent-original-client'))
REPOSITORY = Path(__file__).resolve().parent.parent


@unittest.skipUnless((ROOT / 'settings/item/Other.tab').is_file(), 'Requires original client source files')
class OriginalColoredStoneSourceTest(unittest.TestCase):
    def test_all_selected_rows_are_reproducible_original_byte_spans(self):
        packaged = REPOSITORY / 'src/main/resources/assets/mirror_moon_engine/ui/refining'
        with tempfile.TemporaryDirectory() as temporary:
            output = Path(temporary)
            manifest = bundle(ROOT, output)
            for name in ('other_colored_stones.tab', 'colored_stone_items.txt', 'colored_stones.json'):
                self.assertEqual((packaged / name).read_bytes(), (output / name).read_bytes(), name)
            rows = list(csv.DictReader(io.StringIO((output / 'other_colored_stones.tab').read_bytes().decode('gb18030')), delimiter='\t'))
            self.assertEqual(8742, len(rows))
            self.assertEqual('0', rows[0]['ID'])
            self.assertTrue(all(row['Genre'] == '11' for row in rows[1:]))
            self.assertEqual(8741, len({row['EnchantID'] for row in rows[1:]}))
            self.assertEqual(8742, len(manifest['other']['ids']))

    def test_every_colored_icon_is_an_original_atlas_frame(self):
        result = stone_artwork(ROOT, colored=True)
        self.assertEqual((8741, 8741, 27), (result['items'], result['displayRows'], result['icons']))
        for name, row in result['sprites'].items():
            self.assertEqual('stone/' + str(row['originalIconID']), name)
            _, _, width, height, _ = png_bytes(ROOT / row['source'])
            self.assertEqual([0, 0, width, height], row['rect'])
            self.assertEqual((48, 48), (width, height))


if __name__ == '__main__':
    unittest.main()
