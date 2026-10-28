import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout, read_uitex


class CastbarSourceTest(unittest.TestCase):
    def test_original_cast_layout_table_and_script_are_preserved_byte_for_byte(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        with zipfile.ZipFile(os.environ['JX3_CAST_PACK']) as pack:
            skin = json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            for relative in ['UI/Config/Default/OTActionBar.ini', 'UI/Config/Default/OTActionBar.lua', 'UI/Scheme/Case/skill_ot_action.tab']:
                raw = (source / relative).read_bytes()
                path = 'ui/source_layouts/' + hashlib.sha256(raw).hexdigest() + Path(relative).suffix.lower()
                self.assertEqual(raw, pack.read('assets/mirror_moon_engine/' + path))
                if relative.endswith('.ini'):
                    self.assertEqual('mirror_moon_engine:' + path, skin['layouts']['cast'])
                if relative.endswith('.tab'):
                    self.assertEqual('mirror_moon_engine:' + path, skin['castStylesTable'])

    def test_all_source_templates_retain_their_real_progress_and_text_controls(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        layout = read_layout(source / 'UI/Config/Default/OTActionBar.ini')
        rows = (source / 'UI/Scheme/Case/skill_ot_action.tab').read_bytes().decode('gb18030').splitlines()[2:]
        self.assertEqual(25, len(rows))
        with zipfile.ZipFile(os.environ['JX3_CAST_PACK']) as pack:
            skin = json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            for row in rows:
                fields = row.split('\t')
                self.assertEqual(fields[2], layout[fields[4]]['._Parent'])
                self.assertEqual('1', layout[fields[4]]['ImageType'])
                self.assertIn('cast/' + fields[4].lower(), skin['sprites'])
                if fields[3]:
                    self.assertIn(layout[fields[3]]['FontScheme'], ['18', '162'])
                    self.assertEqual('1', layout[fields[3]]['HAlign'])
                    self.assertEqual('1', layout[fields[3]]['VAlign'])
        reader = Reader((source / 'UI/Config/Default/OTActionBar.lua').read_bytes()); reader.function()
        constants = {value for function in reader.prototypes for value in function['stringConstants']}
        self.assertIn('%s (%.2f/%.2f)', constants)
        self.assertIn('dwBelongSchool', constants)

    def test_animation_keeps_every_original_frame_and_duration(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        atlas = read_uitex(source / 'ui/Image/Common/MatrixAni.UITex')
        with zipfile.ZipFile(os.environ['JX3_CAST_PACK']) as pack:
            skin = json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            actual = skin['animations']['cast/animate_new_0']['frames']
            self.assertEqual(len(atlas['animationGroups'][0]), len(actual))
            for frame, original in zip(actual, atlas['animationGroups'][0]):
                self.assertEqual(original['duration'], frame['durationMillis'])
                sprite = skin['sprites'][frame['sprite']]
                self.assertEqual(atlas['frames'][original['frame']], [sprite[field] for field in ['u', 'v', 'width', 'height']])

    def test_previous_art_fonts_and_noncast_controls_are_unchanged(self):
        with zipfile.ZipFile(os.environ['JX3_CAST_BASE_PACK']) as old, zipfile.ZipFile(os.environ['JX3_CAST_PACK']) as new:
            path = 'assets/mirror_moon_engine/ui/jx3_skin.json'
            for name in old.namelist():
                if name != path:
                    self.assertEqual(old.read(name), new.read(name), name)
            before, after = json.loads(old.read(path)), json.loads(new.read(path))
            for key, value in before.items():
                if key in ['sprites', 'layouts', 'animations']:
                    for name, item in value.items():
                        if name != 'cast' and not name.startswith('cast/'):
                            self.assertEqual(item, after[key][name], (key, name))
                else:
                    self.assertEqual(value, after[key])


if __name__ == '__main__':
    unittest.main()
