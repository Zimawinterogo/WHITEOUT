import functools, json, shutil, sys, copy, uuid, heapq, hashlib, io
from pathlib import Path
from nbt import nbt, region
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
