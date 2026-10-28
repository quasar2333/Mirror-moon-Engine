"""Pin generated action-box geometry and cooldown states to downloaded9976 data; no Lua execution."""
import io
import json
import os
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET
import zipfile
from PIL import Image
from analyze_jx3_lua51 import Reader

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
REPO=Path(__file__).resolve().parents[1]

def read(relative):
    r=Reader((ROOT/relative).read_bytes());r.function();return r

def rk(instruction,k,operand='c'):
    v=(instruction>>(14 if operand=='c' else 23))&511
    return k[v-256] if v>=256 else None

@unittest.skipUnless(ROOT is not None,'Requires downloaded original client')
class ActionBoxSourceTests(unittest.TestCase):
    def test_generated_boxes_and_separate_text_templates_keep_original_sizes_and_offsets(self):
        r=read('UI/Config/Default/actionbar.lua');code,k=r.bytecode[0]
        self.assertEqual((1,44),(code[220]&63,k[code[220]>>14]))
        code,k=r.bytecode[next(i for i,p in enumerate(r.prototypes) if p['definition']=='Init')]
        for pc,value in {138:' eventid=525311 lockshowhide=1 </box>',144:' h=20 lockshowhide=1 font=15</text>',
                         150:' h=20 halign=2 valign=2 lockshowhide=1 font=15</text>',158:' halign=1 valign=1 font=23</text>'}.items():
            self.assertEqual(value,k[code[pc]>>14])
        for pc,value in {237:1,238:2,241:2,242:3,258:1,259:2,262:1,265:20,266:4,270:2}.items():
            self.assertEqual(value,rk(code[pc],k),pc)
        self.assertEqual(4,code[268]&63)  # Advance uses the same44px upvalue, then adds2.
        self.assertEqual(12,code[269]&63)

    def test_cooldown_passes_elapsed_fraction_and_flashes_source_fonts_in_last_four_seconds(self):
        r=read('UI/Script/Box.lua');code,k=r.bytecode[0]
        self.assertEqual('GAME_FPS',rk(code[133],k));self.assertEqual((14,4),(code[134]&63,rk(code[134],k)))
        code,k=r.bytecode[next(i for i,p in enumerate(r.prototypes) if p['definition']=='UpdateSkillBoxObject')]
        self.assertEqual('SetCoolDownPercentage',rk(code[829],k))
        self.assertEqual((15,18,19),(code[830]&63,(code[830]>>23)&511,(code[830]>>14)&511))
        self.assertEqual((13,1),(code[831]&63,rk(code[831],k,'b')))
        self.assertEqual((235,23,23),tuple(k[code[pc]>>14] for pc in (871,877,883)))
        self.assertEqual((16,15,2),(code[862]&63,code[865]&63,rk(code[865],k)))

    def test_original_cooldown_frame_is_exact_already_embedded_half_alpha_black(self):
        xml=ET.fromstring('<KGUI>'+(ROOT/'UI/Config/jx3_box.xml').read_text(encoding='utf-8-sig')+'</KGUI>')
        a=xml.find('box/CoolDown/Info').attrib;b=xml.find('box/Disable/Info').attrib
        self.assertEqual(a,b)
        ref=json.loads((REPO/'handoff/jx3/embedded-ui-reference.json').read_text())
        with zipfile.ZipFile(REPO/ref['archive']) as archive:
            skin=json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_skin.json'));s=skin['sprites']['box/disable']
            p='assets/mirror_moon_engine/'+s['texture'].split(':',1)[1]
            image=Image.open(io.BytesIO(archive.read(p))).convert('RGBA')
            pixels=image.crop((s['u'],s['v'],s['u']+s['width'],s['v']+s['height']))
            self.assertEqual({(0,0,0,128)},set(pixels.getdata()))

if __name__=='__main__':unittest.main()
