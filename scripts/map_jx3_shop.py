"""Original normal-shop item states; only data/atlas records, never Lua execution."""
from jx3_ui_formats import read_uitex


def shop_states(source, files, mapping):
    atlas_path = files['ui/image/uicommon/horsepanel.uitex']
    atlas = read_uitex(atlas_path)
    logical = (atlas_path.relative_to(source).parent / atlas['texture']).as_posix()
    texture = files.get(logical.casefold())
    if texture is None:
        from pathlib import Path
        texture = files[str(Path(logical).with_suffix('.dds')).casefold()]
    for state, frame in [('normal',37), ('hover',4), ('selected',2)]:
        mapping['sprites']['shop/item_' + state] = {
            'source': texture.relative_to(source).as_posix(), 'rect': atlas['frames'][frame],
            'originalAtlas': atlas_path.relative_to(source).as_posix(), 'originalFrame': frame,
            'originalRole': 'ShopViewBase.GetBgFrame normal-shop ' + state}
    mapping['layouts'].append(atlas_path.relative_to(source).as_posix())
