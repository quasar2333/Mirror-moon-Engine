"""Preserve the original thirteen-slot MobileSkillGrandPanel configuration surface."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from map_jx3_backpack import mapping

PREFIX='assets/mirror_moon_engine/'


def embed(source,previous,output):
    source,output=Path(source),Path(output)
    if output.exists():raise FileExistsError(output)
    relative='UI/Config/Default/MobileSkillGrandPanel.ini'
    mapped=mapping(source,relative,'1.5.0.9976','skill_assistant')
    if mapped['unresolvedOptionalReferences']:raise ValueError(mapped['unresolvedOptionalReferences'])
    mapped['layoutSources']={'skill_assistant':relative}
    mapped['layouts']+=['UI/Config/Default/MobileSkillGrandPanel.lua','UI/Scheme/Case/String_MobileSkillTip.txt','UI/Scheme/Case/String.txt']
    keys=['STR_SERVER_3','STR_SKILLGRAND_TIPS1','STR_SKILLGRAND_TIPS2','STR_SKILLGRAND_TIPS4']
    labels={}
    for name in ['String.txt','String_MobileSkillTip.txt']:
        for line in (source/'UI/Scheme/Case'/name).read_bytes().decode('gb18030').splitlines()[1:]:
            row=line.split('\t',2)
            if len(row)==3 and row[0] in keys:labels[row[0]]=row[2]
    if set(labels)!=set(keys):raise ValueError('Missing original assistant labels')
    with tempfile.TemporaryDirectory(prefix='jx3-assistant-',dir=output.parent) as temp:
        small=Path(temp)/'controls.zip';build_pack(source,mapped,small)
        with zipfile.ZipFile(previous) as old,zipfile.ZipFile(small) as controls:
            path=PREFIX+'ui/jx3_skin.json';skin=json.loads(old.read(path));addition=json.loads(controls.read(path))
            if set(skin['sprites'])&set(addition['sprites']) or 'skill_assistant' in skin['layouts']:
                raise ValueError('Assistant aliases already exist')
            skin['sprites'].update(addition['sprites']);skin['layouts'].update(addition['layouts']);skin['originalTexts'].update(labels)
            additions={}
            for name in controls.namelist():
                if name in [path,'pack.mcmeta']:continue
                if name in old.namelist():
                    if ('/source_layouts/' in name or '/textures/' in name) and old.read(name)!=controls.read(name):
                        raise ValueError('Conflicting original assistant bytes')
                else:additions[name]=controls.read(name)
            additions[PREFIX+'ui/jx3_skill_assistant_sources.json']=json.dumps(mapped,ensure_ascii=False,indent=2).encode()
            with zipfile.ZipFile(output,'x') as new:
                new.comment=old.comment
                for info in old.infolist():new.writestr(copy.copy(info),json.dumps(skin,ensure_ascii=False,indent=2).encode() if info.filename==path else old.read(info.filename))
                for name,raw in additions.items():new.writestr(name,raw,compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output),bytes=output.stat().st_size,sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                changedEntries=[path],addedEntries=sorted(additions),originalLuaExecuted=False,
                scope='Original assistant configuration only; automatic playback and full native Hand are not complete',fullUiComplete=False)


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    for name in ['source','previous','output']:parser.add_argument(name,type=Path)
    args=parser.parse_args();print(json.dumps(embed(args.source,args.previous,args.output),ensure_ascii=False,indent=2))
