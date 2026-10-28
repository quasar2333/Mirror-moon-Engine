"""Read the original enum_ui literal mark atlas/list without executing Lua."""
import hashlib
from pathlib import Path
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_uitex


def original_marks(enum_path, atlas_path):
    data=Path(enum_path).read_bytes();reader=Reader(data);reader.function()
    if reader.offset!=len(data):raise ValueError('Trailing enum bytecode')
    code,constants=reader.bytecode[0];found={};ranges={}
    for pc,op in enumerate(code):
        if op&63!=9:continue
        b,c=(op>>23)&511,(op>>14)&511
        if not b&256:continue
        key=constants[b&255]
        if key=='PARTY_MARK_ICON_PATH' and c&256:
            found[key]=constants[c&255];ranges[key]=[pc,pc]
        elif key=='PARTY_MARK_ICON_FRAME_LIST' and not c&256:
            append=code[pc-1];count=(append>>23)&511;start=pc-count-2
            if not (append&63==34 and (append>>6)&255==c and (append>>14)&511==1 and 1<=count<=50 and start>=0):
                raise ValueError('Mark frame list is not a contiguous literal array')
            table=code[start]
            if not (table&63==10 and (table>>6)&255==c):raise ValueError('Missing original frame table')
            frames=[]
            for i,load in enumerate(code[start+1:pc-1]):
                if not(load&63==1 and (load>>6)&255==c+i+1):raise ValueError('Nonliteral mark frame')
                value=constants[load>>14]
                if type(value) is not float or value!=int(value):raise ValueError('Noninteger mark frame')
                frames.append(int(value))
            found[key]=frames;ranges[key]=[start,pc]
    if set(found)!={'PARTY_MARK_ICON_PATH','PARTY_MARK_ICON_FRAME_LIST'}:raise ValueError('Original mark data missing')
    atlas=read_uitex(Path(atlas_path))
    return {'enumSha256':hashlib.sha256(data).hexdigest(),'luaExecuted':False,'instructionRanges':ranges,
            'atlas':found['PARTY_MARK_ICON_PATH'],'atlasSha256':hashlib.sha256(Path(atlas_path).read_bytes()).hexdigest(),
            'texture':atlas['texture'],'marks':[{'index':i+1,'frame':f,'rect':atlas['frames'][f]} for i,f in enumerate(found['PARTY_MARK_ICON_FRAME_LIST'])]}
