package dev.whiteout.echo;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.math.*;

final class Runner {
    private Escape escape;
    private net.minecraft.client.world.ClientWorld sceneWorld;
    private int age;
    private PlayerEntityModel<AbstractClientPlayerEntity> model;
    private SkinTextures skin;

    void clear(){escape=null;sceneWorld=null;age=0;model=null;skin=null;}
    void register(){
        ClientPlayNetworking.registerGlobalReceiver(Escape.ID,(packet,ctx)->{
            var client=ctx.client();
            if(client.world==null||client.player==null||packet.path().size()<2)return;
            sceneWorld=client.world;
            escape=packet;
            age=0;
            skin=client.player.getSkinTextures();
            boolean slim=skin.model()==SkinTextures.Model.SLIM;
            model=new PlayerEntityModel<>(client.getEntityModelLoader().getModelPart(
                slim?EntityModelLayers.PLAYER_SLIM:EntityModelLayers.PLAYER),slim);
            model.child=false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.player==null||client.world!=sceneWorld||!client.player.isAlive()
                ||escape!=null&&!client.isPaused()&&++age>=escape.path().size()*4){
                escape=null;sceneWorld=null;
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context->{
            if(escape==null||context.world()!=sceneWorld||context.consumers()==null)return;
            var path=escape.path();
            float time=age+context.tickCounter().getTickDelta(false);
            float progress=Math.min(path.size()-1,time*.25f);
            int index=Math.min((int)progress,path.size()-2);
            var from=path.get(index);
            var to=path.get(index+1);
            var pos=from.lerp(to,progress-index);
            var relative=pos.subtract(context.camera().getPos());
            float swing=MathHelper.sin(time*.62f);
            var stack=context.matrixStack();
            stack.push();
            stack.translate(relative.x,relative.y+.085f*Math.abs(swing),relative.z);
            stack.multiply(RotationAxis.POSITIVE_Y.rotation((float)Math.atan2(from.x-to.x,from.z-to.z)));
            stack.scale(-.9375f,-.9375f,.9375f);
            stack.translate(0,-1.5,0);
            model.leftArm.pitch=model.leftSleeve.pitch=model.rightLeg.pitch=model.rightPants.pitch=swing;
            model.rightArm.pitch=model.rightSleeve.pitch=model.leftLeg.pitch=model.leftPants.pitch=-swing;
            int alpha=(int)(235*Math.min(1,(path.size()-1-progress)*.6f));
            model.render(stack,context.consumers().getBuffer(RenderLayer.getEntityTranslucent(skin.texture())),
                WorldRenderer.getLightmapCoordinates(context.world(),BlockPos.ofFloored(pos.add(0,1,0))),
                OverlayTexture.DEFAULT_UV,(alpha<<24)|0x76828d);
            stack.pop();
        });
    }
}
