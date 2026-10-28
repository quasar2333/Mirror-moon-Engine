"""Verify teaching data, captions and icon pixels against the extracted native client."""
import hashlib
import io
import json
import os
from pathlib import Path
import unittest
import zipfile
from PIL import Image
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_uitex
from map_jx3_skill_guide import catalog, captions, numbers

PREFIX = 'assets/mirror_moon_engine/'


class SkillGuideSourceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        cls.pack = Path(os.environ['JX3_GUIDE_PACK'])
        cls.previous = Path(os.environ['JX3_GUIDE_BASE_PACK'])

    def test_original_teaching_records_keep_all_levels_and_explicit_skill_ids(self):
        expected = catalog(self.source)
        with zipfile.ZipFile(self.pack) as pack:
            actual = json.loads(pack.read(PREFIX + 'ui/jx3_skill_guide.json'))
        self.assertEqual(json.loads(json.dumps(expected)), actual)
        self.assertEqual((272, 33, 1407), tuple(len(actual[key]) for key in ['lessons', 'recommendations', 'skills']))
        self.assertEqual(33, len({row['heartId'] for row in actual['lessons']}))
        self.assertEqual([], actual['missingSkillMetadata'])
        levels = {row['id']: (row['minimumLevel'], row['maximumLevel']) for row in actual['lessons']}
        self.assertEqual((1, 10), levels[276])
        self.assertEqual((33, 33), levels[326])
        self.assertEqual((100, 130), levels[345])
        self.assertEqual([], [row for row in actual['lessons'] if row['heartId'] == 10062 and row['minimumLevel'] <= 94 <= row['maximumLevel']])
        self.assertEqual([132, 140, 138, 142], numbers('132，140，138，142'))

    def test_captions_use_their_own_table_and_dynamic_title_keeps_its_source_binding(self):
        expected = captions(self.source)
        with zipfile.ZipFile(self.pack) as pack:
            skin = json.loads(pack.read(PREFIX + 'ui/jx3_skin.json'))
            for key, value in expected['fields'].items():
                self.assertEqual(value, skin['originalTexts'][key], key)
        self.assertEqual('应用配置', expected['fields']['STR_VK_KF5'])
        self.assertEqual('启用', expected['fields']['STR_MOUNT_KUNGFU'])
        self.assertEqual('自动替换快捷栏技能', expected['fields']['NEW_SKILL_SELECT_AUTO_REPLACE_TALENT'])
        self.assertNotIn('STR_SKILLINTRODUCE_JINENGJIESHAO', expected['fields'])
        self.assertEqual(1, len(expected['dynamicLabels']))
        reader = Reader((self.source / 'UI/Config/Default/SkillIntroduce.lua').read_bytes())
        reader.function()
        update = next(row for row in reader.prototypes if row['definition'] == 'UpdateSkill')
        self.assertTrue({'Text_skill', 'SetText', 'szSkill'}.issubset(update['stringConstants']))
        self.assertNotIn('tSkillList', update['stringConstants'])

    def test_all_1286_icons_keep_the_original_frame_and_rgba_pixels(self):
        with zipfile.ZipFile(self.pack) as pack:
            skin = json.loads(pack.read(PREFIX + 'ui/jx3_skin.json'))
            mapped = json.loads(pack.read(PREFIX + 'ui/jx3_skill_guide_sources.json'))
            icons = {key: row for key, row in mapped['sprites'].items() if key.startswith('guide_icon/')}
            self.assertEqual(1286, len(icons))
            checked = set()
            for key, row in icons.items():
                atlas = read_uitex(self.source / row['originalAtlas'])
                sprite = skin['sprites'][key]
                self.assertEqual(atlas['frames'][row['originalFrame']],
                                 [sprite[field] for field in ['u', 'v', 'width', 'height']])
                if row['source'] in checked:
                    continue
                checked.add(row['source'])
                with Image.open(self.source / row['source']) as source, Image.open(io.BytesIO(
                        pack.read('assets/' + sprite['texture'].replace(':', '/', 1)))) as imported:
                    self.assertEqual(source.size, imported.size)
                    self.assertEqual(source.convert('RGBA').tobytes(), imported.convert('RGBA').tobytes(), key)

    def test_previous_art_fonts_layouts_and_raw_source_bytes_are_preserved(self):
        manifest = PREFIX + 'ui/jx3_skin.json'
        with zipfile.ZipFile(self.previous) as old, zipfile.ZipFile(self.pack) as new:
            for name in old.namelist():
                if name != manifest:
                    self.assertEqual(old.read(name), new.read(name), name)
            before, after = json.loads(old.read(manifest)), json.loads(new.read(manifest))
            for key, value in before.items():
                if key in ['sprites', 'layouts', 'originalTexts']:
                    for name, item in value.items():
                        self.assertEqual(item, after[key][name], (key, name))
                else:
                    self.assertEqual(value, after[key], key)
            mapped = json.loads(new.read(PREFIX + 'ui/jx3_skill_guide_sources.json'))
            for relative in mapped['layouts']:
                raw = (self.source / relative).read_bytes()
                name = 'ui/source_layouts/' + hashlib.sha256(raw).hexdigest() + Path(relative).suffix.lower()
                self.assertEqual(raw, new.read(PREFIX + name), relative)

    def test_passive_icon_mask_is_the_exact_original_handle_shape(self):
        original = self.source / 'ui/Image/UItimate/UIMask/MapMask3.tga'
        self.assertEqual('2d97ba065e408e94437805ac81aa98e8c57c7e8c00e91589b20d26a67244dab5', hashlib.sha256(original.read_bytes()).hexdigest())
        with zipfile.ZipFile(self.pack) as pack:
            skin = json.loads(pack.read(PREFIX + 'ui/jx3_skin.json'))
            sprite = skin['sprites']['skill_guide/icon_mask']
            with Image.open(original) as source, Image.open(io.BytesIO(pack.read('assets/' + sprite['texture'].replace(':', '/', 1)))) as imported:
                self.assertEqual((44, 44), source.size)
                self.assertEqual(source.convert('RGBA').tobytes(), imported.convert('RGBA').tobytes())


if __name__ == '__main__':
    unittest.main()
