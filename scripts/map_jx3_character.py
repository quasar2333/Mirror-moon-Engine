"""Original CharInfoMore checkbox frames from UpdateAttrState; no script execution."""
from jx3_ui_formats import read_uitex, read_layout
from analyze_jx3_lua51 import Reader
from pathlib import Path
import hashlib
import struct


def original_equipment_score_rules(source):
    """Read fixed PE data and literal Lua bands, never load or execute native client code."""
    directory=Path(source).parent/'client-read/bin/zhcn_hd/bin64'
    expected={'SO3ItemHouseX64.dll':'57c372f2a4d9d62e24529e46e4416783d779e3d392b63f09eefaf342718d88a4',
              'JX3LogicEditOperationX64.dll':'cb34b0ee46fbb0662d6e6f436bd4052cfec1c708670939e6dc4505f96d7b37c9'}
    binaries={};readers={}
    for name,sha in expected.items():
        raw=(directory/name).read_bytes()
        if hashlib.sha256(raw).hexdigest()!=sha:raise ValueError('Original equipment score binary revision changed')
        pe=struct.unpack_from('<I',raw,60)[0];count=struct.unpack_from('<H',raw,pe+6)[0]
        header=pe+24+struct.unpack_from('<H',raw,pe+20)[0];base=struct.unpack_from('<Q',raw,pe+48)[0]
        sections=[struct.unpack_from('<IIII',raw,header+i*40+8) for i in range(count)]
        def data(address,fmt,raw=raw,base=base,sections=sections):
            for size,rva,stored,offset in sections:
                if base+rva<=address and address+struct.calcsize('<'+fmt)<=base+rva+stored:
                    return struct.unpack_from('<'+fmt,raw,offset+address-base-rva)
            raise ValueError('Original score datum is outside PE sections')
        readers[name]=data;binaries[name]={'sha256':sha,'bytes':len(raw)}
    score=readers['SO3ItemHouseX64.dll'];logic=readers['JX3LogicEditOperationX64.dll']
    path=Path(source)/'UI/Script/Item.lua';reader=Reader(path.read_bytes());reader.function()
    prototype=next(p for p in reader.prototypes if p['definition']=='GetEquipScoresLevel')
    bands=[]
    for literal in prototype['literalTableAssignments']:
        if literal['key']=='nLow':bands.append({})
        if literal['key'] in ('nLow','nHigh','nImageFrame'):bands[-1][literal['key']]=literal['value']
    if len(bands)!=11 or any(set(b)!=set(('nLow','nHigh','nImageFrame')) for b in bands):
        raise ValueError('Original score badge literal bands changed')
    return {'sourceBinaries':binaries,'quality':list(score(0x180040408,'6d')),'subtype':list(score(0x180040440,'31d')),
            'rounding':score(0x18003ef30,'d')[0],'doubleWeaponCoefficient':logic(0x1808fa048,'f')[0],
            'badgeBands':bands,'originalGameStarted':False,'originalCodeExecuted':False}


def character_score_states(source,files,mapping):
    layout=read_layout(files['ui/config/default/charinfo.ini']);section=layout['Image_Equipment']
    path=files[section['Image'].replace('\\','/').casefold()];atlas=read_uitex(path)
    image=path.relative_to(source).parent/atlas['texture']
    texture=files.get(image.as_posix().casefold()) or files.get(image.with_suffix('.dds').as_posix().casefold())
    if texture is None:raise FileNotFoundError('Original equipment score badge image is missing')
    for frame in range(17,24):
        mapping['sprites']['charinfo/score_badge_'+str(frame)]={
            'source':texture.relative_to(source).as_posix(),'rect':atlas['frames'][frame],
            'originalAtlas':path.relative_to(source).as_posix(),'originalFrame':frame,
            'originalRole':'Item.GetEquipScoresLevel / CharInfo.UpdateEquipScores'}
    mapping['layouts'].append(path.relative_to(source).as_posix())


def original_rating_rules(source):
    """Read literal captures, not Lua execution, from the exact implemented source chunk."""
    path=Path(source)/'UI/Config/Default/CharInfoMore.lua';raw=path.read_bytes();sha=hashlib.sha256(raw).hexdigest()
    if sha!='39660c283ba909628d513ec59381f25ec3d58001749c5d46a5bfdd4ee712298f':
        raise ValueError('Original rating source revision is unsupported')
    class TreeReader(Reader):
        def __init__(self,data):
            super().__init__(data);self.children={};self.stack=[]
        def function(self,depth=0,inherited=None):
            index=len(self.prototypes)
            if self.stack:self.children.setdefault(self.stack[-1],[]).append(index)
            self.stack.append(index)
            try:return super().function(depth,inherited)
            finally:self.stack.pop()
    reader=TreeReader(raw);reader.function();code,constants=reader.bytecode[0];registers={};bindings={}
    for pc,op in enumerate(code):
        kind=op&63;register=op>>6&255
        if kind==1:registers[register]=constants[op>>14]
        if kind==36:
            child=reader.children[0][op>>14];captures=[]
            for capture in code[pc+1:pc+1+reader.prototypes[child]['upvalues']]:
                if capture&63!=0:raise ValueError('Unknown root rating capture')
                captures.append(registers[capture>>23&511])
            bindings[child]=captures;registers[register]={'prototype':child}
    names={'critical':'MSG_CRITICALSTRIKE_TITLE','criticalDamage':'MSG_CRITICALSTRIKE_DAMAGE_TITLE',
           'overcome':'MSG_PHYSICS_OVERCOME_DOWN','haste':'MSG_SKILL_CAST_SPEED_UP'}
    coefficients={};functions={}
    for key,marker in names.items():
        found=[i for i,p in enumerate(reader.prototypes) if marker in p['stringConstants'] and i in bindings and len(bindings[i])==3 and isinstance(bindings[i][2],(int,float))]
        if len(found)!=1:raise ValueError('Original rating function is ambiguous')
        index=found[0];coefficients[key]=bindings[index][2];functions[key]=index
    show=next(i for i,p in enumerate(reader.prototypes) if p['definition']=='GetShowValue')
    coefficients['strain']=bindings[show][6]
    level=bindings[functions['critical']][0]['prototype']
    if reader.prototypes[level]['stringConstants']!=['GetClientPlayer','nLevel']:
        raise ValueError('Rating curve no longer reads the actual player level')
    return {'source':path.relative_to(source).as_posix(),'sha256':sha,'bytes':len(raw),
            'coefficients':coefficients,'functions':functions,'levelPrototype':level,'levelConstants':reader.prototypes[level]['numberConstants'],
            'originalGameStarted':False,'originalLuaExecuted':False}


def character_attribute_states(source, files, mapping):
    path = files['ui/image/uitimate/uicommon/button4.uitex']
    atlas = read_uitex(path)
    image = path.relative_to(source).parent / atlas['texture']
    texture = files.get(image.as_posix().casefold()) or files.get(image.with_suffix('.dds').as_posix().casefold())
    if texture is None:
        raise FileNotFoundError('Original character checkbox texture is missing')
    for frame in (0, 1, 4, 5):
        mapping['sprites']['charinfomore/check_' + str(frame)] = {
            'source': texture.relative_to(source).as_posix(), 'rect': atlas['frames'][frame],
            'originalAtlas': path.relative_to(source).as_posix(), 'originalFrame': frame,
            'originalRole': 'CharInfoMore.UpdateAttrState checked0/hover1; unchecked4/hover5'}
    mapping['layouts'].append(path.relative_to(source).as_posix())
