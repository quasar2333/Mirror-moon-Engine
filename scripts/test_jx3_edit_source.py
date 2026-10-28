"""Original search fields and scripted shop placeholder, without running the downloaded client."""
import configparser
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None


@unittest.skipUnless(ROOT is not None, 'Original client resources are local only')
class OriginalEditSourceTest(unittest.TestCase):
    def layout(self, name):
        data = configparser.ConfigParser(interpolation=None, strict=False)
        data.optionxform = str
        data.read_string((ROOT / 'UI/Config/Default' / name).read_text(encoding='gb18030'))
        return data

    def test_bank_centered_edit_and_distinct_shop_selection_schemes(self):
        bank = self.layout('BigBankPanel.ini')['Edit_Search']
        self.assertEqual(('118', '18', '10', '1'), tuple(bank[k] for k in ('Width', 'Height', 'MaxLen', 'ContentVAlign')))
        self.assertEqual(('gray4', '80', 'gray2', '180'), tuple(bank[k] for k in ('FocusBgColor', 'FocusBgColorAlpha', 'SelectBgColor', 'SelectBgColorAlpha')))
        shop = self.layout('NewShop.ini')['Edit_Search']
        self.assertEqual(('18', '2', '3', '3'), tuple(shop[k] for k in ('MaxLen', 'FontScheme', 'SelFontScheme', 'CaretFontScheme')))
        self.assertNotIn('SelectBgColor', shop)
        self.assertEqual('255', shop['SelectBgColorAlpha'])

    def test_chat_search_is_unlimited_and_shop_placeholder_is_a_separate_text(self):
        chat = self.layout('ChatPanel/ChatPanel_Normal.ini')['Edit_Search']
        self.assertEqual('-1', chat['MaxLen'])
        self.assertNotIn('SelectBgColor', chat)
        shop = self.layout('NewShop.ini')['Text_Placeholder']
        self.assertEqual(('Text', '220', '628', '99', 'STR_ACHIVEMTNT_FIND_TIP'), tuple(shop[k] for k in ('._WndType', 'FontScheme', 'Left', 'Top', '$Text')))
        rows = (ROOT / 'UI/Scheme/Case/String.txt').read_text(encoding='gb18030').splitlines()
        self.assertEqual(['10', '请输入名称'], next(row.split('\t')[1:] for row in rows if row.startswith('STR_ACHIVEMTNT_FIND_TIP\t')))
        reader = Reader((ROOT / 'UI/Config/Default/NormalShop.lua').read_bytes())
        reader.function()
        functions = {p['definition']: p for p in reader.prototypes if p['definition']}
        self.assertTrue({'Edit_Search', 'Text_Placeholder', 'Hide'}.issubset(functions['OnSetFocus']['stringConstants']))
        self.assertTrue({'GetText', 'Text_Placeholder', 'Show'}.issubset(functions['OnKillFocus']['stringConstants']))

    def test_chat_message_has_its_own_font_alpha_and_paste_configuration(self):
        edit = self.layout('EditBox.ini')['Edit_Input']
        self.assertEqual(('105', '4', '260', '19', '128', '1'), tuple(edit[k] for k in ('Left', 'Top', 'Width', 'Height', 'MaxLen', 'PasteInfo')))
        self.assertEqual(('162', '162', '162'), tuple(edit[k] for k in ('FontScheme', 'SelFontScheme', 'CaretFontScheme')))
        self.assertEqual(('white', '20', 'gray4', '255'), tuple(edit[k] for k in ('FocusBgColor', 'FocusBgColorAlpha', 'SelectBgColor', 'SelectBgColorAlpha')))

    def test_popup_uses_source_panel_and_hover_frames_with_twenty_four_pixel_rows(self):
        menu = self.layout('PopupMenuPanel/PopupMenuPanel.ini')
        self.assertEqual('24', menu['Handle_Item']['Height'])
        self.assertEqual(('ui\\Image\\button\\SystemButton_1.UITex', '33', '10'), tuple(menu['Image_Bg'][k] for k in ('Image', 'Frame', 'ImageType')))
        self.assertEqual(('ui\\Image\\Common\\TextShadow.UITex', '8'), tuple(menu['Image_Over'][k] for k in ('Image', 'Frame')))

    def test_popup_script_creates_normal_text_with_font_eighteen_and_vertical_center(self):
        reader = Reader((ROOT / 'UI/Script/PopupMenu.lua').read_bytes())
        reader.function()
        function = next(p for p in reader.prototypes if p['definition'] == 'AppendChildMenu')
        self.assertIn('<text> valign=1 font=18 </text>', function['stringConstants'])


if __name__ == '__main__':
    unittest.main()
