"""Audit table IDs and real source backgrounds without running the original game."""
import os
from pathlib import Path
import unittest
import configparser
from analyze_jx3_lua51 import Reader
from map_jx3_martial import martial_catalog, tiance_icons

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None

@unittest.skipUnless(ROOT is not None, '原资源不上传；缺原样本明确跳过')
class OriginalMartialSourceTests(unittest.TestCase):
    def test_mainbar_heart_popup_uses_its_own_original_two_column_template(self):
        data=configparser.RawConfigParser(interpolation=None,strict=False)
        data.read_string((ROOT/'UI/Config/Default/KungFuPanel.ini').read_text(encoding='gb18030'))
        self.assertEqual(('62','67'),(data['Handle_Box']['Width'],data['Handle_Box']['Height']))
        self.assertEqual(('46','46'),(data['Box_Kf']['Width'],data['Box_Kf']['Height']))
        self.assertEqual('130',data['FlexHandle_Kungfu']['Width']);self.assertEqual('27',data['WndTitle']['Height'])
        reader=Reader((ROOT/'UI/Config/Default/KungFuPanel.lua').read_bytes());reader.function()
        choose=next(f for f in reader.prototypes if f['definition']=='OnItemLButtonClick')
        self.assertIn('EquipKongfu',choose['stringConstants']);self.assertIn('OpenKFActionBarPanel',choose['stringConstants'])

    def test_original_default_page_zero_returns_nil_and_binding_title_is_original_text(self):
        reader=Reader((ROOT/'UI/Config/Default/KungFuPanel.lua').read_bytes());reader.function()
        index=next(i for i,f in enumerate(reader.prototypes) if f['definition']=='GetKungfuActionBarPage')
        code,constants=reader.bytecode[index]
        self.assertEqual(['KungFuPanel','GetActionBind',0.0],constants)
        self.assertEqual([2,2,2],[(code[7]>>6)&255,(code[7]>>23)&511,(code[8]>>6)&255])
        self.assertEqual(3,code[7]&63);self.assertEqual(30,code[8]&63)
        text=(ROOT/'UI/Scheme/Case/String_ActionBarBind.txt').read_text(encoding='gb18030')
        self.assertIn('STR_ABB_STATETITLE\t8\t状态预设',text)

    def test_heart_activation_is_distinct_from_browsing_and_checks_actual_learning(self):
        reader=Reader((ROOT/'UI/Config/Default/NewSkillPanel.lua').read_bytes());reader.function()
        mount=next(f for f in reader.prototypes if f['definition']=='MountKungfu')
        self.assertEqual(['GetClientPlayer','GetSkillLevel','EquipKongfu','OpenKFActionBarPanel'],mount['stringConstants'])
        choose=next(f for f in reader.prototypes if f['definition']=='SelectMKungfu')
        self.assertNotIn('EquipKongfu',choose['stringConstants'])
        state=next(f for f in reader.prototypes if f['definition']=='UpdateMKungfuState')
        self.assertTrue({'bLearned','bCurrentMkungfu','Btn_Start_Kungfu','Image_BgFilter_Normal'}.issubset(state['stringConstants']))

    def test_heart_popup_retains_the_original_card_geometry_and_same_lock_frame(self):
        data=configparser.RawConfigParser(interpolation=None,strict=False);data.read_string((ROOT/'UI/Config/Default/NewSkillPanel.ini').read_text(encoding='gb18030'))
        self.assertEqual(('222','36'),(data['Wnd_MobileKf']['Width'],data['Wnd_MobileKf']['Height']))
        self.assertEqual('4',data['WndContainer_MobileSelect']['FlexPaddingTop'])
        self.assertEqual(('174','44'),(data['Btn_Start_Kungfu']['Left'],data['Btn_Start_Kungfu']['Width']))
        self.assertEqual('104',data['Btn_Start_Kungfu_Mod']['NormalGroup'])
        for label in ['Text_Start_Kungfu','Text_Start_Kungfu_2']:
            self.assertEqual('STR_MOUNT_KUNGFU',data[label]['$Text'])
            self.assertEqual(('1','0','44','28'),tuple(data[label][key] for key in ['Left','Top','Width','Height']))
            self.assertEqual(('18','1','1'),tuple(data[label][key] for key in ['FontScheme','HAlign','VAlign']))
        self.assertEqual(data['Image_lock']['Frame'],data['Image_Kf_lock']['Frame'])
        self.assertEqual(data['Image_lock']['Image'],data['Image_Kf_lock']['Image'])
    def setUp(self):
        self.files={p.relative_to(ROOT).as_posix().casefold():p for p in ROOT.rglob('*') if p.is_file()}
        self.mapping={'layouts':[], 'sprites':{}}
        self.catalog=martial_catalog(ROOT,self.files,self.mapping)

    def test_force_id_is_resolved_to_belong_school_instead_of_another_profession(self):
        heart=self.catalog['hearts']['10026']
        self.assertEqual(1,heart['schoolId']);self.assertEqual('天策',self.catalog['schools']['1'])
        self.assertEqual('傲血战意',heart['name']);self.assertEqual(633,heart['iconId'])
        self.assertEqual([10017,10023,10024,10061],heart['groups'])
        self.assertEqual(['羽林枪法','虎牙令','奔雷枪术','游龙骑法'],[self.catalog['groups'][str(key)] for key in heart['groups']])
        self.assertEqual('流派',self.catalog['schools']['999'])
        self.assertEqual('惊羽诀',self.catalog['hearts']['10224']['name'])
        self.assertEqual('毒经',self.catalog['hearts']['10175']['name'])

    def test_heart_backgrounds_use_exact_dds_files_and_table_alpha(self):
        for key,alpha,stem in [('0',120,'江湖一'),('10026',120,'天策一'),('10062',100,'天策二')]:
            heart=self.catalog['hearts'][key];self.assertEqual(alpha,heart['alpha']);self.assertTrue(heart['sectioned'])
            for slot in range(4):
                sprite=self.mapping['sprites'][heart['backgrounds'][slot]]
                self.assertEqual(f'ui/Image/NewSkillsBG/{stem}-{slot+1}.dds'.casefold(),sprite['source'].casefold())
                self.assertEqual([0,0],sprite['rect'][:2]);self.assertIn(sprite['rect'][2],[930,932]);self.assertEqual(84,sprite['rect'][3])
        self.assertEqual('',self.catalog['hearts']['10026']['backgrounds'][4])
        self.assertTrue(self.catalog['hearts']['0']['backgrounds'][4])

    def test_tiance_icon_ids_preserve_original_atlas_frames(self):
        tiance_icons(ROOT,self.files,self.mapping)
        self.assertEqual(26,len([key for key in self.mapping['sprites'] if key.startswith('icon/')]))
        self.assertTrue(self.mapping['sprites']['icon/633']['source'].endswith('skill_tiance02.dds'))
        self.assertEqual(0,self.mapping['sprites']['icon/643']['originalFrame'])

if __name__=='__main__': unittest.main()
