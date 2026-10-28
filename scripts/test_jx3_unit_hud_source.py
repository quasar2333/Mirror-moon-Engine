"""Read original player/target name and percentage controls without executing their Lua."""
import json
import os
import struct
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_layout

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
REPO = Path(__file__).resolve().parents[1]


@unittest.skipUnless(ROOT is not None, 'Requires local original client')
class UnitHudSourceTests(unittest.TestCase):
    def test_player_name_child_owns_font_and_ellipsis_not_its_parent(self):
        p = read_layout(ROOT / 'UI/Config/Default/Player.ini')
        self.assertNotIn('FontScheme', p['Handle_Name'])
        self.assertEqual(('Handle_Name', '16', '190', '17', '0', '1'),
                         tuple(p['Text_Player'][k] for k in ['._Parent', 'FontScheme', 'Width', 'Height', 'ShowAll', 'AutoEtc']))
        reader = Reader((ROOT / 'UI/Config/Default/Player.lua').read_bytes()); reader.function()
        i = next(i for i, v in enumerate(reader.prototypes) if v['definition'] == 'UpdateLFData')
        code, constants = reader.bytecode[i]
        self.assertEqual('Text_Player', constants[code[17] >> 14])
        self.assertEqual('SetText', constants[((code[19] >> 14) & 511) & 255])
        self.assertIn('GetForceFontColor', constants)  # Original runtime color override remains a separate requirement.

    def test_original_percentage_images_keep_odd_source_coordinates(self):
        for file, x in [('Player.ini', '104'), ('Target12.ini', '87')]:
            d = read_layout(ROOT / 'UI/Config/Default' / file)
            self.assertEqual((x, '45', '210', '14', '1'), tuple(d['Image_Health'][k] for k in ['Left', 'Top', 'Width', 'Height', 'ImageType']))
            self.assertEqual('45', d['Text_Health']['Top'])
        target = read_layout(ROOT / 'UI/Config/Default/Target12.ini')
        self.assertEqual(('187', '3'), (target['Text_Target']['FontScheme'], target['Handle_Name']['HandleType']))
        self.assertNotIn('Width', target['Text_Target'])
        self.assertNotIn('Height', target['Text_Target'])

    def test_embedded_layout_bytes_are_the_actual_source_files(self):
        reference = json.loads((REPO / 'handoff/jx3/embedded-ui-reference.json').read_text())
        with zipfile.ZipFile(REPO / reference['archive']) as pack:
            skin = json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            for key, file in [('player', 'Player.ini'), ('target', 'Target12.ini')]:
                path = 'assets/mirror_moon_engine/' + skin['layouts'][key].split(':', 1)[1]
                self.assertEqual((ROOT / 'UI/Config/Default' / file).read_bytes(), pack.read(path))
            self.assertEqual(7.5, skin['fontSchemes']['16']['height'])
            self.assertEqual(2, skin['fontSchemes']['16']['borderSize'])

    def test_force_script_owns_the_runtime_name_colors(self):
        reader=Reader((ROOT/'UI/Script/force.lua').read_bytes());reader.function()
        index=next(i for i,v in enumerate(reader.prototypes) if v['definition']=='GetForceFontColor')
        code,constants=reader.bytecode[index]
        def values(start):
            instructions=code[start:start+3]
            self.assertTrue(all((word&63)==1 for word in instructions))
            return tuple(int(constants[word>>14]) for word in instructions)
        self.assertEqual((255,255,0),values(41))
        self.assertEqual((0,200,72),values(66))
        self.assertEqual((255,86,86),values(82))
        self.assertEqual((255,0,0),values(88))
        self.assertEqual((255,255,0),values(100))
        self.assertEqual((0,200,72),values(112))
        party=next(i for i,v in enumerate(reader.prototypes) if v['definition']=='GetPartyMemberFontColor')
        words,values=reader.bytecode[party]
        self.assertEqual((126,126,255),tuple(int(values[word>>14]) for word in words[:3]))

    def test_original_missing_text_extent_autosizes_before_handle_type3_flow(self):
        # Read-only checks against the same downloaded native binary; no DLL/Lua execution.
        path=ROOT.parent/'client-read/bin/zhcn_hd/bin64/KGUIX64.dll'
        data=path.read_bytes();pe=struct.unpack_from('<I',data,60)[0]
        optional=struct.unpack_from('<H',data,pe+20)[0];sections=[]
        for i in range(struct.unpack_from('<H',data,pe+6)[0]):
            start=pe+24+optional+i*40
            _,rva,size,raw=struct.unpack_from('<4I',data,start+8);sections.append((rva,size,raw))
        def at(address,size):
            relative=address-0x180000000
            rva,_,raw=next(v for v in sections if v[0]<=relative<v[0]+v[1])
            return data[raw+relative-rva:raw+relative-rva+size]
        # Missing dimensions select automatic size; SetText calls AutoSize when bit24 is set.
        self.assertEqual(bytes.fromhex('814b1000000001'),at(0x18011e816,7))
        self.assertEqual(bytes.fromhex('0fbae0187309488bcbe8f48cf8ff'),at(0x1801965be,14))
        self.assertEqual(0x106aa2,struct.unpack('<I',at(0x180106be0+3*4,4))[0])
        # ShowAll=0 skips rich text flow and uses the child's already measured item width.
        self.assertEqual(bytes.fromhex('41f7471000008000'),at(0x180107f99,8))
        self.assertEqual(bytes.fromhex('f3450f104f2c'),at(0x18010840f,6))
        target=read_layout(ROOT/'UI/Config/Default/Target12.ini')
        self.assertEqual(('1','1','1'),tuple(target['Handle_Name'][k] for k in ('HAlign','VAlign','ContentVAlign')))


if __name__ == '__main__':
    unittest.main()
