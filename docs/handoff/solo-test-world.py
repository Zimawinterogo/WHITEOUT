"""Make a new SOLO test save. Never edit the source save. Requires Python NBT."""
import functools
import json
import re
import shutil
import sys
from pathlib import Path
from nbt import nbt, region

src = Path("saves/world").resolve()
dest = Path(sys.argv[1]).resolve()
if dest.exists() or src in dest.parents:
    raise ValueError("Choose an unused output directory outside saves/world")
shutil.copytree(src, dest, ignore=shutil.ignore_patterns("session.lock"))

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

grids = json.loads((dest/"whiteout-grid-networks.json").read_text(encoding="utf8"))["grids"]
grids["main"] = json.loads((dest/"whiteout-grid.json").read_text(encoding="utf8"))
seen = set()
for grid in grids.values():
    assert not grid["generatorRunning"]
    for f in grid["lamps"]:
        pos = f["x"], f["y"], f["z"]
        assert pos not in seen
        seen.add(pos)
        name, props = read(*pos)[:2]
        if name == "minecraft:lantern":
            name = "whiteout:linked_lantern"
        assert name == f["original"] or (f["vanilla"] and name == "whiteout:linked_lantern")
        props["lit"] = "false"
        put(pos, name, **props)

sites = json.loads((dest/"whiteout-signal-sites.json").read_text(encoding="utf8"))
script = Path("gradle/src/main/java/dev/whiteout/power/SignalScript.java").read_text(encoding="utf8")
for cycle in range(2,11):
    line = next(line for line in script.splitlines() if f"case {cycle}->List.of" in line)
    points = sites[str(cycle)]
    for kind, key in re.findall(r'(reach|use)\("([^"]+)', line):
        name = read(*points[key])[0]
        if kind == "use":
            expected_type = {"gate":"spruce_fence_gate","clue":"lectern","notice":"lectern"}.get(key,"lever")
            assert name == "minecraft:"+expected_type, (cycle,key,name)
        print(cycle,kind,key,points[key],name)
for n,key in [(3,"breaker"),(7,"model"),(7,"replica"),(10,"left"),(10,"right"),(10,"knock")]:
    assert read(*sites[str(n)][key])[0] == ("minecraft:iron_door" if key=="knock" else "minecraft:lever"), (n,key)

for i in range(10):
    dx, dz = i%3*384, i//3*384
    # Check shared anchors without overwriting authored anomalies or block entities.
    for x,y,z,kind in [(8381,71,8366,"cobbled_deepslate"),(8411,72,8383,"exposed_copper_door"),
                       (8402,72,8392,"fuse_panel"),(8404,71,8392,"old_generator"),
                       (8357,73,8436,"fuse_panel"),(8355,72,8436,"old_generator"),
                       (8410,80,8383,"glass_pane"),(8390,70,8425,"dirt")]:
        assert read(x+dx,y,z+dz)[0].split(":")[-1]==kind,(i+1,x,y,z)
    home = grids["main" if not i else f"plot_{i+1:02d}_home"]
    shift = home["panelX"]-dx-8311
    assert read(8309+dx+shift,72,8316+dz)[0].endswith(":spruce_dresser")
    if shift:
        print("Existing home offset",i+1,shift)
    assert read(8357+dx,72,8432+dz)[0]=="minecraft:barrel"
    assert read(8375+dx,76,8414+dz)[0]=="whiteout:old_generator"
    assert read(8372+dx,75,8413+dz)[1]["type"]=="top"
    for x in range(8372,8377):
        for z in range(8413,8416):
            for y in range(76,80):
                pos = x+dx,y,z+dz
                if x not in (8372,8376) and z!=8415 and y!=79:
                    continue
                old = read(*pos)[0]
                assert old in ("minecraft:air","minecraft:iron_bars"), (pos,old)
                if x==8372 and z==8413 and y<78:
                    put(pos,"minecraft:iron_door",half="lower" if y==76 else "upper",
                        facing="east",open="false" if i==0 else "true",hinge="left",powered="false")
                elif y==79:
                    put(pos,"minecraft:spruce_slab",type="bottom",waterlogged="false")
                else:
                    put(pos,"minecraft:iron_bars",waterlogged="false",
                        north=str(z>8413 and x in (8372,8376) or z==8413).lower(),
                        south=str(z<8415 and x in (8372,8376)).lower(),
                        east=str(z==8415 and x<8376).lower(),west=str(z==8415 and x>8372).lower())

for cx,cz in dirty:
    c = chunk(cx,cz)
    c["isLightOn"] = nbt.TAG_Byte(value=0)
    area(cx//32,cz//32).write_chunk(cx%32,cz%32,c)
chunk.cache_clear()
area.cache_clear()
for pos, wanted in expected.items():
    assert read(*pos)[:2]==wanted, pos
level = str(dest/"level.dat")
data = nbt.NBTFile(level)
data["Data"]["LevelName"].value = "ИГРАТЬ | Whiteout — SOLO · Ключ и свет"
data.write_file(level)
print("Verified",len(seen),"fixtures,",len(dirty),"modified chunks, 10 platforms")
