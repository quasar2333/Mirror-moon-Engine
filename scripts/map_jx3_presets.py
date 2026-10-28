"""Extract literal preset labels from the original String.lua without running Lua.

Only contiguous literal assignments to the root string table are accepted.
Named keys and one nested string array require opt-in; no branches or calls are evaluated.
"""
from pathlib import Path
import csv
import hashlib
import re
from analyze_jx3_lua51 import Reader


def original_root_strings(path, wanted, string_encoding=None, allow_named_keys=False):
    data = Path(path).read_bytes()
    reader = Reader(data, string_encoding=string_encoding)
    reader.function()
    code, constants = reader.bytecode[0]
    if reader.offset != len(data) or code[0] & 63 != 10 or (code[0] >> 6) & 255 != 0:
        raise ValueError('Original root string table is not the verified literal layout')
    assignments = [pc for pc, op in enumerate(code)
                   if op & 63 == 7 and constants[op >> 14] == 'g_tStrings' and (op >> 6) & 255 == 0]
    if len(assignments) != 1:
        raise ValueError('Expected one root g_tStrings assignment')
    wanted = set(wanted)
    if not wanted or len(wanted) > 128:
        raise ValueError('Select a bounded set of original literal string keys')
    values, positions = {}, {}
    for pc in range(assignments[0]):
        op = code[pc]
        # Early keys fit directly in Lua's literal RK operands. Later keys use
        # LOADK registers; both forms write to the same verified root table.
        if op & 63 == 9 and (op >> 6) & 255 == 0:
            key, value = (op >> 23) & 511, (op >> 14) & 511
            if key & 256 and value & 256:
                name, text = constants[key & 255], constants[value & 255]
                if name in wanted:
                    if name in values or not isinstance(text, str):
                        raise ValueError('Duplicate or nonliteral root string')
                    values[name], positions[name] = text, [pc, pc]
            elif key & 256 and value == 1 and pc >= 3:
                # Early literal-key arrays: NEWTABLE r1, LOADK r2..rN,
                # SETLIST r1,N,1, SETTABLE r0,K,r1. No calls or branches.
                name = constants[key & 255]
                append = code[pc - 1]
                count = (append >> 23) & 511
                start = pc - count - 2
                if name in wanted and 1 <= count <= 50 and start >= 0:
                    table = code[start]
                    if (append & 63 == 34 and (append >> 6) & 255 == 1 and (append >> 14) & 511 == 1
                            and table & 63 == 10 and (table >> 6) & 255 == 1):
                        items = {}
                        for i, literal in enumerate(code[start + 1:pc - 1], 1):
                            if literal & 63 != 1 or (literal >> 6) & 255 != i + 1:
                                raise ValueError('Original early text array is not contiguous literal data')
                            text = constants[literal >> 14]
                            if not isinstance(text, str):
                                raise ValueError('Original early text array contains a non-string')
                            items[i] = text
                        if name in values:
                            raise ValueError('Duplicate original early text array')
                        values[name], positions[name] = items, [start, pc]
            continue
        if op & 63 != 1 or (op >> 6) & 255 != 1:
            continue
        name = constants[op >> 14]
        if name not in wanted:
            continue
        cursor = pc + 1
        next_op = code[cursor]
        if next_op & 63 == 1 and (next_op >> 6) & 255 == 2:
            value = constants[next_op >> 14]
            cursor += 1
            if not isinstance(value, str):
                raise ValueError('Preset scalar string is not literal')
        elif next_op & 63 == 10 and (next_op >> 6) & 255 == 2:
            value = {}
            cursor += 1
            # Literal array initializers also use LOADK r3..rN / SETLIST r2,N,1.
            # Only that contiguous string-only data shape is accepted.
            literal = cursor
            while literal < len(code) and code[literal] & 63 == 1 and (code[literal] >> 6) & 255 == 3 + literal - cursor:
                text = constants[code[literal] >> 14]
                if not isinstance(text, str):
                    break
                literal += 1
            if literal > cursor and literal < len(code):
                append = code[literal]
                if (append & 63 == 34 and (append >> 6) & 255 == 2
                        and (append >> 23) & 511 == literal - cursor and (append >> 14) & 511 == 1):
                    value = {i + 1: constants[code[cursor + i] >> 14] for i in range(literal - cursor)}
                    cursor = literal + 1
            while cursor + 2 < len(code):
                key_op, value_op = code[cursor:cursor + 2]
                if not (key_op & 63 == 1 and (key_op >> 6) & 255 == 3):
                    break
                end = cursor + 2
                if value_op & 63 == 1 and (value_op >> 6) & 255 == 4:
                    text = constants[value_op >> 14]
                    if not isinstance(text, str):
                        raise ValueError('Original root text value is not a literal string')
                elif allow_named_keys and value_op & 63 == 10 and (value_op >> 6) & 255 == 4:
                    # tActivation.COLOR_COMPARE is a four-string literal array.
                    # Accept only contiguous LOADK/SETLIST, never calls or register-derived values.
                    text = {}
                    while end < len(code) and code[end] & 63 == 1 and (code[end] >> 6) & 255 == 5 + len(text):
                        label = constants[code[end] >> 14]
                        if not isinstance(label, str) or len(text) >= 50:
                            raise ValueError('Invalid original nested literal text array')
                        text[len(text) + 1] = label
                        end += 1
                    if end >= len(code):
                        raise ValueError('Truncated original nested text array')
                    append = code[end]
                    if not text or not (append & 63 == 34 and (append >> 6) & 255 == 4
                            and (append >> 23) & 511 == len(text) and (append >> 14) & 511 == 1):
                        raise ValueError('Original nested text array is not contiguous literal data')
                    end += 1
                else:
                    break
                if end >= len(code):
                    raise ValueError('Truncated original root member')
                set_op = code[end]
                if not (set_op & 63 == 9 and (set_op >> 6) & 255 == 2
                        and (set_op >> 23) & 511 == 3 and (set_op >> 14) & 511 == 4):
                    raise ValueError('Original root member does not write its literal key/value')
                key = constants[key_op >> 14]
                numeric = type(key) is float and key == int(key)
                named = allow_named_keys and isinstance(key, str) and re.fullmatch(r'[A-Za-z0-9_]{1,64}', key)
                identity = int(key) if numeric else key
                if not (numeric or named) or identity in value:
                    raise ValueError('Root table members must be distinct verified literal key/string pairs')
                value[identity] = text
                cursor = end + 1
            if not value:
                raise ValueError('Empty or nonliteral preset text array')
        else:
            raise ValueError('Preset labels are no longer contiguous literal assignments')
        final = code[cursor]
        if not (final & 63 == 9 and (final >> 6) & 255 == 0
                and (final >> 23) & 511 == 1 and (final >> 14) & 511 == 2):
            raise ValueError('Preset text does not assign to the root string table')
        if name in values:
            raise ValueError('Duplicate preset string assignment')
        values[name], positions[name] = value, [pc, cursor]
    if set(values) != wanted:
        raise ValueError('Original literal labels are incomplete: ' + ', '.join(sorted(wanted - values.keys())))
    return {'source': 'UI/String/String.lua', 'sha256': hashlib.sha256(data).hexdigest(),
            'bytes': len(data), 'luaExecuted': False, 'fields': values, 'instructionRanges': positions}


