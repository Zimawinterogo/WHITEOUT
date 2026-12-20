"""C1 only. Call improve(out) on the staging directory, never a live save."""
from session02 import Path, plot, update, save, name, block, states, np

def improve(out):
    out=Path(out)
    assert not (out/'session.lock').exists()
    X,Z=8224,8224
    a,be=plot(out,X,Z,192,48)
    t=a.copy()

    def put(x,y,z,key,allowed=('air','snow'),**props):
        assert (x,y,z) not in be
        k=y,z-Z,x-X
        assert name(a[k]) in allowed,(x,y,z,name(a[k]))
        t[k]=block('minecraft:'+key,**props)

    def facing(x,y,z,color,side='south'):
        put(x,y,z,color+'_glazed_terracotta',facing=side)

    # Restrict resurfacing to the masts. Keep every rail, stair and slab shape.
    for x,z,r,lo,hi,materials in [
        (8379,8255,3,71,122,dict(smooth_quartz='polished_andesite',
            smooth_quartz_slab='polished_andesite_slab',
            smooth_quartz_stairs='polished_andesite_stairs',
            red_concrete='red_terracotta',clay='gray_concrete')),
        (8247,8247,5,102,114,dict(quartz_block='light_gray_concrete',
            quartz_stairs='polished_andesite_stairs',diorite_wall='andesite_wall')),
        (8389,8246,3,71,75,dict(granite='polished_tuff',
            smooth_stone_slab='polished_tuff_slab'))]:
        for i in range(x-r,x+r+1):
            for j in range(z-r,z+r+1):
                for h in range(lo,hi+1):
                    v=a[h,j-Z,i-X];old=name(v)
                    if old in materials:
                        put(i,h,j,materials[old],(old,),**dict(states[v].get('Properties',{})))

    # Preserve the two powered torches. One red lens over each point light.
    for x,y,z in [(8379,132,8255),(8247,118,8247)]:
        assert name(a[y,z-Z,x-X])=='redstone_torch'
        put(x,y+1,z,'red_stained_glass')
        put(x,y+2,z,'iron_trapdoor',half='bottom',facing='south',
            powered='false',open='false',waterlogged='false')

    # Feeder cabinet and conduit run on the east face, outside the stair.
    for x in (8383,8384,8385):
        put(x,71,8255,'polished_tuff')
    put(8383,72,8255,'chain',axis='x',waterlogged='false')
    facing(8384,72,8255,'gray')
    facing(8385,72,8255,'brown')
    put(8384,73,8255,'snow',layers='2')
    put(8385,73,8255,'snow',layers='1')
    # Dispatch service kit tucked against the back railing.
    facing(8249,72,8243,'gray','north')
    facing(8248,72,8243,'brown','north')
    put(8249,73,8243,'snow',layers='1')
    put(8250,72,8243,'chain',axis='x',waterlogged='false')
    # Keep radio, desk, receiver sightline and the full doorway intact.
    put(8388,73,8247,'iron_trapdoor',half='top',facing='south',
        powered='false',open='false',waterlogged='false')
    facing(8392,71,8249,'brown')
    put(8392,72,8249,'soul_lantern',hanging='false',waterlogged='false')

    changes={}
    update(out,a,t,be,be,X,Z,changes)
    save(out,changes)
    actual,entities=plot(out,X,Z,192,48)
    assert np.array_equal(actual,t) and entities==be
    print('C1 masts and weather shelter',np.count_nonzero(a!=t),'blocks',len(changes),'chunks')
