"""Read original menu scrollbar declarations without executing the client or Lua."""
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None

@unittest.skipUnless(ROOT is not None, 'Original source sample unavailable')
class OriginalMenuScrollSourceTests(unittest.TestCase):
    def test_check_and_multi_check_use_original_hidden_indicator_nodes(self):
        ini = read_layout(ROOT / 'UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini')
        for name in ['Image_Check', 'Image_MCheck']:
            self.assertEqual(('0', '20', '1'), tuple(ini[name][key] for key in ['Frame', 'Width', 'LockShowAndHide']))
        self.assertEqual(ini['Image_Check']['Image'], ini['Image_MCheck']['Image'])

    def test_unchecked_branch_still_measures_indicator_and_reserves_four_pixels(self):
        reader = Reader((ROOT / 'UI/Script/PopupMenu.lua').read_bytes())
        reader.function()
        index = next(i for i, p in enumerate(reader.prototypes) if p['definition'] == 'AppendChildMenu')
        code, constants = reader.bytecode[index]
        mark = next(i for i, v in enumerate(code) if v & 63 == 1 and constants[v >> 14] == 'Image_MCheck')
        size = next(i for i in range(mark + 1, len(code)) if code[i] & 63 == 11 and constants[((code[i] >> 14) & 511) & 255] == 'GetSize')
        jumps = [i + 1 + (code[i] >> 14) - 131071 for i in range(mark, size) if code[i] & 63 == 22]
        self.assertIn(size, jumps)
        addition = code[size + 2]
        self.assertEqual(12, addition & 63)
        self.assertEqual(4.0, constants[((addition >> 14) & 511) & 255])

    def test_menu_height_helper_reserves_twenty_above_and_thirty_below(self):
        reader = Reader((ROOT / 'UI/Script/PopupMenu.lua').read_bytes())
        reader.function()
        helper = next(p for p in reader.prototypes if p['firstLine'] == 90 and p['lastLine'] == 108)
        self.assertEqual([30.0, 20.0], helper['numberConstants'])
        self.assertIn('GetClientSize', helper['stringConstants'])

    def test_menu_has_vertical_auto_hidden_proportional_narrow_rail(self):
        ini = read_layout(ROOT / 'UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini')
        bar = ini['ScrollBar_Item']
        self.assertEqual(('WndNewScrollBar', '2', '1', '1', '1'), tuple(bar[k] for k in
                         ['._WndType', 'Width', 'Type', 'AutoHideSlideButton', 'AutoResizeSlideButton']))
        self.assertEqual('ScrollBar_Item', ini['WndScroll_Item']['VerScrollBar'])
        self.assertEqual('1', ini['Handle_ItemGroup']['PixelScroll'])

    def test_thumb_and_arrows_have_no_image_to_invent(self):
        ini = read_layout(ROOT / 'UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini')
        for section in ['Btn_Item', 'Btn_Up', 'Btn_Down']:
            self.assertEqual('', ini[section]['Image'])
            self.assertEqual('-1', ini[section]['Frame'])
        for section in ['Btn_Up', 'Btn_Down']:
            self.assertEqual(('0', '0'), (ini[section]['Width'], ini[section]['Height']))

    def test_menu_keeps_page_eight_and_engine_default_ten_pixel_stride(self):
        ini = read_layout(ROOT / 'UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini')
        self.assertEqual('8', ini['ScrollBar_Item']['PageStepCount'])
        binary = ROOT.parent / 'client-read/bin/zhcn_hd/bin64/KGUIX64.dll'
        if not binary.exists():
            self.skipTest('Original KGUI sample unavailable')
        data = binary.read_bytes()
        # Read-only constructor evidence: mov [rbx+0xa34],10, plus the adjacent
        # horizontal stride10. WndScroll range/offset call paths are archived separately.
        self.assertEqual(bytes.fromhex('c783340a00000a000000'), data[0xd77ef - 0xc00:0xd77f9 - 0xc00])
        self.assertNotIn('VerStepLen', ini['WndScroll_Item'])

    def test_script_moves_rail_to_right_edge_and_sets_final_panel_height(self):
        reader = Reader((ROOT / 'UI/Script/PopupMenu.lua').read_bytes())
        reader.function()
        index = next(i for i, p in enumerate(reader.prototypes) if p['definition'] == 'AppendChildMenu')
        code, constants = reader.bytecode[index]
        lookup = next(i for i, v in enumerate(code) if v & 63 == 1 and constants[v >> 14] == 'ScrollBar_Item')
        # Static register flow at the end of AppendChildMenu: GetSize -> width;
        # SetRelPos(panelWidth - width, 0); SetH(finalHeight); panel.SetSize(width, finalHeight).
        tail = code[lookup + 1:]
        self.assertEqual(11, tail[3] & 63)
        self.assertEqual('SetRelPos', constants[((tail[3] >> 14) & 511) & 255])
        self.assertEqual(13, tail[4] & 63)
        self.assertEqual((20, 27), ((tail[4] >> 23) & 511, (tail[4] >> 14) & 511))
        self.assertEqual(0, constants[tail[5] >> 14])
        self.assertEqual('SetH', constants[((tail[7] >> 14) & 511) & 255])
        self.assertEqual(25, (tail[8] >> 23) & 511)

if __name__ == '__main__':
    unittest.main()
