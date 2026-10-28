"""Verify the assistant panel comes from the original thirteen-slot configuration."""
import json
import os
from pathlib import Path
import unittest
import zipfile
from jx3_ui_formats import read_layout
from analyze_jx3_lua51 import Reader

PREFIX='assets/mirror_moon_engine/'


class SkillAssistantSourceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source=Path(os.environ['JX3_MATERIAL_RESOURCES'])
        cls.previous=Path(os.environ['JX3_ASSISTANT_BASE_PACK'])
        cls.pack=Path(os.environ['JX3_ASSISTANT_PACK'])

    def test_original_panel_has_thirteen_cells_and_source_close_confirms_the_local_queue(self):
        layout=read_layout(self.source/'UI/Config/Default/MobileSkillGrandPanel.ini')
        self.assertEqual(('1017','195'),tuple(layout['MobileSkillGrandPanel'][k] for k in ['Width','Height']))
        self.assertEqual(13,len([k for k in layout if k.startswith('Box_Item')]))
        for n in range(1,14):
            self.assertEqual(str((n-1)*74),layout['Handle_Item'+str(n)]['Left'])
            self.assertEqual(('46','46'),tuple(layout['Box_Item'+str(n)][k] for k in ['Width','Height']))
        reader=Reader((self.source/'UI/Config/Default/MobileSkillGrandPanel.lua').read_bytes());reader.function()
        close=next(f for f in reader.prototypes if f['definition']=='Close')
        self.assertIn('Confirm',close['stringConstants'])
        key=next(f for f in reader.prototypes if f['definition']=='GetKey')
        self.assertTrue({'GetActualKungfuMountID','GetTalentCurrentSet','dwForceID'}.issubset(key['stringConstants']))

    def test_previous_resources_are_unchanged_and_only_assistant_aliases_are_added(self):
        path=PREFIX+'ui/jx3_skin.json'
        with zipfile.ZipFile(self.previous) as old,zipfile.ZipFile(self.pack) as new:
            for name in old.namelist():
                if name!=path:self.assertEqual(old.read(name),new.read(name),name)
            before,after=json.loads(old.read(path)),json.loads(new.read(path))
            for group in ['sprites','layouts','originalTexts']:
                for key,value in before[group].items():self.assertEqual(value,after[group][key])
            for key,value in before.items():
                if key not in ['sprites','layouts','originalTexts']:self.assertEqual(value,after[key],key)
            self.assertEqual(79,len(set(after['sprites'])-set(before['sprites'])))
            self.assertEqual('武学助手',after['originalTexts']['STR_SERVER_3'])
            self.assertEqual('自定义配置',after['originalTexts']['STR_SKILLGRAND_TIPS4'])

    def test_preserved_original_layout_is_the_runtime_layout(self):
        with zipfile.ZipFile(self.pack) as pack:
            skin=json.loads(pack.read(PREFIX+'ui/jx3_skin.json'))
            namespace,path=skin['layouts']['skill_assistant'].split(':',1)
            self.assertEqual((self.source/'UI/Config/Default/MobileSkillGrandPanel.ini').read_bytes(),pack.read('assets/'+namespace+'/'+path))


if __name__=='__main__':unittest.main()
