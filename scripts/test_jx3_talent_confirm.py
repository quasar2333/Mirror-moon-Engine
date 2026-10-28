"""Check the original recommendation MessageBox strings and preserve the accepted UI pack."""
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from map_jx3_presets import original_root_strings

PREFIX = 'assets/mirror_moon_engine/'


class TalentConfirmSourceTest(unittest.TestCase):
    def test_confirm_labels_match_original_string_bytecode_and_raw_source(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        expected = original_root_strings(source / 'UI/String/String.lua',
                {'SKILL_TEACH_CONFIRM_QIXUE', 'SKILL_RECIPE_TEACH_CONFIRM_QIXUE'}, string_encoding='gb18030')
        with zipfile.ZipFile(os.environ['JX3_TALENT_PACK']) as pack:
            skin = json.loads(pack.read(PREFIX + 'ui/jx3_skin.json'))
            self.assertEqual(expected, json.loads(pack.read(PREFIX + 'ui/jx3_talent_confirm_sources.json')))
            for key, value in expected['fields'].items():
                self.assertEqual(value, skin['originalTexts'][key])
            self.assertEqual('切换奇穴需要消耗<D0>修为，确定切换到推荐奇穴吗？', expected['fields']['SKILL_TEACH_CONFIRM_QIXUE'])
            self.assertEqual('自动替换快捷栏技能', skin['originalTexts']['NEW_SKILL_SELECT_AUTO_REPLACE_TALENT'])
            for state in ['normal', 'hover', 'checked', 'checked_hover']:
                self.assertIn('message_box/checkbox_msg_' + state, skin['sprites'])
            raw = (source / expected['source']).read_bytes()
            self.assertEqual(raw, pack.read(PREFIX + 'ui/source_layouts/' + hashlib.sha256(raw).hexdigest() + '.lua'))

    def test_previous_art_layouts_fonts_and_all_other_bytes_are_unchanged(self):
        manifest = PREFIX + 'ui/jx3_skin.json'
        with zipfile.ZipFile(os.environ['JX3_TALENT_BASE_PACK']) as before, zipfile.ZipFile(os.environ['JX3_TALENT_PACK']) as after:
            self.assertEqual(len(after.namelist()), len(set(after.namelist())))
            for name in before.namelist():
                if name != manifest:
                    self.assertEqual(before.read(name), after.read(name), name)
            old, new = json.loads(before.read(manifest)), json.loads(after.read(manifest))
            for key, value in old.items():
                if key == 'originalTexts':
                    for name, text in value.items():
                        self.assertEqual(text, new[key][name])
                else:
                    self.assertEqual(value, new[key], key)

    def test_static_source_contains_recommendation_cost_confirm_and_auto_replace_option(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        reader = Reader((source / 'UI/Config/Default/SkillIntroduce.lua').read_bytes())
        reader.function()
        confirm = next(p for p in reader.prototypes if p['definition'] == 'OnConfirmQixue')
        self.assertTrue({'SKILL_TEACH_CONFIRM_QIXUE', 'CheckConfirmQixue', 'NEW_SKILL_SELECT_AUTO_REPLACE_TALENT',
                         'IsAutoReplaceQixue', 'MessageBox'}.issubset(confirm['stringConstants']))
        nested = [p for p in reader.prototypes if p['firstLine'] >= confirm['firstLine'] and p['lastLine'] <= confirm['lastLine']]
        self.assertTrue(any('SetAutoReplaceQixue' in p['stringConstants'] for p in nested))


if __name__ == '__main__':
    unittest.main()
