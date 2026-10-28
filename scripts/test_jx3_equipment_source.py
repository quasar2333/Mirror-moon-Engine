"""Real native equipment source contracts, with missing-source evidence retained."""
import os
import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import zipfile
from PIL import Image
from analyze_jx3_lua51 import Reader
from map_jx3_equipment import equipment_artwork, records
from map_jx3_presets import original_character_strings
from map_jx3_character import character_attribute_states,original_rating_rules,original_equipment_score_rules,character_score_states
from jx3_ui_formats import read_uitex
from import_jx3_ui import build_pack

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None


class EquipmentTableReaderTests(unittest.TestCase):
    def test_original_codepage_quoted_fields_and_duplicate_rejection(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / 'table.tab'
            path.write_bytes('ID\tName\tValue\n1\t"前\t后"\t\n'.encode('gb18030'))
            self.assertEqual([{'ID': '1', 'Name': '前\t后', 'Value': ''}], list(records(path, 'ID')))
            path.write_bytes(b'ID\tName\n1\ta\n1\tb\n')
            with self.assertRaises(ValueError):
                list(records(path, 'ID'))

    def test_mod_asset_bundle_contains_verified_tables_and_models_for_each_original_icon(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory); Image.new('RGBA', (2, 2), (20, 40, 80, 128)).save(root/'fixture.png')
            sources = []
            for table, relative in [(6, 'settings/item/Custom_Weapon.tab'), (7, 'settings/item/Custom_Armor.tab'),
                                    (8, 'settings/item/Custom_Trinket.tab'), ('ui', 'UI/Scheme/Case/Item.txt')]:
                path = root/relative; path.parent.mkdir(parents=True, exist_ok=True); data = (str(table) + '-original-fixture').encode()
                path.write_bytes(data); sources.append({'table': table, 'path': relative, 'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest()})
            sprite = {'source': 'fixture.png', 'rect': [0, 0, 2, 2]}
            mapping = {'clientVersion': 'fixture', 'sprites': {'equipment/2470': sprite, 'equipment/572': sprite},
                       'equipmentDataTables': sources, 'equipmentUnresolvedIcons': [{'iconId': 2068, 'reason': 'missing-original-atlas'}]}
            output = root/'assets.zip'; build_pack(root, mapping, output)
            with zipfile.ZipFile(output) as archive:
                manifest = json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_equipment_sources.json'))
                for row in sources:
                    ref = manifest['sources'][row['path']]
                    self.assertEqual((root/row['path']).read_bytes(), archive.read('assets/mirror_moon_engine/' + ref['resource']))
                model = json.loads(archive.read('assets/mirror_moon_engine/models/item/native_equipment.json'))
                self.assertEqual('mirror_moon_engine:item/jx3_equipment/572', model['parent'])
                self.assertEqual([572, 2470], [row['predicate']['mirror_moon_engine:original_equipment_icon'] for row in model['overrides']])
                atlas = json.loads(archive.read('assets/minecraft/atlases/blocks.json'))
                layers = {json.loads(archive.read('assets/mirror_moon_engine/models/item/jx3_equipment/' + str(icon) + '.json'))['textures']['layer0'] for icon in (572, 2470)}
                self.assertEqual(layers, {row['resource'] for row in atlas['sources']})
                self.assertTrue(all(row['type'] == 'minecraft:single' for row in atlas['sources']))
                self.assertEqual(2068, manifest['unresolvedIcons'][0]['iconId'])
            sources[0]['sha256'] = '0'*64
            failed = root/'invalid.zip'
            with self.assertRaises(ValueError):
                build_pack(root, mapping, failed)
            self.assertFalse(failed.exists())


@unittest.skipUnless(ROOT is not None, '原资源不上传；缺原样本明确跳过')
class OriginalEquipmentSourceTests(unittest.TestCase):
    def test_character_captions_are_original_common_and_lua_strings(self):
        result=original_character_strings(ROOT)
        expected={'STR_PROPERTY_INFO':'属性','STR_PROPERTY_INFO2':'详细属性','STR_EQUIPMENTSCORE':'装备分数',
                  'STR_SHOUYU':'守御','STR_ANIMALS_ATTRIBUTE':'属性','STR_HELPER_MORE':'详细',
                  'STR_ATTACK_SCORE_TITLE':'攻击','STR_THERAPY_SOCRE_TITLE':'治疗','TIP_LEVEL_WHAT':'等级<D0>',
                  'MSG_THERAPY':'治疗量','MSG_PHYSICS_SHIELD_TITLE':'外功防御','MSG_MAGIC_SHIELD':'内功防御','MSG_SPEED_TITLE':'加速',
                  'MSG_VITALITY':'体质','MSG_SPIRIT':'根骨','MSG_STRENGTH':'力道','MSG_AGILITY':'身法','MSG_SPUNK':'元气',
                  'MSG_BASIS':'基础','MSG_ATTACK_GROUP':'伤害','MSG_SURVIVE':'生存','MSG_OTHER':'其他','MSG_ATTACK_TITLE':'攻击力',
                  'MSG_CRITICALSTRIKE_TITLE':'会心','MSG_CRITICALSTRIKE_DAMAGE_TITLE':'会心效果','MSG_MAGIC_ATTACK':'内功攻击力',
                  'MSG_MAGIC_CRITICALSTRIKE':'内功会心','MSG_MAGIC_CRITICALSTRIKE_DAMAGE':'内功会心效果','MSG_OVERCOME_PHYSICS':'外功破防',
                  'MSG_OVERCOME_SOLAR_MAGIC':'阳性内功破防','MSG_OVERCOME_NEUTRAL_MAGIC':'混元内功破防','MSG_OVERCOME_LUNAR_MAGIC':'阴性内功破防','MSG_OVERCOME_POISON':'毒破防','MSG_STRAIN':'无双',
                  'STR_COLON':'：','STR_ITEM_H_ITEM_SCORE':'装备分数<D0>','STR_EQUIP_BASE_SCORES':'基础分数','STR_EQUIP_STRENGTH_SCORES':'精炼分数','STR_EQUIP_STONE_SCORES':'熔嵌和附魔分数',
                  'STR_EQUIP_SCORES_TIP':'<text>text="装备分数可以通过提升装备品质、精炼装备栏、熔嵌五行石至装备栏上，以及熔嵌五彩石和使用附魔至装备上来提升。" </text>'}
        self.assertEqual(expected,result['fields']);self.assertFalse(result['luaExecuted'])
        self.assertEqual('4973622c12638013272931ca4468a9b44b2d16e4e95aba07a3a9ca1c7e7ca94f',result['commonTable']['sha256'])
    def test_original_fourteen_positions_and_cangjian_variants_exist(self):
        reader = Reader((ROOT/'UI/Config/Default/CharacterPanel.lua').read_bytes()); reader.function()
        function = next(f for f in reader.prototypes if f['definition'] == 'GetEquipBox')
        for name in ['Helm', 'Chest', 'Bangle', 'Waist', 'Pants', 'Boots', 'Amulet', 'Pendant',
                     'LeftRing', 'RightRing', 'MeleeWeapon', 'RangeWeapon', 'AmmoPouch', 'HeavySword',
                     'LightSword', 'RangeWeaponCJ', 'AmmoPouchCJ']:
            self.assertIn('Box_' + name, function['stringConstants'])
        self.assertIn('IsVisible', function['methodReferences'])

    def test_original_attribute_groups_checkboxes_and_setting_application_are_preserved(self):
        reader=Reader((ROOT/'UI/Config/Default/CharInfoMore.lua').read_bytes());reader.function()
        show=next(p for p in reader.prototypes if p['definition']=='GetShowValue')
        groups=['MSG_BASIS','MSG_ATTACK_GROUP','MSG_SURVIVE','MSG_OTHER']
        self.assertEqual(groups,[key for key in show['stringConstants'] if key in groups])
        change=next(p for p in reader.prototypes if p['definition']=='CheckCharInfo')
        self.assertIn('SetCharInfoSettingChange',change['globalReads']);self.assertIn('ApplyCharInfoShow',change['globalReads'])
        states=next(p for p in reader.prototypes if p['definition']=='UpdateAttrState')
        self.assertEqual([1.0,0.0,5.0,4.0],states['numberConstants'])
        files={p.relative_to(ROOT).as_posix().casefold():p for p in ROOT.rglob('*') if p.is_file()}
        mapping={'sprites':{},'layouts':[]};character_attribute_states(ROOT,files,mapping)
        atlas=read_uitex(files['ui/image/uitimate/uicommon/button4.uitex'])
        for frame in (0,1,4,5):
            row=mapping['sprites']['charinfomore/check_'+str(frame)]
            self.assertEqual(frame,row['originalFrame']);self.assertEqual(atlas['frames'][frame],row['rect'])

    def test_rating_rules_are_the_actual_function_captures_in_the_original_client(self):
        value=original_rating_rules(ROOT)
        self.assertEqual({'critical':9.985,'criticalDamage':3.679,'overcome':11.412,'haste':10.61,'strain':6.734},value['coefficients'])
        self.assertEqual(33574,value['bytes']);self.assertFalse(value['originalLuaExecuted'])
        self.assertEqual([1.0,15.0,50.0,90.0,4.0,10.0,95.0,85.0,7300.0,100.0,185.0,16800.0,110.0,205.0,18800.0,120.0,450.0,45750.0,1155.0,130350.0],value['levelConstants'])

    def test_equipment_base_score_reads_native_coefficients_and_original_badge_frames(self):
        value=original_equipment_score_rules(ROOT)
        self.assertEqual([0,.8,1.4,1.6,1.8,2],value['quality'])
        self.assertEqual([1.2,.6,1,.9,.5,.5,.7,.5,1,.7,.7]+[0]*20,value['subtype'])
        self.assertEqual(.5,value['rounding']);self.assertEqual(.5,value['doubleWeaponCoefficient'])
        self.assertEqual([17,18,19,20,21,22,23,23,23,23,23],[b['nImageFrame'] for b in value['badgeBands']])
        files={p.relative_to(ROOT).as_posix().casefold():p for p in ROOT.rglob('*') if p.is_file()}
        mapping={'sprites':{},'layouts':[]};character_score_states(ROOT,files,mapping)
        atlas=read_uitex(files['ui/image/uicommon/commonpanel7.uitex'])
        for frame in range(17,24):self.assertEqual(atlas['frames'][frame],mapping['sprites']['charinfo/score_badge_'+str(frame)]['rect'])
        self.assertFalse(value['originalCodeExecuted'])

    def test_whole_catalog_retains_missing_names_and_paths_instead_of_substituting_art(self):
        result = equipment_artwork(ROOT)
        self.assertEqual({'6': 45390, '7': 80370, '8': 47346}, result['tableRows'])
        self.assertEqual(152244, result['uiIdentities']); self.assertEqual(152238, result['resolvedUiIdentities'])
        self.assertEqual(['42495', '110437', '110438', '116389', '119592', '119657'], result['missingUiIdentities'])
        self.assertEqual(11187, result['iconCount'])
        self.assertFalse(result['originalGameStarted']); self.assertFalse(result['originalLuaExecuted'])
        # This literal source filename contains a space before its extension.
        # A nearby corrected filename may exist, but is not silently substituted.
        broken = [r for r in result['unresolvedIcons'] if r.get('path', '').endswith('def_kunlun_001_02 .UITex')]
        self.assertEqual(1, len(broken)); self.assertEqual('missing-original-atlas', broken[0]['reason'])
        self.assertNotIn('equipment/' + str(broken[0]['iconId']), result['sprites'])


if __name__ == '__main__':
    unittest.main()
