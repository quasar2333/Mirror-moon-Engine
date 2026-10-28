"""Add original NewSkillPanel cultivation labels; reuse unchanged original artwork."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import zipfile
from analyze_jx3_lua51 import Reader

PREFIX='assets/mirror_moon_engine/'
KEYS=['STR_SKILL_XIUWEI','STR_XIUWEISHUOMING']


def embed(source,previous,output):
    source,output=Path(source),Path(output)
    if output.exists():
        raise FileExistsError(output)
    relative='UI/Scheme/Case/String.txt'
    labels={}
    for line in (source/relative).read_bytes().decode('gb18030').splitlines()[1:]:
        row=line.split('\t',2)
        if len(row)==3 and row[0] in KEYS:
            labels[row[0]]=row[2]
    if set(labels)!=set(KEYS):
        raise ValueError('Original cultivation labels are missing')
    lua='UI/Config/Default/NewSkillPanel.lua'
    reader=Reader((source/lua).read_bytes());reader.function()
    functions={}
    for name in ['GetCurrentShowTrain','UpdateTrain','OnCheckBoxCheck','SelectSchool']:
        found=[f for f in reader.prototypes if f['definition']==name]
        if len(found)!=1:
            raise ValueError('Original cultivation function is ambiguous: '+name)
        functions[name]=found[0]
    if not {'nCurrentTrainValue','nMaxTrainValue','nAddTrain'}.issubset(functions['GetCurrentShowTrain']['stringConstants']):
        raise ValueError('Original cultivation state fields changed')
    if not {'SetText','SetPercentage','Text_XiuweiNumber','Image_BarProgress','/'}.issubset(functions['UpdateTrain']['stringConstants']):
        raise ValueError('Original cultivation display changed')
    sources={}
    additions={}
    for path in [relative,lua,'UI/Config/Default/NewSkillPanel.ini']:
        raw=(source/path).read_bytes();digest=hashlib.sha256(raw).hexdigest()
        entry=PREFIX+'ui/source_layouts/'+digest+Path(path).suffix.lower()
        additions[entry]=raw;sources[path]=dict(bytes=len(raw),sha256=digest,entry=entry)
    additions[PREFIX+'ui/jx3_martial_footer_sources.json']=json.dumps(
        dict(format=1,sources=sources,labels=labels,functions=functions,
             maximumBoundary='The custom skill backend retains its existing 1000000000 cultivation cap; this is not a recovered JX3 balance value.',
             originalLuaExecuted=False,originalGameStarted=False),ensure_ascii=False,indent=2).encode()
    skin_path=PREFIX+'ui/jx3_skin.json'
    added=[]
    with zipfile.ZipFile(previous) as old:
        skin=json.loads(old.read(skin_path));skin['originalTexts'].update(labels)
        for name in ['skills/image_bgbar','skills/image_barprogress']:
            if name not in skin['sprites']:
                raise ValueError('Original cultivation artwork is missing: '+name)
        for name,raw in list(additions.items()):
            if name in old.namelist():
                if old.read(name)!=raw:
                    raise ValueError('Conflicting original martial source')
                del additions[name]
        with zipfile.ZipFile(output,'x') as new:
            new.comment=old.comment
            for info in old.infolist():
                new.writestr(copy.copy(info),json.dumps(skin,ensure_ascii=False,indent=2).encode() if info.filename==skin_path else old.read(info.filename))
            for name,raw in additions.items():
                new.writestr(name,raw,compress_type=zipfile.ZIP_DEFLATED);added.append(name)
    return dict(archive=str(output),bytes=output.stat().st_size,sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                changedEntries=[skin_path],addedEntries=added,sources=sources,originalLuaExecuted=False,fullUiComplete=False)


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    for name in ['source','previous','output']:
        parser.add_argument(name,type=Path)
    args=parser.parse_args();print(json.dumps(embed(args.source,args.previous,args.output),ensure_ascii=False,indent=2))
