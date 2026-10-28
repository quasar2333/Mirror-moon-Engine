"""Verify NPC portraits against original bytecode, layout and unchanged atlas bytes."""
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout, read_uitex

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
REPO = Path(__file__).resolve().parents[1]
PREFIX = 'assets/mirror_moon_engine/'


@unittest.skipUnless(ROOT is not None, 'Requires local original client')
class TargetPortraitSourceTests(unittest.TestCase):
    def test_original_species_table_and_enemy_override(self):
        r=Reader((ROOT/'UI/Script/force.lua').read_bytes());r.function()
        i=next(i for i,p in enumerate(r.prototypes) if p['definition']=='GetNpcHeadImage')
        code,k=r.bytecode[i];mapping={}
        for pc in range(14,43,3):
            name=k[((code[pc]>>14)&511)-256]
            value=k[((code[pc+1]>>14)&511)-256]
            self.assertEqual((6,9),(code[pc]&63,code[pc+1]&63));mapping[name]=int(value)
        self.assertEqual({'NPC_HUMANOID':47,'NPC_BEAST':50,'NPC_MECHANICAL':52,'NPC_UNDEAD':54,
                          'NPC_GHOST':67,'NPC_PLANT':69,'NPC_LEGENDARY':60,'NPC_CRITTER':65,
                          'NPC_OTHER':47,'NPC_FELLOW_PET':47},mapping)
        self.assertEqual(47,k[code[1]>>14])
        self.assertEqual(64,k[code[47]>>14])
        self.assertEqual((23,47),(code[48]&63,k[((code[48]>>14)&511)-256]))
        self.assertEqual('IsEnemy',k[code[50]>>14])
        self.assertEqual(57,k[code[56]>>14])

    def test_npc_image_has_its_own_bounds_and_precedes_name(self):
        d=read_layout(ROOT/'UI/Config/Default/Target12.ini')
        image=d['Image_Target'];self.assertEqual(('20','32','55','55',''),tuple(image[k] for k in ('Left','Top','Width','Height','Image')))
        keys=list(d);self.assertLess(keys.index('Image_Target'),keys.index('Image_Health'))
        self.assertLess(keys.index('Image_Target'),keys.index('Handle_Name'))
        self.assertEqual(('10','5','75','84'),tuple(d['Image_NewTarget'][k] for k in ('Left','Top','Width','Height')))
        r=Reader((ROOT/'UI/Config/Default/Target.lua').read_bytes());r.function()
        i=next(i for i,p in enumerate(r.prototypes) if p['definition']=='UpdateHead')
        code,k=r.bytecode[i]
        self.assertEqual('GetNpcHeadImage',k[code[107]>>14])
        self.assertEqual('FromUITex',k[((code[112]>>14)&511)-256])

    def test_current_aliases_use_exact_original_rectangles_and_the_existing_texture(self):
        ref=json.loads((REPO/'handoff/jx3/embedded-ui-reference.json').read_text())
        atlas=read_uitex(ROOT/'UI/Image/TargetPanel/Target.UITex')
        with zipfile.ZipFile(REPO/ref['archive']) as z:
            skin=json.loads(z.read(PREFIX+'ui/jx3_skin.json'))
            base=skin['sprites']['target/image_tarbgl']
            for frame in (47,50,52,54,57,60,64,65,67,69):
                sprite=skin['sprites']['target/portrait/npc_'+str(frame)]
                self.assertEqual(base['texture'],sprite['texture'])
                self.assertEqual(atlas['frames'][frame],[sprite[k] for k in ('u','v','width','height')])
                self.assertEqual([56,56],[sprite['width'],sprite['height']])

    def test_archive_keeps_all_existing_art_fonts_and_controls(self):
        ref=json.loads((REPO/'handoff/jx3/embedded-ui-reference.json').read_text())
        previous=REPO/'local-jx3/jx3-ui-9976-runtime-backpack-max-v71-staging.zip'
        manifest=PREFIX+'ui/jx3_skin.json'
        with zipfile.ZipFile(previous) as old,zipfile.ZipFile(REPO/ref['archive']) as new:
            self.assertEqual({PREFIX+'ui/jx3_target_portrait_sources.json'},set(new.namelist())-set(old.namelist()))
            for name in old.namelist():
                if name!=manifest:self.assertEqual(old.read(name),new.read(name),name)
            a,b=json.loads(old.read(manifest)),json.loads(new.read(manifest))
            for key,value in a['sprites'].items():self.assertEqual(value,b['sprites'][key],key)

    def test_embedded_provenance_is_bound_to_downloaded_originals(self):
        ref=json.loads((REPO/'handoff/jx3/embedded-ui-reference.json').read_text())
        with zipfile.ZipFile(REPO/ref['archive']) as z:
            proof=json.loads(z.read(PREFIX+'ui/jx3_target_portrait_sources.json'))
            self.assertFalse(proof['originalLuaExecuted'])
            self.assertEqual({'onlyWhenFrame':47,'frame':57},proof['enemyOverride'])
            for source in proof['sources']:
                self.assertEqual(source['sha256'],hashlib.sha256((ROOT/source['path']).read_bytes()).hexdigest())


if __name__=='__main__':
    unittest.main()