def original_preset_strings(path):
    result = original_root_strings(path, {'STR_BIND_A', 'tCombatPresets_Name', 'ACTION_BAR_BING_CLEAR_SURE',
                                         'STR_SUIT_TIP', 'STR_SUIT_EQUIPED', 'STR_SUIT_EQUIP'})
    values = result['fields']
    if set(values['STR_BIND_A']) != set(range(6)) or set(values['tCombatPresets_Name']) != set(range(6)):
        raise ValueError('Original preset labels are incomplete')
    return result


def original_party_strings(source):
    return original_root_strings(Path(source)/'UI/String/String.lua',
            {'STR_MAKE_PARTY','STR_INVITE','STR_ACCEPT','STR_REFUSE','STR_TEAM','STR_RAID',
             'STR_TEAMMATE_KICKOUT_MENBER','STR_TEAMMATE_CHANGE_PARTY_LEADER','STR_TEAMMATE_LEVELUP_RAID',
             'STR_RAID_MENU_CHANG_GROUP','STR_LEAVE_PARTY','STR_LEAVE_TEAM_SURE','tRaidMenuCheck',
             'STR_PLAYER_INVITE_PARTY','STR_PLAYER_INVITE_PARTY1','STR_RAID_NO_AUTHORITY',
             'STR_RAID_MENU_READY_CONFIRM','STR_RAID_READY_CONFIRM_START','STR_RAID_READY_CONFIRM_RESET',
             'STR_RAID_MSG_START_READY_CONFIRM','STR_RAID_MSG_READY_CONFIRM','STR_HOTKEY_READY_OK',
             'STR_HOTKEY_READY_NOT_YET','STR_HOTKEY_SURE','STR_HOTKEY_CANCEL',
             'STR_LEADER_OPTION_TAKEBACK_DISTRIBUTE_RIGHT','STR_LEADER_OPTION_CHANGE_DISTRIBUTE_RIGHT',
             'STR_LEADER_OPTION_TAKEBACK_MARK_RIGHT','STR_LEADER_OPTION_CHANGE_MARK_RIGHT',
             'STR_MARK_TARGET','STR_MARK_TARGET_NONE'})


