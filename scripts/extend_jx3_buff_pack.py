"""Add original target buff layouts and runtime source; preserve all existing artwork bytes."""
import argparse
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack
from jx3_ui_formats import read_uitex

SKIN='assets/mirror_moon_engine/ui/jx3_skin.json'
PROVENANCE='assets/mirror_moon_engine/ui/jx3_provenance.json'


def buff_mapping(source, version):
    from map_jx3_backpack import mapping as map_layout
    source=Path(source)
    sprites={};layouts=set();layout_sources={}
    for name,file in [('target_buffs','TargetBuff.ini'),('target_debuffs','TargetDebuff.ini')]:
        path='UI/Config/Default/'+file
        item=map_layout(source,path,version,name)
        if item['unresolvedOptionalReferences']:raise ValueError(item['unresolvedOptionalReferences'])
        sprites.update(item['sprites']);layouts.update(item['layouts']);layout_sources[name]=path
    atlas_name='UI/Image/Common/Box.UITex';atlas=read_uitex(source/atlas_name);texture=Path(atlas_name).parent/atlas['texture']
    if not (source/texture).is_file():texture=texture.with_suffix('.dds')
    sprites['box/buff_from_me']={'source':texture.as_posix(),'rect':atlas['frames'][125],'originalAtlas':atlas_name,'originalFrame':125}
    layouts.add(atlas_name)
    layouts.update(['UI/Config/Default/TargetBuff.lua','UI/Config/Default/TargetDeBuff.lua',
                    'UI/Config/Default/BuffList.lua','UI/Config/Default/DeBuffList.lua',
                    'UI/Script/BuffMgr.lua','UI/Script/buff.lua','UI/Script/time_lib.lua'])
    return {'clientVersion':version,'sprites':sprites,'layouts':sorted(layouts),'layoutSources':layout_sources}


def extend(source, original, output):
    output=Path(output)
    if output.exists():raise FileExistsError(output)
    with zipfile.ZipFile(original) as base:
        skin=json.loads(base.read(SKIN));provenance=json.loads(base.read(PROVENANCE))
        mapping=buff_mapping(source,skin['clientVersion'])
        with tempfile.TemporaryDirectory(prefix='jx3-buffs-') as directory:
            mini=Path(directory)/'buffs.zip';build_pack(source,mapping,mini)
            with zipfile.ZipFile(mini) as added:
                added_skin=json.loads(added.read(SKIN));added_provenance=json.loads(added.read(PROVENANCE))
                for name,value in added_skin['sprites'].items():
                    if name in skin['sprites'] and skin['sprites'][name]!=value:raise ValueError(name)
                    skin['sprites'][name]=value
                for name,value in added_skin['layouts'].items():
                    if name in skin['layouts'] and skin['layouts'][name]!=value:raise ValueError(name)
                    skin['layouts'][name]=value
                provenance['mapping'].setdefault('layoutSources',{}).update(mapping['layoutSources'])
                for key in ['images','originalLayouts']:
                    for row in added_provenance[key]:
                        if row not in provenance[key]:provenance[key].append(row)
                provenance['mapping']['sprites'].update(mapping['sprites'])
                provenance['mapping']['layouts']=sorted(set(provenance['mapping']['layouts'])|set(mapping['layouts']))
                extra={}
                for name in added.namelist():
                    if name in [SKIN,PROVENANCE] or not name.startswith('assets/'):continue
                    data=added.read(name)
                    if name in base.namelist():
                        if base.read(name)!=data:raise ValueError('Existing asset changed: '+name)
                    else:extra[name]=data
                replacements={SKIN:json.dumps(skin,ensure_ascii=False,separators=(',',':')).encode(),
                              PROVENANCE:json.dumps(provenance,ensure_ascii=False,separators=(',',':')).encode()}
                with zipfile.ZipFile(output,'w',compression=zipfile.ZIP_DEFLATED) as target:
                    for info in base.infolist():target.writestr(info,replacements.get(info.filename,base.read(info.filename)))
                    for name,data in extra.items():target.writestr(name,data)
    return {'archive':str(output),'sha256':hashlib.sha256(output.read_bytes()).hexdigest(),
            'bytes':output.stat().st_size,'addedSprites':list(mapping['sprites']),'addedFiles':list(extra),
            'unchangedOriginalPixelsFontsAndLayouts':True}


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    for name in ['source','base','output','report']:parser.add_argument('--'+name,required=True,type=Path)
    args=parser.parse_args();result=extend(args.source,args.base,args.output)
    args.report.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps(result,ensure_ascii=False))
