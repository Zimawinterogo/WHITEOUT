package dev.whiteout.power;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.*;
import net.minecraft.client.render.*;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;

/** Local staging only. Server owns the votes, destination and shared curtain. */
public final class LastLight {
 private static String scene="";
 private static int frame,curtain,received;
 private static boolean outside,right;
 private static UUID self,other;
 private static long previousTime;
 private static boolean sunrise;
 private static final Map<UUID,PlayerEntityModel<AbstractClientPlayerEntity>> bodies=new HashMap<>();
 private static ModelPart boot;
 private static final Identifier SNOW=Identifier.of("minecraft","textures/block/snow.png");
 static double path(double x){return 9656+5*Math.sin((x-8250)/16)+2*Math.sin((x-8250)/8);}
 static double slope(double x){return .3125*Math.cos((x-8250)/16)+.25*Math.cos((x-8250)/8);}
 private static double reveal;
 private static float clamp(float f){return Math.max(0,Math.min(1,f));}
 private static float smooth(float f){f=clamp(f);return f*f*(3-2*f);}
 static void receive(String message){
  var mc=MinecraftClient.getInstance();
  if(message.isEmpty()){
   if(scene.equals("D2")&&!outside&&mc.world!=null){
    var at=new BlockPos(right?8308:8304,75,9483);
    if(mc.world.getBlockState(at).isOf(net.minecraft.block.Blocks.LIGHT))
     mc.world.setBlockState(at,net.minecraft.block.Blocks.AIR.getDefaultState(),2);
   }
   if(!scene.isEmpty())SignalDirector.stop();
   if(sunrise&&mc.world!=null)mc.world.setTimeOfDay(previousTime);
   scene="";bodies.clear();reveal=0;sunrise=false;return;
  }
  if(mc.player==null)return;
  var fields=message.split("[|]");
  if(!scene.equals(fields[0]))reveal=0;
  scene=fields[0];frame=Integer.parseInt(fields[1]);curtain=Integer.parseInt(fields[2]);
  outside=Boolean.parseBoolean(fields[3]);self=UUID.fromString(fields[4]);other=UUID.fromString(fields[5]);
  right=Boolean.parseBoolean(fields[6]);received=mc.player.age;
  if(outside&&curtain>0&&reveal==0&&(scene.equals("S1")||scene.equals("D1")))
   reveal=Double.parseDouble(fields[7]);
 }
 private static float age(float fraction){
  var p=MinecraftClient.getInstance().player;
  return frame+(p==null?0:MathHelper.clamp(p.age-received+fraction,0,10))*.2f;
 }
 static void register(){
  var mesh=new ModelData();
  mesh.getRoot().addChild("sole",ModelPartBuilder.create().uv(0,0)
    .cuboid(-1.6f,0,-3,3.2f,.12f,3.6f).cuboid(-1.35f,0,1,2.7f,.12f,2),ModelTransform.NONE);
  boot=TexturedModelData.of(mesh,16,16).createModel();
  WorldRenderEvents.AFTER_ENTITIES.register(LastLight::render);
  ClientTickEvents.END_CLIENT_TICK.register(mc->{
   if(mc.world!=null&&mc.player!=null)SignalDirector.install();
   if(scene.isEmpty()||mc.player==null||mc.world==null)return;
   if(scene.equals("D2")&&!outside&&frame>=33){
   var at=new BlockPos(right?8308:8304,75,9483);
   if(mc.world.getBlockState(at).isAir())
    mc.world.setBlockState(at,net.minecraft.block.Blocks.LIGHT.getDefaultState(),2);
   }
   if(outside&&frame>=20&&mc.player.getZ()>9600){
    if(!sunrise){previousTime=mc.world.getTimeOfDay();sunrise=true;}
    mc.world.setTimeOfDay(23200+(long)(1760*smooth((age(0)-20)/75)));
   }
  });
 }
 public static boolean active(){return !scene.isEmpty();}
 public static void renderHud(net.minecraft.client.gui.DrawContext g,RenderTickCounter c){
   StoryDialogueHud.renderScene(g,c);
   if(scene.isEmpty())return;
   float t=age(c.getTickDelta(false));
   float fade=0;
   if(outside)fade=smooth((t-14)/5)*(1-smooth((t-22)/6));
   if(scene.equals("S2"))fade=smooth((t-21)/6)*(1-smooth((t-30)/6));
   if(scene.equals("D3"))fade=.85f*smooth((t-5)/2)*(1-smooth((t-7)/2));
   if(curtain>0)fade=Math.max(fade,smooth((t-curtain)/4));
   if(fade<=0)return;
   int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight();
   var m=g.getMatrices();m.push();m.translate(0,0,700);
   g.fill(0,0,w,h,Math.round(255*fade)<<24);
   if(curtain>0&&t>=curtain+5){
    var f=MinecraftClient.getInstance().textRenderer;
    int alpha=(int)(255*smooth((t-curtain-5)/5)*(1-smooth((t-curtain-24)/6)));
    if(alpha>5){
     g.drawCenteredTextWithShadow(f,"W H I T E O U T",w/2,h/2-12,(alpha<<24)|0xe1e5e5);
     g.fill(w/2-14,h/2+2,w/2+14,h/2+3,(alpha<<24)|0x526269);
     g.drawCenteredTextWithShadow(f,"К О Н Е Ц",w/2,h/2+10,(alpha<<24)|0x95a6ab);
    }
   }
   m.pop();
 }
 private static void trailPrints(WorldRenderContext c){
  var eye=c.camera().getPos();
  boolean yard=Math.abs(eye.x-8709)<30&&Math.abs(eye.z-8312)<30;
  if(!yard&&(Math.abs(eye.x-8411)>38||Math.abs(eye.z-8376)>42))return;
  var world=MinecraftClient.getInstance().world;
  var buf=c.consumers().getBuffer(RenderLayer.getEntityTranslucent(SNOW));
  for(int i=0;i<(yard?18:43);i++){
   double side=i%2==0?.16:-.16;
   double x=yard?8718.4-.68*i:8410.6+Math.sin(i*.27)*.55+Math.max(0,i-13)*.31;
   double z=yard?8312.5+side+.2*Math.sin(i*.44):8382.4-i*.69;
   if(!yard)x+=side;
   for(int y=yard?72:(z>=8378?78:73);y>=69;y--){
    var at=BlockPos.ofFloored(x,y,z);
    var state=world.getBlockState(at);
    if(state.isAir())continue;
    var shape=state.getOutlineShape(world,at);
    if(shape.isEmpty())continue;
    if(!state.isOf(net.minecraft.block.Blocks.SNOW)&&!state.isOf(net.minecraft.block.Blocks.SNOW_BLOCK)&&!state.isOf(net.minecraft.block.Blocks.COARSE_DIRT)&&!state.isOf(net.minecraft.block.Blocks.GRASS_BLOCK)&&!state.isOf(net.minecraft.block.Blocks.DIRT)&&!state.isOf(net.minecraft.block.Blocks.SPRUCE_PLANKS))break;
    var m=c.matrixStack();m.push();m.translate(x-eye.x,y+shape.getMax(Direction.Axis.Y)+.014-eye.y,z-eye.z);
    m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((yard?90:0)+(i%2==0?5:-6)));
    m.scale(1.25f,1,i%2==0?1.75f:1.05f);
    boot.render(m,buf,LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,0xda364352);
    m.pop();break;
   }
  }
 }
 private static void render(WorldRenderContext c){
  if(c.consumers()!=null&&scene.isEmpty())trailPrints(c);
  if(scene.isEmpty()||c.consumers()==null)return;
  var eye=c.camera().getPos();
  float t=age(c.tickCounter().getTickDelta(false));
  if(scene.equals("S2")){
   if(eye.z>9400&&t<28)thermos(c,new Vec3d(8299.5,73,9485.5),.86f);
   if(eye.z<8400&&t>=28){
    double z=8319.6+Math.min(8.7,Math.max(0,t-32)*.182);
    actor(c,self,new Vec3d(8310.5+.33*Math.sin(t*.09),71.03+smooth((float)(z-8324.25)),z),MathHelper.PI,t,.47f*(1-smooth((t-75)/4)),0,true);
   }
  }else if(scene.equals("D3")&&t>=8){
   float walk=Math.max(0,t-9);
   double x=8304.8+smooth((walk-10)/24)*2.2;
   actor(c,right?other:self,new Vec3d(x,73,9485.15+Math.max(0,walk-9)*.21),MathHelper.PI,t,walk<9?0:.48f,1-smooth((walk-7)/4),false);
   actor(c,right?self:other,new Vec3d(8307.38,73,9484.85+walk*.215),MathHelper.PI,t,.48f,0,false);
  }else if(outside&&eye.z>9600){
   if(scene.equals("D2")){
    tracks(c,t);
    float turn=smooth((t-32)/8),step=smooth((t-42)/7);
    actor(c,other,new Vec3d(8258.5,73,path(8258.5)+step*1.3),-2.08f+turn*MathHelper.PI,t,step>0&&step<1?.32f:0,0,false);
   }else tracks(c,t);
  }
 }
 private static void tracks(WorldRenderContext c,float t){
  double x=MinecraftClient.getInstance().player.getX();
  boolean pair=scene.equals("D1");
  double start=reveal==0?x:reveal;
  double front=reveal==0?x:start+4+Math.max(0,t-curtain+(pair?36:42)-9)*.36;
  if(!pair&&reveal!=0)front=Math.max(front,x+5);
  var buf=c.consumers().getBuffer(RenderLayer.getEntityTranslucent(SNOW));
  for(int lane=pair?-1:0;lane<=(pair?1:0);lane++){
   boolean ghost=!pair||lane==0;
   if(pair&&ghost&&reveal==0)continue;
   double end=scene.equals("D2")?8258.5:pair?8408:front;
   for(int i=Math.max(-4,(int)((x-20-8250)/.78));i<250;i++){
    double a=8250+i*.78;
    if(a>end||a>x+24)break;
    if(scene.equals("S1")&&a>x-.2&&(reveal==0||a<start))continue;
    if(pair&&ghost&&a<start-1-Math.max(0,t-curtain+36)*.26)continue;
    double z=path(a)+lane*.94+((i&1)==0?.14:-.14);
    Vec3d offset=new Vec3d(a,73.012,z).subtract(c.camera().getPos());
    var m=c.matrixStack();m.push();m.translate(offset.x,offset.y,offset.z);
    m.multiply(RotationAxis.POSITIVE_Y.rotation((float)(-Math.PI/2-Math.atan(slope(a)))));
    boot.render(m,buf,LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,0xca42505b);
    m.pop();
   }
  }
 }
 private static void thermos(WorldRenderContext c,Vec3d at,float size){
  var v=at.subtract(c.camera().getPos());var m=c.matrixStack();
  m.push();m.translate(v.x,v.y,v.z);m.scale(size,size,size);m.translate(-.5,0,-.5);
  MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(PowerDevices.THERMOS.getDefaultState(),m,c.consumers(),0xc000c0,OverlayTexture.DEFAULT_UV);
  m.pop();
 }
 private static void actor(WorldRenderContext c,UUID id,Vec3d at,float yaw,float t,float stride,float hold,boolean flask){
  var mc=MinecraftClient.getInstance();
  var entry=mc.getNetworkHandler().getPlayerListEntry(id);if(entry==null)return;
  var skin=entry.getSkinTextures();
  boolean slim=skin.model()==SkinTextures.Model.SLIM;
  var b=bodies.computeIfAbsent(id,k->new PlayerEntityModel<AbstractClientPlayerEntity>(mc.getEntityModelLoader().getModelPart(slim?EntityModelLayers.PLAYER_SLIM:EntityModelLayers.PLAYER),slim));
  float swing=stride*MathHelper.sin(t*1.6f);
  b.leftLeg.pitch=b.leftPants.pitch=swing;b.rightLeg.pitch=b.rightPants.pitch=-swing;
  b.leftArm.pitch=b.leftSleeve.pitch=-swing-1.35f*hold;
  b.rightArm.pitch=b.rightSleeve.pitch=flask?.08f:swing;
  b.leftArm.roll=b.leftSleeve.roll=-hold*.75f-.07f;
  b.head.pitch=b.hat.pitch=.04f*MathHelper.sin(t*.42f);
  var v=at.subtract(c.camera().getPos());var m=c.matrixStack();
  m.push();m.translate(v.x,v.y+Math.abs(swing)*.07,v.z);
  m.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));m.scale(-.9375f,-.9375f,.9375f);m.translate(0,-1.5,0);
  var buf=c.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(skin.texture()));
  for(var part:new ModelPart[]{b.head,b.hat,b.body,b.jacket,b.leftLeg,b.rightLeg,b.leftPants,b.rightPants,b.leftArm,b.leftSleeve,b.rightArm,b.rightSleeve})
   part.render(m,buf,0xe000d0,OverlayTexture.DEFAULT_UV,0xffdfe6eb);
  m.pop();
  if(flask)thermos(c,at.add(-.39,.4,0),.68f);
 }
}