def original_item_menu_strings(source):
    source=Path(source)
    result=original_root_strings(source/'UI/String/String.lua',
            {'USE','EQUIP_VIEW','STONE_JING_LIAN','STONE1_JING_LIAN','ADDON_MENU'})
    tables=[('UI/Scheme/Case/String.txt',{'STR_EXTERIORBOX_TRYONE2','STR_AUCTION_DEFAULT','STR_BUYNOW','STR_XIAKE'}),
            ('UI/Scheme/Case/string_CharacterPanel.txt',{'STR_TIP_ZHENGTAOYULAN'})]
    result['captionTables']=[]
    for name,wanted in tables:
        path=source/name;found={}
        with path.open(encoding='gb18030',newline='') as stream:
            for row in csv.DictReader(stream,delimiter='\t'):
                if row['ID'] in wanted:
                    if row['ID'] in found or int(row['Length'])!=len(row['String'].encode('gb18030')):
                        raise ValueError('Original exterior caption changed')
                    found[row['ID']]=row['String']
        if found.keys()!=wanted:raise ValueError('Original exterior captions missing')
        result['fields'].update(found)
        result['captionTables'].append({'source':name,'bytes':path.stat().st_size,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
    return result


def original_character_strings(source):
    source = Path(source)
    result = original_root_strings(source/'UI/String/String.lua',
                                   {'STR_ATTACK_SCORE_TITLE', 'STR_THERAPY_SOCRE_TITLE', 'TIP_LEVEL_WHAT',
                                    'MSG_THERAPY','MSG_PHYSICS_SHIELD_TITLE','MSG_MAGIC_SHIELD','MSG_SPEED_TITLE',
                                    'MSG_VITALITY','MSG_SPIRIT','MSG_STRENGTH','MSG_AGILITY','MSG_SPUNK',
                                    'MSG_BASIS','MSG_ATTACK_GROUP','MSG_SURVIVE','MSG_OTHER','MSG_ATTACK_TITLE',
                                    'MSG_CRITICALSTRIKE_TITLE','MSG_CRITICALSTRIKE_DAMAGE_TITLE','MSG_MAGIC_ATTACK',
                                    'MSG_MAGIC_CRITICALSTRIKE','MSG_MAGIC_CRITICALSTRIKE_DAMAGE','MSG_OVERCOME_PHYSICS',
                                    'MSG_OVERCOME_SOLAR_MAGIC','MSG_OVERCOME_NEUTRAL_MAGIC','MSG_OVERCOME_LUNAR_MAGIC','MSG_OVERCOME_POISON','MSG_STRAIN',
                                    'STR_ITEM_H_ITEM_SCORE','STR_EQUIP_SCORES_TIP','STR_EQUIP_BASE_SCORES','STR_EQUIP_STRENGTH_SCORES','STR_EQUIP_STONE_SCORES','STR_COLON'})
    table = source/'UI/Scheme/Case/String.txt'
    wanted = {'STR_PROPERTY_INFO', 'STR_PROPERTY_INFO2', 'STR_EQUIPMENTSCORE',
              'STR_SHOUYU', 'STR_ANIMALS_ATTRIBUTE', 'STR_HELPER_MORE'}
    found = {}
    with table.open(encoding='gb18030', newline='') as stream:
        for row in csv.DictReader(stream, delimiter='\t'):
            if row['ID'] in wanted:
                if row['ID'] in found or int(row['Length']) != len(row['String'].encode('gb18030')):
                    raise ValueError('Original character caption identity or byte length changed')
                found[row['ID']] = row['String']
    if set(found) != wanted:
        raise ValueError('Original common character captions are incomplete')
    result['fields'].update(found)
    result['commonTable'] = {'source': table.relative_to(source).as_posix(), 'bytes': table.stat().st_size,
                             'sha256': hashlib.sha256(table.read_bytes()).hexdigest()}
    return result
