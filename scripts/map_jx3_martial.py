"""Read martial presentation tables statically; never execute original Lua."""
import csv
from pathlib import Path
from import_jx3_ui import png_bytes
from jx3_ui_formats import read_uitex

TABLES = ('school_belong.txt', 'skill_force_school.txt', 'MainKungfuInfo.tab',
          'skill_mkungfu_kungfu.txt', 'skill_kungfu.txt', 'skill.txt')


def martial_catalog(source, files, mapping):
    source = Path(source)
    def table(name):
        path = files['ui/scheme/case/' + name.casefold()]
        mapping['layouts'].append(path.relative_to(source).as_posix())
        return list(csv.DictReader(path.read_text(encoding='gb18030').splitlines(), delimiter='\t'))
    schools = {row['BelongSchoolID']: row['Name'] for row in table('school_belong.txt')}
    forces = {row['ForceID']: int(row['SchoolID']) for row in table('skill_force_school.txt')}
    belongs = {row['KungfuID']: forces[row['ForceID']] for row in table('MainKungfuInfo.tab')}
    backgrounds = table('skill_mkungfu_kungfu.txt')
    kungfu = table('skill_kungfu.txt')
    # Level 0 is the original wildcard row. Level 1 overrides it where present.
    skill_rows = table('skill.txt')
    skill_names = {row['SkillID']: row for row in skill_rows if row['Level'] == '0'}
    skill_names.update({row['SkillID']: row for row in skill_rows if row['Level'] == '1'})
    names = {key: row['Name'] for key, row in skill_names.items()}
    hearts = {}
    for row in backgrounds:
        key = row['MountKungfu']
        images = []
        for slot in range(1, 6):
            logical = row['BG' + str(slot)].replace('\\', '/')
            # The directory uses DDS storage for these logical TGA names.
            original = files.get(str(Path(logical).with_suffix('.dds')).casefold())
            sprite = ''
            if original is not None:
                _, _, width, height, _ = png_bytes(original)
                sprite = f'skills/background/{key}/{slot}'
                mapping['sprites'][sprite] = {'source': original.relative_to(source).as_posix(),
                                             'rect': [0, 0, width, height], 'originalLogicalPath': logical}
            images.append(sprite)
        hearts[key] = {'name': names.get(key, schools['0']), 'schoolId': belongs.get(key, 0),
                       'iconId': int(skill_names.get(key, {}).get('IconID') or 0),
                       'groups': [int(value) for value in row['Kungfu'].split(';') if value],
                       'backgrounds': images, 'alpha': int(row['Alpha']), 'sectioned': row['IsSection'] == '1'}
    groups = {row['KungfuID']: names.get(row['KungfuID'], '') for row in kungfu}
    return {'schools': schools, 'hearts': hearts, 'groups': groups}


def tiance_icons(source, files, mapping):
    source = Path(source)
    rows = csv.DictReader(files['ui/scheme/case/icon.txt'].read_text(encoding='gb18030').splitlines(), delimiter='\t')
    for row in rows:
        if not 632 <= int(row['ID']) <= 657:
            continue
        logical = ('ui/Image/Icon/' + row['FileName']).replace('\\', '/')
        atlas_path = files[logical.casefold()]
        atlas = read_uitex(atlas_path)
        texture = files[str(atlas_path.relative_to(source).parent / Path(atlas['texture']).with_suffix('.dds')).casefold()]
        mapping['layouts'].append(atlas_path.relative_to(source).as_posix())
        mapping['sprites']['icon/' + row['ID']] = {'source': texture.relative_to(source).as_posix(),
                'rect': atlas['frames'][int(row['Frame'])], 'originalAtlas': atlas_path.relative_to(source).as_posix(),
                'originalFrame': int(row['Frame']), 'originalRole': 'Original icon.txt ID ' + row['ID']}


def talent_color_frames(source, files, mapping):
    """NewSkillPanel.GetColorFrame's literal table: 1->1, 2->2, 3->4, 4->5."""
    source = Path(source)
    atlas_path = files['ui/image/uicommon/newqixue1.uitex']
    atlas = read_uitex(atlas_path)
    texture = files[(atlas_path.relative_to(source).parent / atlas['texture']).as_posix().casefold()]
    for color, frame in ((1, 1), (2, 2), (3, 4), (4, 5)):
        mapping['sprites']['skills/talent_color_' + str(color)] = {
            'source': texture.relative_to(source).as_posix(), 'rect': atlas['frames'][frame],
            'originalAtlas': atlas_path.relative_to(source).as_posix(), 'originalFrame': frame,
            'originalRole': 'NewSkillPanel.GetColorFrame literal color ' + str(color)}
    mapping['layouts'].append(atlas_path.relative_to(source).as_posix())
