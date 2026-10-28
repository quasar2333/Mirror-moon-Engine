"""Verify only static declarations from the downloaded current original client."""
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
@unittest.skipUnless(ROOT is not None,'原资源不上传；缺原样本明确跳过')
class OriginalTipSourceTests(unittest.TestCase):
    def test_normal_background_declares_image_type_ten_and_hidden_press_variant(self):
        ini=read_layout(ROOT/'UI/Config/Default/TipPanel.ini')
        self.assertEqual(('10','212','230','55'),tuple(ini['Image_Bg'][key] for key in ['ImageType','Alpha','Width','Height']))
        self.assertEqual(('10','1'),tuple(ini['Image_BgPress'][key] for key in ['ImageType','LockShowAndHide']))
    def test_normal_tip_uses_tip_panel_and_original_background_alpha_and_offsets(self):
        r=Reader((ROOT/'UI/Script/Tip.lua').read_bytes());r.function()
        frame=next(p for p in r.prototypes if p['definition']=='GetTipFrame')
        self.assertIn('TipPanel',frame['stringConstants']);self.assertIn('Topmost1/TipPanel_Normal',frame['stringConstants']);self.assertIn('OpenWindow',frame['stringConstants'])
        ini=read_layout(ROOT/'UI/Config/Default/TipPanel.ini')
        self.assertEqual('7',ini['Image_Bg']['Frame']);self.assertEqual('212',ini['Image_Bg']['Alpha'])
        self.assertEqual(['10','11'],[ini['WndScroll_Message'][key] for key in ['Left','Top']]);self.assertEqual('2',ini['Handle_Message']['RowSpacing'])
    def test_normal_frame_addition_is_captured_from_literal_24px(self):
        r=Reader((ROOT/'UI/Script/Tip.lua').read_bytes());r.function();code,constants=r.bytecode[0]
        child=[i for i,p in enumerate(r.prototypes) if p['depth']==1]
        index=next(i for i,p in enumerate(r.prototypes) if p['definition']=='AdjustTipPanelSize' and p['upvalues']==3)
        pc=next(pc for pc,v in enumerate(code) if v&63==36 and child[v>>14]==index)
        registers=[(v>>23)&511 for v in code[pc+1:pc+4]];self.assertEqual([0,4,5],registers)
        scalar=next(constants[v>>14] for v in code[:18] if v&63==1 and (v>>6)&255==registers[1]);self.assertEqual(24,scalar)
    def test_item_tip_declares_400px_content_and_font60_title(self):
        r=Reader((ROOT/'UI/Script/ItemTip.lua').read_bytes());r.function()
        item=next(p for p in r.prototypes if p['definition']=='OutputItemTip')
        self.assertIn({'key':'nWidth','value':400.0},item['literalTableAssignments'])
        self.assertTrue(any(' font=60 ' in p['stringConstants'] for p in r.prototypes))

    def test_normal_skill_tip_declares_400px_and_shift_stay_without_share_footer(self):
        r=Reader((ROOT/'UI/Script/Skill.lua').read_bytes());r.function()
        index=next(i for i,p in enumerate(r.prototypes) if p['definition']=='OutputSkillTip')
        skill=r.prototypes[index]
        self.assertIn({'key':'nWidth','value':400.0},skill['literalTableAssignments'])
        self.assertIn({'key':'bHideShare','value':True},skill['literalTableAssignments'])
        self.assertIn({'key':'bSkillTip','value':True},skill['literalTableAssignments'])
        code,constants=r.bytecode[index]
        pc=next(pc for pc,v in enumerate(code) if v&63==9 and (v>>23)&256 and constants[((v>>23)&511)&255]=='bShiftStay')
        register=(code[pc]>>14)&511
        flags={(v>>23)&511 for v in code[pc-16:pc] if v&63==2 and (v>>6)&255==register}
        self.assertEqual({0,1},flags)

    def test_scroll_handle_uses_pixel_scroll_and_mouse_capture(self):
        ini=read_layout(ROOT/'UI/Config/Default/TipPanel.ini')
        self.assertEqual('1',ini['Handle_Message']['PixelScroll'])
        self.assertEqual('ScrollBar_Message',ini['WndScroll_Message']['VerScrollBar'])
        self.assertEqual('0',ini['WndScroll_Message']['MousePenetrable'])

if __name__=='__main__':unittest.main()
