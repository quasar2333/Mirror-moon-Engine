"""Resolve original backpack frames and button state groups from its actual INI."""
import argparse
import hashlib
import json
from pathlib import Path
from jx3_ui_formats import read_layout, read_uitex, state_frame


def mapping(root, relative, version, prefix='backpack'):
    root = Path(root).resolve()
    files = {p.relative_to(root).as_posix().lower(): p for p in root.rglob('*') if p.is_file()}
    source = files[relative.replace('\\', '/').lower()]
    layout = read_layout(source)
    sprites, layouts, unresolved = {}, {source.relative_to(root).as_posix()}, []
    atlases = {}
    for name, item in layout.items():
        image = item.get('Image', '').replace('\\', '/')
        if not image:
            continue
        try:
            atlas_path = files[image.lower()]
            atlas = atlases.setdefault(image.lower(), read_uitex(atlas_path))
            texture = (atlas_path.relative_to(root).parent / atlas['texture']).as_posix()
            # The current client keeps some logical .Tga references while its
            # original pixels are stored as a same-name DDS in PakV4.
            texture_path = files.get(texture.lower())
            if texture_path is None:
                alternate = str(Path(texture).with_suffix('.dds')).replace('\\', '/')
                texture_path = files[alternate.lower()]
            layouts.add(atlas_path.relative_to(root).as_posix())
            frames = {'': int(item.get('Frame', '-1'))}
            if item.get('._WndType') == 'WndButton':
                for field, state in [('NormalGroup', 'normal'), ('MouseOverGroup', 'hover'), ('MouseDownGroup', 'pressed'), ('DisableGroup', 'disabled')]:
                    if field in item and int(item[field]) >= 0:
                        frames['_' + state] = state_frame(atlas, int(item[field]))
            if item.get('._WndType') == 'WndCheckBox':
                for field, state in [('UnCheckAndEnable', 'normal'), ('UnCheckedAndEnableWhenMouseOver', 'hover'),
                                     ('CheckAndEnable', 'checked'), ('CheckedAndEnableWhenMouseOver', 'checked_hover'),
                                     ('UnCheckAndDisable', 'disabled')]:
                    if field in item and int(item[field]) >= 0:
                        frames['_' + state] = state_frame(atlas, int(item[field]))
            for state, index in frames.items():
                if index < 0:
                    continue
                if index >= len(atlas['frames']):
                    raise ValueError('Unknown original frame')
                if atlas['frames'][index][2] == 0 or atlas['frames'][index][3] == 0:
                    continue  # Original placeholder frame, intentionally invisible.
                key = prefix + '/' + name.lower() + state
                sprites[key] = {'source': texture_path.relative_to(root).as_posix(),
                                'rect': atlas['frames'][index], 'originalAtlas': image,
                                'originalFrame': index, 'originalSection': name,
                                'originalLogicalTexture': texture}
        except (KeyError, ValueError) as error:
            unresolved.append({'section': name, 'resource': image, 'reason': str(error)})
    # The original INI is carried byte-for-byte and parsed by the client adapter.
    return {'clientVersion': version, 'sprites': sprites, 'layouts': sorted(layouts),
            'backpackLayoutSource': source.relative_to(root).as_posix(),
            'layoutSha256': hashlib.sha256(source.read_bytes()).hexdigest(),
            'unresolvedOptionalReferences': unresolved}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--layout', default='ui/config/default/bigbagpanel.ini')
    parser.add_argument('--version', required=True)
    parser.add_argument('--prefix', default='backpack', help='原窗口在资源清单中的名称')
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    result = mapping(args.source, args.layout, args.version, args.prefix)
    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps({'sprites': len(result['sprites']), 'originalLayouts': len(result['layouts']),
                      'unresolved': result['unresolvedOptionalReferences']}, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
