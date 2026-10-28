"""Check maximize source branches and embedded original state frames without executing Lua."""
import json
import os
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_uitex

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
REPO = Path(__file__).resolve().parents[1]


@unittest.skipUnless(ROOT is not None, 'Requires local original client')
class BackpackMaxSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.reader = Reader((ROOT / 'UI/Config/Default/BigBagPanel.lua').read_bytes())
        cls.reader.function()
        assert cls.reader.offset == len(cls.reader.data)

    def function(self, name):
        i = next(i for i, p in enumerate(self.reader.prototypes) if p['definition'] == name)
        return self.reader.bytecode[i]

    def test_normal_folded_branch_precedes_dimension_memory_and_returns(self):
        code, constants = self.function('OnLButtonClick')
        self.assertEqual('bCompact', constants[((code[35] >> 14) & 511) & 255])
        self.assertEqual((26, 1), (code[36] & 63, (code[36] >> 14) & 511))
        self.assertEqual(59, 37 + 1 + (code[37] >> 14) - 131071)
        self.assertEqual('IsAllBagOpened', constants[((code[39] >> 14) & 511) & 255])
        self.assertEqual(30, code[58] & 63)  # RETURN before GetSize/SETUPVAL memory
        self.assertEqual('GetSize', constants[((code[59] >> 14) & 511) & 255])
        self.assertEqual([8, 8], [w & 63 for w in code[61:63]])

    def test_source_fit_steps_and_aspect_ratio_are_distinct(self):
        _, vertical = self.function('VPriorityMaxPanel')
        _, perfect = self.function('PerfectMaxPanel')
        _, maximum = self.function('MaxPanel')
        self.assertIn(22, vertical)
        self.assertIn(50, vertical)
        self.assertIn(45, perfect)
        self.assertIn(.618, maximum)

    def test_fold_unlock_captures_level_thirty_and_only_assigns_true(self):
        root, constants = self.reader.bytecode[0]
        self.assertEqual((1, 7, 30), (root[43] & 63, (root[43] >> 6) & 255, constants[root[43] >> 14]))
        # Root direct-child index21 is flattened reader prototype26; its first capture is root R7.
        self.assertEqual((36, 21), (root[160] & 63, root[160] >> 14))
        self.assertEqual((0, 7), (root[161] & 63, (root[161] >> 23) & 511))
        code, k = self.function('UpdateMiniBag')
        self.assertEqual((25, 0), (code[13] & 63, (code[13] >> 6) & 255))
        self.assertEqual(('bCanMiniBag', True), (k[((code[16] >> 23) & 511) & 255], k[((code[16] >> 14) & 511) & 255]))

    def test_all_eight_original_button_groups_have_one_hundred_ms_frames(self):
        atlas = read_uitex(ROOT / 'UI/Image/UICommon/ExteriorBox3.UITex')
        frames = [34, 35, 36, 37, 39, 40, 41, 42]
        self.assertEqual([[dict(frame=f, duration=100)] for f in frames], atlas['animationGroups'][28:36])
        for f in frames:
            self.assertEqual([22, 22], atlas['frames'][f][2:])

    def test_new_archive_preserves_all_existing_files_except_sprite_manifest(self):
        previous = REPO / 'local-jx3/jx3-ui-9976-runtime-backpack-groups-v70-staging.zip'
        # This historical delta belongs to v70->v71; later additive UI archives have their own preservation checks.
        current = REPO / 'local-jx3/jx3-ui-9976-runtime-backpack-max-v71-staging.zip'
        manifest = 'assets/mirror_moon_engine/ui/jx3_skin.json'
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(current) as new:
            self.assertEqual({'assets/mirror_moon_engine/ui/jx3_backpack_max_sources.json'}, set(new.namelist()) - set(old.namelist()))
            for name in old.namelist():
                if name != manifest:
                    self.assertEqual(old.read(name), new.read(name), name)
            a, b = json.loads(old.read(manifest)), json.loads(new.read(manifest))
            for key, value in a['sprites'].items():
                self.assertEqual(value, b['sprites'][key], key)
            atlas = read_uitex(ROOT / 'UI/Image/UICommon/ExteriorBox3.UITex')
            for state, frame in zip(['normal', 'hover', 'pressed', 'disabled'], [39, 40, 41, 42]):
                sprite = b['sprites']['backpack/btn_restore_' + state]
                self.assertEqual(atlas['frames'][frame], [sprite[k] for k in ['u', 'v', 'width', 'height']])


if __name__ == '__main__':
    unittest.main()
