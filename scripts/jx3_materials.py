"""Read original PSS material instances against their original jsondef declarations.

The observed header variants place named records at bytes 316 and 336.
Only verified Texture/Float/Float2/Color arrays are decoded; Float3/Float4
arrays, render-state numeric meanings, animation suffixes and shaders are not
claimed. No original scripts or native shader code are executed.
"""
import argparse
import hashlib
import json
import math
from pathlib import Path
import struct

from analyze_jx3_pss import inspect

WIDTHS = {'Texture': 260, 'Float': 4, 'Float2': 8, 'Color': 16}
HEADER_BYTES = {2: 316, 3: 336}
MAX_CONSTANT_BYTES = 4096


def source_string(data):
    if len(data) != 260 or b'\0' not in data:
        raise ValueError('原材质字符串边界或结束标记无效')
    return data.split(b'\0', 1)[0].decode('gb18030')


def safe_source(value):
    value = value.replace('\\', '/')
    if not value or value.startswith('/') or ':' in value or '..' in value.split('/'):
        raise ValueError('原材质引用越出资源目录')
    return value


def finite_values(value, width):
    items = value if isinstance(value, list) else [value]
    if len(items) != width // 4 or any(isinstance(v, bool) or not isinstance(v, (int, float))
                                    or not math.isfinite(v) for v in items):
        raise ValueError('原材质浮点参数形状或数值无效')
    try:
        raw = struct.pack('<' + 'f' * len(items), *items)
    except (OverflowError, struct.error) as error:
        raise ValueError('原材质浮点参数超过float32范围') from error
    if not all(math.isfinite(v) for v in struct.unpack('<' + 'f' * len(items), raw)):
        raise ValueError('原材质参数转换后不是有限float32')
    return raw


def declarations(definition):
    params = definition.get('Param')
    if not isinstance(params, list) or not 1 <= len(params) <= 256:
        raise ValueError('原材质参数定义数量无效')
    result, occupied = {}, set()
    highest, missing_offsets = 0, False
    for param in params:
        name, kind = param.get('Name'), param.get('Type')
        if not isinstance(name, str) or not name or name in result or kind not in WIDTHS:
            raise ValueError('未支持、重复或无名的原材质参数定义')
        if not isinstance(param.get('RegisterName'), str) or not param['RegisterName']:
            raise ValueError('原材质寄存器名称无效')
        if kind == 'Texture':
            if not isinstance(param.get('Value'), str):
                raise ValueError('原默认纹理引用无效')
            safe_source(param['Value'])
        else:
            offset = param.get('Offset')
            width = WIDTHS[kind]
            finite_values(param.get('Value'), width)
            if offset is None:
                # Older original definitions expose named registers without
                # buffer offsets. Preserve names/values, never invent offsets.
                missing_offsets = True
                result[name] = param
                continue
            if type(offset) is not int or offset < 0 or offset % 4 or offset + width > MAX_CONSTANT_BYTES:
                raise ValueError('原常量参数位置越界或未对齐')
            if occupied.intersection(range(offset, offset + width)):
                raise ValueError('原常量参数定义互相重叠')
            occupied.update(range(offset, offset + width))
            highest = max(highest, offset + width)
        result[name] = param
    declared = definition.get('MaterialLocalParams Cbuffer Size', highest)
    if type(declared) is not int or not highest <= declared <= MAX_CONSTANT_BYTES:
        raise ValueError('原声明常量区长度小于参数定义或超过上限')
    return result, None if missing_offsets else declared


