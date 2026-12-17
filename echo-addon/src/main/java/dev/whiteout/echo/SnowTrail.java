package dev.whiteout.echo;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.model.*;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;

final class SnowTrail {
    private final Vec3d[] marks=new Vec3d[32];
    private float yaw;
    private int remaining;
    private net.minecraft.client.world.ClientWorld sceneWorld;
    void clear(){remaining=0;sceneWorld=null;java.util.Arrays.fill(marks,null);}
    void register(){
        var data=new ModelData();
        data.getRoot().addChild("groove",ModelPartBuilder.create().uv(0,0)
            .cuboid(-1.1f,0,-1.2f,2.2f,.1f,2.4f),ModelTransform.NONE);
        var mesh=TexturedModelData.of(data,64,64).createModel();
        ClientPlayNetworking.registerGlobalReceiver(DragMarks.ID,(packet,ctx)->{
            var client=ctx.client();
            if(client.world==null||client.player==null)return;
            sceneWorld=client.world;
            yaw=-packet.yaw();
            remaining=220;
            for(int index=0;index<marks.length;index++){
                var pos=packet.start().add(new Vec3d(index%2==0?-.18:.18,1.15,-index/2*.145)
                    .rotateY(yaw*MathHelper.RADIANS_PER_DEGREE));
                var hit=client.world.raycast(new RaycastContext(pos,pos.add(0,-2.6,0),RaycastContext.ShapeType.OUTLINE,
                    RaycastContext.FluidHandling.NONE,client.player));
                marks[index]=hit.getType()==HitResult.Type.BLOCK&&hit.getSide()==Direction.UP?
                    hit.getPos().add(0,.012,0):null;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.world!=sceneWorld||client.player==null||!client.player.isAlive()){
                remaining=0;sceneWorld=null;
            }
            if(remaining>0&&!client.isPaused())remaining--;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context->{
            if(remaining<=0||context.world()!=sceneWorld||context.consumers()==null)return;
            var stack=context.matrixStack();
            var buffer=context.consumers().getBuffer(RenderLayer.getEntityTranslucent(
                Identifier.of("whiteout_echo","textures/entity/weave.png")));
            for(int index=0;index<marks.length;index++){
                var mark=marks[index];
                if(mark==null)continue;
                var offset=mark.subtract(context.camera().getPos());
                if(offset.lengthSquared()>900)continue;
                stack.push();
                stack.translate(offset.x,offset.y,offset.z);
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
                stack.scale(.82f+.07f*(index%4),1,1);
                int light=WorldRenderer.getLightmapCoordinates(context.world(),BlockPos.ofFloored(mark));
                mesh.render(stack,buffer,light,OverlayTexture.DEFAULT_UV,
                    (Math.min(remaining*4,155-index*2)<<24)|0x455461);
                stack.pop();
            }
        });
    }
}
