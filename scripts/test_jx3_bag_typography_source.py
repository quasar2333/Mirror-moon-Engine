"""Read BigBagPanel typography and resize register flow without executing Lua."""
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None

@unittest.skipUnless(ROOT is not None, 'Original source sample unavailable')
class OriginalBagTypographyTests(unittest.TestCase):
    def test_header_and_coin_use_original_vertical_alignment(self):
        ini=read_layout(ROOT/'UI/Config/Default/BigBagPanel.ini')
        self.assertEqual(('33','1','1','2'),tuple(ini['Text_Title'][k] for k in ['Height','HAlign','VAlign','FontScheme']))
        for n in range(1,7):
            self.assertEqual(('10','0','25','1','18'),tuple(ini['Text_Bag'+str(n)][k] for k in ['Left','Top','Height','VAlign','FontScheme']))
        self.assertEqual(('181','13','63','22','2','1','0'),tuple(ini['Text_Coin'][k] for k in ['Left','Top','Width','Height','HAlign','VAlign','FontScheme']))

    def test_money_auto_handle_contains_only_three_fixed_absolute_children(self):
        ini=read_layout(ROOT/'UI/Config/Default/BigBagPanel.ini')
        children={n:p for n,p in ini.items() if p.get('._Parent')=='Handle_Money'}
        self.assertEqual({'Handle_M','Image_Coin','Text_Coin'},set(children))
        self.assertEqual('1',ini['Handle_Money']['AutoSize'])
        self.assertTrue(all(p['PosType']=='0' for p in children.values()))
        self.assertEqual(268,max(int(p['Left'])+int(p['Width']) for p in children.values()))
        self.assertEqual('-8',ini['Handle_M']['Top'])

    def test_original_resize_sets_title_width_and_right_bottom_money_offsets(self):
        r=Reader((ROOT/'UI/Config/Default/BigBagPanel.lua').read_bytes());r.function()
        index=next(i for i,p in enumerate(r.prototypes) if p['definition']=='UpdateSize')
        code,k=r.bytecode[index]
        title=next(i for i,v in enumerate(code) if v&63==1 and k[v>>14]=='Text_Title')
        self.assertEqual('SetSize',k[((code[title+2]>>14)&511)&255])
        self.assertEqual((0,1),(code[title+3]&63,(code[title+3]>>23)&511))
        self.assertEqual(33,k[code[title+4]>>14])
        money=next(i for i,v in enumerate(code) if v&63==1 and k[v>>14]=='Handle_Money')
        self.assertEqual('GetSize',k[((code[money+2]>>14)&511)&255])
        self.assertEqual('SetRelPos',k[((code[money+6]>>14)&511)&255])
        self.assertEqual((13,1,11),(code[money+8]&63,(code[money+8]>>23)&511,(code[money+8]>>14)&511))
        self.assertEqual([23,40],[k[((code[money+n]>>14)&511)&255] for n in [9,10]])

if __name__=='__main__':unittest.main()
