"""Current original item menu, without evaluating native Lua or guessing addon actions."""
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from map_jx3_presets import original_item_menu_strings

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None


@unittest.skipUnless(ROOT is not None,'Original private UI resources required')
class OriginalItemMenuTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.reader=Reader((ROOT/'UI/Config/Default/PopupMenuPanel.lua').read_bytes());cls.reader.function()
    def function(self,name):return next(f for f in self.reader.prototypes if f['definition']==name)
    def test_source_menu_orders_package_use_then_conditional_preview_then_stone_options(self):
        keys=self.function('InsertEquipOptMenu')['stringConstants']
        self.assertLess(keys.index('IsObjectFromPackage'),keys.index('USE'))
        self.assertLess(keys.index('USE'),keys.index('IsItemCanPreview'))
        self.assertLess(keys.index('IsItemCanPreview'),keys.index('EQUIP_VIEW'))
        self.assertLess(keys.index('EQUIP_VIEW'),keys.index('InsertEquipDimondMenu'))
        callbacks=[f for f in self.reader.prototypes if f['firstLine']>=2270 and f['lastLine']<=2297 and f['definition']=='fnAction']
        use=next(f for f in callbacks if 'DoItemRButtonClick' in f['stringConstants'])
        self.assertIn('ExecuteWithThis',use['globalReads'])
        self.assertIn('ExteriorViewByItemInfo',next(f for f in callbacks if f is not use)['globalReads'])
    def test_stone_actions_open_refining_and_addons_require_registered_entries(self):
        keys=self.function('InsertEquipDimondMenu')['stringConstants']
        for key in ['DIAMOND','COLOR_DIAMOND','STONE_JING_LIAN','STONE1_JING_LIAN']:self.assertIn(key,keys)
        for f in self.reader.prototypes:
            if f['firstLine'] in (2252,2262):self.assertIn('AddRefiningItemOnBag',f['stringConstants'])
        addon=self.function('Box_InsertAddonMenu')
        self.assertIn({'key':'bDevide','value':True},addon['literalTableAssignments'])
        self.assertIn({'key':'bDisable','value':True},addon['literalTableAssignments'])
        self.assertIn('ADDON_MENU',addon['stringConstants'])
    def test_item_menu_and_preview_captions_are_original_literals(self):
        labels=original_item_menu_strings(ROOT)
        self.assertFalse(labels['luaExecuted']);self.assertEqual('装备预览',labels['fields']['EQUIP_VIEW'])
        self.assertEqual('五行石精炼',labels['fields']['STONE_JING_LIAN']);self.assertEqual('五彩石精炼',labels['fields']['STONE1_JING_LIAN'])
        self.assertEqual('预览',labels['fields']['STR_EXTERIORBOX_TRYONE2']);self.assertEqual('重置',labels['fields']['STR_AUCTION_DEFAULT'])


if __name__=='__main__':unittest.main()
