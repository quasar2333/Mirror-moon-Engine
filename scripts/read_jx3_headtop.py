"""Read literal head-top tables and closure identities without running Lua code."""
from pathlib import Path
from analyze_jx3_lua51 import Reader


def literal_tables(path, keys):
    reader = Reader(Path(path).read_bytes())
    reader.function()
    children = [i for i, f in enumerate(reader.prototypes) if f['depth'] == 1]
    code, constants = reader.bytecode[0]
    unknown = object()
    registers, globals = {}, {}
    class Node(dict):
        def __init__(self, literal):
            super().__init__()
            self.literal = literal
    nodes = []
    def node(literal=False):
        value = Node(literal)
        nodes.append(value)
        return value
    def rk(value):
        return constants[value & 255] if value & 256 else registers.get(value, unknown)
    pc = 0
    while pc < len(code):
        word = code[pc]
        op, a, b, c, bx = word & 63, word >> 6 & 255, word >> 23 & 511, word >> 14 & 511, word >> 14
        if op == 0:
            registers[a] = registers.get(b, unknown)
        elif op == 1:
            registers[a] = constants[bx]
        elif op == 2:
            registers[a] = bool(b)
            if c:
                pc += 1
        elif op == 3:
            for target in range(a, b + 1):
                registers[target] = None
        elif op == 5:
            if constants[bx] not in globals:
                globals[constants[bx]] = node()
            registers[a] = globals[constants[bx]]
        elif op == 6:
            parent, key = registers.get(b), rk(c)
            registers[a] = parent.get(key, node()) if isinstance(parent, dict) else node()
        elif op == 7:
            globals[constants[bx]] = registers.get(a, unknown)
        elif op == 9:
            parent, key, value = registers.get(a), rk(b), rk(c)
            if isinstance(parent, dict) and key is not unknown and value is not unknown:
                parent[key] = value
        elif op == 10:
            registers[a] = node(True)
        elif op == 28:
            # Call results are opaque. No function or expression is executed.
            for target in range(a, a + max(1, c - 1)):
                registers[target] = node()
        elif op == 34:
            if b == 0 or c == 0:
                raise ValueError('Nonliteral head-top array constructor')
            parent = registers.get(a)
            if isinstance(parent, dict):
                for index in range(1, b + 1):
                    value = registers.get(a + index, unknown)
                    if value is not unknown:
                        parent[(c - 1) * 50 + index] = value
        elif op == 36:
            index = children[bx]
            registers[a] = {'function': index, 'line': reader.prototypes[index]['firstLine']}
            pc += reader.prototypes[index]['upvalues']
        elif op in (22, 31, 32, 33):
            raise ValueError('Control flow in literal head-top constructor')
        elif op not in (30, 35):
            registers[a] = unknown
        pc += 1
    candidates = [n for n in nodes if all(key in n for key in keys)]
    if len(candidates) != 1:
        raise ValueError('Ambiguous head-top namespace declaration')
    result = {key: candidates[0][key] for key in keys}
    if any(not isinstance(value, Node) or not value.literal for value in result.values()):
        raise ValueError('Missing original head-top literal table')
    return result


def tables(path):
    return literal_tables(path, ['checks', 'scrolls', 'shadows', 'presets'])
