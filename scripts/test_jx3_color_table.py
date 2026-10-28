import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from read_jx3_color_table import profile


class OriginalColorTableTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source=Path(os.environ['JX3_MATERIAL_RESOURCES'])
        cls.base=Path(os.environ['JX3_COLOR_BASE_PACK'])
        cls.pack=Path(os.environ['JX3_COLOR_PACK'])

    def test_original_default_palette_and_custom_gray_loop_keep_order_and_eight_columns(self):
        data=profile(self.source)
        self.assertEqual(8,data['columns']);self.assertEqual(48,len(data['defaultPalette']))
        self.assertEqual(0xFF8080,data['defaultPalette'][0]);self.assertEqual(0x402040,data['defaultPalette'][-1])
        self.assertEqual(43,len(data['headTopPalette']));self.assertEqual(0,data['headTopPalette'][0])
        self.assertEqual(0xFCFCFC,data['headTopPalette'][-1]);self.assertEqual(0x3C3C3C,data['headTopPalette'][10])

    def test_adds_original_panel_and_hover_frames_without_changing_previous_art_or_fonts(self):
        with zipfile.ZipFile(self.base) as old,zipfile.ZipFile(self.pack) as new:
            for name in old.namelist():
                if name not in ['assets/mirror_moon_engine/ui/jx3_skin.json','assets/mirror_moon_engine/ui/jx3_headtop.json']:
                    self.assertEqual(old.read(name),new.read(name),name)
            skin=json.loads(new.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            self.assertEqual([308,164,52,52],[skin['sprites']['colortable/image_color'][k] for k in ['u','v','width','height']])
            self.assertEqual([109,58,46,46],[skin['sprites']['colortable/image_cover'][k] for k in ['u','v','width','height']])
            for source in ['UI/Config/Default/ColorTablePanel.ini','UI/Config/Default/ColorTablePanel.lua']:
                raw=(self.source/source).read_bytes();suffix=Path(source).suffix
                preserved='assets/mirror_moon_engine/ui/source_layouts/'+hashlib.sha256(raw).hexdigest()+suffix
                self.assertEqual(raw,new.read(preserved))

    def test_embedded_source_palette_and_label_leave_all_previous_head_top_metadata_intact(self):
        with zipfile.ZipFile(self.base) as old,zipfile.ZipFile(self.pack) as new:
            path='assets/mirror_moon_engine/ui/jx3_headtop.json';previous=json.loads(old.read(path));current=json.loads(new.read(path))
            self.assertEqual(profile(self.source),current.pop('colorTable'))
            self.assertEqual('边框颜色',current['labels'].pop('Text_Color'))
            self.assertEqual(previous,current)


if __name__=='__main__':unittest.main()
