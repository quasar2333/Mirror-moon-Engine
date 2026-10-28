"""Verify downloaded buff defaults and embedded original atlas/layout bytes without running Lua."""
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_uitex

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
REPO=Path(__file__).resolve().parents[1]

@unittest.skipUnless(ROOT is not None,'Requires downloaded original client')
class BuffSourceTests(unittest.TestCase):
    def test_desktop_defaults_use_different_icon_sizes_and_sixteen_columns(self):
        for file,size in [('BuffList.lua',40),('DeBuffList.lua',40),('TargetBuff.lua',35),('TargetDeBuff.lua',35)]:
            r=Reader((ROOT/'UI/Config/Default'/file).read_bytes());r.function()
            values={v['key']:v['value'] for v in r.prototypes[0]['literalTableAssignments']}
            self.assertEqual(size,values['nSize'],file)
            self.assertEqual(16,values['nMax'],file)
            self.assertEqual(1,values['nLine'],file)

    def test_embedded_target_lists_and_scripts_are_exact_original_bytes(self):
        reference=json.loads((REPO/'handoff/jx3/embedded-ui-reference.json').read_text())
        paths=['UI/Config/Default/TargetBuff.ini','UI/Config/Default/TargetDebuff.ini',
               'UI/Config/Default/TargetBuff.lua','UI/Config/Default/TargetDeBuff.lua',
               'UI/Config/Default/BuffList.lua','UI/Config/Default/DeBuffList.lua',
               'UI/Script/BuffMgr.lua','UI/Script/buff.lua','UI/Script/time_lib.lua']
        with zipfile.ZipFile(REPO/reference['archive']) as archive:
            for path in paths:
                data=(ROOT/path).read_bytes();name='assets/mirror_moon_engine/ui/source_layouts/'+hashlib.sha256(data).hexdigest()+Path(path).suffix.lower()
                self.assertEqual(data,archive.read(name),path)

    def test_own_source_highlight_maps_original_frame_125(self):
        reference=json.loads((REPO/'handoff/jx3/embedded-ui-reference.json').read_text())
        atlas=read_uitex(ROOT/'UI/Image/Common/Box.UITex')
        with zipfile.ZipFile(REPO/reference['archive']) as archive:
            provenance=json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_provenance.json'))
            sprite=provenance['mapping']['sprites']['box/buff_from_me']
            self.assertEqual(125,sprite['originalFrame']);self.assertEqual(atlas['frames'][125],sprite['rect'])

if __name__=='__main__':unittest.main()
