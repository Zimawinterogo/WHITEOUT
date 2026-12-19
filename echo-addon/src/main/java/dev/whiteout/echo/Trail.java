package dev.whiteout.echo;

import java.util.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.world.RaycastContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;

final class Trail {
    private final ServerWorld world;
    private final Map<BlockPos,Optional<Vec3d>> cache=new HashMap<>();
    Trail(ServerWorld world){this.world=world;}

    boolean visible(Entity viewer,Vec3d target){
        return world.raycast(new RaycastContext(viewer.getEyePos(),target,RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,viewer)).getType()==HitResult.Type.MISS;
    }

    boolean clearGlimpse(Entity viewer,Vec3d spot){
        // Snow outlines can be taller than their collision boxes. Keep the silhouette
        // clear as the viewer takes the next few steps toward the ridge.
        var eye=viewer.getEyePos().add(0,-.2,0);
        var chest=spot.add(0,1.15,0);
        for(int stride=0;stride<=3;stride++){
            if(world.raycast(new RaycastContext(eye.add(0,0,stride),chest,RaycastContext.ShapeType.OUTLINE,
                    RaycastContext.FluidHandling.NONE,viewer)).getType()!=HitResult.Type.MISS)return false;
        }
        return true;
    }

    boolean fits(Vec3d pos){
        return world.isSpaceEmpty(new Box(pos.x-.35,pos.y+.01,pos.z-.35,pos.x+.35,pos.y+3.05,pos.z+.35));
    }

    private Optional<Vec3d> surface(BlockPos base){
        if(!world.isChunkLoaded(base))return Optional.empty();
        for(int offset=1;offset>=-2;offset--){
            var block=base.up(offset);
            var state=world.getBlockState(block);
            var shape=state.getCollisionShape(world,block);
            if(shape.isEmpty())continue;
            if(!state.getFluidState().isEmpty()||state.isIn(BlockTags.LEAVES))return Optional.empty();
            var feet=Vec3d.ofBottomCenter(block).add(0,shape.getMax(Direction.Axis.Y),0);
            if(Math.abs(feet.y-base.getY())<=1.25 && fits(feet))return Optional.of(feet);
        }
        return Optional.empty();
    }

    Vec3d floor(Vec3d near){
        var key=BlockPos.ofFloored(near.add(0,.5,0));
        return cache.computeIfAbsent(key,this::surface).orElse(null);
    }

    Vec3d safe(Vec3d target,int radius){
        for(int ring=0;ring<=radius;ring++)
            for(int dx=-ring;dx<=ring;dx++)for(int dz=-ring;dz<=ring;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=ring)continue;
                var spot=floor(target.add(dx,0,dz));
                if(spot!=null)return spot;
            }
        return null;
    }

    Vec3d cover(Entity viewer,Vec3d from){
        var center=BlockPos.ofFloored(from);
        Vec3d best=null;
        double score=100;
        for(var block:BlockPos.iterate(center.add(-9,1,-9),center.add(9,1,9))){
            if(!world.getBlockState(block).isIn(BlockTags.LOGS))continue;
            var tree=Vec3d.ofBottomCenter(block.down());
            var away=tree.subtract(viewer.getPos()).multiply(1,0,1).normalize();
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
                var spot=floor(tree.add(dx,0,dz));
                if(spot==null||spot.subtract(tree).dotProduct(away)<.6)continue;
                double distance=spot.distanceTo(from);
                if(distance<score&&!visible(viewer,spot.add(0,1.6,0))&&!visible(viewer,spot.add(0,2.8,0))){
                    best=spot;score=distance;
                }
            }
        }
        return best;
    }

    record Node(Vec3d pos,Node parent,double cost,double score){}
    Deque<Vec3d> route(Vec3d start,Vec3d goal){
        var open=new PriorityQueue<Node>(Comparator.comparingDouble(Node::score));
        var visited=new HashSet<BlockPos>();
        var first=new Node(start,null,0,start.distanceTo(goal));
        var closest=first;
        open.add(first);
        while(!open.isEmpty()&&visited.size()<220){
            var node=open.poll();
            if(!visited.add(BlockPos.ofFloored(node.pos)))continue;
            if(node.pos.distanceTo(goal)<closest.pos.distanceTo(goal))closest=node;
            if(closest.pos.distanceTo(goal)<.65)break;
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
                if(dx==0&&dz==0)continue;
                var next=floor(node.pos.add(dx,0,dz));
                if(next==null||visited.contains(BlockPos.ofFloored(next))||Math.abs(next.y-node.pos.y)>1.05)continue;
                if(dx*dz!=0){
                    double height=Math.max(node.pos.y,next.y);
                    if(!fits(new Vec3d(next.x,height,node.pos.z))||!fits(new Vec3d(node.pos.x,height,next.z)))continue;
                }
                double cost=node.cost+node.pos.distanceTo(next);
                open.add(new Node(next,node,cost,cost+next.distanceTo(goal)*1.18));
            }
        }
        var path=new ArrayDeque<Vec3d>();
        for(var node=closest;node.parent!=null;node=node.parent)path.addFirst(node.pos);
        return path;
    }
}

