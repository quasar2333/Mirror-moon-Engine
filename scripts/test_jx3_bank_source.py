"""Static checks against the downloaded client; no original Lua is executed."""
import os
from pathlib import Path
import unittest

from analyze_jx3_lua51 import Reader

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None


@unittest.skipUnless(ROOT is not None, '原客户端留在本机；缺样本明确跳过')
class OriginalBankSourceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.files = {p.relative_to(ROOT).as_posix().casefold(): p for p in ROOT.rglob('*') if p.is_file()}
        cls.reader = Reader(cls.files['ui/config/default/bigbankpanel.lua'].read_bytes())
        cls.reader.function()

    def function(self, name):
        return next(i for i, p in enumerate(self.reader.prototypes) if p['definition'] == name)

    def test_update_size_captures_runtime_limits_and_content_insets(self):
        reader = self.reader
        code, constants = reader.bytecode[0]
        children = [i for i, p in enumerate(reader.prototypes) if p['depth'] == 1]
        pc = next(pc for pc, v in enumerate(code) if v & 63 == 36
                  and children[v >> 14] == self.function('UpdateSize'))
        captures = code[pc + 1:pc + 11]
        self.assertTrue(all(v & 63 == 0 for v in captures))  # literal MOVE upvalue bindings
        registers = [(v >> 23) & 511 for v in captures]
        self.assertEqual([4, 3, 5, 6, 7, 8, 15, 14, 12, 16], registers)
        # The original prologue declares each captured scalar with LOADK.
        declarations = {((v >> 6) & 255): (index, constants[v >> 14])
                        for index, v in enumerate(code[:33]) if v & 63 == 1}
        self.assertEqual([744, 774, 594, 575, 1124, 624, 63, 112, 50, 19],
                         [declarations[register][1] for register in registers])
        for register in registers:
            start = declarations[register][0] + 1
            # Between declarations and this closure, only other closure bindings use A=0;
            # none of these captured scalar registers is a destination again.
            self.assertFalse(any(((v >> 6) & 255) == register for v in code[start:pc]))

    def test_base_icon_374_is_the_existing_original_pack_texture(self):
        code, constants = self.reader.bytecode[self.function('UpdateBag')]
        pc = next(pc for pc, v in enumerate(code) if v & 63 == 11
                  and (v >> 14) & 256 and constants[((v >> 14) & 511) & 255] == 'SetObjectIcon')
        self.assertEqual(1, code[pc + 1] & 63)  # literal LOADK before CALL
        self.assertEqual(374, constants[code[pc + 1] >> 14])
        rows = self.files['ui/scheme/case/icon.txt'].read_text(encoding='gb18030').splitlines()
        row = next(line.split('\t') for line in rows if line.startswith('374\t'))
        self.assertEqual('system/pack/animalstuff43.uitex', row[1].replace('\\', '/').casefold())
        self.assertEqual('0', row[2])

    def test_closed_bank_groups_are_zeroed_before_compact_cells_are_created(self):
        code, constants = self.reader.bytecode[self.function('UpdateCompact')]
        pc = next(pc for pc, v in enumerate(code) if v & 63 == 6
                  and (v >> 14) & 256 and constants[((v >> 14) & 511) & 255] == 'aOpen')
        self.assertEqual([6, 6, 26, 22, 1], [v & 63 for v in code[pc:pc + 5]])
        self.assertEqual(0, constants[code[pc + 4] >> 14])

    def test_shift_split_branch_precedes_native_hand_pick_in_both_original_windows(self):
        bag = Reader(self.files['ui/config/default/bigbagpanel.lua'].read_bytes())
        bag.function()
        for reader in [self.reader, bag]:
            function = next(i for i, p in enumerate(reader.prototypes) if p['definition'] == 'OperateItemBox')
            code, constants = reader.bytecode[function]
            def global_at(name):
                return next(pc for pc, value in enumerate(code) if value & 63 == 5 and constants[value >> 14] == name)
            shift, exclusive, split, pickup = [global_at(name) for name in
                                               ['IsShiftKeyDown', 'IsCursorInExclusiveMode', 'OnSplitBoxItem', 'Hand_Pick']]
            self.assertLess(shift, exclusive)
            self.assertLess(exclusive, split)
            self.assertLess(split, pickup)
            self.assertEqual([5, 28, 26, 22], [v & 63 for v in code[shift:shift + 4]])
            # The split branch passes the actual Box, then returns before Hand_Pick.
            self.assertEqual([5, 0, 28, 30], [v & 63 for v in code[split:split + 4]])


if __name__ == '__main__':
    unittest.main()
