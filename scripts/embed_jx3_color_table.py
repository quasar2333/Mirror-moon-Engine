"""Embed original ColorTablePanel art/layout/script and caption grayscale controls."""
import argparse
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from jx3_ui_formats import read_layout
from map_jx3_backpack import mapping
from read_jx3_color_table import profile

PREFIX='assets/mirror_moon_engine/'


def embed(source,previous,output):
    source,output=Path(source),Path(output)
    if output.exists():
        raise FileExistsError(output)
    relative='UI/Config/Default/ColorTablePanel.ini'
    mapped=mapping(source,relative,'1.5.0.9976','colortable')
    if mapped['unresolvedOptionalReferences']:
        raise ValueError(mapped['unresolvedOptionalReferences'])
    mapped['layouts'].append('UI/Config/Default/ColorTablePanel.lua')
    mapped['layoutSources']={'colortable':relative}
    labels={}
    for name in ['String.txt','string_UISetting.txt']:
        for line in (source/'UI/Scheme/Case'/name).read_bytes().decode('gb18030').splitlines()[1:]:
            row=line.split('\t',2)
            if len(row)==3:
                labels[row[0]]=row[2]
    label=labels[read_layout(source/'UI/Config/Default/UISetting.ini')['Text_Color']['$Text']]
    data=profile(source)
    with tempfile.TemporaryDirectory(prefix='jx3-color-',dir=output.parent) as temporary:
        small=Path(temporary)/'color.zip'
        build_pack(source,mapped,small)
        with zipfile.ZipFile(previous) as old,zipfile.ZipFile(small) as colors:
            old_names=set(old.namelist());skin_path=PREFIX+'ui/jx3_skin.json';head_path=PREFIX+'ui/jx3_headtop.json'
            skin=json.loads(old.read(skin_path));add=json.loads(colors.read(skin_path));head=json.loads(old.read(head_path))
            if set(skin['sprites'])&set(add['sprites']) or 'colortable' in skin['layouts']:
                raise ValueError('Original color-table aliases already embedded')
            skin['sprites'].update(add['sprites']);skin['layouts'].update(add['layouts'])
            head['labels']['Text_Color']=label;head['colorTable']=data
            patches={skin_path:json.dumps(skin,ensure_ascii=False,indent=2).encode(),head_path:json.dumps(head,ensure_ascii=False,indent=2).encode()}
            additions={}
            for name in colors.namelist():
                if name in [skin_path,'pack.mcmeta']:
                    continue
                if name in old_names:
                    if ('/source_layouts/' in name or '/textures/' in name) and old.read(name)!=colors.read(name):
                        raise ValueError('Original color source conflicts with the preceding archive')
                    continue
                additions[name]=colors.read(name)
            additions[PREFIX+'ui/jx3_color_table_sources.json']=json.dumps(mapped,ensure_ascii=False,indent=2).encode()
            with zipfile.ZipFile(output,'x') as new:
                new.comment=old.comment
                for info in old.infolist():new.writestr(info,patches.get(info.filename,old.read(info.filename)))
                for name,raw in additions.items():new.writestr(name,raw,compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output),bytes=output.stat().st_size,sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                changedEntries=sorted(patches),addedEntries=sorted(additions),columns=data['columns'],
                originalDefaultPalette=len(data['defaultPalette']),headTopGrays=len(data['headTopPalette']),
                originalLuaExecuted=False,fullGoalComplete=False)


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    for name in ['source','previous','output']:parser.add_argument(name,type=Path)
    args=parser.parse_args();print(json.dumps(embed(args.source,args.previous,args.output),ensure_ascii=False,indent=2))
