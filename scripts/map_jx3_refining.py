"""Read current RefinePanel captions from the actual literal strings and INI tables."""
import csv
import hashlib
from pathlib import Path
from jx3_ui_formats import read_layout
from map_jx3_presets import original_root_strings
from analyze_jx3_lua51 import Reader


def original_refining_strings(source):
    source = Path(source)
    wanted = {
        'EQUIP_BOX_QUALITY', 'EQUIPBOX_ERROR_LEVEL_HIGH', 'EQUIPBOX_ERROR_LEVEL_LOW',
        'EQUIPBOX_ERROR_QUALITY_LOW', 'EQUIPBOX_ERROR_NO_EQUIP', 'EQUIPBOX_ERROR_NO_EFFECTIVE',
        'EQUIPBOX_ERROR_TOP_LIMIT', 'STR_NEW_PQ_TYPE2', 'STR_HOTKEY_SURE', 'STR_HOTKEY_CANCEL',
        'STR_EQUIPBOX_EXTRACT_CONFIRM', 'STR_EQUIPBOX_CONFIRM_MAX', 'STR_REFINE_EXPEND_AMOUNT_REACH_UBOUND',
        'STR_REFINE_EXPEND_ONLY_DIAMOND', 'STR_REFINE_EXPEND_ONLY_COLOR_DIAMOND',
        'STR_REFINE_EXPEND_ONLY_DIAMOND_OR_COLOR_DIAMOND', 'STR_REFINE_NOT_ENOUGH_MONEY',
        'STR_REFINE_NOT_ENOUGH_VIGOR', 'STR_REFINE_EQUIP_EXPEND_TIP', 'STR_REFINE_DIAMOND_EXPEND_TIP',
        'STR_REFINE_COLOR_DIAMOND_EXPEND_TIP', 'STR_REFINE_PANEL_SLOT', 'STR_REFINE_ENCHANT_CONFIRM', 'STR_ADD_VALUE2',
        'STR_DAIMOND_TITLE', 'STR_DAIMOND_BIND', 'STR_NUMBER', 'EXTRACT_EQUIP_QUALITY', 'MSG_BRACKET',
        'STR_AUTO_FILL_DIAMOND_NOT_ENOUGH', 'STR_AUTO_FILL_DIAMOND_FAILED',
        'STR_SLOT_QUALITY_LEVEL', 'STR_SLOT_QUALITY_LOW', 'STR_SLOT_QUALITY_HIDE', 'STR_FUSION_LEVEL_LOW',
        'STR_DIAMOND', 'STR_COLOR_DIAMOND', 'tActivation', 'STR_QUESTION_M', 'STR_SMALL_BAG_EMPTY_2', 'STR_DELETE',
    }
    result = original_root_strings(source / 'UI/String/String.lua', wanted, string_encoding='gb18030', allow_named_keys=True)
    activation = result['fields'].pop('tActivation')
    for key in ('MESSAGE', 'MATERIAL_JUST_FOR_DIAMON', 'MATERIAL_ONLY', 'SUCCESS', 'FAILED', 'NO_SLOT', 'JUST_FOR_PROPERTY_EQUIP',
                'MATERIAL_JUST_FOR_COLOR_DIAMON', 'MOUNT_COLOR_DIAMOND', 'COLOR_ATTRIBUTE', 'COLOR_CONDITION',
                'COLOR_CONDITION1', 'COLOR_CONDITION2', 'COLOR_COMPARE', 'NO_SELECT_BOX', 'NEED_COLOR_DIAMOND',
                'WEAPON_BIND_FULL', 'WEAPON_NULL', 'CAN_NOT_OPERATE_COLOR_IN_FIGHT', 'CAN_NOT_BIND_WEAPON_IN_FIGHT'):
        if key not in activation or not isinstance(activation[key], dict if key == 'COLOR_COMPARE' else str):
            raise ValueError('Original socket activation caption is missing')
        result['fields']['tActivation_' + key] = activation[key]
    reader=Reader((source / 'UI/String/String.lua').read_bytes());reader.function()
    confirmations=[]
    for _,constants in reader.bytecode:
        for index,key in enumerate(constants[:-1]):
            if key=='SURE_STRING2' and isinstance(constants[index+1],str):confirmations.append(constants[index+1])
    if len(confirmations)!=1 or not all('<D'+str(index)+'>' in confirmations[0] for index in range(4)):
        raise ValueError('Original refining confirmation is ambiguous or incomplete')
    result['fields']['SURE_STRING2']=confirmations[0]
    captions = {'ui/scheme/case/string_characterpanel.txt':{'STR_STRENGTHEN_1'},'ui/scheme/case/string.txt':{'STR_SERCHRESULT2'}}
    for window in ('RefinePanel', 'FEActivationPanel'):
        layout = read_layout(source / ('UI/Config/Default/' + window + '.ini'))
        string_table = layout[window]['StringTable'].replace('\\', '/')
        for row in layout.values():
            label = row.get('$Text', '')
            if not label or row.get('OrgText') == '1':
                continue
            table = string_table if row.get('TableType') == '1' else 'UI/Scheme/Case/String.txt'
            captions.setdefault(table.casefold(), set()).add(label)
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    result['captionTables'], result['unresolvedCaptions'] = [], []
    for name, keys in captions.items():
        path = files[name]
        found = {}
        with path.open(encoding='gb18030', newline='') as stream:
            for row in csv.DictReader(stream, delimiter='\t'):
                if row['ID'] not in keys:
                    continue
                if row['ID'] in found or int(row['Length']) != len(row['String'].encode('gb18030')):
                    raise ValueError('Original refining caption identity or byte length changed')
                found[row['ID']] = row['String']
        for key, value in found.items():
            previous = result['fields'].get(key)
            if previous is not None and previous != value:
                raise ValueError('Conflicting original refining captions')
            result['fields'][key] = value
        result['unresolvedCaptions'].extend({'source': path.relative_to(source).as_posix(), 'key': key} for key in sorted(keys - found.keys()))
        result['captionTables'].append({'source': path.relative_to(source).as_posix(), 'bytes': path.stat().st_size,
                                       'sha256': hashlib.sha256(path.read_bytes()).hexdigest()})
    return result


