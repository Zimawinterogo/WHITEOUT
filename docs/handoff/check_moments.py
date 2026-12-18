"""Offline landmark preflight on a closed SIGNAL-18 snapshot. Requires Python NBT."""
from pathlib import Path
import re, sys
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
