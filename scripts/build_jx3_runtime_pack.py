"""Build the current UI adapters from real client files, preserving missing-art evidence."""
import argparse
import hashlib
import json
from pathlib import Path
from import_jx3_ui import build_pack, png_bytes
from map_jx3_backpack import mapping as window_mapping
from map_jx3_fonts import font_schemes, font_colors
from jx3_ui_formats import read_uitex
from map_jx3_martial import martial_catalog, tiance_icons, talent_color_frames
from map_jx3_shop import shop_states
from map_jx3_character import character_attribute_states, character_score_states
from map_jx3_items import common_item_icons
from map_jx3_presets import original_preset_strings, original_character_strings, original_party_strings, original_item_menu_strings
from map_jx3_equipment import equipment_artwork
from map_jx3_refining import original_refining_strings
from map_jx3_stones import stone_artwork

WINDOWS = {
    'skills': 'NewSkillPanel',
    'chat_recent': 'ChatPanel/ChatPanel_Recent',
    'mainbar': 'MainBarPanel', 'settings': 'UISetting', 'option': 'OptionPanel',
    'resourcebar': 'TargetResourcebar', 'hotkeys': 'HotkeyPanel', 'custom_ui': 'UICustomModePanel',
    'exit': 'ExitPanel', 'sound': 'SoundSettingPanel', 'video': 'VideoSettingPanel',
    'chat_settings': 'ChatSettingPanel',
    'system_list': 'SystemMenu_List',
    'minimap': 'Minimap', 'middle_map': 'MiddleMap',
    'bank': 'BigBankPanel',
    'target_face': 'TargetFaceSet',
    'reader': 'CraftReaderPanel',
    'popup': 'PopupMenuPanel/PopupMenuPanel',
    'message_box': 'MessageBox/MessageBox',
    'exterior_view': 'ExteriorView',
    'casting': 'CastingPanel',
    'refine': 'RefinePanel',
    'fe_activation': 'FEActivationPanel',
    'small_bag': 'SmallBagPanel',
    'tip': 'TipPanel',
    'shop': 'NewShop',
    'shop_buy': 'ItemBuySure',
    'sell_bag': 'SellBag',
    'kungfu_popup': 'KungFuPanel',
    'action_bind': 'ActionBarBind',
}
SETTINGS = {'Image_Bg1', 'Image_Bg2', 'Image_Bg3', 'Image_Bg4', 'Image_Bg5', 'Image_Bg6',
            'Image_UIS_0_0_0', 'Btn_SpliteUIS_0', 'Btn_Default', 'Btn_Sure', 'Btn_Cancel',
            'Btn_Apply', 'Btn_Close', 'TN_BasicSetting_0', 'TN_ActionBar',
            'CheckBox_AL', 'CheckBox_A1', 'CheckBox_A2', 'CheckBox_A3', 'CheckBox_A4',
            'TN_ActionBar_0', 'TN_BasicSetting_0_0', 'TN_BasicSetting_0_0_0',
            'TN_BasicSetting_0_0_0_0', 'TN_BasicSetting_0_0_0_0_0'}
SETTINGS.update({'TN_Display','CheckBox_NB','CheckBox_DisTance','CheckBox_PlayerStr','CheckBox_GCD','CheckBox_PHPercent'})
SETTINGS.update({'CheckBox_Str', 'CheckBox_FaceEnemy', 'CheckBox_FaceNotEnemy', 'Image_Face'})
MISSING_WORLD = {
    'data/source/other/特效/贴图/qt_其他/x_选中角色位置提示3_1.dds',
    'data/source/other/特效/贴图/qt_其他/j_角色箭头01_60.dds',
    'data/source/other/特效/贴图/qt_其他/j_角色箭头02_30.dds',
    'data/source/other/特效/贴图/qt_其他/j_角色箭头02_90.dds',
}


