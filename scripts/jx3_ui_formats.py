"""Read original INI and verified UITex v1/v2 metadata without executing scripts."""
import configparser
import struct
from pathlib import Path


def read_layout(path):
    parser = configparser.ConfigParser(interpolation=None, strict=False)
    parser.optionxform = str
    data = Path(path).read_bytes()
    try:
        text = data.decode('utf-8-sig')
    except UnicodeError:
        text = data.decode('gb18030')
    parser.read_string(text.replace('\r\r\n', '\n'))
    return {name: dict(parser[name]) for name in parser.sections()}


def read_uitex(path):
    data = Path(path).read_bytes()
    if len(data) < 88 or data[:4] not in (b'UI\x01\x00', b'UI\x02\x00'):
        raise ValueError('Unknown original UITex version')
    version = data[2]
    width, height, frame_count, group_count, source_marker = struct.unpack_from('<5I', data, 4)
    if not 1 <= width <= 8192 or not 1 <= height <= 8192 or not 0 < frame_count <= 4096 or group_count > 4096:
        raise ValueError('Atlas dimensions or counts are invalid')
    group_offset = (88 if version == 1 else 92) + 20 * frame_count
    if group_offset > len(data):
        raise ValueError('Truncated frame table')
    texture = data[24:88].split(b'\0', 1)[0].decode('gb18030')
    if not texture or '/' in texture or '\\' in texture or ':' in texture or '..' in texture:
        raise ValueError('Atlas image must be a sibling file')
    frames = []
    for index in range(frame_count):
        image, x, y, w, h = struct.unpack_from('<5I', data, 88 + index * 20)
        if image != 0 or x + w > width or y + h > height:
            raise ValueError('Frame leaves the original atlas')
        frames.append([x, y, w, h])
    offset = group_offset
    groups = []
    for index in range(group_count):
        if offset + 4 > len(data):
            raise ValueError('Truncated animation group')
        count = struct.unpack_from('<I', data, offset)[0]
        offset += 4
        if count > 4096 or offset + count * 8 > len(data):
            raise ValueError('Truncated animation frames')
        group = []
        for frame, duration in struct.iter_unpack('<2I', data[offset:offset + count * 8]):
            if frame >= len(frames) or duration == 0:
                raise ValueError('Invalid group frame or duration')
            group.append({'frame': frame, 'duration': duration})
        groups.append(group)
        offset += count * 8
    if offset != len(data):
        raise ValueError('Unknown trailing atlas metadata')
    return {'width': width, 'height': height, 'texture': texture,
            'frames': frames, 'animationGroups': groups, 'sourceMarker': source_marker,
            'version': version}


def state_frame(atlas, group):
    if group < 0 or group >= len(atlas['animationGroups']):
        raise ValueError('Unknown original control state')
    frames = atlas['animationGroups'][group]
    if len(frames) != 1:
        raise ValueError('Animated control must preserve its full timeline')
    return frames[0]['frame']
