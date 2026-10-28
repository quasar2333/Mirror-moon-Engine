"""Check actual original choice labels, controls and byte preservation of the previous pack."""
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from embed_jx3_talent_choices import KEYS, PREFIX
from map_jx3_presets import original_root_strings


class TalentChoiceSourceTest(unittest.TestCase):
    def test_original_labels_and_source_bytes_match(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        expected = original_root_strings(source / 'UI/String/String.lua', KEYS, string_encoding='gb18030')
        with zipfile.ZipFile(os.environ['JX3_CHOICE_PACK']) as pack:
            skin = json.loads(pack.read(PREFIX + 'ui/jx3_skin.json'))
            self.assertEqual(expected, json.loads(pack.read(PREFIX + 'ui/jx3_talent_choice_sources.json')))
            for key, text in expected['fields'].items():
                self.assertEqual(text, skin['originalTexts'][key])
            raw = (source / expected['source']).read_bytes()
            self.assertEqual(raw, pack.read(PREFIX + 'ui/source_layouts/' + hashlib.sha256(raw).hexdigest() + '.lua'))

    def test_all_previous_assets_and_original_manifest_fields_are_unchanged(self):
        manifest = PREFIX + 'ui/jx3_skin.json'
        with zipfile.ZipFile(os.environ['JX3_CHOICE_BASE_PACK']) as old, zipfile.ZipFile(os.environ['JX3_CHOICE_PACK']) as new:
            self.assertEqual(len(new.namelist()), len(set(new.namelist())))
            for name in old.namelist():
                if name != manifest:
                    self.assertEqual(old.read(name), new.read(name), name)
            before, after = json.loads(old.read(manifest)), json.loads(new.read(manifest))
            for key, value in before.items():
                if key == 'originalTexts':
                    for label, text in value.items():
                        self.assertEqual(text, after[key][label])
                else:
                    self.assertEqual(value, after[key], key)

    def test_original_single_and_mixed_handlers_use_messagebox_and_their_matching_labels(self):
        source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        reader = Reader((source / 'UI/Config/Default/NewSkillPanel.lua').read_bytes())
        reader.function()
        for name, labels in [('SelectQixue', {'NEW_SKILL_SELECT_TALENT', 'NEW_SKILL_SELECT_TALENT_NO_COST', 'NEW_SKILL_SELECT_AUTO_REPLACE_TALENT'}),
                             ('ApplyMixQixue', {'NEW_MIX_SKILL_SELECT_TALENT', 'NEW_MIX_SKILL_SELECT_TALENT_NO_COST'})]:
            handler = next(p for p in reader.prototypes if p['definition'] == name)
            self.assertTrue(labels | {'MessageBox'} <= set(handler['stringConstants']))


if __name__ == '__main__':
    unittest.main()
