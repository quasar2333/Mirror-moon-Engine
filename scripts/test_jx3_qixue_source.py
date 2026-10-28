"""Check the original desktop talent containers and three-choice rule without running Lua."""
import configparser
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from map_jx3_martial import talent_color_frames
from jx3_ui_formats import read_uitex

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None

@unittest.skipUnless(ROOT is not None, '原资源不上传；缺原样本明确跳过')
class OriginalQixueSourceTests(unittest.TestCase):
    def test_original_core_regular_mixed_origins_and_popup_grid(self):
        data = configparser.ConfigParser(interpolation=None, strict=False)
        data.optionxform = str
        data.read_string((ROOT / 'UI/Config/Default/NewSkillPanel.ini').read_text(encoding='gb18030'))
        self.assertEqual([59, 177, 653], [int(data[name]['Left']) for name in ('Handle_QXList_HX', 'Handle_QXList_CG', 'Handle_QXList_MIX')])
        self.assertEqual(5, int(data['Handle_QXList_CG']['Width']) // int(data['Handle_QixueMod']['Width']))
        self.assertEqual(3, int(data['Handle_QXList_MIX']['Width']) // int(data['Handle_QixueMod']['Width']))
        self.assertEqual('78', data['Wnd_QiXueMod_3']['Width'])
        self.assertEqual('92', data['Wnd_QiXueMod_3']['Height'])
        self.assertEqual('ui\\Image\\UICommon\\NewQiXue1.UITex', data['Image_Gather_BG_Mix']['Image'])

    def test_compiled_source_names_the_three_types_and_enables_submit_at_three(self):
        reader = Reader((ROOT / 'UI/Config/Default/NewSkillPanel.lua').read_bytes())
        reader.function()
        self.assertTrue({'CORE', 'REGULAR', 'MIXED'}.issubset(reader.prototypes[0]['stringConstants']))
        index = next(i for i, p in enumerate(reader.prototypes) if p['definition'] == 'SelectMixQixue')
        function = reader.prototypes[index]
        self.assertIn('Btn_Submit', function['stringConstants'])
        self.assertIn('Enable', function['methodReferences'])
        code, constants = reader.bytecode[index]
        # EQ against literal 3 followed by boolean loads and the Enable call in the original function.
        self.assertTrue(any(word & 63 == 23 and (word >> 14) & 256 and constants[((word >> 14) & 511) & 255] == 3
                            for word in code[-18:]))

    def test_color_frames_are_the_literal_upvalue_of_original_get_color_frame(self):
        reader = Reader((ROOT / 'UI/Config/Default/NewSkillPanel.lua').read_bytes())
        reader.function()
        code, constants = reader.bytecode[0]
        expected = {1.0: 1.0, 2.0: 2.0, 3.0: 4.0, 4.0: 5.0}
        tables = []
        for pc, word in enumerate(code[:-4]):
            if word & 63 != 10:
                continue
            register = (word >> 6) & 255
            entries = {}
            for assignment in code[pc+1:pc+5]:
                b, c = (assignment >> 23) & 511, (assignment >> 14) & 511
                if assignment & 63 != 9 or (assignment >> 6) & 255 != register or not b & 256 or not c & 256:
                    break
                entries[constants[b & 255]] = constants[c & 255]
            if entries == expected:
                tables.append(register)
        self.assertEqual(1, len(tables))
        setter = next(pc for pc, word in enumerate(code) if word & 63 == 9 and (word >> 23) & 256
                      and constants[((word >> 23) & 511) & 255] == 'GetColorFrame')
        self.assertEqual(36, code[setter-2] & 63)  # CLOSURE followed by its MOVE upvalue binding.
        self.assertEqual(0, code[setter-1] & 63)
        self.assertEqual(tables[0], (code[setter-1] >> 23) & 511)

    def test_mapped_colors_use_exact_original_atlas_frames(self):
        files = {p.relative_to(ROOT).as_posix().casefold(): p for p in ROOT.rglob('*') if p.is_file()}
        mapping = {'sprites': {}, 'layouts': []}
        talent_color_frames(ROOT, files, mapping)
        atlas = read_uitex(files['ui/image/uicommon/newqixue1.uitex'])
        for color, frame in ((1,1), (2,2), (3,4), (4,5)):
            sprite = mapping['sprites']['skills/talent_color_' + str(color)]
            self.assertEqual(frame, sprite['originalFrame'])
            self.assertEqual(atlas['frames'][frame], sprite['rect'])

if __name__ == '__main__':
    unittest.main()