def parse_instance(block, definition_loader):
    if not isinstance(block, bytes) or len(block) < 468 or len(block) > 4 * 1024 * 1024:
        raise ValueError('原材质段长度无效')
    first, declared_minus_120, reserved = struct.unpack_from('<3I', block)
    variant = struct.unpack_from('<I', block, 272)[0]
    if first != 12 or reserved != 0 or variant not in HEADER_BYTES:
        raise ValueError('未核实的原材质头部结构')
    start = HEADER_BYTES[variant]
    if len(block) < start + 152:
        raise ValueError('原材质参数头部被截断')
    meta = struct.unpack_from('<11I', block, 272)
    if meta[4] or meta[5] or any(count > 64 for count in meta[1:7]):
        raise ValueError('尚未核实的Float3/Float4数组或过大的原材质记录数量')
    static_end = declared_minus_120 + 120
    if not start + 152 <= static_end <= len(block):
        raise ValueError('原声明材质边界越界')
    path = safe_source(source_string(block[12:272]))
    definition_bytes = definition_loader(path)
    if not isinstance(definition_bytes, bytes) or not 1 <= len(definition_bytes) <= 2 * 1024 * 1024:
        raise ValueError('原材质定义长度无效')
    definition = json.loads(definition_bytes.decode('gb18030'))
    params, constant_size = declarations(definition)
    cursor, overrides, seen = start, [], set()
    for kind, count in (('Texture', meta[1]), ('Float', meta[2]), ('Float2', meta[3]), ('Color', meta[6])):
        for _ in range(count):
            width = WIDTHS[kind]
            if cursor + 260 + width > static_end - 152:
                raise ValueError('原参数记录越出材质边界')
            record_start = cursor
            name = source_string(block[cursor:cursor + 260])
            cursor += 260
            raw = block[cursor:cursor + width]
            cursor += width
            if name in seen or name not in params or params[name]['Type'] != kind:
                raise ValueError('原参数名/类型与原jsondef声明不一致或重复')
            seen.add(name)
            if kind == 'Texture':
                value = safe_source(source_string(raw))
            else:
                value = list(struct.unpack('<' + 'f' * (width // 4), raw))
                if not all(math.isfinite(v) for v in value):
                    raise ValueError('原参数记录不是有限float32')
            overrides.append({'name': name, 'type': kind, 'value': value, 'offset': record_start,
                              'rawFloatHex': None if kind == 'Texture' else raw.hex()})
    if cursor != static_end - 152:
        raise ValueError('原记录长度与声明材质长度不一致')
    constant_buffer = bytearray(constant_size) if constant_size is not None else None
    textures, effective, overrides_by_name = {}, [], {v['name']: v for v in overrides}
    for name, param in params.items():
        replacement = overrides_by_name.get(name)
        if param['Type'] == 'Texture':
            textures[name] = replacement['value'] if replacement else safe_source(param['Value'])
            value, raw = textures[name], None
        else:
            raw = bytes.fromhex(replacement['rawFloatHex']) if replacement else finite_values(param['Value'], WIDTHS[param['Type']])
            value = list(struct.unpack('<' + 'f' * (len(raw) // 4), raw))
            if constant_buffer is not None:
                offset = param['Offset']
                constant_buffer[offset:offset + len(raw)] = raw
        effective.append({'name': name, 'type': param['Type'], 'register': param['RegisterName'],
                          'value': value, 'sourceOffset': param.get('Offset'),
                          'rawFloatHex': None if raw is None else raw.hex(), 'overridden': replacement is not None})
    render_state = block[cursor:static_end]
    extra = block[static_end:]
    return {'headerVariant': variant, 'recordStart': start, 'metadataDwords': list(meta),
            'extraHeaderDwords': list(struct.unpack_from('<5I', block, 316)) if variant == 3 else [],
            'sourceMaterial': path, 'definitionSHA256': hashlib.sha256(definition_bytes).hexdigest(),
            'sourceSectionSHA256': hashlib.sha256(block).hexdigest(), 'overrides': overrides,
            'textures': textures, 'effectiveParameters': effective, 'originalConstantBytes': constant_size,
            'constantBufferOffsetsVerified': constant_buffer is not None,
            'originalConstantBufferHex': constant_buffer.hex() if constant_buffer is not None else None,
            'sourceShader': safe_source(definition['Info']['Shader']), 'staticBytes': static_end,
            'uninterpretedRenderStateBytes': len(render_state),
            'renderStateSHA256': hashlib.sha256(render_state).hexdigest(),
            'uninterpretedSuffixBytes': len(extra), 'suffixSHA256': hashlib.sha256(extra).hexdigest(),
            'shaderImplemented': False, 'animationImplemented': False}


def inspect_materials(pss, resources):
    pss, resources = Path(pss), Path(resources).resolve()
    data, result = pss.read_bytes(), []
    def load(name):
        path = (resources / name).resolve()
        if not path.is_relative_to(resources):
            raise ValueError('原材质定义越出目录')
        return path.read_bytes()
    for index, section in enumerate(inspect(pss)['sections']):
        if section['kind'] != 1:
            continue
        item = parse_instance(data[section['offset']:section['offset'] + section['bytes']], load)
        item['sectionIndex'] = index
        result.append(item)
    return result


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--resources', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    report = {'source': str(args.source), 'materials': inspect_materials(args.source, args.resources),
              'fullEffectImplemented': False}
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8', newline='\n')
    print('原材质参数读取', len(report['materials']), '段；shader、动画和完整特效尚未实现。')
