"""Build a local resource pack; report differences from the tested reference client."""
import argparse,hashlib,json
from pathlib import Path
from import_jx3_ui import build_pack
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--source',type=Path,required=True)
parser.add_argument('--client-version',required=True,help='实际本机剑网三资源版本，不要填写参考版本冒充实际版本')
parser.add_argument('--output',type=Path,default=Path('local-jx3/jx3-ui-local.zip'))
parser.add_argument('--include-material-research',action='store_true',help='加入第11阶段原模型/静态材质研究；完整特效仍未实现')
args=parser.parse_args()
repository=Path(__file__).resolve().parent.parent
source=args.source.resolve()
reference=json.loads((repository/'handoff/jx3/resource-reference-manifest.json').read_text(encoding='utf-8'))
missing=[];changed=[]
files=reference['requiredFiles']
if args.include_material_research:
    files=files+json.loads((repository/'handoff/jx3/material-reference-manifest.json').read_text(encoding='utf-8'))['additionalFiles']
for value in files:
    p=(source/value['path']).resolve()
    if not p.is_relative_to(source):raise ValueError('Invalid resource path')
    if not p.is_file():missing.append(value['path']);continue
    if hashlib.sha256(p.read_bytes()).hexdigest()!=value['sha256']:changed.append(value['path'])
if missing:
    print('还缺',len(missing),'个当前映射必需文件：\n'+'\n'.join(missing));raise SystemExit(2)
mapping_name='jx3-ui-9976-dev14.json' if args.include_material_research else 'jx3-ui-9976-dev13.json'
mapping=json.loads((repository/'examples/acceptance'/mapping_name).read_text(encoding='utf-8'))
if args.include_material_research:
    mapping.update(json.loads((repository/'examples/acceptance/jx3-ui-9976-dev15-materials.json').read_text(encoding='utf-8')))
mapping.update(json.loads((repository/'examples/acceptance/jx3-runtime-defaults.json').read_text(encoding='utf-8')))
mapping['clientVersion']=args.client_version
result=build_pack(source,mapping,args.output)
report={**result,'referenceHashChanges':changed,'mappingRequiresRevalidation':bool(changed),
        'nativeGameValidation':'pending for this locally rebuilt pack','originalLuaExecuted':False}
report['materialResearchIncluded']=args.include_material_research
report['fullEffectImplemented']=False
args.output.with_suffix('.verification.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print(json.dumps(report,ensure_ascii=False,indent=2))
if changed:print('本机原文件与9976参考有变化；重新检查UITex/INI映射并运行游戏验收，不能直接沿用旧版本通过结论。')
