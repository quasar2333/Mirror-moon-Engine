"""Read the original martial teaching tables without running their Lua or changing skills."""
import argparse
import csv
import hashlib
import io
import json
from pathlib import Path
import re
from jx3_ui_formats import read_layout
from map_jx3_presets import original_root_strings


def captions(source):
    """Use each control's actual StringTable; Lua literals are inspected, never run."""
    source = Path(source)
    files = {p.relative_to(source).as_posix().casefold(): p for p in source.rglob('*') if p.is_file()}
    tables = {'ui/scheme/case/string.txt': {'STR_MOUNT_KUNGFU'}}
    dynamic = []
    for window in ['SkillIntroduce', 'MobileSkillIntroduce', 'MessageBox/MessageBox']:
        layout = read_layout(source / ('UI/Config/Default/' + window + '.ini'))
        root = next(iter(layout.values()))
        for section, control in layout.items():
            key = control.get('$Text', '')
            if not key or control.get('OrgText') == '1':
                continue
            # UpdateSkill replaces this template title with skill_teach.Skill
            # before layout. The obsolete template key is absent from String.txt.
            if (window, section, key) == ('SkillIntroduce', 'Text_skill', 'STR_SKILLINTRODUCE_JINENGJIESHAO'):
                dynamic.append(dict(window=window, section=section, templateKey=key,
                                    valueSource='skill_teach.tab:Skill',
                                    bindingSource='UI/Config/Default/SkillIntroduce.lua:UpdateSkill'))
                continue
            table = root['StringTable'] if control.get('TableType') == '1' else 'UI/Scheme/Case/String.txt'
            tables.setdefault(table.replace('\\', '/').casefold(), set()).add(key)
    literal = original_root_strings(source / 'UI/String/String.lua',
            {'STR_HOTKEY_SURE', 'STR_HOTKEY_CANCEL', 'OPEN_QIXUE_SKILL_LEVEL',
             'CHANGE_TALENT_SET_MSG', 'NEW_SKILL_SELECT_AUTO_REPLACE_TALENT'}, string_encoding='gb18030')
    labels, references = dict(literal['fields']), []
    for name, wanted in sorted(tables.items()):
        path = files[name]
        raw = path.read_bytes()
        found = {}
        for row in csv.DictReader(io.StringIO(raw.decode('gb18030')), delimiter='\t'):
            key = row['ID']
            if key not in wanted:
                continue
            value = row['String']
            if key in found or int(row['Length']) != len(value.encode('gb18030')):
                raise ValueError('Original guide caption identity or byte length changed: ' + key)
            if key in labels and labels[key] != value:
                raise ValueError('Conflicting original guide caption: ' + key)
            found[key] = value
        if found.keys() != wanted:
            raise ValueError('Missing original guide captions in ' + name + ': ' + repr(wanted - found.keys()))
        labels.update(found)
        references.append(dict(source=path.relative_to(source).as_posix(), bytes=len(raw),
                               sha256=hashlib.sha256(raw).hexdigest()))
    return dict(fields=labels, captionTables=references, literalSource=literal, dynamicLabels=dynamic)


def numbers(value):
    # The original flat helper uses string.gmatch(value, "%d+").
    return [int(number) for number in re.findall(r'[0-9]+', value)]


def groups(value):
    # StringParse_Numbers preserves semicolon groups and comma members.
    return [numbers(group) for group in re.findall(r'[0-9,]+', value)]


def catalog(source):
    source = Path(source)
    references = []

    def rows(name):
        path = source / 'UI/Scheme/Case' / name
        raw = path.read_bytes()
        references.append(dict(source=path.relative_to(source).as_posix(), bytes=len(raw),
                               sha256=hashlib.sha256(raw).hexdigest()))
        return csv.DictReader(io.StringIO(raw.decode('gb18030')), delimiter='\t')

    lessons, recommendations, skill_ids = [], [], set()
    for row in rows('skill_teach.tab'):
        if row['KungfuID'].strip() in ['', '0']:
            continue
        low, high = [int(number) for number in row['Level'].split('~')]
        if low > high:
            raise ValueError('Reversed original teaching level range')
        sequence, talents, recipes = numbers(row['SkillList']), groups(row['QixueList']), numbers(row['szRecipeSkillList'])
        if any(len(choice) != 3 for choice in talents):
            raise ValueError('Original teaching talent is not a group/index/skill triple')
        skill_ids.update(sequence + recipes + [choice[2] for choice in talents])
        lessons.append(dict(id=int(row['ID']), heartId=int(row['KungfuID']),
                minimumLevel=low, maximumLevel=high, title=row['Solution'],
                skillTitle=row['Skill'], skills=sequence, skillDescription=row['SkillDesc'],
                talentTitle=row['Qixue'], talents=talents, talentDescription=row['QixueDesc'], recipes=recipes))
    for row in rows('skill_teach_recommend.tab'):
        if row['KungfuID'].strip() in ['', '0']:
            continue
        choices = []
        for column in range(1, 7):
            if not row['Qixue' + str(column)]:
                continue
            talents = groups(row['QixueList' + str(column)])
            if any(len(choice) != 3 for choice in talents):
                raise ValueError('Original recommended talent is not a group/index/skill triple')
            skill_ids.update(choice[2] for choice in talents)
            choices.append(dict(title=row['Qixue' + str(column)], talents=talents))
        recommendations.append(dict(id=int(row['ID']), heartId=int(row['KungfuID']), title=row['Solution'], choices=choices))
    skills = {}
    for row in rows('skill.txt'):
        identity = int(row['SkillID'])
        if identity not in skill_ids or row['Level'] not in ['0', '1']:
            continue
        if identity not in skills or row['Level'] == '1':
            skills[identity] = dict(name=row['Name'], iconId=int(row['IconID'] or 0), sourceLevel=int(row['Level']))
    return dict(format=1, clientVersion='1.5.0.9976', lessons=lessons,
                recommendations=recommendations, skills=skills, originalSources=references,
                missingSkillMetadata=sorted(skill_ids - set(skills)), originalLuaExecuted=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    value = catalog(args.source)
    args.output.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n')
    print(json.dumps(dict(lessons=len(value['lessons']), hearts=len({row['heartId'] for row in value['lessons']}),
                         recommendations=len(value['recommendations']), skills=len(value['skills']),
                         missingSkillMetadata=value['missingSkillMetadata'])))
