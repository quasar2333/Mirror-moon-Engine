"""Read WorldMark's literal utility-skill identities without executing original Lua."""
from pathlib import Path
import hashlib
from analyze_jx3_lua51 import Reader


def original_skills(path):
    raw = Path(path).read_bytes()
    reader = Reader(raw)
    reader.function()
    code, constants = reader.bytecode[0]
    if reader.offset != len(raw) or len(code) < 18 or code[5] & 63 != 10:
        raise ValueError('Unexpected WorldMark root layout')
    marks = {}
    for pc in range(6, 16):
        instruction = code[pc]
        a, b, c = (instruction >> 6) & 255, (instruction >> 23) & 511, (instruction >> 14) & 511
        if instruction & 63 != 9 or a != 1 or not b & 256 or not c & 256:
            raise ValueError('WorldMark skill table is not literal')
        key, value = constants[b & 255], constants[c & 255]
        if type(key) is not float or type(value) is not float or key != int(key) or value != int(value):
            raise ValueError('WorldMark skill identity is not an integer')
        marks[int(key)] = int(value)
    if sorted(marks) != list(range(1, 11)):
        raise ValueError('Missing original world mark skill')
    extra = []
    for pc, register in [(16, 2), (17, 3)]:
        instruction = code[pc]
        if instruction & 63 != 1 or (instruction >> 6) & 255 != register:
            raise ValueError('Unexpected clear/gather literal')
        value = constants[instruction >> 14]
        if type(value) is not float or value != int(value):
            raise ValueError('Invalid clear/gather identity')
        extra.append(int(value))
    return {'source': 'ui/Config/Default/WorldMark.lua', 'sha256': hashlib.sha256(raw).hexdigest(),
            'luaExecuted': False, 'instructionRange': [5, 17], 'marks': marks,
            'clearSkill': extra[0], 'gatherSkill': extra[1]}
