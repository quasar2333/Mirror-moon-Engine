"""Source and archive regression for the original head-top settings adapter."""
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from jx3_ui_formats import read_layout, read_uitex, state_frame
from read_jx3_headtop import tables


class OriginalHeadTopTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source=Path(os.environ['JX3_MATERIAL_RESOURCES'])
        cls.previous=Path(os.environ['JX3_HEADTOP_BASE_PACK'])
        cls.pack=Path(os.environ['JX3_HEADTOP_PACK'])

    def test_script_ranges_and_clear_outline_are_distinct_from_legacy_ini_and_simple_preset(self):
        data=tables(self.source/'UI/Config/Default/UISetting_HeadTop.lua')
        self.assertEqual((20,12),(data['scrolls']['Scroll_Size']['start'],data['scrolls']['Scroll_Size']['step']))
        self.assertEqual((0,4),(data['scrolls']['Scroll_Boder']['start'],data['scrolls']['Scroll_Boder']['step']))
        self.assertEqual(3,data['presets']['options']['CheckBox_Clear']['scrolls']['Scroll_Boder'])
        self.assertEqual(1,data['presets']['options']['CheckBox_Simple']['scrolls']['Scroll_Boder'])
        self.assertFalse(data['checks']['CheckBox_PHPercent']['default'])

    def test_preserves_every_previous_font_image_and_layout_byte(self):
        with zipfile.ZipFile(self.previous) as old,zipfile.ZipFile(self.pack) as new:
            for name in old.namelist():
                if name!='assets/mirror_moon_engine/ui/jx3_skin.json':
                    self.assertEqual(old.read(name),new.read(name),name)
            schema=json.loads(new.read('assets/mirror_moon_engine/ui/jx3_headtop.json'))
            raw=(self.source/'UI/Config/Default/UISetting_HeadTop.lua').read_bytes()
            digest=hashlib.sha256(raw).hexdigest()
            self.assertEqual(raw,new.read('assets/mirror_moon_engine/ui/source_layouts/'+digest+'.lua'))
            self.assertEqual(json.loads(json.dumps(tables(self.source/'UI/Config/Default/UISetting_HeadTop.lua'))),schema['tables'])
            self.assertEqual('头顶文字效果',schema['labels']['Text_HeadTop'])
            self.assertEqual('显示血条百分比',schema['labels']['Text_PHPercent'])

    def test_slider_thumb_states_use_the_original_atlas_group_frames(self):
        layout=read_layout(self.source/'UI/Config/Default/UISetting.ini')
        atlas=read_uitex(self.source/'UI/Image/UItimate/UICommon/Button.UITex')
        with zipfile.ZipFile(self.pack) as archive:
            skin=json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            for section in ['Btn_SplitWater_0_0','Btn_B','Btn_PHHeight','Btn_PHWidth','Btn_SplitPH']:
                for field,state in [('NormalGroup','normal'),('MouseOverGroup','hover'),('MouseDownGroup','pressed'),('DisableGroup','disabled')]:
                    source_frame=atlas['frames'][state_frame(atlas,int(layout[section][field]))]
                    sprite=skin['sprites']['headtop/'+section.lower()+'_'+state]
                    self.assertEqual(source_frame,[sprite[k] for k in ['u','v','width','height']])


if __name__=='__main__':
    unittest.main()
