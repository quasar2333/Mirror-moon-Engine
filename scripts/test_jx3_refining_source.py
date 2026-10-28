import json
import os
from pathlib import Path
import tempfile
import unittest
from import_jx3_refining import bundle, FILES
from map_jx3_refining import original_refining_strings, extraction_slot_artwork, refining_animations
from map_jx3_backpack import mapping
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout


ROOT = Path(os.environ.get('JX3_MATERIAL_RESOURCES', '/nonexistent-original-client'))
REPOSITORY = Path(__file__).resolve().parent.parent


@unittest.skipUnless((ROOT / 'UI/Config/Default/RefinePanel.lua').is_file(), 'Requires actual current original files')
class OriginalRefiningSourceTest(unittest.TestCase):
    def test_colored_selection_and_mounting_keep_original_frames_durations_and_loop_counts(self):
        result = refining_animations(ROOT)
        for section in ('animate_stonesel', 'animate_stonesel1'):
            key = 'refine/' + section
            frames = result['animations'][key]['frames']
            self.assertEqual([19,20,21,22,23,24,25,26,18],
                             [result['sprites'][frame['sprite']]['originalFrame'] for frame in frames])
            self.assertEqual([100]*9, [frame['durationMillis'] for frame in frames])
            self.assertEqual((-1,900), (result['animationSources'][key]['loopCount'],result['animationSources'][key]['durationMillis']))
        key = 'refine/animate_diamond'
        frames = result['animations'][key]['frames']
        self.assertEqual(list(range(23,36)),[result['sprites'][frame['sprite']]['originalFrame'] for frame in frames])
        self.assertEqual([75]*13,[frame['durationMillis'] for frame in frames])
        self.assertEqual((1,975),(result['animationSources'][key]['loopCount'],result['animationSources'][key]['durationMillis']))

    def test_small_bag_uses_original_grid_and_eight_unbound_examples(self):
        window=mapping(ROOT,'UI/Config/Default/SmallBagPanel.ini','1.5.0.9976','small_bag')
        self.assertEqual(47,len(window['sprites']))
        self.assertEqual([],window['unresolvedOptionalReferences'])
        layout=read_layout(ROOT/'UI/Config/Default/SmallBagPanel.ini')
        self.assertEqual(('337','67','59'),(layout['Handle_Box']['Width'],layout['Handle_Mode']['Width'],layout['Box']['Width']))
        reader=Reader((ROOT/'UI/Config/Default/RefinePanel.lua').read_bytes());reader.function()
        examples=[int(row['value']) for row in reader.prototypes[0]['literalTableAssignments'] if row['key']=='dwIndex' and isinstance(row['value'],float) and 24423<=row['value']<=24430]
        self.assertEqual(list(range(24423,24431)),examples)

    def test_extraction_silhouettes_use_the_actual_slot_table_frames(self):
        result=extraction_slot_artwork(ROOT)
        rows=result['tables']['tEquipBoxCasting']
        self.assertEqual(12,len(rows))
        self.assertEqual(('HELM','帽子栏',11),(rows[0]['slot'],rows[0]['label'],rows[0]['frame']))
        self.assertEqual({'refine/extract_'+row['slot'].lower() for row in rows}|{'refine/extract_big_sword'},set(result['sprites']))
        self.assertEqual(2,result['sprites']['refine/extract_big_sword']['originalFrame'])
        self.assertEqual('轻/重剑栏',next(row['label'] for row in result['tables']['tEquipBoxCasting_CangJian'] if row['slot']=='MELEE_WEAPON'))
    def test_bundled_tables_match_the_verified_original_bytes(self):
        packaged = REPOSITORY / 'src/main/resources/assets/mirror_moon_engine/ui/refining'
        with tempfile.TemporaryDirectory() as temporary:
            output = Path(temporary) / 'bundle'
            manifest = bundle(ROOT, output)
            for name in ['sources.json'] + [record[0] for record in FILES.values()]:
                self.assertEqual((packaged / name).read_bytes(), (output / name).read_bytes(), name)
            self.assertFalse(manifest['originalGameStarted'])
            self.assertFalse(manifest['originalLuaExecuted'])

    def test_changed_original_data_is_rejected_before_any_bundle_is_written(self):
        with tempfile.TemporaryDirectory() as temporary:
            source, output = Path(temporary) / 'source', Path(temporary) / 'output'
            for original in FILES:
                path = source / original
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes((ROOT / original).read_bytes())
            path = source / 'settings/GameWorldConstList.ini'
            path.write_bytes(path.read_bytes() + b'\r\n; changed revision\r\n')
            with self.assertRaisesRegex(ValueError, 'revision changed'):
                bundle(source, output)
            self.assertFalse(output.exists())

    def test_current_refining_windows_resolve_all_original_atlas_frames(self):
        for prefix, window, expected in [('refine', 'RefinePanel', 296), ('fe_activation', 'FEActivationPanel', 37)]:
            result = mapping(ROOT, 'UI/Config/Default/' + window + '.ini', '1.5.0.9976', prefix)
            self.assertEqual(expected, len(result['sprites']))
            self.assertEqual([], result['unresolvedOptionalReferences'])
            self.assertTrue(all(row['originalSection'] for row in result['sprites'].values()))

    def test_native_four_choice_colored_plan_picker_uses_its_actual_miniature_layout(self):
        result = mapping(ROOT, 'UI/Config/Default/SmallBag_Min.ini', '1.5.0.9976', 'small_bag_min')
        self.assertEqual(39, len(result['sprites']))
        self.assertEqual([], result['unresolvedOptionalReferences'])
        self.assertTrue(all(name.startswith('small_bag_min/') for name in result['sprites']))

    def test_panel_captions_use_their_actual_local_and_common_tables(self):
        result = original_refining_strings(ROOT)
        self.assertEqual(107, len(result['fields']))
        self.assertEqual('\u5220\u9664', result['fields']['STR_DELETE'])
        self.assertEqual('五彩石', result['fields']['STR_COLOR_DIAMOND'])
        self.assertEqual({1:'小于等于', 2:'等于', 3:'大于等于', 4:'不等于'}, result['fields']['tActivation_COLOR_COMPARE'])
        self.assertEqual('全身的(<D0>)<D1><D2>颗', result['fields']['tActivation_COLOR_CONDITION1'])
        self.assertEqual('？',result['fields']['STR_QUESTION_M'])
        self.assertEqual('熔嵌后无论原先是否激活，都将用新的属性覆盖原来的属性，是否熔嵌？',result['fields']['tActivation_MESSAGE'])
        self.assertEqual('每次只能熔嵌一颗五行石',result['fields']['tActivation_MATERIAL_ONLY'])
        self.assertEqual(['一','二','三','四','五','六','七','八','九','十'],
                         [result['fields']['STR_NUMBER'][i] for i in range(1,11)])
        self.assertEqual('<D0>级五行石',result['fields']['STR_DAIMOND_TITLE'])
        self.assertEqual('（可交易）',result['fields']['STR_DAIMOND_BIND'])
        self.assertEqual('(+<D0>)', result['fields']['STR_ADD_VALUE2'])
        self.assertIn('无论成功与否',result['fields']['SURE_STRING2'])
        self.assertIn('STR_FILL', result['fields'])
        self.assertIn('STR_CASTINGPANEL_CHENGGONGLV', result['fields'])
        self.assertIn('EQUIPBOX_ERROR_LEVEL_LOW', result['fields'])
        self.assertEqual([{'source': 'UI/Scheme/Case/String.txt', 'key': '11111'}], result['unresolvedCaptions'])
        self.assertEqual({'UI/Scheme/Case/String.txt', 'UI/Scheme/Case/string_CastingPanel.txt','UI/Scheme/Case/string_CharacterPanel.txt'},
                         {row['source'] for row in result['captionTables']})


if __name__ == '__main__':
    unittest.main()
