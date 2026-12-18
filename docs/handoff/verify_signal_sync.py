"""Check the actual output against the pre-sync snapshot and saved diff."""
import json, sys
from pathlib import Path
import signal_blocks as b
from signal_sync import encoded, layers
from nbt import region

source,b.dest,report=map(Path,sys.argv[1:])
plan=json.loads(report.read_text(encoding="utf8"))
changed=set()
for cycle,p,old,target in plan["changes"]:
    assert cycle>1 and b.read(*p)[:2]==tuple(target),p
    changed.add((p[0]//16,p[2]//16))
for f in source.glob("whiteout-*.json"):
    assert f.read_bytes()==(b.dest/f.name).read_bytes(),f.name
regions={}
for x,z in sorted(changed):
    k=x//32,z//32
    if k not in regions:regions[k]=region.RegionFile(str(source/f"region/r.{k[0]}.{k[1]}.mca"))
    a=regions[k].get_nbt(x%32,z%32)
    c=b.chunk(x,z)
    for tag in ("block_entities","block_ticks","fluid_ticks"):
        assert encoded(a[tag])==encoded(c[tag]),(x,z,tag)
    assert len({b.xyz(e) for e in c["block_entities"]})==len(c["block_entities"])
for n in range(1,11):
    dx,dz=b.off(n)
    for i in range(8):
        x,y,z=b.load("signal-sites")["5"]["stripe"+str(i)]
        x+=dx-384
        z+=dz-384
        assert b.read(x,y,z)[0]=="minecraft:white_concrete"
        assert b.read(x,y-1,z)[0] not in ("minecraft:air","minecraft:snow","minecraft:snow_block")
print("Verified",len(changed),"modified chunks, metadata and 80 supports")
