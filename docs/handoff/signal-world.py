import functools, json, shutil, sys, copy, uuid, heapq, hashlib, io
from pathlib import Path
from nbt import nbt, region
source,dest=map(lambda x:Path(x).resolve(),sys.argv[1:3])
if dest.exists() or source in dest.parents: raise ValueError('new directory required')
shutil.copytree(source,dest,ignore=shutil.ignore_patterns('session.lock'))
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


def load(k):
    return json.loads((dest/f"whiteout-{k}.json").read_text(encoding="utf-8-sig"))
def save(k,obj):
    (dest/f"whiteout-{k}.json").write_text(json.dumps(obj,ensure_ascii=False,indent=2),encoding="utf8")
def off(i):
    return (i-1)%3*384,(i-1)//3*384
def entity(e):
    x,y,z=xyz(e)
    l=chunk(x//16,z//16)["block_entities"]
    l.tagID=10
    l.tags.append(e)
def stamp(i,x1,x2,z1,z2,y1,y2,sx=0,sz=0):
    dx,dz=off(i)
    for x in range(x1,x2+1):
        for z in range(z1,z2+1):
            tx,tz=x+sx,z+sz
            es=entities(tx,tz)
            es[:]=[e for e in es if not (xyz(e)[::2]==(tx,tz) and y1<=xyz(e)[1]<=y2)]
            for e in entities(x+dx,z+dz):
                if xyz(e)[::2]==(x+dx,z+dz) and y1<=xyz(e)[1]<=y2:
                    q=copy.deepcopy(e)
                    q["x"].value=tx;q["z"].value=tz
                    entity(q)
            for y in range(y1,y2+1):
                n,p=read(x+dx,y,z+dz)[:2]
                put((tx,y,tz),n,**p)
def block(x,y,z,n,**props):
    put((x,y,z),"minecraft:"+n,**props)
sites=load("signal-sites")
for i,sx,sz in [(4,-16,22),(7,-16,22),(10,14,82)]:
    for key,v in sites[str(i)].items():
        if key not in ("arrival","exit"):
            v[0]+=sx;v[2]+=sz
stamp(2,8325,8325,8308,8316,70,73)
stamp(2,8317,8317,8236,8236,70,72)
stamp(3,8382,8390,8416,8425,71,79)
stamp(4,8299,8313,8313,8327,69,84,-16,22)
stamp(7,8308,8308,8324,8324,74,74,-16,22)
stamp(5,8302,8310,8373,8382,69,85)
stamp(6,8407,8416,8364,8375,69,85)
stamp(9,8326,8342,8386,8398,69,84)
stamp(10,8297,8312,8322,8336,69,84,14,82)
for i in range(8):
    x,y,z=sites["5"]["stripe"+str(i)]
    stamp(5,x-384,x-384,z-384,z-384,y,y+3)
# Whiteout's scripted controls are fixed relative to the shared plot.
for c in ("4","7"):
    assert sites[c]["entry"][0]==8290
for x in (8325,8338,8339,8340,8341):
    for z in range(8391,8396):
        for y in range(73,78):
            if read(x,y,z)[0].split(":")[1] in ("dirt","grass_block","podzol","snow","snow_block","gravel","stone"):
                block(x,y,z,"air")
# Clear the station and service thresholds, without changing their walls.
for x,z in ((8290,8340),(8332,8389),(8306,8374),(8320,8405)):
    for t in range(1,6):
        for xx in range(x-1,x+2):
            for y in range(73,77):
                if read(xx,y,z-t)[0].split(":")[1] in ("dirt","grass_block","snow","snow_block","podzol","spruce_log","spruce_leaves"):
                    block(xx,y,z-t,"air")
            if t<=2 and read(xx,72,z-t)[0] in ("minecraft:air","minecraft:snow"):
                block(xx,72,z-t,"spruce_planks")
# Independent landmarks and reachable controls. No hidden item or rare drop is required.
objects={
 "yard":(8305,73,8311),"switch":(8386,73,8420),"fuse":(8385,73,8417),
 "dial":(8292,74,8346),"radio":(8290,74,8346),"post":(8306,74,8379),
 "watch":(8306,79,8380),"tape":(8330,73,8392),"relay":(8332,74,8395),
 "lamp":(8412,79,8372),"pane":(8410,74,8383),"box":(8357,72,8432),
 "station":(8332,73,8389),"lock":(8313,73,8414)}
for key,p in objects.items():print(key,p,read(*p)[0])
# Matching carved stones at the lookout and in the yard.
block(8292,74,8347,"spruce_planks")
block(8306,73,8379,"polished_andesite")
block(8306,74,8379,"chiseled_stone_bricks")
block(8324,71,8315,"spruce_planks")
block(8324,72,8315,"chiseled_stone_bricks")
for x,z in [(8335,8392),(8287,8344),(8307,8377),(8316,8411),(8409,8380),(8386,8425)]:
    block(x,73,z,"polished_andesite")
    block(x,74,z,"chiseled_copper")
# Restore the treeline inside the yard, keeping the gate approach clear.
for x,z,h in [(8327,8304,5),(8331,8306,6),(8335,8304,4),(8329,8310,4),(8334,8313,6),(8330,8316,5)]:
    floor=next((y for y in range(75,67,-1) if read(x,y,z)[0] in ("minecraft:grass_block","minecraft:dirt","minecraft:podzol")),None)
    if floor is None or any(read(x,y,z)[0] not in ("minecraft:air","minecraft:snow","minecraft:spruce_leaves") for y in range(floor+1,floor+h+2)):continue
    for y in range(1,h+1):block(x,floor+y,z,"spruce_log",axis="y")
    for y,r in [(h-2,2),(h-1,1),(h,1),(h+1,0)]:
        for xx in range(x-r,x+r+1):
            for zz in range(z-r,z+r+1):
                if abs(xx-x)+abs(zz-z)<=r+1 and read(xx,floor+y,zz)[0]=="minecraft:air":
                    block(xx,floor+y,zz,"spruce_leaves",persistent="true",waterlogged="false",distance="1")
# Verify each important target before cloning the common layout.
for i,keys in [(2,"gate"),(3,"breaker call"),(4,"model clue"),(5,"light"),(6,"light"),(7,"notice model replica"),(8,"panel entry"),(9,"panel clue entry"),(10,"left right knock")]:
    dx,dz=off(i)
    for k in keys.split():
        x,y,z=sites[str(i)][k];n=read(x-dx,y,z-dz)[0]
        print(i,k,n)
        assert n.split(":")[1]==dict(gate="spruce_fence_gate",entry="spruce_door",knock="iron_door",notice="lectern",clue="lectern").get(k,"lever")
# Use a continuous snow trail on actual walkable cells, not a straight line in world space.
@functools.cache
def ground(x,z):
    if not (8316<=x<=8416 and 8356<=z<=8446):return ()
    return tuple(y for y in range(68,77)
                 if read(x,y,z)[0].split(":")[1] in ("snow_block","grass_block","coarse_dirt","dirt","gravel","podzol","stone","spruce_planks","cobblestone","dirt_path","andesite","packed_ice","mossy_cobblestone","cobbled_deepslate")
                 and read(x,y+1,z)[0] in ("minecraft:air","minecraft:snow") and read(x,y+2,z)[0]=="minecraft:air")
def route(src,end):
    frontier=[(0,src)]
    prev={src:None};cost={src:0}
    while frontier:
        _,p=heapq.heappop(frontier)
        x,y,z=p
        if (x,z)==end:
            path=[]
            while p:
                path.append(p);p=prev[p]
            return path[::-1]
        for xx,zz in ((x+1,z),(x-1,z),(x,z-1),(x,z+1)):
            for yy in ground(xx,zz):
                if abs(y-yy)>1:continue
                q=xx,yy,zz
                w=cost[p]+1+abs(y-yy)*3
                if w<cost.get(q,1e9):
                    cost[q]=w;prev[q]=p
                    heapq.heappush(frontier,(w+abs(xx-end[0])+abs(zz-end[1]),q))
    raise ValueError(("no path",src,end,len(prev),min(prev,key=lambda p:abs(p[0]-end[0])+abs(p[2]-end[1]))))
path=route((8410,70,8378),(8320,8423))
print("footpath",len(path),path[::14],flush=True)
for x,y,z in path:
    if read(x,y+1,z)[0]=="minecraft:snow":block(x,y+1,z,"snow",layers="1")
# Overlay the road in the distance on every plot so the ending can use the same landscape.
# Translate all absolute block entity and scheduled tick positions with the template.
def shift(c,dx,dz):
    c["xPos"].value+=dx//16;c["zPos"].value+=dz//16
    for k in ("block_entities","block_ticks","fluid_ticks"):
        for e in c[k]:
            e["x"].value+=dx;e["z"].value+=dz
def write(cx,cz,c):
    area(cx//32,cz//32).write_chunk(cx%32,cz%32,c)
for cx,cz in dirty:
    c=chunk(cx,cz)
    c["isLightOn"]=nbt.TAG_Byte(value=0)
    if "Heightmaps" in c:del c["Heightmaps"]
    write(cx,cz,c)
chunk.cache_clear()
def book(c):
    e=next(e for e in c["block_entities"] if str(e["id"])=="minecraft:lectern" and e["x"].value==8290-2)
    pages=e["Book"]["components"]["minecraft:writable_book_content"]["pages"]
    pages[0]["raw"].value="Общий привод. Центральный рычаг даёт восемь секунд. За это время нажми соседний. Откроется створка напротив."
    pages[1]["raw"].value="Сначала заглуши передачу на станции. Пока горят три лампы, привод принимает чужие команды. Один фиксатор удержит только одну дверь."
    assert e["Book"]["count"].value==1
for cx in range(508,532):
    for cz in range(508,532):
        road=cz>=528
        c=chunk(cx,cz+(72 if road else 0))
        if road:shift(c,0,-1152)
        last=(0,0)
        for i in range(1,11):
            dx,dz=off(i)
            shift(c,dx-last[0],dz-last[1]);last=dx,dz
            if i==7 and (cx,cz)==(8288//16,8343//16):book(c)
            if i>1 or road:write(cx+dx//16,cz+dz//16,c)
    chunk.cache_clear()
    print("column",cx,flush=True)
# Bind each translated building to its own grid, preserving circuit isolation.
grids=load("grid-networks")
home=load("grid")
for i in range(2,11):
    dx,dz=off(i)
    for kind,original in [("home",home),("mill",grids["grids"]["circuit_2"]),("fish",grids["grids"]["circuit_3"])]:
        g=copy.deepcopy(original)
        for key in ("generator","panel","trigger","fuse"):
            if g.get(key+"X",0)>8000:
                g[key+"X"]+=dx;g[key+"Z"]+=dz
        for lamp in g["lamps"]:
            lamp["x"]+=dx;lamp["z"]+=dz
        grids["grids"][f"plot_{i:02d}_{kind}"]=g
save("grid-networks",grids)
zones=load("zones")
example=next(z for z in zones["zones"] if z["shelter"])
for i in range(1,11):
    dx,dz=off(i)
    for name,x,y,z,X,Y,Z in [("Дом",8302,72,8301,8317,80,8311),("Рыбак",8406,72,8384,8415,76,8392),
      ("Станция",8328,73,8390,8336,76,8396),("Лесничество",8286,73,8341,8294,76,8347),
      ("Резерв",8357,73,8421,8358,75,8422),("Цех",8355,72,8432,8357,74,8436)]:
        zone=copy.deepcopy(example)
        zone.update(id=str(uuid.uuid5(uuid.NAMESPACE_URL,f"whiteout/shelter/{i}/{name}")),name=f"{name} · {i:02d}",enabled=True,
            priority=40,x1=x+dx,y1=y,z1=z+dz,x2=X+dx,y2=Y,z2=Z+dz,x=(x+X)/2+dx,y=(y+Y)/2,z=(z+Z)/2+dz,exclusions=[],cuboid=True)
        zones["zones"].append(zone)
save("zones",zones)
forest=load("forest-loop")
for r in forest["routes"][:10]:
    r.update(y1=32,y2=159)
save("forest-loop",forest)
sites["6"]["clue"]=[9178,80,8767]
sites["6"]["window"]=[9178,72,8765]
sites["1"]["investigation"]=[8324,72,8315]
save("signal-sites",sites)
state=load("signal-progress")
assert state["cycle"]==1 and not state["b"] and load("lake-scene")["stage"]==0
def reset(p):
    p["playerGameType"].value=0
    for t,v in zip(p["Pos"],(8310.5,72.1,8309.5)):t.value=v
    for t in list(p["Rotation"])+list(p["Motion"]):t.value=0.
    for k in ("flying","mayfly","instabuild","invulnerable"):p["abilities"][k].value=0
    p["FallDistance"].value=0.
    p["Inventory"].tags[:]=[e for e in p["Inventory"] if str(e["id"])=="minecraft:compass"]
    p["SelectedItemSlot"].value=0
level=nbt.NBTFile(str(dest/"level.dat"))
level["Data"]["LevelName"].value="ИГРАТЬ | Whiteout — По следу сигнала"
level["Data"]["GameType"].value=0
reset(level["Data"]["Player"]);level.write_file(str(dest/"level.dat"))
file=str(dest/"playerdata"/(state["a"]+".dat"))
p=nbt.NBTFile(file);reset(p);p.write_file(file)
# Compare decompressed section data, including terrain, doors and every palette property.
area.cache_clear();chunk.cache_clear()
for cx in range(508,532):
    for cz in range(508,532):
        for i in range(1,11):
            dx,dz=off(i)
            c=chunk(cx+dx//16,cz+dz//16)
            assert (c["xPos"].value,c["zPos"].value)==(cx+dx//16,cz+dz//16)
            buf=io.BytesIO()
            c["sections"]._render_buffer(buf)
            if i==1:ref=buf.getvalue()
            else:assert buf.getvalue()==ref,(i,cx,cz)
            for e in c["block_entities"]:
                assert e["x"].value//16==cx+dx//16 and e["z"].value//16==cz+dz//16
    chunk.cache_clear()
print("verified 5760 chunks",flush=True)
(dest.parent.parent/"trail.json").write_text(json.dumps(path))
