import os
from pathlib import Path
import unittest

from analyze_jx3_lua51 import inspect, literal_global_tables, Reader
from map_jx3_presets import original_root_strings

def abc(op,a,b,c):return op | a<<6 | c<<14 | b<<23
def abx(op,a,bx):return op | a<<6 | bx<<14

class NamedRootTextTests(unittest.TestCase):
    def source(self,code,constants):
        import struct
        def u32(value):return struct.pack('<I',value)
        data=b'\x1bLua\x51\x00\x01\x04\x04\x04\x08\x00'+u32(0)*3+bytes([0,0,2,8])
        data+=u32(len(code))+b''.join(u32(value) for value in code)+u32(len(constants))
        for value in constants:
            raw=value.encode('gb18030')+b'\0';data+=bytes([4])+u32(len(raw))+raw
        return data+u32(0)*4
    def read(self,code,constants,allow=True):
        import tempfile
        with tempfile.TemporaryDirectory() as temporary:
            path=Path(temporary)/'literal.lua';path.write_bytes(self.source(code,constants))
            return original_root_strings(path,{'tActivation'},string_encoding='gb18030',allow_named_keys=allow)
    def fixture(self):
        constants=['tActivation','MESSAGE','原确认','COLOR_COMPARE','小于等于','等于','g_tStrings']
        code=[abc(10,0,0,1),abx(1,1,0),abc(10,2,0,2),abx(1,3,1),abx(1,4,2),abc(9,2,3,4),
              abx(1,3,3),abc(10,4,2,0),abx(1,5,4),abx(1,6,5),abc(34,4,2,1),abc(9,2,3,4),
              abc(9,0,1,2),abx(7,0,6),abc(30,0,1,0)]
        return code,constants
    def test_named_root_table_and_nested_literal_array_require_explicit_opt_in(self):
        code,constants=self.fixture();result=self.read(code,constants)
        self.assertEqual({'MESSAGE':'原确认','COLOR_COMPARE':{1:'小于等于',2:'等于'}},result['fields']['tActivation'])
        with self.assertRaises(ValueError):self.read(code,constants,False)
    def test_calls_and_wrong_array_registers_or_counts_never_become_literal_text(self):
        code,constants=self.fixture()
        for index,instruction in [(8,abc(28,5,1,2)),(9,abx(1,7,5)),(10,abc(34,4,3,1))]:
            changed=code.copy();changed[index]=instruction
            with self.assertRaises(ValueError):self.read(changed,constants)
    def test_duplicate_or_unsafe_named_keys_are_rejected(self):
        code,constants=self.fixture()
        for key in ['MESSAGE','bad/key']:
            changed=constants.copy();changed[3]=key
            with self.assertRaises(ValueError):self.read(code,changed)

class LiteralDeclarationTests(unittest.TestCase):
    def test_known_gbk_literals_do_not_use_the_utf8_heuristic(self):
        import struct
        # The original GBK bytes for 十 also form valid UTF-8 for the unrelated ʮ.
        data=b'\x1bLua\x51\x00\x01\x04\x04\x04\x08\x00'+struct.pack('<I',3)+b'\xca\xae\0'
        self.assertEqual('十',Reader(data,string_encoding='gb18030').string())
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
