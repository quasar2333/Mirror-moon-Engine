"""Validate original preset tuple fields, labels and real equipment backup calls."""
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from map_jx3_presets import original_preset_strings

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None


@unittest.skipUnless(ROOT is not None, '原资源不上传；缺原样本明确跳过')
class OriginalPresetSourceTests(unittest.TestCase):
    def test_names_and_page_captions_are_actual_original_literal_values(self):
        data = original_preset_strings(ROOT/'UI/String/String.lua')
        self.assertEqual(['协作一', '协作二', '对抗一', '对抗二', '休闲一', '休闲二'],
                         [data['fields']['tCombatPresets_Name'][i] for i in range(6)])
        self.assertEqual('不绑定快捷栏', data['fields']['STR_BIND_A'][0])
        self.assertEqual('快捷栏第五页', data['fields']['STR_BIND_A'][5])
        self.assertEqual('是否确定删除预设方案<D0>?', data['fields']['ACTION_BAR_BING_CLEAR_SURE'])
        self.assertFalse(data['luaExecuted'])

    def test_six_presets_reference_equipment_and_talent_instead_of_copying_skill_slots(self):
        reader = Reader((ROOT/'UI/Config/Default/ActionBarBind.lua').read_bytes());reader.function()
        save = next(f for f in reader.prototypes if f['definition']=='SaveSelectPlan')
        self.assertEqual(['RemoteCallToServer', 'On_CombatPresets_Set', 'dwSelectPlan', 'tSelectPlan'],save['stringConstants'])
        equip = next(f for f in reader.prototypes if f['definition']=='UpdateEquip')
        talent = next(f for f in reader.prototypes if f['definition']=='UpdateQixue')
        self.assertIn(2,equip['numberConstants']);self.assertIn(3,talent['numberConstants'])
        self.assertNotIn('SetAction',save['stringConstants'])
        original = (ROOT/'UI/Scheme/Case/String_ActionBarBind.txt').read_text(encoding='gb18030')
        self.assertIn('可设置6种预设方案',original)

    def test_original_character_tabs_exchange_real_backup_equipment(self):
        reader = Reader((ROOT/'UI/Config/Default/CharacterPanel.lua').read_bytes());reader.function()
        change = next(f for f in reader.prototypes if f['definition']=='ChangeSuit')
        self.assertEqual(['RemoteCallToServer','OnExchangeEquipBackUp'],change['stringConstants'])
        checks = next(f for f in reader.prototypes if f['definition']=='OnCheckBoxCheck')
        self.assertTrue(all('CheckBox_PageNum'+str(i) in checks['stringConstants'] for i in range(1,5)))


if __name__=='__main__':
    unittest.main()
