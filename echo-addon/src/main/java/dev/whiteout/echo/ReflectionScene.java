package dev.whiteout.echo;

import java.util.UUID;
import net.minecraft.client.model.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;

public class ReflectionScene implements ClientModInitializer {
    private UUID source;
    private net.minecraft.client.world.ClientWorld sceneWorld;
    private Vec3d start, cover;
    private int age, gaze, retreat;
    private boolean observed;
    private float bodyYaw, headYaw, headPitch;
    private PlayerEntityModel<AbstractClientPlayerEntity> model;
    private SkinTextures skin;
    private final ModelPart throat=throatMesh();
    private final ModelPart stain=stainMesh();

    private static ModelPart stainMesh(){
        var data=new ModelData();
        data.getRoot().addChild("stain",ModelPartBuilder.create().uv(0,0)
            .cuboid(-.5f,-12,-2.29f,1,12,4.58f),ModelTransform.NONE);
        return TexturedModelData.of(data,64,64).createModel();
    }

    private static ModelPart throatMesh(){
        var data=new ModelData();
        data.getRoot().addChild("throat",ModelPartBuilder.create().uv(7,5).cuboid(-1.5f,-6,-1.5f,3,6,3),ModelTransform.NONE);
        return TexturedModelData.of(data,64,64).createModel();
    }

