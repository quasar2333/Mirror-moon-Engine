"""A complete air-filled test volume resets obstacles when GameTest reuses a plot."""
import gzip
import struct
from pathlib import Path

def string(value):
    encoded=value.encode()
    return struct.pack('>H',len(encoded))+encoded

def tag(kind,name,payload):
    return bytes([kind])+string(name)+payload

def integer(value):
    return struct.pack('>i',value)

def list_tag(name,kind,values):
    return tag(9,name,bytes([kind])+integer(len(values))+b''.join(values))

blocks=[]
for x in range(18):
    for y in range(6):
        for z in range(18):
            blocks.append(list_tag('pos',3,[integer(x),integer(y),integer(z)])+
                          tag(3,'state',integer(0 if y==0 else 1))+b'\0')
payload=(tag(3,'DataVersion',integer(3465))+
         list_tag('size',3,[integer(18),integer(6),integer(18)])+
         list_tag('palette',10,[tag(8,'Name',string('minecraft:stone'))+b'\0',
                               tag(8,'Name',string('minecraft:air'))+b'\0'])+
         list_tag('blocks',10,blocks)+list_tag('entities',10,[])+b'\0')
output=Path(__file__).resolve().parents[1]/'src/main/resources/data/mirror_moon_engine/structures/test_arena.nbt'
output.write_bytes(gzip.compress(tag(10,'',payload),mtime=0))
print(f'Built {len(blocks)} explicit blocks, including air, in {output.name}')

# A separate tall, still finite volume lets multi-stage lightfoot exercise airborne paths.
flight=[]
for x in range(18):
    for y in range(16):
        for z in range(18):
            flight.append(list_tag('pos',3,[integer(x),integer(y),integer(z)])+
                          tag(3,'state',integer(0 if y==0 else 1))+b'\0')
payload=(tag(3,'DataVersion',integer(3465))+
         list_tag('size',3,[integer(18),integer(16),integer(18)])+
         list_tag('palette',10,[tag(8,'Name',string('minecraft:stone'))+b'\0',
                               tag(8,'Name',string('minecraft:air'))+b'\0'])+
         list_tag('blocks',10,flight)+list_tag('entities',10,[])+b'\0')
output.with_name('flight_arena.nbt').write_bytes(gzip.compress(tag(10,'',payload),mtime=0))

# Dedicated namespace separates the customer regressions from the 256-entry authoring capacity test.
feedback=output.parents[2]/"mirror_moon_feedback"/"structures"/"flight_arena.nbt"
feedback.parent.mkdir(parents=True,exist_ok=True)
feedback.write_bytes(output.with_name("flight_arena.nbt").read_bytes())
