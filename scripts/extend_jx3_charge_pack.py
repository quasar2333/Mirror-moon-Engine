"""Add original CongNeng charge frames; keep all existing artwork bytes unchanged."""
import argparse
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from analyze_jx3_lua51 import Reader
from import_jx3_ui import build_pack
from jx3_ui_formats import read_uitex

SKIN='assets/mirror_moon_engine/ui/jx3_skin.json'
PROVENANCE='assets/mirror_moon_engine/ui/jx3_provenance.json'


def charge_mapping(source, version):
    source=Path(source)
    config='UI/Script/config.lua'
    reader=Reader((source/config).read_bytes());reader.function()
    sprites={}
    for function,name in [('CongNeng_GetBg','background'),('CongNeng_GetPerImage','progress')]:
        index=next(i for i,p in enumerate(reader.prototypes) if p['definition']==function)
        code,constants=reader.bytecode[index]
        # Both source getters are exactly two LOADK, RETURN2, RETURN0.
        if len(code)!=4 or [v&63 for v in code]!=[1,1,30,30] or code[2]>>23&511!=3:
            raise ValueError('Original charge getter changed: '+function)
        atlas_name=constants[code[0]>>14].replace('\\','/')
        if atlas_name.casefold()!='ui/image/common/box.uitex':raise ValueError(atlas_name)
        atlas_name='UI/Image/Common/Box.UITex';atlas=read_uitex(source/atlas_name)
        frame=int(constants[code[1]>>14]);texture=Path(atlas_name).parent/atlas['texture']
        if not (source/texture).is_file():texture=texture.with_suffix('.dds')
        sprites['box/charge_'+name]={'source':texture.as_posix(),'rect':atlas['frames'][frame],
                'originalAtlas':atlas_name,'originalFrame':frame,'originalGetter':function}
    return {'clientVersion':version,'sprites':sprites,'layouts':[config,'UI/Script/Box.lua','UI/Image/Common/Box.UITex']}


def extend(source, original, output):
    output=Path(output)
    if output.exists():raise FileExistsError(output)
    with zipfile.ZipFile(original) as base:
        skin=json.loads(base.read(SKIN));provenance=json.loads(base.read(PROVENANCE))
        mapping=charge_mapping(source,skin['clientVersion'])
        with tempfile.TemporaryDirectory(prefix='jx3-charge-') as directory:
            mini=Path(directory)/'charge.zip';build_pack(source,mapping,mini)
            with zipfile.ZipFile(mini) as added:
                added_skin=json.loads(added.read(SKIN));added_provenance=json.loads(added.read(PROVENANCE))
                for name,value in added_skin['sprites'].items():
                    if name in skin['sprites'] and skin['sprites'][name]!=value:raise ValueError(name)
                    skin['sprites'][name]=value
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
