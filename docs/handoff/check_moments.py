"""Offline landmark preflight on a closed SIGNAL-18 snapshot. Requires Python NBT."""
from pathlib import Path
import json, re, sys
import signal_blocks as b
b.dest=Path(sys.argv[1])
source=Path(__file__).resolve().parents[2]/"gradle/src/main/java/dev/whiteout/power/Moment.java"
blocks=dict(ROD="rotten_spruce_planks",SUPPER="spruce_planks",LOG="polished_andesite",
 COAT="blast_furnace",CAMP="grass_block",EXTRA="blast_furnace",PHONE="crated_spruce_planks",
 PAIR="framed_spruce_planks",TWIN="bookshelf",SIGNAL="spruce_slab",PRINT="spruce_planks",
 CUP="spruce_desk_chair",BOOK="spruce_desk_chair",GLASS="glass",HEARTH="furnace",
 STILL="grass_block",BOARD="spruce_planks",BOX="coal_barrel",HALF="dark_oak_wall_sign",OTHER="spruce_planks")
def name(x,y,z):return b.read(x,y,z)[0].split(':')[1]
def clear(x,y,z):
    v=name(x,y,z)
    return v in ("air","snow","light","lever","torch","ladder") or v.endswith(("_carpet","_door","_wall_sign"))
def check(pt,expected):
    got=name(*pt)
    if got!=expected:raise ValueError((pt,expected,got))
sites=json.loads((b.dest/"whiteout-signal-sites.json").read_text(encoding="utf8"))
if "investigation" not in sites["1"]:
    raise ValueError("Legacy map: SIGNAL investigation chain is disabled")

# Check actual blocks, not merely the presence of a region file.
expected_tasks=[
    "chiseled_copper", "chiseled_stone_bricks lever barrel", "lever lever",
    "lever chiseled_copper", "chiseled_stone_bricks chiseled_copper lever",
    "chiseled_copper fuse_panel", "chiseled_copper lever", "chiseled_copper lectern lever",
    "chiseled_copper lever", "chiseled_copper glass"]
script=source.with_name("Investigation.java").read_text(encoding="utf8")
chains=dict(re.findall(r"case (\d+) -> List.of\((.*?)\);",script,re.S))
for i,expected in enumerate(expected_tasks,1):
    dx,dz=b.off(i)
    check((8321+dx,73,(8441 if sites["1"]["exit"][2] in (8426,8428,8444) else 8414)+dz),"spruce_fence_gate")
    check((8320+dx,73,8448+dz),"black_concrete")
    coords=re.findall(r"new Task\((\d+),(\d+),(\d+)",chains[str(i)])
    for (x,y,z),block in zip(coords,expected.split(),strict=True):
        pt=int(x)+dx,int(y),int(z)+dz
        check(pt,block)
        if block in ("barrel","lectern","fuse_panel"):
            entities=b.chunk(pt[0]//16,pt[2]//16)["block_entities"]
            if not any(tuple(e[k].value for k in "xyz")==pt for e in entities):
                raise ValueError(("missing block entity",pt))
    for key,block in {"breaker":"lever","replica":"lever","model":"lever","notice":"lectern",
                      "left":"lever","right":"lever","panel":"lever","knock":"iron_door"}.items():
        if key in sites[str(i)]:check(tuple(sites[str(i)][key]),block)
print("Checked ten gate and boundary samples plus all investigation targets")
found=set()
for key,c,a,h,d in re.findall(r'([A-Z]+)\((\d+),(\d+),(\d+),(\d+)\)',source.read_text(encoding="utf8")):
    found.add(key)
    cycles=range(4 if key=="BOARD" else 2,11) if c=="0" else [int(c)]
    for i in cycles:
        dx,dz=b.off(i)
        x,y,z=int(a)+dx,int(h),int(d)+dz
        check((x,y,z),blocks[key])
        # Local clearance is not proof of a complete playable route.
        choices=[(u,v,w) for u in range(x-2,x+3) for w in range(z-2,z+3) for v in range(y-1,y+2)
                 if clear(u,v,w) and clear(u,v+1,w) and not clear(u,v-1,w)]
        if not choices:raise ValueError(("no nearby standing space",i,key))
        print(i,key,x,y,z,"nearby cells",len(choices))
if found!=set(blocks):raise ValueError("catalog drift")
for c in (5,6):
    dx,dz=b.off(c)
    for x in (8328,8329,8331):check((x+dx,75,8396+dz),"redstone_lamp")
check((8712,75,8776),"redstone_lamp")
check((9058,74,9115),"redstone_lamp")
for z in (8805,8806):
    for y in (73,74):check((9127,y,z),"iron_door")
