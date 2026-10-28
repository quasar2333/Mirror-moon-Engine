"""Check original normal shop layout and bytecode constants without executing Lua."""
import configparser
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_uitex
from map_jx3_shop import shop_states

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None

@unittest.skipUnless(ROOT is not None, 'Original resources are local only')
class OriginalShopSourceTests(unittest.TestCase):
    def test_small_variant_and_four_by_five_grid_use_original_sizes(self):
        data = configparser.ConfigParser(interpolation=None, strict=False)
        data.optionxform = str
        data.read_string((ROOT / 'UI/Config/Default/NewShop.ini').read_text(encoding='gb18030'))
        self.assertEqual(('770', '625'), (data['Handle_Small']['Width'], data['Handle_Small']['Height']))
        self.assertEqual(('186', '87'), (data['Handle_ItemMod']['Width'], data['Handle_ItemMod']['Height']))
        self.assertEqual(('39', '39'), (data['Box_Item']['Width'], data['Box_Item']['Height']))
        self.assertEqual('18', data['Text_Name']['FontScheme'])
        self.assertEqual(4, int(data['Handle_ListBox']['Width']) // 186)
        self.assertEqual(5, round(int(data['Handle_ListBox']['Height']) / 87))

    def test_page_size_is_literal_twenty_in_original_database(self):
        reader = Reader((ROOT / 'UI/Script/ShopDataBase.lua').read_bytes())
        reader.function()
        code, constants = reader.bytecode[0]
        setters = [pc for pc, word in enumerate(code) if word & 63 == 7
                   and constants[word >> 14] == 'SHOP_PAGE_SIZE']
        self.assertEqual(1, len(setters))
        load = code[setters[0]-1]
        self.assertEqual(1, load & 63)
        self.assertEqual(20, constants[load >> 14])

    def test_normal_item_states_match_original_bytecode_and_atlas(self):
        reader = Reader((ROOT / 'UI/Script/ShopViewBase.lua').read_bytes())
        reader.function()
        index = next(i for i, p in enumerate(reader.prototypes) if p['definition'] == 'GetBgFrame')
        code, constants = reader.bytecode[index]
        # The normal-shop branches follow the FullShop branches in this function.
        self.assertEqual([37, 4, 2], [constants[code[pc] >> 14] for pc in (18, 31, 44)])
        files = {p.relative_to(ROOT).as_posix().casefold(): p for p in ROOT.rglob('*') if p.is_file()}
        mapping = {'sprites': {}, 'layouts': []}
        shop_states(ROOT, files, mapping)
        atlas = read_uitex(files['ui/image/uicommon/horsepanel.uitex'])
        for state, frame in [('normal',37), ('hover',4), ('selected',2)]:
            sprite = mapping['sprites']['shop/item_'+state]
            self.assertEqual(frame, sprite['originalFrame'])
            self.assertEqual(atlas['frames'][frame], sprite['rect'])

    def test_quantity_dialog_uses_separate_step_and_single_increment_controls(self):
        reader = Reader((ROOT / 'UI/Config/Default/ItemBuySure.lua').read_bytes())
        reader.function()
        functions = {p['definition']: p for p in reader.prototypes if p['definition']}
        self.assertTrue({'bToStep', 'nStep', 'AddNumber'}.issubset(functions['MoreNumber']['stringConstants']))
        self.assertIn('max', functions['AddNumber']['stringConstants'])
        self.assertEqual([1.0], functions['AddNumber']['numberConstants'])
        self.assertTrue({'nNumber', 'nMaxCount', 'nStep', 'SelectAll'}.issubset(functions['OpenItemBuySure']['stringConstants']))

    def test_default_step_is_original_literal_ten_and_selector_order_is_preserved(self):
        reader = Reader((ROOT / 'UI/Script/ShopDataBase.lua').read_bytes())
        reader.function()
        code, constants = reader.bytecode[0]
        pc = next(pc for pc, word in enumerate(code) if word & 63 == 7 and constants[word >> 14] == 'DEFAULT_STEP')
        self.assertEqual(1, code[pc-1] & 63)
        self.assertEqual(10, constants[code[pc-1] >> 14])
        normal = Reader((ROOT / 'UI/Config/Default/NormalShop.lua').read_bytes())
        normal.function()
        index = next(i for i,p in enumerate(normal.prototypes) if p['definition'] == 'UpdateSelector')
        code, constants = normal.bytecode[index]
        native = [constants[w >> 14] for w in code if w & 63 == 1]
        keys = ['SchoolSelector','KungfuSelector','EquipPosSelector','AttriSelector','QualitySelector']
        self.assertEqual(keys, [value for value in native if value in keys])
        self.assertTrue({'nSelected','Wnd_Closed','Btn_colsed'}.issubset(normal.prototypes[index+1]['stringConstants']))

    def test_discrete_selector_title_retains_the_first_selected_caption(self):
        reader = Reader((ROOT / 'UI/Script/ShopDataBase.lua').read_bytes())
        reader.function()
        index = next(i for i,p in enumerate(reader.prototypes) if p['definition'] == 'GenerateSelector')
        code, constants = reader.bytecode[index]
        self.assertEqual(6, code[188] & 63)
        self.assertEqual('szTitle', constants[((code[188] >> 14) & 511) & 255])
        self.assertEqual(26, code[189] & 63)
        self.assertEqual(1, (code[189] >> 14) & 511)
        self.assertEqual(195, 191 + (code[190] >> 14) - 131071)
        self.assertEqual(9, code[195] & 63)
        self.assertEqual('szTitle', constants[((code[195] >> 23) & 511) & 255])

    def test_all_eleven_native_types_include_ranges_and_collection_filters(self):
        reader = Reader((ROOT / 'UI/Config/Default/NormalShop.lua').read_bytes())
        reader.function()
        index = next(i for i,p in enumerate(reader.prototypes) if p['definition'] == 'UpdateSelector')
        code, constants = reader.bytecode[index]
        order = ['SchoolSelector','KungfuSelector','EquipPosSelector','AttriSelector','RequireLevelSelector','LevelSelector','QualitySelector','ScoreSelector','SkillSelector','HaveReadSelector','CollectFurniture']
        self.assertEqual(order, [constants[w >> 14] for w in code if w & 63 == 1 and constants[w >> 14] in order])
        popup = next(p for p in reader.prototypes if p['definition'] == 'PopupSelector')
        self.assertTrue({'ScoreSelector','RequireLevelSelector','LevelSelector','minValue','maxValue','bChecked'}.issubset(popup['stringConstants']))

    def test_range_grouping_uses_sixteen_distinct_threshold_and_at_most_ten_buckets(self):
        reader = Reader((ROOT / 'UI/Script/ShopDataBase.lua').read_bytes())
        reader.function()
        index = next(i for i,p in enumerate(reader.prototypes) if p['definition'] == 'GenerateSelector')
        code, constants = reader.bytecode[index]
        self.assertEqual((24,16), (code[290] & 63,constants[((code[290] >> 23) & 511) & 255]))
        self.assertEqual((1,2), (code[292] & 63,constants[code[292] >> 14]))
        self.assertEqual((24,10), (code[294] & 63,constants[((code[294] >> 23) & 511) & 255]))
        self.assertEqual((12,1), (code[296] & 63,constants[((code[296] >> 14) & 511) & 255]))
        self.assertTrue({'GetSelectorResult','minValue','maxValue','bSelected'}.issubset(reader.prototypes[index]['stringConstants']))

    def test_quantity_edit_uses_minimum_one_native_maximum_and_empty_value_one(self):
        reader = Reader((ROOT / 'UI/Config/Default/ItemBuySure.lua').read_bytes())
        reader.function()
        index = next(i for i,p in enumerate(reader.prototypes) if p['definition'] == 'UpdateNumber')
        code, constants = reader.bytecode[index]
        self.assertEqual('SetTextMinNum', constants[((code[55] >> 14) & 511) & 255])
        self.assertEqual(1,constants[code[56] >> 14])
        self.assertEqual('SetTextMaxNum', constants[((code[59] >> 14) & 511) & 255])
        index = next(i for i,p in enumerate(reader.prototypes) if p['definition'] == 'OnNumberChanged')
        code, constants = reader.bytecode[index]
        self.assertEqual((1,1), (code[5] & 63,constants[code[5] >> 14]))

    def test_required_item_prices_have_native_amount_icon_and_item_tooltip_handlers(self):
        reader = Reader((ROOT / 'UI/Script/ShopViewBase.lua').read_bytes())
        reader.function()
        function = next(p for p in reader.prototypes if p['definition'] == 'DrawItemMoneyBuy')
        self.assertTrue({'dwTabType','dwIndex','nRequireAmount','GetItemAmount','Text_MoneyBuy','Image_MoneyBuy','FromIconID','Table_GetItemIconID','OnItemMouseEnter'}.issubset(function['stringConstants']))
        for name, scheme in [('NewShop',292),('ItemBuySure',212)]:
            data = configparser.ConfigParser(interpolation=None, strict=False)
            data.optionxform = str
            data.read_string((ROOT / ('UI/Config/Default/' + name + '.ini')).read_text(encoding='gb18030'))
            self.assertEqual(str(scheme),data['Text_MoneyBuy1']['FontScheme'])
            self.assertEqual('16',data['Image_MoneyBuy1']['Width'])

if __name__ == '__main__':
    unittest.main()
