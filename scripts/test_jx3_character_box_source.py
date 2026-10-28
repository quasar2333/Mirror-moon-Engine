"""Original equipment Box sizes, parent offsets and over-text setup; no Lua execution."""
import json
import os
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
REPO=Path(__file__).resolve().parents[1]

@unittest.skipUnless(ROOT is not None,'Requires downloaded original client')
class CharacterBoxSourceTests(unittest.TestCase):
    def test_equipment_is_forty_four_but_original_ammo_pouches_are_thirty_four(self):
        layout=read_layout(ROOT/'UI/Config/Default/CharacterPanel.ini')
        controls=['Helm','Chest','Bangle','Waist','Pants','Boots','Amulet','Pendant','LeftRing','RightRing',
                  'MeleeWeapon','RangeWeapon','AmmoPouch','HeavySword','LightSword','RangeWeaponCJ','AmmoPouchCJ']
        for name in controls:
            row=layout['Box_'+name]
            size='34' if name in ['AmmoPouch','AmmoPouchCJ'] else '44'
            self.assertEqual(('Box',size,size),tuple(row[k] for k in ['._WndType','Width','Height']),name)
        self.assertEqual(('31','62'),tuple(layout['Box_Helm'][k] for k in ['Left','Top']))
        self.assertEqual('5',layout['Handle_Equit']['Top'])

    def test_source_initializes_equipment_over_text_to_right_bottom_and_font_fifteen(self):
        r=Reader((ROOT/'UI/Config/Default/CharacterPanel.lua').read_bytes());r.function()
        i=next(i for i,p in enumerate(r.prototypes) if p['definition']=='UpdateAllEquipBox')
        code,k=r.bytecode[i]
        self.assertEqual('SetOverTextPosition',k[((code[19]>>14)&511)-256])
        self.assertEqual('RIGHT_BOTTOM',k[((code[22]>>14)&511)-256])
        self.assertEqual('SetOverTextFontScheme',k[((code[24]>>14)&511)-256])
        self.assertEqual(15,k[code[26]>>14])

    def test_current_embedded_character_and_box_config_are_exact_downloaded_originals(self):
        reference=json.loads((REPO/'handoff/jx3/embedded-ui-reference.json').read_text())
        with zipfile.ZipFile(REPO/reference['archive']) as archive:
            skin=json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            name='assets/mirror_moon_engine/'+skin['layouts']['character'].split(':',1)[1]
            self.assertEqual((ROOT/'UI/Config/Default/CharacterPanel.ini').read_bytes(),archive.read(name))
            self.assertEqual(42,skin['sprites']['box/mouse_over']['width'])
            self.assertEqual(46,skin['sprites']['box/pressed']['width'])

if __name__=='__main__':unittest.main()
