"""Three-way SIGNAL-18 block merge. Input must be a closed, independent snapshot."""
import argparse, json, shutil, copy, io
from pathlib import Path
from nbt import region, nbt
import signal_blocks as b

def encoded(n):
    f=io.BytesIO()
    n._render_buffer(f)
    return f.getvalue()

def layers(c):
    return {s["Y"].value:s["block_states"] for s in c["sections"] if "block_states" in s}

def state(s,i):
    p=s["palette"]
    bits=max(4,(len(p)-1).bit_length())
    n=64//bits
    v=p[0 if len(p)==1 else (s["data"].value[i//n]>>(i%n*bits))&((1<<bits)-1)]
    return str(v["Name"]),{k:str(t) for k,t in v["Properties"].items()} if "Properties" in v else {}

def sync(src,base,out):
    if out:
        if out.exists() or any(x in out.parents for x in (src,base)):
            raise ValueError("Use a new sibling directory")
        shutil.copytree(src,out,ignore=shutil.ignore_patterns("session.lock"))
    b.dest=out or src
    report=dict(changes=[],protected=[],metadata=[],snow=[],lamps=[],black=[],nbt_review=[])
    for key in ("zones","signal-sites","forest-loop","grid-networks","grid","lake-scene","signal-progress"):
        file="whiteout-"+key+".json"
        if (src/file).read_bytes()!=(base/file).read_bytes():
            report["metadata"].append(key)
    grids=list(b.load("grid-networks")["grids"].values())+[b.load("grid")]
    for g in grids:
        for lamp in g["lamps"]:
            pos=tuple(lamp[k] for k in "xyz")
            actual=b.read(*pos)[0]
            if actual not in (lamp["original"],"whiteout:linked_lantern"):
                report["lamps"].append([pos,actual,lamp["original"]])
    regions={}
    for cx in range(508,532):
        for cz in range(508,532):
            key=cx//32,cz//32
            if key not in regions:
                regions[key]=region.RegionFile(str(base/f"region/r.{key[0]}.{key[1]}.mca"))
            old=regions[key].get_nbt(cx%32,cz%32)
            new=b.chunk(cx,cz)
            before,after=layers(old),layers(new)
            bes={b.xyz(e):e for e in new["block_entities"]}
            prev={b.xyz(e):e for e in old["block_entities"]}
            for pos in prev.keys()|bes.keys():
                if pos not in bes or pos not in prev or encoded(prev[pos])!=encoded(bes[pos]):
                    report["nbt_review"].append(pos)
            for sy,s in after.items():
                diff=encoded(s)!=encoded(before[sy])
                black=any(str(v["Name"])=="minecraft:black_concrete" for v in s["palette"])
                if not diff and not black:continue
                for i in range(4096):
                    x,y,z=cx*16+i%16,sy*16+i//256,cz*16+i//16%16
                    target=state(s,i)
                    if target[0]=="minecraft:black_concrete":report["black"].append((x,y,z))
                    if not diff:continue
                    original=state(before[sy],i)
                    if target==original:continue
                    if original[0].startswith("whiteout:") or target[0].startswith("whiteout:"):continue
                    if y<32 or y>159 or target[0] in ("minecraft:lava","minecraft:water"):continue
                    if target[0]==original[0] and any(k in target[1] for k in ("open","powered","lit","distance","age","snowy")):continue
                    if "copper_door" in target[0] and "copper_door" in original[0]:continue
                    if {original[0],target[0]}=={"minecraft:grass_block","minecraft:dirt"}:continue
                    if target[0] in ("minecraft:snow","minecraft:snow_block","minecraft:powder_snow"):
                        report["snow"].append([(x,y,z),original[0],target[0]])
                        continue
                    for cycle in range(2,11):
                        dx,dz=b.off(cycle)
                        p=x+dx,y,z+dz
                        actual=b.read(*p)[:2]
                        if actual==target:continue
                        row=[cycle,p,actual,target]
                        if actual!=original or (x,y,z) in prev or (x,y,z) in bes or any(b.xyz(e)==p for e in b.entities(p[0],p[2])):
                            report["protected"].append(row)
                            continue
                        report["changes"].append(row)
                        if out:b.put(p,target[0],**target[1])
        for xx,zz in b.dirty:
            c=b.chunk(xx,zz)
            c["isLightOn"]=nbt.TAG_Byte(value=0)
            if "Heightmaps" in c:del c["Heightmaps"]
            b.area(xx//32,zz//32).write_chunk(xx%32,zz%32,c)
        b.dirty.clear()
        b.chunk.cache_clear()
    return report

if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    for k in ("source","baseline","report"):parser.add_argument(k,type=Path)
    mode=parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--dry-run",action="store_true")
    mode.add_argument("--output",type=Path)
    a=parser.parse_args()
    roots=[a.source.resolve(),a.baseline.resolve()]
    if a.output:roots.append(a.output.resolve())
    if a.report.exists() or any(root in a.report.resolve().parents for root in roots):parser.error("new external report required")
    result=sync(*roots[:2],a.output.resolve() if a.output else None)
    a.report.write_text(json.dumps(result,ensure_ascii=False),encoding="utf8")
    print({k:len(v) for k,v in result.items()})
