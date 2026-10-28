"""Inspect Lua 5.1 bytecode structure and API dependencies, without executing it.

Format references: https://www.lua.org/source/5.1/lundump.c.html
                  https://www.lua.org/source/5.1/lopcodes.h.html
This is an independent metadata reader, not a Lua VM or source decompiler.
"""
import argparse
import hashlib
import json
from pathlib import Path
import struct


class Reader:
    def __init__(self, data, string_encoding=None):
        if len(data) > 4 * 1024 * 1024 or data[:12] != b'\x1bLua\x51\x00\x01\x04\x04\x04\x08\x00':
            raise ValueError('Only verified little-endian Lua 5.1 client chunks are supported')
        self.data, self.offset = data, 12
        self.string_encoding = string_encoding
        self.prototypes = []
        self.bytecode = []

    def take(self, count):
        if count < 0 or self.offset + count > len(self.data): raise ValueError('Truncated bytecode')
        data = self.data[self.offset:self.offset+count]
        self.offset += count
        return data

    def integer(self):
        value = struct.unpack('<I', self.take(4))[0]
        if value > 100000: raise ValueError('Bytecode count outside limit')
        return value

    def string(self):
        length = self.integer()
        if not length: return None
        raw = self.take(length)
        if raw[-1] != 0: raise ValueError('Invalid terminated string')
        raw = raw[:-1]
        if self.string_encoding is not None:
            return raw.decode(self.string_encoding)
        try: return raw.decode('utf-8')
        except UnicodeError: return raw.decode('gb18030', errors='replace')

    def function(self, depth=0, inherited=None):
        if depth > 64 or len(self.prototypes) > 4096: raise ValueError('Bytecode nesting outside limit')
        source = self.string() or inherited
        first, last = self.integer(), self.integer()
        upvalues, parameters, variadic, stack = self.take(4)
        count = self.integer()
        code = struct.unpack('<' + str(count) + 'I', self.take(count * 4))
        constants = []
        for _ in range(self.integer()):
            kind = self.take(1)[0]
            if kind == 0: value = None
            elif kind == 1: value = bool(self.take(1)[0])
            elif kind == 3: value = struct.unpack('<d', self.take(8))[0]
            elif kind == 4: value = self.string()
            else: raise ValueError('Unsupported Lua constant type')
            constants.append(value)
        reads, writes, methods = set(), set(), set()
        literals=[]
        for instruction in code:
            opcode = instruction & 63
            if opcode in (5, 7):
                index = instruction >> 14
                if index >= len(constants) or not isinstance(constants[index], str):
                    raise ValueError('Invalid global constant')
                (reads if opcode == 5 else writes).add(constants[index])
            if opcode == 11:
                index = (instruction >> 14) & 511
                if index & 256 and (index & 255) < len(constants):
                    value = constants[index & 255]
                    if isinstance(value, str): methods.add(value)
            if opcode == 9:  # SETTABLE with two literal RK operands, data only.
                b, c = (instruction >> 23) & 511, (instruction >> 14) & 511
                if b & 256 and c & 256 and (b & 255) < len(constants) and (c & 255) < len(constants):
                    key,value=constants[b & 255],constants[c & 255]
                    if isinstance(key,str):literals.append({'key':key,'value':value})
        prototype_index=len(self.prototypes)
        self.bytecode.append((code, constants))
        self.prototypes.append({'source':source, 'firstLine':first, 'lastLine':last, 'instructions':count,
                                'depth':depth, 'upvalues':upvalues, 'definition':None,
                                'globalReads':sorted(reads), 'globalWrites':sorted(writes), 'methodReferences':sorted(methods),
                                'stringConstants':[value for value in constants if isinstance(value,str)],
                                'numberConstants':[value for value in constants if type(value) is float],
                                'literalTableAssignments':literals,
                                'literalGlobalTables':literal_global_tables(code,constants)})
        children=[self.function(depth+1,source) for _ in range(self.integer())]
        # Identify only directly assigned closures. Upvalue-binding instructions follow CLOSURE;
        # no bytecode is executed and indirect/runtime function names remain unknown.
        for pc,instruction in enumerate(code):
            if instruction & 63 != 36: continue
            child_number=instruction >> 14
            if child_number>=len(children): raise ValueError('Invalid child prototype')
            child=self.prototypes[children[child_number]]
            assignment_pc=pc+1+child['upvalues']
            if assignment_pc>=len(code): continue
            assignment=code[assignment_pc]
            register=(instruction >> 6) & 255
            name=None
            if assignment & 63 == 7 and (assignment >> 6) & 255 == register:
                index=assignment >> 14
                if index<len(constants): name=constants[index]
            elif assignment & 63 == 9:
                b,c=(assignment >> 23) & 511,(assignment >> 14) & 511
                if c==register and b & 256 and (b & 255)<len(constants): name=constants[b & 255]
            if isinstance(name,str): child['definition']=name
        self.take(self.integer() * 4)  # line number metadata
        for _ in range(self.integer()):
            self.string(); self.integer(); self.integer()
        for _ in range(self.integer()): self.string()
        return prototype_index


def literal_global_tables(code,constants):
    """Recognize contiguous literal NEWTABLE/SETTABLE/SETGLOBAL declarations only.

    This is pattern inspection, not Lua execution or runtime data-flow evaluation.
    Calls, branches, register-derived values and duplicate writes are not inferred.
    """
    result={}
    writes={}
    for instruction in code:
        if instruction & 63 == 7:
            index=instruction>>14
            if index<len(constants):writes[constants[index]]=writes.get(constants[index],0)+1
    for pc,instruction in enumerate(code):
        if instruction & 63 != 10:continue
        register=(instruction>>6)&255
        cursor=pc+1
        values={}
        while cursor<len(code):
            current=code[cursor]
            if current & 63 != 9 or (current>>6)&255 != register:break
            b,c=(current>>23)&511,(current>>14)&511
            if not b&256 or not c&256 or (b&255)>=len(constants) or (c&255)>=len(constants):break
            key,value=constants[b&255],constants[c&255]
            if not isinstance(key,str) or key in values or not isinstance(value,(str,bool,float)):break
            values[key]=value
            cursor+=1
        if not values or cursor>=len(code):continue
        assignment=code[cursor]
        index=assignment>>14
        if assignment&63 != 7 or (assignment>>6)&255 != register or index>=len(constants):continue
        name=constants[index]
        if isinstance(name,str) and writes.get(name)==1:result[name]=values
    return result


def inspect(path):
    data = Path(path).read_bytes()
    reader = Reader(data)
    reader.function()
    if reader.offset != len(data): raise ValueError('Unknown trailing bytecode data')
    return {'file':str(path), 'sha256':hashlib.sha256(data).hexdigest(), 'bytes':len(data), 'executed':False,
            'prototypes':len(reader.prototypes), 'instructions':sum(p['instructions'] for p in reader.prototypes),
            'globalReads':sorted({s for p in reader.prototypes for s in p['globalReads']}),
            'globalWrites':sorted({s for p in reader.prototypes for s in p['globalWrites']}),
            'methodReferences':sorted({s for p in reader.prototypes for s in p['methodReferences']}),
            'fileReferences':sorted({s for p in reader.prototypes for s in p['stringConstants'] if s.lower().endswith(('.lua','.ini','.uitex','.ttf','.tga'))}),
            'functions':reader.prototypes}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('input', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    result = inspect(args.input)
    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps({k:v for k,v in result.items() if k != 'functions'}, ensure_ascii=False, indent=2))
