"""Source and archive checks for NewSkillPanel's original cultivation controls."""
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from jx3_ui_formats import read_layout,read_uitex

PREFIX='assets/mirror_moon_engine/'


class MartialFooterSourceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source=Path(os.environ['JX3_MATERIAL_RESOURCES'])
        cls.previous=Path(os.environ['JX3_MARTIAL_FOOTER_BASE_PACK'])
        cls.pack=Path(os.environ['JX3_MARTIAL_FOOTER_PACK'])

    def test_original_text_geometry_and_progress_modes_are_preserved(self):
        layout=read_layout(self.source/'UI/Config/Default/NewSkillPanel.ini')
        self.assertEqual(('685','490','260','30'),tuple(layout['Wnd_Xiuwei'][k] for k in ['Left','Top','Width','Height']))
        self.assertEqual(('58','8','199','6','1'),tuple(layout['Image_BarProgress'][k] for k in ['Left','Top','Width','Height','ImageType']))
        self.assertEqual('11',layout['Image_BgBar']['ImageType'])
        self.assertEqual(('18','2','1'),tuple(layout['Text_XiuweiNumber'][k] for k in ['FontScheme','HAlign','VAlign']))

    def test_art_and_fonts_are_unchanged_and_labels_come_from_the_original_strings(self):
        skin_path=PREFIX+'ui/jx3_skin.json'
        with zipfile.ZipFile(self.previous) as old,zipfile.ZipFile(self.pack) as new:
            for name in old.namelist():
                if name!=skin_path:self.assertEqual(old.read(name),new.read(name),name)
            before,after=json.loads(old.read(skin_path)),json.loads(new.read(skin_path))
            for key,value in before.items():
                if key!='originalTexts':self.assertEqual(value,after[key],key)
            texts={}
            for line in (self.source/'UI/Scheme/Case/String.txt').read_bytes().decode('gb18030').splitlines()[1:]:
                row=line.split('\t',2)
                if len(row)==3:texts[row[0]]=row[2]
            for key in ['STR_SKILL_XIUWEI','STR_XIUWEISHUOMING']:
                self.assertEqual(texts[key],after['originalTexts'][key])
            atlas=read_uitex(self.source/'UI/Image/Minimap/MapMark.UITex')
            for name,frame in [('skills/image_bgbar',123),('skills/image_barprogress',125)]:
                self.assertEqual(atlas['frames'][frame],[after['sprites'][name][k] for k in ['u','v','width','height']])

    def test_raw_script_and_ini_provenance_match_the_downloaded_client(self):
        with zipfile.ZipFile(self.pack) as archive:
            profile=json.loads(archive.read(PREFIX+'ui/jx3_martial_footer_sources.json'))
            self.assertFalse(profile['originalLuaExecuted'])
            for path,record in profile['sources'].items():
                raw=(self.source/path).read_bytes()
                self.assertEqual(record['sha256'],hashlib.sha256(raw).hexdigest())
                self.assertEqual(raw,archive.read(record['entry']))
            self.assertIn('nMaxTrainValue',profile['functions']['GetCurrentShowTrain']['stringConstants'])
            self.assertIn('SetPercentage',profile['functions']['UpdateTrain']['methodReferences'])


if __name__=='__main__':unittest.main()
