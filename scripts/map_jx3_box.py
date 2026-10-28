"""Read original rectangular Box states, without executing original UI code."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
from jx3_ui_formats import read_uitex


def box_state_artwork(source):
    source = Path(source).resolve()
    relative = 'UI/Config/jx3_box.xml'
    raw = (source / relative).read_bytes()
    if len(raw) > 65536 or b'<!DOCTYPE' in raw.upper() or b'<!ENTITY' in raw.upper():
        raise ValueError('Unsupported original Box configuration')
    # The original file contains two sibling roots, including the original spelling CicleBox.
    root = ET.fromstring('<KGUI>' + raw.decode('utf-8-sig') + '</KGUI>')
    boxes = root.findall('box')
    if len(boxes) != 1:
        raise ValueError('Original rectangular Box configuration is ambiguous')
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    sprites, animations, states, layouts = {}, {}, {}, {relative}
    for state in ('InUse', 'Disable', 'MouseOver', 'NoObjectMouseOver', 'Pressed'):
        rows = boxes[0].findall(state)
        if len(rows) != 1 or len(rows[0]) != 1 or rows[0][0].tag != 'Info':
            raise ValueError('Original Box state is missing or ambiguous: ' + state)
        row = rows[0][0].attrib
        atlas_path = files[row['image'].replace('\\', '/').casefold()]
        atlas = read_uitex(atlas_path)
        texture = atlas_path.parent / atlas['texture']
        texture_path = files.get(texture.relative_to(source).as_posix().casefold())
        if texture_path is None:
            texture_path = files[texture.with_suffix('.dds').relative_to(source).as_posix().casefold()]
        frame = int(row['frame'])
        if row['animation'] not in ('true', 'false'):
            raise ValueError('Unknown original Box animation flag')
        animated = row['animation'] == 'true'
        key = 'box/' + re.sub(r'(?<!^)(?=[A-Z])', '_', state).lower()
        frames = atlas['animationGroups'][frame] if animated else [{'frame': frame, 'duration': 0}]
        if not frames:
            raise ValueError('Original Box animation is empty')
        timeline = []
        for index, member in enumerate(frames):
            name = key + '_frame' + str(index) if animated else key
            sprites[name] = {'source': texture_path.relative_to(source).as_posix(),
                             'rect': atlas['frames'][member['frame']],
                             'originalAtlas': atlas_path.relative_to(source).as_posix(),
                             'originalFrame': member['frame'], 'originalBoxState': state,
                             'originalStateConfiguration': relative}
            if animated:
                sprites[name].update(originalGroup=frame, originalGroupMember=index)
                timeline.append({'sprite': name, 'durationMillis': member['duration']})
        if animated:
            animations[key] = {'frames': timeline}
        states[key] = {'source': relative, 'kind': 'box', 'state': state,
                       'atlas': atlas_path.relative_to(source).as_posix(), 'frame': frame,
                       'animated': animated, 'durationMillis': sum(member['duration'] for member in frames)}
        layouts.add(atlas_path.relative_to(source).as_posix())
    return {'sprites': sprites, 'animations': animations, 'boxStateSources': states, 'layouts': sorted(layouts)}