def refining_animations(source):
    """Preserve RefinePanel's selected-plan loops and one-shot mounting timeline."""
    from jx3_ui_formats import read_uitex
    source = Path(source)
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    relative = 'UI/Config/Default/RefinePanel.ini'
    layout = read_layout(source / relative)
    sprites, animations, evidence, layouts = {}, {}, {}, {relative}
    for section in ('Animate_StoneSel', 'Animate_StoneSel1', 'Animate_Diamond'):
        item = layout[section]
        if item['._WndType'] != 'Animate':
            raise ValueError('Original refining animation control changed')
        atlas_path = files[item['Image'].replace('\\', '/').casefold()]
        atlas = read_uitex(atlas_path)
        texture = atlas_path.parent / atlas['texture']
        texture_path = files.get(texture.relative_to(source).as_posix().casefold())
        if texture_path is None:
            texture_path = files[texture.with_suffix('.dds').relative_to(source).as_posix().casefold()]
        group = int(item['Group'])
        frames = atlas['animationGroups'][group]
        if not frames:
            raise ValueError('Original refining timeline is empty')
        timeline = []
        for index, frame in enumerate(frames):
            name = 'refine/' + section.lower() + '_frame' + str(index)
            sprites[name] = {'source': texture_path.relative_to(source).as_posix(),
                             'rect': atlas['frames'][frame['frame']],
                             'originalAtlas': atlas_path.relative_to(source).as_posix(),
                             'originalFrame': frame['frame'], 'originalSection': section,
                             'originalGroup': group, 'originalGroupMember': index}
            timeline.append({'sprite': name, 'durationMillis': frame['duration']})
        key = 'refine/' + section.lower()
        animations[key] = {'frames': timeline}
        evidence[key] = {'source': relative, 'section': section, 'group': group,
                         'loopCount': int(item['LoopCount']),
                         'durationMillis': sum(frame['duration'] for frame in frames)}
        layouts.add(atlas_path.relative_to(source).as_posix())
    return {'sprites': sprites, 'animations': animations, 'animationSources': evidence, 'layouts': sorted(layouts)}


