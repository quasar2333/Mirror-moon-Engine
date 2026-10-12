"""Inspect verified original PAR containers, without executing their contents.

The section table was established by checking all five original target PSS
files in the 1.5.0.9976 snapshot. Numeric section kinds are kept uninterpreted;
this reader does not claim to emulate particle animation or native materials.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import struct


def inspect(path):
    data = Path(path).read_bytes()
    if not 16 <= len(data) <= 32 * 1024 * 1024 or data[:4] != b'PAR\0':
        raise ValueError('原PSS容器标识或大小无效')
    version, primary_size, count = struct.unpack('<3I', data[4:16])
    if version not in (0x10001, 0x10032) or not 1 <= count <= 256:
        raise ValueError('未核实的原PSS版本或分段数量')
    header_size = 16 + count * 12
    if not header_size <= primary_size <= len(data):
        raise ValueError('原PSS分段表不完整')
    sections, cursor = [], header_size
    for i in range(count):
        kind, offset, size = struct.unpack('<3I', data[16+i*12:28+i*12])
        if kind not in (0, 1, 2) or offset != cursor or not 1 <= size <= primary_size - offset:
            raise ValueError('原PSS分段越界、重叠或出现未核实类型')
        sections.append({'kind':kind, 'offset':offset, 'bytes':size})
        cursor = offset + size
    if cursor != primary_size:
        raise ValueError('原PSS主体长度与分段表不一致')
    references = []
    needle = rb'data[\\/][^\x00-\x1f]{1,250}?\.(?:tga|dds|mesh|jsondef|pss)'
    for match in re.finditer(needle, data[:primary_size], re.I):
        value = match.group().decode('gb18030').replace('\\', '/')
        if '..' in value.split('/') or ':' in value:
            raise ValueError('原PSS资源引用越出目录')
        references.append({'offset':match.start(), 'source':value})
    return {'sha256':hashlib.sha256(data).hexdigest(), 'bytes':len(data), 'version':version,
            'primaryBytes':primary_size, 'unparsedTailBytes':len(data)-primary_size,
            'sections':sections, 'resourceReferences':references,
            'animationImplemented':False, 'nativeMaterialImplemented':False}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    result = inspect(args.source)
    args.output.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8',newline='\n')
    print(f"原PSS分段{len(result['sections'])}，资源引用{len(result['resourceReferences'])}；动画与材质仍待适配。")
