package dev.whiteout.echo;

import java.util.*;
import net.minecraft.client.model.*;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;

public final class EchoModel {
    private static final RenderLayer CLOTH = RenderLayer.getEntityCutoutNoCull(Identifier.of("whiteout_echo","textures/entity/weave.png"));
    private record Piece(ModelPart mesh,int color) {}
    private static class Group {
        final List<Piece> parts=new ArrayList<>();
        void box(int color,float x,float y,float z,float width,float height,float depth){
            var data=new ModelData();
            int index=parts.size();
            data.getRoot().addChild("piece", ModelPartBuilder.create().uv(index*7%18,index*13%32)
                .cuboid(x-width/2,y,z-depth/2,width,height,depth),ModelTransform.NONE);
            parts.add(new Piece(TexturedModelData.of(data,64,64).createModel(),color));
        }
        void draw(MatrixStack stack, VertexConsumer buffer,int light){
            for(var piece:parts) piece.mesh.render(stack,buffer,light,OverlayTexture.DEFAULT_UV,0xff000000|piece.color);
        }
    }
    private static final Group torso=new Group(), hood=new Group();
    private static final Group[] arms={new Group(),new Group()}, legs={new Group(),new Group()};
    private static final int SKIN=0x171d22, COLD=0x303940, COAT=0x20252a, WORN=0x373d42, PANTS=0x16191d, FROST=0x859299;
    static {
        torso.box(PANTS,0,-3,0,7,4,4);
        torso.box(COAT,0,-14,0,7,12,5);
        torso.box(0x292f35,0,-15,.4f,8,5,5);
        torso.box(0x101215,0,-14,-2.55f,.7f,12,.35f);
        torso.box(WORN,0,-16,0,5,2,4);
        torso.box(COLD,0,-18,-.35f,3.3f,3,3.4f);
        torso.box(0x242c32,.35f,-20,-1.2f,3,3,3);
        torso.box(SKIN,.65f,-22,-2.45f,2.8f,3.6f,3);
        torso.box(0x30373d,-.4f,-14,2.7f,6,5,1.6f);
        torso.box(0x14191d,.3f,-19,-2.15f,2.25f,4,1.4f);
        for(int row=0;row<5;row++){
            torso.box(WORN,0,-14+row*2.3f,3-row*.13f,1,1.6f,.65f);
            torso.box(0x464d51,.6f,-13+row*2.3f,-2.7f,.55f,.55f,.3f);
            torso.box(row%2==0?WORN:COAT,row*1.4f-2.8f,-2.2f,0,1.4f,.5f+row*3%2,5);
        }

        hood.box(0x14191e,0,-8,0,5,7,5.7f);
        hood.box(0x080b0e,0,-7,-2.7f,4.6f,6,.8f);
        hood.box(0x10151a,0,-2,-.8f,4,2,4.7f);
        hood.box(0x293137,0,-8.3f,0,4,.5f,5);
        for(int index=0;index<2;index++){
            int side=index*2-1;
            var arm=arms[index];
            arm.box(COAT,0,0,0,3.5f,10,4);
            arm.box(WORN,0,8,0,3.6f,1,4.2f);
            arm.box(COAT,side,9,0,1,2+index,4);
            arm.box(FROST,side*.45f,-.22f,.5f,2,.4f,2);
            arm.box(0x53616a,-side*.7f,-.14f,-.8f,1,.25f,1.5f);
            arm.box(0x515f68,side*1.4f,0,-.3f,.7f,1+index,2);
            arm.box(COLD,0,10,0,2.4f,4,2.5f);
            arm.box(SKIN,0,13,-.2f,2,9+index,2);
            arm.box(0x232b31,0,21+index,-.45f,1.8f,3,2.6f);
            for(int finger=0;finger<4;finger++)
                arm.box(finger==3?COLD:SKIN,(finger-1.5f)*.54f,23+index,finger*.57f-1.3f,.38f,3+(finger*3%4)*.65f,.47f);
            var leg=legs[index];
            leg.box(PANTS,0,0,0,3.5f,11,4);
            leg.box(0x262d32,0,9,-.5f,3.3f,3,3.6f);
            leg.box(PANTS,0,11,0,3,7,3);
            leg.box(0x14171c,0,17,0,3.7f,4,4);
            leg.box(0x191919,0,19.4f,-1,3.8f,1.6f,6);
        }
    }
    private static class Motion {
        Vec3d last;
        float yaw, desired, time, stride, walk, alert;
        Motion(ArmorStandEntity actor){last=actor.getPos();desired=yaw=actor.getYaw();}
        void update(ArmorStandEntity actor,float now){
            float elapsed=MathHelper.clamp(now-time,0,4);
            Vec3d movement=actor.getPos().subtract(last);
            double speed=movement.horizontalLength();
            if(speed>.001 && speed<3){
                desired=(float)Math.toDegrees(Math.atan2(-movement.x,movement.z));
                walk=Math.min(1,walk+.22f);
            }else walk=Math.max(0,walk-elapsed*.085f);
            if(speed<.001 && walk<.1f)desired=actor.getYaw();
            float angle=MathHelper.wrapDegrees(desired-yaw);
            alert=Math.max(Math.abs(angle)>65?1:0,alert-elapsed*.065f);
            yaw+=MathHelper.clamp(angle,-elapsed*10,elapsed*10);
            stride+=elapsed*(.19f+.21f*walk)*walk;
            last=actor.getPos();
            time=now;
        }
    }
    private static final Map<ArmorStandEntity,Motion> motions=new WeakHashMap<>();
    public static void draw(ArmorStandEntity actor,float delta,MatrixStack stack,VertexConsumerProvider buffers,int light){
        // Preserve ambient sky light but keep the silhouette readable at night.
        light=(light&0xffff0000)|Math.max(light&0xffff,8<<4);
        Motion motion=motions.computeIfAbsent(actor,Motion::new);
        float now=actor.age+delta;
        motion.update(actor,now);
        float swing=MathHelper.sin(motion.stride)*motion.walk;
        float breath=MathHelper.sin(now*.08f);
        var buffer=buffers.getBuffer(CLOTH);
        stack.push();
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-motion.yaw));
        stack.scale(-1,-1,1);
        stack.translate(0,-21/16f-.028f*swing*swing,.035f*motion.walk);
        stack.multiply(RotationAxis.POSITIVE_X.rotation(.105f*motion.walk));
        for(int index=0;index<2;index++){
            int side=index*2-1;
            stack.push();
            stack.translate(side*.135f,0,0);
            stack.multiply(RotationAxis.POSITIVE_X.rotation(side*swing*.57f));
            legs[index].draw(stack,buffer,light);
            stack.pop();
        }
        stack.translate(0,(breath*.16f-Math.abs(swing)*.6f)/16,0);
        stack.multiply(RotationAxis.POSITIVE_X.rotation(.32f+.29f*motion.walk));
        torso.draw(stack,buffer,light);
        for(int index=0;index<2;index++){
            int side=index*2-1;
            stack.push();
            stack.translate(side*.335f,-.89f+side*.065f,side*.038f);
            stack.multiply(RotationAxis.POSITIVE_Z.rotation(-side*.08f));
            stack.multiply(RotationAxis.POSITIVE_X.rotation(-side*MathHelper.sin(motion.stride-.52f)*motion.walk*.46f-.35f+side*.09f));
            arms[index].draw(stack,buffer,light);
            stack.pop();
        }
        stack.translate(.04f,-1.28f,-.21f);
        stack.multiply(RotationAxis.POSITIVE_X.rotation(-.22f-.31f*motion.walk-.18f*motion.alert));
        stack.multiply(RotationAxis.POSITIVE_Z.rotation(.065f+.26f*(float)Math.pow(Math.max(0,breath),5)));
        stack.multiply(RotationAxis.POSITIVE_Y.rotation(.17f*MathHelper.sin(now*.045f)-MathHelper.clamp(MathHelper.wrapDegrees(motion.desired-motion.yaw)*.01745f,-1.1f,1.1f)));
        hood.draw(stack,buffer,light);
        stack.pop();
    }
}