def build_mapping(source, version, allow_missing_world_markers=False):
    source = Path(source).resolve()
    repository = Path(__file__).resolve().parent.parent
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    reference = json.loads((repository / 'handoff/jx3/resource-reference-manifest.json').read_text())
    missing, changed = [], []
    for item in reference['requiredFiles']:
        path = files.get(item['path'].casefold())
        if path is None:
            missing.append(item['path'])
        elif hashlib.sha256(path.read_bytes()).hexdigest() != item['sha256']:
            changed.append(item['path'])
    accepted = {path.casefold() for path in MISSING_WORLD} if allow_missing_world_markers else set()
    unsupported = [path for path in missing if path.casefold() not in accepted]
    if unsupported:
        raise FileNotFoundError('Missing original files: ' + ', '.join(unsupported))
    mapping = json.loads((repository / 'examples/acceptance/jx3-ui-9976-dev14.json').read_text())
    mapping.update(json.loads((repository / 'examples/acceptance/jx3-ui-9976-dev15-materials.json').read_text()))
    mapping.update(json.loads((repository / 'examples/acceptance/jx3-runtime-defaults.json').read_text()))
    skipped = []
    for name, sprite in list(mapping['sprites'].items()):
        if sprite['source'].casefold() in {path.casefold() for path in missing}:
            skipped.append(name)
            del mapping['sprites'][name]
    mapping['clientVersion'] = version
    equipment = equipment_artwork(source)
    mapping['sprites'].update(equipment['sprites'])
    mapping.setdefault('layouts', []).extend(equipment['layouts'])
    mapping['equipmentDataTables'] = equipment['sourceDataTables']
    mapping['equipmentAttributeTables'] = [{'path': path, 'bytes': (source/path).stat().st_size,
            'sha256': hashlib.sha256((source/path).read_bytes()).hexdigest()}
            for path in ['settings/item/Attrib.tab', 'UI/Scheme/Case/attribute.txt']]
    rating_source = source/'UI/Config/Default/CharInfoMore.lua'
    mapping['equipmentRatingSource'] = {'path': rating_source.relative_to(source).as_posix(), 'bytes': rating_source.stat().st_size,
            'sha256': hashlib.sha256(rating_source.read_bytes()).hexdigest()}
    mapping['equipmentMissingUiIds'] = equipment['missingUiIdentities']
    mapping['equipmentUnresolvedIcons'] = equipment['unresolvedIcons']
    stones = stone_artwork(source)
    mapping['sprites'].update(stones['sprites'])
    mapping['layouts'].extend(stones['layouts'])
    mapping['originalCharacterStrings'] = original_character_strings(source)
    mapping['originalPartyStrings'] = original_party_strings(source)
    mapping['originalItemMenuStrings'] = original_item_menu_strings(source)
    mapping['originalRefiningStrings'] = original_refining_strings(source)
    mapping['layouts'].append('UI/Scheme/Case/String.txt')
    optional = []
    for prefix, window in WINDOWS.items():
        ini = files['ui/config/default/' + window.casefold() + '.ini'].relative_to(source).as_posix()
        resolved = window_mapping(source, ini, version, prefix)
        sprites = resolved['sprites']
        if prefix == 'settings':
            sprites = {name: value for name, value in sprites.items() if value['originalSection'] in SETTINGS}
        if prefix == 'minimap':
            used = {'Image_Bg', 'Image_Coner', 'CheckBox_Switch', 'Btn_BigMap', 'Btn_ZoomIn', 'Btn_ZoomOut'}
            sprites = {name: value for name, value in sprites.items() if value['originalSection'] in used}
        if prefix == 'bank':
            used = {'Image_HBg', 'Image_Bg_Title', 'Image_TextureL', 'Image_TextureR',
                    'Image_HBg_Ornament', 'Image_Search', 'Image_SearchIcon', 'Image_Bg',
                    'Btn_Close', 'Btn_CU', 'Btn_Stack', 'Btn_Up', 'Btn_Down', 'Btn_ClearSearch'}
            used.update({'Image_Bg1', 'Image_BgBag', 'Image_Check1', 'CheckBox_Compact',
                         'CheckBox_FilterMain', 'CheckBox_FilterSub', 'Image_Line', 'Image_Line_1', 'Btn_Buy',
                         'Btn_Drag', 'Image_BgAll', 'Btn_Selector', 'Btn_ClearFilter', 'Image_ClearFilter'})
            used.update('Image_BagBox'+str(index) for index in range(1,7))
            sprites = {name: value for name, value in sprites.items() if value['originalSection'] in used}
        if prefix == 'tip':
            sprites = {name: value for name, value in sprites.items() if value['originalSection']=='Image_Bg'}
        mapping['sprites'].update(sprites)
        mapping['layouts'] = sorted(set(mapping['layouts']) | set(resolved['layouts']))
        mapping['layoutSources'][prefix] = ini
        optional.extend({'window': prefix, **item} for item in resolved['unresolvedOptionalReferences'])
    mapping['layouts'].append(files['ui/script/popupmenu.lua'].relative_to(source).as_posix())
    mapping['layouts'].append(files['ui/config/default/messagebox.lua'].relative_to(source).as_posix())
    for name in ['popupmenupanel','exteriorview','castingpanel','refinepanel','feactivationpanel','autoselectdiamond']:
        mapping['layouts'].append(files['ui/config/default/'+name+'.lua'].relative_to(source).as_posix())
    mapping['layouts'].extend(row['source'] for row in mapping['originalRefiningStrings']['captionTables'])
    mapping['layouts'].append('UI/Scheme/Case/DiamondCost.txt')
    for name in ['ui/config/default/kungfupanel.lua','ui/config/default/actionbarbind.lua']:
        mapping['layouts'].append(files[name].relative_to(source).as_posix())
    mapping['layouts'].append(files['ui/scheme/case/string_actionbarbind.txt'].relative_to(source).as_posix())
    mapping['layouts'].append(files['ui/string/string.lua'].relative_to(source).as_posix())
    mapping['originalPresetStrings'] = original_preset_strings(files['ui/string/string.lua'])
    mapping['layouts'].append(files['ui/script/tip.lua'].relative_to(source).as_posix())
    mapping['layouts'].append(files['ui/script/skill.lua'].relative_to(source).as_posix())
    mapping['layouts'].extend(files[path].relative_to(source).as_posix() for path in
                             ['ui/script/shopdatabase.lua', 'ui/script/shopviewbase.lua',
                              'ui/config/default/normalshop.lua', 'ui/config/default/shoppanel_main.lua',
                              'ui/config/default/itembuysure.lua'])
    mapping['layouts'].extend(files[path].relative_to(source).as_posix() for path in
                             ['ui/config/default/bigbankpanel.lua', 'settings/gameworldconstlist.ini'])
    # WndMinimap's source self frame includes both the arrow and its view cone.
    atlas_path = files['ui/image/minimap/minimap.uitex']
    atlas = read_uitex(atlas_path)
    texture = files[(atlas_path.relative_to(source).parent / atlas['texture']).as_posix().casefold()]
    def original_frame(name, index):
        mapping['sprites'][name] = {'source': texture.relative_to(source).as_posix(), 'rect': atlas['frames'][index],
                                    'originalAtlas': atlas_path.relative_to(source).as_posix(), 'originalFrame': index}
    original_frame('minimap/self', 0)
    original_frame('minimap/teammate', 24)
    original_frame('minimap/teammate_selected', 25)
    frames = []
    for index, frame in enumerate(atlas['animationGroups'][132]):
        key = 'minimap/ping_' + str(index)
        original_frame(key, frame['frame'])
        frames.append({'sprite': key, 'durationMillis': frame['duration']})
    mapping['animations'] = {'minimap/ping': {'frames': frames}}
    mapping['sprites']['minimap/mask'] = {'source': files['ui/image/uitimate/minimap/minimapsharp.tga'].relative_to(source).as_posix(), 'rect': [0, 0, 200, 200]}
    mask = files.get('data/source/other/特效/贴图/gx_光效/a_alpha08hd.dds')
    if mask is not None:
        mapping['sprites']['world/target_mask'] = {'source': mask.relative_to(source).as_posix(), 'rect': [0, 0, 64, 64]}
    for name, path in {
        'facing_alpha': 'gx_光效/a_alpha10.dds',
        'facing_orb': 'gx_光效/gq_光球04_1.dds',
        'facing_smoke': 'yw_烟雾/yw_j烟雾8.dds',
        'facing_pattern_60': 'qt_其他/j_角色箭头花纹_60.dds',
        'facing_pattern_30': 'qt_其他/j_角色箭头花纹_30.dds',
        'facing_pattern_90': 'qt_其他/j_角色箭头花纹_90.dds',
    }.items():
        original = files.get('data/source/other/特效/贴图/' + path)
        if original is not None:
            _, _, width, height, _ = png_bytes(original)
            mapping['sprites']['world/' + name] = {'source': original.relative_to(source).as_posix(), 'rect': [0, 0, width, height]}
    for angle, suffix in [(30, '_30°'), (60, ''), (90, '_90°')]:
        path = files['data/source/other/hd特效/其他/pss/j_角色箭头面向' + suffix.casefold() + '.pss']
        mapping['particleSources']['target/facing/' + str(angle)] = path.relative_to(source).as_posix()
        mapping['layouts'].append(path.relative_to(source).as_posix())
    mapping['fontSchemes'] = font_schemes(source)
    filters=files['ui/scheme/case/bigbagfiltersetting.txt'].relative_to(source).as_posix()
    mapping['layouts'].append(filters);mapping['backpackFiltersSource']=filters
    atlas_path=files['ui/image/uitimate/uicommon/bigbagpanel.uitex'];atlas=read_uitex(atlas_path)
    texture=files[(atlas_path.relative_to(source).parent/atlas['texture']).as_posix().casefold()]
    # Bag_SetSubFilterList always creates an icon, including the all-items row.
    # Read every category frame from the actual table rather than guessing icons.
    filter_frames={5,6}
    for row in (source/filters).read_text(encoding='gb18030').splitlines()[1:]:
        fields=row.split('\t')
        if len(fields)>=8:
            filter_frames.update(int(value) for value in fields[5:7] if value and int(value)>=0)
    for index in sorted(filter_frames):
        mapping['sprites']['backpack/filter_icon_'+str(index)]={'source':texture.relative_to(source).as_posix(),'rect':atlas['frames'][index],
                'originalAtlas':atlas_path.relative_to(source).as_posix(),'originalFrame':index}
    mapping['layouts'].append(atlas_path.relative_to(source).as_posix())
    for name,path in {'base':'system/pack/animalstuff43','small':'system/pack/bagNew01b','traveller':'system/pack/bagNew04a',
                      'silk':'system/drug/craftas_150','lantern':'quest/activity/chunjiehuodong11'}.items():
        atlas_path=files['ui/image/icon/'+path.casefold()+'.uitex']
        atlas=read_uitex(atlas_path)
        texture=files.get((atlas_path.relative_to(source).parent/atlas['texture']).as_posix().casefold())
        if texture is None:texture=files[(atlas_path.relative_to(source).parent/Path(atlas['texture']).with_suffix('.dds')).as_posix().casefold()]
        mapping['sprites']['backpack/bag_icon_'+name]={'source':texture.relative_to(source).as_posix(),'rect':atlas['frames'][0],
                'originalAtlas':atlas_path.relative_to(source).as_posix(),'originalFrame':0}
        mapping['layouts'].append(atlas_path.relative_to(source).as_posix())
    mapping['sprites']['bank/base_icon']={**mapping['sprites']['backpack/bag_icon_base'],
            'originalIconID':374,'originalRole':'BigBankPanel.UpdateBag SetObjectIcon(374); UI/Scheme/Case/icon.txt'}
    mapping['itemIcons']={'small_bag':'backpack/bag_icon_small','traveller_bag':'backpack/bag_icon_traveller',
            'silk_bag':'backpack/bag_icon_silk','soft_silk_bag':'backpack/bag_icon_silk','lantern_bag':'backpack/bag_icon_lantern'}
    atlas_path=files['ui/image/uitimate/uicommon/button.uitex'];atlas=read_uitex(atlas_path)
    texture=files[(atlas_path.relative_to(source).parent/atlas['texture']).as_posix().casefold()]
    for name,index in [('open',63),('closed',67)]:
        mapping['sprites']['backpack/bag_arrow_'+name]={'source':texture.relative_to(source).as_posix(),'rect':atlas['frames'][index],
                'originalAtlas':atlas_path.relative_to(source).as_posix(),'originalFrame':index}
    mapping['sprites']['action_bind/image_shortcuts2_hover']={'source':texture.relative_to(source).as_posix(),'rect':atlas['frames'][68],
            'originalAtlas':atlas_path.relative_to(source).as_posix(),'originalFrame':68,
            'originalRole':'ActionBarBind.OnItemMouseEnter Handle_Shortcuts2 SetFrame68; MouseLeave restores67'}
    mapping['sprites']['action_bind/image_shortcuts_hover']={**mapping['sprites']['action_bind/image_shortcuts2_hover'],
            'originalRole':'ActionBarBind.OnItemMouseEnter Handle_Shortcuts SetFrame68; MouseLeave restores67'}
    mapping['sprites']['action_bind/image_shortcuts_disabled']={'source':texture.relative_to(source).as_posix(),'rect':atlas['frames'][70],
            'originalAtlas':atlas_path.relative_to(source).as_posix(),'originalFrame':70,'originalRole':'ActionBarBind.UpdateActionbar no-heart state SetFrame70'}
    atlas_path=files['ui/image/common/money.uitex'];atlas=read_uitex(atlas_path)
    texture=files[(atlas_path.relative_to(source).parent/atlas['texture']).as_posix().casefold()]
    mapping['sprites']['currency/brick']={'source':texture.relative_to(source).as_posix(),'rect':atlas['frames'][31],
            'originalAtlas':atlas_path.relative_to(source).as_posix(),'originalFrame':31,'originalRole':'original gold brick visually identified in Money atlas'}
    atlas_path=files['ui/image/common/box.uitex'];atlas=read_uitex(atlas_path)
    texture=files[(atlas_path.relative_to(source).parent/atlas['texture']).as_posix().casefold()]
    for name,index in [('common',104),('green',13),('purple',42),('blue',43),('orange',44)]:
        mapping['sprites']['backpack/quality_'+name]={'source':texture.relative_to(source).as_posix(),'rect':atlas['frames'][index],
                'originalAtlas':atlas_path.relative_to(source).as_posix(),'originalFrame':index,
                'originalRole':'original transparent quality border, color identified from atlas pixels'}
    mapping['fontColors'] = font_colors(source)
    for name in ['ui/scheme/elem/font.ini', 'ui/scheme/elem/fontlist.ini', 'ui/scheme/elem/color.txt',
                 'represent/common/caption_color_group.txt']:
        mapping['layouts'].append(files[name].relative_to(source).as_posix())
    mapping['martialCatalog'] = martial_catalog(source, files, mapping)
    tiance_icons(source, files, mapping)
    talent_color_frames(source, files, mapping)
    shop_states(source, files, mapping)
    character_attribute_states(source, files, mapping)
    character_score_states(source, files, mapping)
    common_item_icons(source, files, mapping)
    # Retain source bytes; normalize only file-path spelling for case-sensitive hosts.
    def normalize(value):
        if isinstance(value, dict):
            return {key: normalize(item) for key, item in value.items()}
        if isinstance(value, list):
            return [normalize(item) for item in value]
        if isinstance(value, str) and value.casefold() in files:
            return files[value.casefold()].relative_to(source).as_posix()
        return value
    mapping = normalize(mapping)
    mapping['layouts'] = sorted(set(mapping['layouts']))
    return mapping, {'missingOriginalFiles': missing, 'skippedWorldSprites': skipped,
                     'referenceHashChanges': changed, 'unresolvedOptionalReferences': optional,
                     'fullEffectImplemented': False, 'originalGameStarted': False,
                     'originalLuaExecuted': False, 'nativeGameValidation': 'pending for this rebuilt pack'}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--client-version', required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--allow-missing-world-markers', action='store_true',
                        help='Explicitly omit only the four recorded missing marker textures; report every omission.')
    args = parser.parse_args()
    mapping, evidence = build_mapping(args.source, args.client_version, args.allow_missing_world_markers)
    result = build_pack(args.source, mapping, args.output)
    args.output.with_suffix('.verification.json').write_text(json.dumps({**result, **evidence}, ensure_ascii=False, indent=2) + '\n')
    print(json.dumps({**result, **evidence}, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
