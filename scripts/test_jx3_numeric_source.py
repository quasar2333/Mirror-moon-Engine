"""Read original numeric controls, shortcuts and reader line boxes as data."""
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None

@unittest.skipUnless(ROOT is not None,'Original source sample unavailable')
class OriginalNumericSourceTests(unittest.TestCase):
    def test_quantity_purchase_and_refining_limits_are_original(self):
        for name,section,maximum,height in [('GetNumberPanel','Edit_Number','6','16'),('ItemBuySure','Edit_Quantity','32','18'),('RefinePanel','Edit_StoneN','4','17')]:
            ini=read_layout(ROOT/f'UI/Config/Default/{name}.ini');field=ini[section]
            self.assertEqual((maximum,height,'18'),tuple(field[k] for k in ['MaxLen','Height','FontScheme']))
            self.assertEqual(('18','18'),(field['SelFontScheme'],field['CaretFontScheme']))
            self.assertNotIn('ContentVAlign',field)

    def test_original_quantity_labels_use_same_button_line_box(self):
        ini=read_layout(ROOT/'UI/Config/Default/GetNumberPanel.ini')
        for button,label in [('Btn_Sure','Text_Sure'),('Btn_Cancel','Text_Cancel')]:
            self.assertEqual(('72','28','1','1','18'),tuple(ini[label][k] for k in ['Width','Height','HAlign','VAlign','FontScheme']))
            self.assertEqual((ini[button]['Width'],ini[button]['Height']),(ini[label]['Width'],ini[label]['Height']))
            self.assertEqual(('0','0'),(ini[label]['Left'],ini[label]['Top']))

    def test_original_quantity_arrows_increment_or_decrement(self):
        r=Reader((ROOT/'UI/Config/Default/GetNumberPanel.lua').read_bytes());r.function()
        i=next(i for i,p in enumerate(r.prototypes) if p['definition']=='OnFrameKeyDown');code,k=r.bytecode[i]
        for key,delta in [('Left',-1),('Right',1),('Up',1),('Down',-1)]:
            at=next(i for i,v in enumerate(code) if v&63==23 and ((v>>14)&511)&256 and k[((v>>14)&511)&255]==key)
            numbers=[k[v>>14] for v in code[at:at+13] if v&63==1 and isinstance(k[v>>14],float)]
            self.assertEqual(delta,numbers[0])

    def test_reader_body_declares_top_origin_and_no_extra_row_spacing(self):
        ini=read_layout(ROOT/'UI/Config/Default/CraftReaderPanel.ini')
        for name in ['Text_HerL','Text_HerR']:
            field=ini[name]
            self.assertEqual(('318','355','160','0','1'),tuple(field[k] for k in ['Width','Height','FontScheme','RowSpacing','ShowAll']))
            self.assertNotIn('VAlign',field)

if __name__=='__main__':unittest.main()
