"""Restore ignored test fixtures from locally extracted original files, checking hashes."""
import argparse,hashlib,json
from pathlib import Path
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--source',type=Path,required=True)
args=parser.parse_args()
repository=Path(__file__).resolve().parent.parent
source=args.source.resolve()
manifest=json.loads((repository/'handoff/jx3/fixture-manifest.json').read_text(encoding='utf-8'))
prepared=[]
for value in manifest['fixtures']:
    path=(source/value['source']).resolve();destination=(repository/value['destination']).resolve()
    if not path.is_relative_to(source) or not destination.is_relative_to(repository):raise ValueError('Invalid fixture path')
    data=path.read_bytes()
    if hashlib.sha256(data).hexdigest()!=value['sha256']:raise ValueError('原文件版本/哈希不同，不能冒充参考回归样本：'+value['source'])
    if destination.exists() and destination.read_bytes()!=data:raise ValueError('保留已有不同样本；不要覆盖：'+value['destination'])
    prepared.append((destination,data))
for destination,data in prepared:
    destination.parent.mkdir(parents=True,exist_ok=True)
    if not destination.exists():destination.write_bytes(data)
print('已在本机恢复并校验',len(prepared),'个原资源样本；它们被Git忽略，不会上传。')
