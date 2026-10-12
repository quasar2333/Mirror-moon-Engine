"""Read CRN-compressed original DDS files without changing their BC1/BC3 blocks.

Container/CRC reference: BinomialLLC/crunch inc/crn_decomp.h (public domain).
Native transcoder: texture2ddecoder 1.0.6, offline import dependency only.
This module does not run game scripts or modify the source client.
"""
import io
import struct
from PIL import Image


def crc16(data):
    crc = 0xffff
    for value in data:
        q = value ^ (crc >> 8)
        r = (q >> 4) ^ q
        crc = ((crc << 8) ^ r ^ (r << 5) ^ (r << 12)) & 0xffff
    return (~crc) & 0xffff


def metadata(raw):
    if len(raw) < 74 or len(raw) > 32 * 1024 * 1024 or raw[:2] != b'Hx':
        raise ValueError('原CRN纹理头无效或文件过大')
    header_size, header_crc = struct.unpack('>HH', raw[2:6])
    data_size = int.from_bytes(raw[6:10], 'big')
    data_crc, width, height = struct.unpack('>HHH', raw[10:16])
    levels, faces, encoding = raw[16:19]
    flags = int.from_bytes(raw[19:21], 'big')
    if data_size != len(raw) or header_size != 70 + 4 * levels or header_size > data_size:
        raise ValueError('原CRN纹理长度或mipmap表不完整')
    if not 1 <= width <= 8192 or not 1 <= height <= 8192 or width * height > 16 * 1024 * 1024:
        raise ValueError('原CRN纹理尺寸不支持')
    if not 1 <= levels <= max(width, height).bit_length() or faces != 1 or encoding not in (0, 2) or flags != 0:
        raise ValueError('仅支持完整单面原BC1/BC3纹理')
    if crc16(raw[6:header_size]) != header_crc or crc16(raw[header_size:]) != data_crc:
        raise ValueError('原CRN纹理校验失败，拒绝导入损坏资源')
    offsets = [int.from_bytes(raw[70+i*4:74+i*4], 'big') for i in range(levels)]
    if offsets != sorted(set(offsets)) or not all(header_size <= value < data_size for value in offsets):
        raise ValueError('原CRN mipmap偏移无效')
    # Four endpoint/selector palettes and the Huffman table must remain within
    # the original file before invoking the native transcoder.
    ranges = [(int.from_bytes(raw[p:p+3], 'big'), int.from_bytes(raw[p+3:p+6], 'big')) for p in (33, 41, 49, 57)]
    ranges.append((int.from_bytes(raw[67:70], 'big'), int.from_bytes(raw[65:67], 'big')))
    if any(size and (offset < header_size or offset + size > offsets[0]) for offset, size in ranges):
        raise ValueError('原CRN压缩表越界')
    return width, height, encoding


def decode(raw):
    width, height, encoding = metadata(raw)
    try:
        import texture2ddecoder
    except ImportError as failure:
        raise ValueError('导入CRN原资源需要工具依赖 texture2ddecoder==1.0.6；游戏运行无需该依赖') from failure
    if texture2ddecoder.__version__ != '1.0.6':
        raise ValueError('原CRN导入工具依赖版本不符：需要1.0.6')
    blocks = texture2ddecoder.unpack_crunch(raw)
    block_size, fourcc = (8, b'DXT1') if encoding == 0 else (16, b'DXT5')
    expected = ((width + 3) // 4) * ((height + 3) // 4) * block_size
    if len(blocks) != expected:
        raise ValueError('原CRN最高精度图层解码不完整')
    # Standard DDS wrapper; source DXT blocks are neither recompressed nor
    # resized. Compare two independent pixel decoders before creating the PNG.
    header = struct.pack('<7I', 124, 0x81007, height, width, expected, 0, 1)
    header += bytes(44) + struct.pack('<2I', 32, 4) + fourcc + bytes(20)
    header += struct.pack('<5I', 0x1000, 0, 0, 0, 0)
    with Image.open(io.BytesIO(b'DDS ' + header + blocks)) as source:
        rgba = source.convert('RGBA')
    decoder = texture2ddecoder.decode_bc1 if encoding == 0 else texture2ddecoder.decode_bc3
    alternative = Image.frombytes('RGBA', (width, height), decoder(blocks, width, height), 'raw', 'BGRA')
    if alternative.tobytes() != rgba.tobytes():
        raise ValueError('原CRN像素解码结果不一致，拒绝改变原图')
    return rgba