    public void onInitializeClient(){
        var trail=new SnowTrail();trail.register();
        var runner=new Runner();runner.register();
        dev.whiteout.power.LakeStoryClient.onReset(()->{
            source=null;sceneWorld=null;start=cover=null;age=gaze=retreat=0;observed=false;
            trail.clear();runner.clear();
        });
        ClientPlayNetworking.registerGlobalReceiver(Vision.ID,(packet,ctx)->{
            var client=ctx.client();
            if(client.world==null||client.player==null)return;
            sceneWorld=client.world;
            source=packet.skin();
            age=gaze=retreat=0;observed=false;
            start=cover=null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(this::render);
    }

    private boolean clear(MinecraftClient client,Vec3d from,Vec3d to){
        return client.world.raycast(new RaycastContext(from,to,RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,client.player){
                @Override public net.minecraft.util.shape.VoxelShape getBlockShape(net.minecraft.block.BlockState state,net.minecraft.world.BlockView world,BlockPos pos){
                    if(state.getBlock() instanceof net.minecraft.block.TransparentBlock ||
                       state.isOf(net.minecraft.block.Blocks.GLASS_PANE) || state.getBlock() instanceof net.minecraft.block.StainedGlassPaneBlock)
                        return net.minecraft.util.shape.VoxelShapes.empty();
                    return super.getBlockShape(state,world,pos);
                }
            }).getType()==HitResult.Type.MISS;
    }

    private boolean locate(MinecraftClient client,Vec3d eye,Vec3d forward){
        var world=client.world;
        BlockPos base=BlockPos.ofFloored(eye);
        double best=-1;
        for(BlockPos pos:BlockPos.iterate(base.add(-18,-11,-18),base.add(18,2,18))){
            if(!world.getBlockState(pos).isIn(BlockTags.LOGS))continue;
            Vec3d trunk=Vec3d.ofBottomCenter(pos);
            Vec3d dir=trunk.subtract(eye).multiply(1,0,1);
            if(dir.length()<5||dir.length()>18)continue;
            dir=dir.normalize();
            double score=dir.dotProduct(forward)-Math.abs(trunk.distanceTo(eye)-11)*.023;
            if(score<=best)continue;
            Vec3d behind=trunk.add(dir.multiply(1.2));
            for(int side:new int[]{-1,1}){
                Vec3d spot=behind.add(-dir.z*side*1.7,0,dir.x*side*1.7);
                double rank=score+spot.subtract(eye).multiply(1,0,1).normalize().dotProduct(forward)-1;
                if(rank<=best)continue;
                BlockPos feet=BlockPos.ofFloored(spot);
                if(world.getBlockState(feet.down()).getCollisionShape(world,feet.down()).isEmpty())continue;
                if(!world.isSpaceEmpty(new Box(spot.x-.3,spot.y+.15,spot.z-.3,spot.x+.3,spot.y+2.35,spot.z+.3)))continue;
                if(!clear(client,eye,spot.add(0,1.45,0))||!clear(client,eye,spot.add(0,.6,0)))continue;
                if(clear(client,eye,behind.add(0,1.4,0)))continue;
                best=rank;
                start=spot;
                cover=behind;
            }
        }
        return start!=null;
    }

    private float turn(float factor,float current,float desired){
        return current+factor*(float)Math.atan2(Math.sin(desired-current),Math.cos(desired-current));
    }

    private void tick(MinecraftClient client){
        if(source==null)return;
        if(client.world==null||client.world!=sceneWorld||client.player==null||!client.player.isAlive()
            ||client.getNetworkHandler()==null){source=null;sceneWorld=null;return;}
        if(client.isPaused())return;
        if(++age>600){source=null;return;}
        var eye=client.player.getEyePos();
        var look=client.player.getRotationVec(1);
        if(start==null){
            if(age%20!=1)return;
            var entry=client.getNetworkHandler().getPlayerListEntry(source);
            if(entry==null)return;
            if(!locate(client,eye,look.multiply(1,0,1).normalize()))return;
            bodyYaw=headYaw=(float)Math.atan2(start.x-eye.x,start.z-eye.z);
            headPitch=0;
            skin=entry.getSkinTextures();
            boolean slim=skin.model()==SkinTextures.Model.SLIM;
            model=new PlayerEntityModel<>(client.getEntityModelLoader().getModelPart(
                slim?EntityModelLayers.PLAYER_SLIM:EntityModelLayers.PLAYER),slim);
        }
        if(start.distanceTo(eye)>35){source=null;return;}
        if(retreat>0){if(++retreat>19)source=null;return;}
        Vec3d target=start.add(0,1.25,0);
        float desired=(float)Math.atan2(start.x-eye.x,start.z-eye.z);
        headYaw=turn(.24f,headYaw,desired);
        bodyYaw=turn(.065f,bodyYaw,headYaw);
        headPitch=MathHelper.lerp(.14f,headPitch,(float)Math.atan2(eye.y-start.y-1.55,
            start.subtract(eye).horizontalLength()));
        if(look.dotProduct(target.subtract(eye).normalize())>.989 && clear(client,eye,target)) gaze++;
        else gaze=Math.max(0,gaze-2);
        if(!observed&&gaze>=10){
            observed=true;
            client.getNetworkHandler().sendChatCommand("whiteout signal glimpse");
        }
        if(gaze>=158||age>560||eye.distanceTo(start)<3)retreat=1;
    }

    private void render(WorldRenderContext context){
        if(source==null||start==null||context.world()!=sceneWorld||context.consumers()==null)return;
        var stack=context.matrixStack();
        float delta=context.tickCounter().getTickDelta(false);
        float phase=retreat==0?0:Math.min(1,(retreat-1+delta)/18);
        Vec3d pos=start.lerp(cover,phase*phase*(3-2*phase));
        Vec3d relative=pos.subtract(context.camera().getPos());
        float arms=MathHelper.clamp((gaze-32)/80f,0,1);
        float neck=MathHelper.clamp((gaze-112)/36f,0,1);
        int light=WorldRenderer.getLightmapCoordinates(context.world(),BlockPos.ofFloored(pos.add(0,1,0)));
        int tint=((int)(255*MathHelper.clamp((1-phase)*3,0,1))<<24)|0xd7e1e4;
        var buffer=context.consumers().getBuffer(RenderLayer.getEntityTranslucent(skin.texture()));
        stack.push();
        stack.translate(relative.x,relative.y,relative.z);
        stack.multiply(RotationAxis.POSITIVE_Y.rotation(bodyYaw));
        stack.scale(-.9375f,-.9375f,.9375f);
        stack.translate(0,-1.5,0);
        model.leftArm.yScale=model.rightArm.yScale=model.leftSleeve.yScale=model.rightSleeve.yScale=1+arms*.87f;
        model.leftLeg.pitch=model.leftPants.pitch=.45f*MathHelper.sin(phase*9);
        model.rightLeg.pitch=model.rightPants.pitch=-model.leftLeg.pitch;
        model.head.roll=model.hat.roll=neck*.26f;
        model.head.pivotY=model.hat.pivotY=-neck*6;
        model.head.pitch=model.hat.pitch=headPitch;
        model.head.yaw=model.hat.yaw=MathHelper.clamp(MathHelper.wrapDegrees((bodyYaw-headYaw)*57.29578f),-55,55)*.01745329f;
        model.leftArm.roll=model.leftSleeve.roll=-.045f-.025f*MathHelper.sin((age+delta)*.09f)*(1-arms);
        model.rightArm.roll=model.rightSleeve.roll=-model.leftArm.roll;
        if(neck>0){
            stack.push();
            stack.scale(1,neck,1);
            throat.render(stack,buffer,light,OverlayTexture.DEFAULT_UV,tint);
            stack.pop();
        }
        for(var part:new ModelPart[]{model.head,model.hat,model.body,model.jacket,model.leftArm,model.leftSleeve,
                model.rightArm,model.rightSleeve,model.leftLeg,model.leftPants,model.rightLeg,model.rightPants}){
            part.render(stack,buffer,light,OverlayTexture.DEFAULT_UV,tint);
        }
        if(arms>0){
            var charcoal=context.consumers().getBuffer(RenderLayer.getEntityTranslucent(
                net.minecraft.util.Identifier.of("whiteout_echo","textures/entity/weave.png")));
            boolean slim=skin.model()==SkinTextures.Model.SLIM;
            float width=slim?3.58f:4.58f;
            float stretch=model.leftArm.yScale;
            for(int side:new int[]{-1,1}){
                var arm=side<0?model.rightArm:model.leftArm;
                for(int strip=0;strip<4;strip++){
                    float spread=arms*(.61f+.08f*((strip*3+side+4)%4))+.09f*neck;
                    float center=arm.pivotX+side*(slim?.5f:1f)+(strip-1.5f)*width/4;
                    stack.push();
                    stack.translate(arm.pivotX/16,arm.pivotY/16,0);
                    stack.multiply(RotationAxis.POSITIVE_Z.rotation(arm.roll));
                    stack.translate((center-arm.pivotX)/16,((slim?9.79f:10.29f)*stretch)/16,0);
                    stack.scale(width/4,stretch*spread,1);
                    int color=(tint&0xff000000)|(strip%2==0?0x161c22:0x22292f);
                    stain.render(stack,charcoal,light,OverlayTexture.DEFAULT_UV,color);
                    stack.pop();
                }
            }
        }
        stack.pop();
    }
}
