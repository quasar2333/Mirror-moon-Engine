"""Add the original MainBarPanel assistant gear timeline, without changing old assets."""
import argparse,copy,hashlib,json,tempfile,zipfile
from pathlib import Path
from import_jx3_ui import build_pack
from map_jx3_backpack import mapping
from jx3_ui_formats import read_uitex
PREFIX='assets/mirror_moon_engine/'

def embed(source,previous,output):
    source,output=Path(source),Path(output)
    if output.exists():raise FileExistsError(output)
    mapped=mapping(source,'UI/Config/Default/MainBarPanel.ini','1.5.0.9976','mainbar')
    template=mapped['sprites']['mainbar/checkbox_assisant_normal']
    files={p.relative_to(source).as_posix().lower():p for p in source.rglob('*') if p.is_file()}
    atlas=read_uitex(files[template['originalAtlas'].lower()]);sprites={};frames=[]
    for index,frame in enumerate(atlas['animationGroups'][6]):
        key='mainbar/assistant_gear_'+str(index)
        item=dict(template);item.update(rect=atlas['frames'][frame['frame']],originalFrame=frame['frame'],originalSection='Animate_Gear');sprites[key]=item
        frames.append(dict(sprite=key,durationMillis=frame['duration']))
    mapped['sprites']=sprites;mapped['animations']={'mainbar/assistant_gear':{'frames':frames}}
    mapped['layouts']+=['UI/Config/Default/MainBarPanel.lua','UI/Config/Default/MobileSkillGrandPanel.lua']
    with tempfile.TemporaryDirectory(prefix='jx3-assistant-playback-',dir=output.parent) as directory:
        small=Path(directory)/'gear.zip';build_pack(source,mapped,small)
        with zipfile.ZipFile(previous) as old,zipfile.ZipFile(small) as controls:
            path=PREFIX+'ui/jx3_skin.json';skin=json.loads(old.read(path));addition=json.loads(controls.read(path))
            if set(addition['sprites'])&set(skin['sprites']):raise ValueError('Gear aliases already present')
            skin['sprites'].update(addition['sprites']);skin['animations'].update(addition['animations'])
            additions={}
            for name in controls.namelist():
                if name in [path,'pack.mcmeta']:continue
                raw=controls.read(name)
                if name in old.namelist():
                    if ('/source_layouts/' in name or '/textures/' in name) and old.read(name)!=raw:raise ValueError('Conflicting original bytes: '+name)
                else:additions[name]=raw
            additions[PREFIX+'ui/jx3_assistant_playback_sources.json']=json.dumps(mapped,ensure_ascii=False,indent=2).encode()
            with zipfile.ZipFile(output,'x') as new:
                new.comment=old.comment
                for info in old.infolist():new.writestr(copy.copy(info),json.dumps(skin,ensure_ascii=False,indent=2).encode() if info.filename==path else old.read(info.filename))
                for name,raw in additions.items():new.writestr(name,raw,compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output),bytes=output.stat().st_size,sha256=hashlib.sha256(output.read_bytes()).hexdigest(),addedEntries=sorted(additions),gearFrames=len(frames),originalLuaExecuted=False,fullUiComplete=False)

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for name in ['source','previous','output']:p.add_argument(name,type=Path)
    args=p.parse_args();print(json.dumps(embed(args.source,args.previous,args.output),ensure_ascii=False,indent=2))