def extraction_slot_artwork(source):
    """Read the literal slot/label/frame triples; inspect bytecode without executing Lua."""
    from jx3_ui_formats import read_uitex
    source = Path(source)
    reader = Reader((source / 'UI/String/String.lua').read_bytes(), string_encoding='gb18030')
    reader.function()
    code, constants = reader.bytecode[0]
    starts = {constants[op >> 14]: pc for pc, op in enumerate(code)
              if op & 63 == 1 and (op >> 6) & 255 == 1
              and constants[op >> 14] in {'tEquipBoxCasting', 'tEquipBoxCasting_CangJian'}}
    if len(starts) != 2:
        raise ValueError('Original extraction slot tables are missing')
    tables = {}
    for key, start in starts.items():
        rows = []
        for pc in range(start + 1, start + 115):
            op = code[pc]
            if op & 63 == 9 and (op >> 6) & 255 == 0:
                break
            if not (op & 63 == 34 and (op >> 23) & 511 == 3 and (op >> 14) & 511 == 1):
                continue
            register = (op >> 6) & 255
            frame, label, lookup = code[pc-1], code[pc-2], code[pc-3]
            if not (frame & 63 == label & 63 == 1 and (frame >> 6) & 255 == register+3
                    and (label >> 6) & 255 == register+2 and lookup & 63 == 6
                    and (lookup >> 6) & 255 == (lookup >> 23) & 511 == register+1):
                raise ValueError('Original extraction triple changed')
            enum = (lookup >> 14) & 511
            if enum & 256:
                slot = constants[enum & 255]
                global_op = code[pc-4]
            else:
                enum_op, global_op = code[pc-4], code[pc-5]
                if enum_op & 63 != 1 or (enum_op >> 6) & 255 != enum:
                    raise ValueError('Original extraction slot is not a literal enum')
                slot = constants[enum_op >> 14]
            if global_op & 63 != 5 or constants[global_op >> 14] != 'EQUIPMENT_INVENTORY':
                raise ValueError('Original extraction enum owner changed')
            value = constants[frame >> 14]
            if type(value) is not float or value != int(value):
                raise ValueError('Original extraction atlas frame is not an integer')
            rows.append({'slot': slot, 'label': constants[label >> 14], 'frame': int(value), 'instruction': pc})
        if len(rows) != 12 or len({row['slot'] for row in rows}) != 12:
            raise ValueError('Expected twelve original extraction slot triples')
        tables[key] = rows
    atlas_path = source / 'UI/Image/LootPanel/LootPanel_2.UITex'
    atlas = read_uitex(atlas_path)
    texture = atlas_path.parent / atlas['texture']
    if not texture.exists():
        texture = texture.with_suffix('.dds')
    if not texture.is_file():
        raise FileNotFoundError('Original extraction silhouette texture missing')
    sprites = {}
    for row in tables['tEquipBoxCasting']:
        sprites['refine/extract_' + row['slot'].lower()] = {
            'source': texture.relative_to(source).as_posix(), 'rect': atlas['frames'][row['frame']],
            'originalAtlas': atlas_path.relative_to(source).as_posix(), 'originalFrame': row['frame'],
            'originalRole': 'String.lua tEquipBoxCasting -> RefinePanel.UpdateSelectExtract'}
    # RefinePanel.UpdateEquipList appends the heavy sword with frame2 to the Cangjian list.
    sprites['refine/extract_big_sword'] = dict(next(iter(sprites.values())), rect=atlas['frames'][2], originalFrame=2,
            originalRole='RefinePanel.UpdateEquipList literal appended BIG_SWORD frame2')
    return {'sprites': sprites, 'tables': tables, 'layouts': [atlas_path.relative_to(source).as_posix()]}
