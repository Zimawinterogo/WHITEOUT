"""Copy the stage-11 Key test snapshot into a new SOLO save. Usage: solo-return.py SOURCE OUTPUT."""
import functools
import json
import shutil
import sys
from pathlib import Path
from nbt import nbt, region
source, dest = map(lambda v: Path(v).resolve(), sys.argv[1:3])
if dest.exists() or source in dest.parents:
    raise ValueError("Use a new output path")
shutil.copytree(source,dest,ignore=shutil.ignore_patterns("session.lock"))

@functools.cache
def area(rx, rz):
    return region.RegionFile(str(dest / f"region/r.{rx}.{rz}.mca"))

@functools.cache
def chunk(cx, cz):
    return area(cx//32, cz//32).get_nbt(cx%32, cz%32)

dirty = set()
expected = {}

def read(x, y, z):
    c = chunk(x//16, z//16)
    s = next(a["block_states"] for a in c["sections"] if a["Y"].value == y//16)
    pal = s["palette"]
    bits = max(4, (len(pal)-1).bit_length())
    n = 64//bits
    index = (y%16)*256 + z%16*16 + x%16
    i, shift = index//n, index%n*bits
    state = pal[0 if len(pal)==1 else (s["data"].value[i] >> shift) & ((1<<bits)-1)]
    props = {k: str(state["Properties"][k]) for k in state["Properties"].keys()} if "Properties" in state else {}
    return str(state["Name"]), props, s, i, shift, bits

def put(pos, name, **props):
    old, prev, s, i, shift, bits = read(*pos)
    expected[pos] = name, props
    if (old, prev) == (name, props):
        return
    pal = s["palette"]
    state = nbt.TAG_Compound()
    state["Name"] = nbt.TAG_String(value=name)
    state["Properties"] = nbt.TAG_Compound()
    for k, v in props.items():
        state["Properties"][k] = nbt.TAG_String(value=v)
    if "data" not in s:
        assert len(pal)==1
        s["data"]=nbt.TAG_Long_Array()
        s["data"].value=[0]*256
    data = s["data"].value
    def same(entry):
        return str(entry["Name"])==name and "Properties" in entry and {k:str(entry["Properties"][k]) for k in entry["Properties"].keys()}==props
    index = next((j for j,entry in enumerate(pal) if same(entry)),len(pal))
    if index == len(pal):
        if index == 1 << bits:
            old_n = 64//bits
            n = 64//(bits+1)
            packed = [0]*((4096+n-1)//n)
            for j in range(4096):
                v = (data[j//old_n] >> ((j%old_n)*bits)) & ((1<<bits)-1)
                packed[j//n] |= v << ((j%n)*(bits+1))
            s["data"].value = data = [(v+(1<<63))%(1<<64)-(1<<63) for v in packed]
            j = i*old_n + shift//bits
            bits += 1
            i,shift = j//n,j%n*bits
        pal.tags.append(state)
    value = (data[i] & ~(((1<<bits)-1)<<shift)) | (index<<shift)
    data[i] = (value + (1<<63)) % (1<<64) - (1<<63)
    dirty.add((pos[0]//16, pos[2]//16))

def entities(x,z):
    return chunk(x//16,z//16)["block_entities"].tags

def xyz(e):
    return tuple(e[k].value for k in "xyz")

def copy_block(x,y,z,dx,dz):
    pos=x+dx,y,z+dz
    name,props=read(x,y,z)[:2]
    if read(*pos)[:2]!=(name,props):
        put(pos,name,**props)

net=dest/"whiteout-grid-networks.json"
network=json.loads(net.read_text(encoding="utf8"))
story=json.loads((dest/"whiteout-signal-progress.json").read_text(encoding="utf8"))
assert story["cycle"]==1 and not story["b"]
scene=json.loads((dest/"whiteout-lake-scene.json").read_text(encoding="utf8"))
assert scene["stage"]==11 and scene["tracksFound"]
for i in range(10):
    dx,dz=i%3*384,i//3*384
    grid=network["grids"]["circuit_3" if not i else f"plot_{i+1:02d}_fish"]
    if i:
        for x in range(8356,8360):
            for y in range(71,77):
                for z in range(8420,8424):
                    if (x,y,z) not in [(8357,73,8422),(8357,75,8422)]:
                        copy_block(x,y,z,dx,dz)
        for x in range(8412,8416):
            for y in range(69,72):
                for z in range(8386,8394):
                    if read(x,y,z)[0] in ("minecraft:air","whiteout:rotten_spruce_planks"):
                        if read(x+dx,y,z+dz)[0] in ("minecraft:dirt","minecraft:stone_bricks","whiteout:rotten_spruce_planks"):
                            copy_block(x,y,z,dx,dz)
    for z in (8421,8422):
        for y in (73,74):
            pos=8359+dx,y,z+dz
            name,props=read(*pos)[:2]
            assert name=="minecraft:iron_door"
            props["open"]="true"
            put(pos,name,**props)
    ox,oz=8375+dx,8414+dz
    nx,nz=8357+dx,8422+dz
    assert read(nx,73,nz)[0]=="minecraft:air"
    dev,=[e for e in entities(ox,oz) if xyz(e)==(ox,76,oz)]
    entities(ox,oz).remove(dev)
    for k,v in zip("xyz",(nx,73,nz)):
        dev[k].value=v
    chunk(nx//16,nz//16)['block_entities'].tagID=10
    entities(nx,nz).append(dev)
    name,props=read(ox,76,oz)[:2]
    assert name=="whiteout:old_generator"
    props["facing"]="east"
    put((nx,73,nz),name,**props)
    for x in range(8372,8377):
        for z in range(8413,8416):
            for y in range(76,80):
                pos=x+dx,y,z+dz
                if read(*pos)[0] in ("minecraft:iron_bars","minecraft:iron_door","whiteout:old_generator","minecraft:spruce_slab"):
                    put(pos,"minecraft:air")
    grid.update(generatorX=nx,generatorY=73,generatorZ=nz)
    lamp=dict(dimension="minecraft:overworld",x=nx,y=75,z=nz,original="minecraft:lantern",
              vanilla=True,properties=dict(hanging="true",waterlogged="false"))
    grid["lamps"].append(lamp)
    for fixture in grid["lamps"]:
        pos=tuple(fixture[k] for k in "xyz")
        name,props=read(*pos)[:2]
        if pos==(nx,75,nz):
            name="whiteout:linked_lantern"
            props=lamp["properties"].copy()
        if "lit" in props or name=="whiteout:linked_lantern":
            props["lit"]=str(grid["generatorRunning"] and grid["panelFuse"] and not grid["panelBurnt"]).lower()
            put(pos,name,**props)
    print("room",i+1,flush=True)
    mill=network["grids"]["circuit_2" if not i else f"plot_{i+1:02d}_mill"]
    for x in (8365,8373):
        pos=x+dx,74,8431+dz
        name,props=read(*pos)[:2]
        if name=="minecraft:lantern":
            mill["lamps"].append(dict(lamp,x=pos[0],y=74,z=pos[2],properties=props.copy()))
            put(pos,"whiteout:linked_lantern",**props,lit=str(mill["generatorRunning"] and mill["panelFuse"] and not mill["panelBurnt"]).lower())
    if i:
        # Restore the western clearing. Stop before the offset house at X=8259.
        boxes=[(8230,8256,8294,8324)]
        if i==1:
            boxes.append((8282,8295,8303,8314))
        for x0,x1,z0,z1 in boxes:
            for x in range(x0,x1):
                for z in range(z0,z1):
                    es=entities(x+dx,z+dz)
                    for e in list(es):
                        ex,ey,ez=xyz(e)
                        if (ex,ez)==(x+dx,z+dz) and 70<=ey<91:
                            assert str(e["id"])=="minecraft:sign" and "Дом № 6" in str(e["front_text"]["messages"])
                            es.remove(e)
                    for y in range(70,91):
                        copy_block(x,y,z,dx,dz)
net.write_text(json.dumps(network,ensure_ascii=False,indent=2),encoding="utf8")
# A shallow trail across snow, following the west side of the mill.
points=[(8410,8378),(8406,8375),(8401,8375),(8397,8378),(8395,8385),(8395,8395),(8399,8402),(8398,8411),(8390,8424),(8384,8431),(8379,8442),(8369,8446),(8350,8446),(8338,8440),(8328,8433),(8320,8423)]
trail=[]
for (x,z),(xx,zz) in zip(points,points[1:]):
    n=max(abs(xx-x),abs(zz-z))
    for k in range(n):
        tx,tz=round(x+(xx-x)*k/n),round(z+(zz-z)*k/n)
        for y in range(76,67,-1):
            if read(tx,y,tz)[0]!="minecraft:snow":continue
            if read(tx,y-1,tz)[0].split(":")[-1] not in ("grass_block","dirt","coarse_dirt","snow_block","podzol","gravel"):continue
            if read(tx,y+1,tz)[0]!="minecraft:air":continue
            put((tx,y,tz),"minecraft:air")
            put((tx,y-1,tz),"minecraft:coarse_dirt" if len(trail)%3 else "minecraft:gravel")
            trail.append((tx,y,tz))
            break
print("tracks",len(trail))
for cx,cz in dirty:
    c=chunk(cx,cz)
    c["isLightOn"]=nbt.TAG_Byte(value=0)
    area(cx//32,cz//32).write_chunk(cx%32,cz%32,c)
chunk.cache_clear()
area.cache_clear()
for pos,wanted in expected.items():
    assert read(*pos)[:2]==wanted,pos
for i in range(10):
    dx,dz=i%3*384,i//3*384
    assert any(xyz(e)==(8357+dx,73,8422+dz) for e in entities(8357+dx,8422+dz))
    assert read(8309+dx-(42 if i>=2 else 0),72,8316+dz)[0]=="furniture:spruce_dresser"
level=dest/"level.dat"
data=nbt.NBTFile(str(level))
root=data["Data"]
root["LevelName"].value="ИГРАТЬ | Whiteout — SOLO · Возвращение в лес"
root["GameType"].value=0
def resume(p):
    p["playerGameType"].value=0
    for tag,value in zip(p["Pos"],(8320.5,72.,8418.5)):
        tag.value=value
    for tag in list(p["Motion"])+list(p["Rotation"]):
        tag.value=0.
    for k in ("flying","mayfly","instabuild","invulnerable"):
        p["abilities"][k].value=0
    p["FallDistance"].value=0.
resume(root["Player"])
data.write_file(str(level))
player=dest/"playerdata"/(story["a"]+".dat")
p=nbt.NBTFile(str(player))
resume(p)
p.write_file(str(player))
print("verified",len(expected),len(dirty))

# Fail before installation if a fixture has two owners or an unpowered grid is lit.
grids=json.loads(net.read_text(encoding="utf8"))["grids"]
grids["main"]=json.loads((dest/"whiteout-grid.json").read_text(encoding="utf8"))
seen=set()
for grid in grids.values():
    for light in grid["lamps"]:
        pos=tuple(light[k] for k in "xyz")
        assert pos not in seen,pos
        seen.add(pos)
        name,props=read(*pos)[:2]
        assert name==light["original"] or (light["vanilla"] and name=="whiteout:linked_lantern"),pos
        assert grid["generatorRunning"] or props.get("lit")!="true",pos
assert read(8701,71,8236)[0]=="minecraft:barrel"
print("checked",len(seen),"lights on",len(grids),"networks")
