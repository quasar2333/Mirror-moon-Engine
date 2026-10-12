import os
from pathlib import Path
import unittest

from analyze_jx3_lua51 import inspect, literal_global_tables

def abc(op,a,b,c):return op | a<<6 | c<<14 | b<<23
def abx(op,a,bx):return op | a<<6 | bx<<14

class LiteralDeclarationTests(unittest.TestCase):
    def test_only_contiguous_literal_named_tables_are_reported(self):
        constants=['x',5.0,'anchor']
        code=[abc(10,0,0,1),abc(9,0,256,257),abx(7,0,2)]
        self.assertEqual({'anchor':{'x':5.0}},literal_global_tables(code,constants))
        self.assertEqual({},literal_global_tables([code[0],abc(9,0,256,1),code[2]],constants))
        self.assertEqual({},literal_global_tables([code[0],abc(28,1,1,1),*code[1:]],constants))
    def test_duplicate_global_writes_or_duplicate_keys_are_not_a_verified_default(self):
        constants=['x',5.0,'anchor']
        code=[abc(10,0,0,1),abc(9,0,256,257),abx(7,0,2)]
        self.assertEqual({},literal_global_tables(code+[abx(7,1,2)],constants))
        self.assertEqual({},literal_global_tables([*code[:2],code[1],code[2]],constants))

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
@unittest.skipUnless(ROOT is not None and (ROOT/'ui/config/default/ChatPanel/ChatPanel_Data.lua').is_file(),'原Lua不上传；缺样本明确跳过')
class OriginalDefaultTests(unittest.TestCase):
    def test_actual_chat_defaults_are_runtime_tables_not_ini_editor_coordinates(self):
        report=inspect(ROOT/'ui/config/default/ChatPanel/ChatPanel_Data.lua')
        tables=report['functions'][0]['literalGlobalTables']
        self.assertFalse(report['executed'])
        self.assertEqual({'w':376.0,'h':140.0},tables['tDefaultSize'])
        self.assertEqual({'s':'BOTTOMLEFT','r':'BOTTOMLEFT','x':5.0,'y':-150.0},tables['tDefaultAnchor'])
        self.assertEqual({'w':400.0,'h':300.0},tables['tRemoteDefaultSize'])

if __name__=='__main__':unittest.main()
