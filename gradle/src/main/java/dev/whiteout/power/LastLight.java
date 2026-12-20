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
 private static BlockPos tempLightPos;
 private static final Map<UUID,PlayerEntityModel<AbstractClientPlayerEntity>> bodies=new HashMap<>();
 private static ModelPart boot;
 private static final Identifier SNOW=Identifier.of("minecraft","textures/block/snow.png");
 static double path(double x){return 9656+5*Math.sin((x-8250)/16)+2*Math.sin((x-8250)/8);}
 static double slope(double x){return .3125*Math.cos((x-8250)/16)+.25*Math.cos((x-8250)/8);}
 private static double reveal;
 private static float clamp(float f){return Math.max(0,Math.min(1,f));}
 private static float smooth(float f){f=clamp(f);return f*f*(3-2*f);}
 private static void clearTempLight(MinecraftClient mc){if(tempLightPos!=null&&mc!=null&&mc.world!=null&&mc.world.getBlockState(tempLightPos).isOf(net.minecraft.block.Blocks.LIGHT))mc.world.setBlockState(tempLightPos,net.minecraft.block.Blocks.AIR.getDefaultState(),2);tempLightPos=null;}
 static void receive(String message){
  var mc=MinecraftClient.getInstance();
  if(message.isEmpty()){
   clearTempLight(mc);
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
  FlashlightDiagnostics.register();
  LakeStoryClient.onReset(()->clearTempLight(MinecraftClient.getInstance()));
  WorldRenderEvents.AFTER_ENTITIES.register(LastLight::render);
  ClientTickEvents.END_CLIENT_TICK.register(mc->{
   if(mc.world!=null&&mc.player!=null)SignalDirector.install();
   if(scene.isEmpty()||mc.player==null||mc.world==null)return;
   if(scene.equals("D2")&&!outside&&frame>=33){var at=new BlockPos(right?8322:8318,75,MusicProbe.sessionTwo?9592:9565);if(mc.world.getBlockState(at).isAir()){mc.world.setBlockState(at,net.minecraft.block.Blocks.LIGHT.getDefaultState(),2);tempLightPos=at;}}
   if(outside&&frame>=20&&mc.player.getZ()>9600){
    if(!sunrise){previousTime=mc.world.getTimeOfDay();sunrise=true;}
    mc.world.setTimeOfDay(23200+(long)(1760*smooth((age(0)-20)/75)));
   }
  });
 }
 public static boolean hasTempLight(){return tempLightPos!=null;}
 public static boolean active(){return !scene.isEmpty();}
 public static void renderHud(net.minecraft.client.gui.DrawContext g,RenderTickCounter c){
   StoryDialogueHud.renderScene(g,c);
   var viewer=MinecraftClient.getInstance().player;
   if(viewer!=null&&viewer.age<dimUntil&&!StoryDialogueHud.speaking())g.fill(0,0,g.getScaledWindowWidth(),g.getScaledWindowHeight(),0x98000000);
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
 private static int sleeveUntil;
 static int trailCycle;
 private static Vec3d figure;
 private static int dimUntil,figureUntil;
 static void fright(String kind){
  var mc=MinecraftClient.getInstance();var p=mc.player;
  if(p==null||mc.currentScreen!=null||StoryDialogueHud.speaking()||!scene.isEmpty())return;
  if(kind.equals("4"))dimUntil=p.age+9;
  else{
   var pos=p.getBlockPos().offset(p.getHorizontalFacing(),17);
   for(int dy=4;dy>=-4;dy--){
    var at=pos.up(dy);
    if(mc.world.getBlockState(at.down()).isSolidBlock(mc.world,at.down())&&mc.world.isAir(at)&&mc.world.isAir(at.up())){
     figure=Vec3d.ofBottomCenter(at);figureUntil=p.age+17;break;
    }
   }
  }
 }
 static void resetSignals(){figure=null;figureUntil=dimUntil=0;MomentView.clear();trailCycle=0;sleeveUntil=0;}
 static void showSleeve(){
  var player=MinecraftClient.getInstance().player;
  if(player!=null)sleeveUntil=player.age+67;
 }
 private static final int[] TRACE={8410,70,8378,8409,70,8378,8408,70,8378,8407,70,8378,8406,70,8378,8405,70,8378,8404,70,8378,8403,70,8378,8402,70,8378,8401,70,8378,8400,70,8378,8399,70,8378,8398,70,8378,8397,70,8378,8396,70,8378,8395,70,8378,8395,70,8379,8395,71,8380,8395,71,8381,8395,71,8382,8395,71,8383,8395,71,8384,8395,71,8385,8395,71,8386,8395,71,8387,8395,71,8388,8395,71,8389,8395,71,8390,8394,71,8390,8394,71,8391,8394,71,8392,8394,71,8393,8394,71,8394,8393,71,8394,8392,71,8394,8392,71,8395,8392,70,8396,8392,70,8397,8391,70,8397,8390,70,8397,8389,70,8397,8388,70,8397,8387,70,8397,8386,70,8397,8385,70,8397,8384,70,8397,8383,70,8397,8382,70,8397,8381,70,8397,8380,70,8397,8380,70,8398,8379,70,8398,8378,70,8398,8377,70,8398,8376,70,8398,8375,70,8398,8374,70,8398,8373,70,8398,8372,70,8398,8371,70,8398,8370,70,8398,8369,70,8398,8368,70,8398,8367,70,8398,8366,70,8398,8365,70,8398,8364,70,8398,8363,70,8398,8362,70,8398,8361,70,8398,8360,70,8398,8359,70,8398,8358,70,8398,8357,70,8398,8356,70,8398,8355,70,8398,8354,70,8398,8353,70,8398,8352,70,8398,8351,70,8398,8350,70,8398,8349,70,8398,8348,70,8398,8347,70,8398,8346,70,8398,8345,70,8398,8344,70,8398,8344,70,8399,8344,70,8400,8343,70,8400,8342,70,8400,8341,70,8400,8340,70,8400,8339,70,8400,8338,70,8400,8337,70,8400,8336,70,8400,8335,70,8400,8334,70,8400,8333,70,8400,8332,70,8400,8331,70,8400,8330,70,8400,8329,70,8400,8328,70,8400,8327,70,8400,8326,70,8400,8325,70,8400,8324,70,8400,8323,70,8400,8322,70,8400,8321,70,8400,8320,70,8400,8320,70,8401,8320,70,8402,8320,70,8403,8320,72,8404,8320,72,8405,8320,72,8406,8320,72,8407,8320,72,8408,8320,72,8409,8320,72,8410,8320,72,8411,8320,72,8412,8320,72,8413,8320,72,8414,8320,72,8415,8320,72,8416,8320,72,8417,8320,72,8418,8320,72,8419,8320,72,8420,8320,72,8421,8320,72,8422,8320,72,8423,8320,72,8424,8320,72,8425,8320,72,8426,8320,72,8427,8320,72,8428};
 private static void trailPrints(WorldRenderContext c){
  var eye=c.camera().getPos();
  boolean yard=Math.abs(eye.x-8709)<30&&Math.abs(eye.z-8312)<30;
  if(trailCycle!=(yard?2:1))return;
  if(!yard&&(Math.abs(eye.x-8365)>82||Math.abs(eye.z-8400)>62))return;
  var world=MinecraftClient.getInstance().world;
  var buf=c.consumers().getBuffer(RenderLayer.getEntityTranslucent(SNOW));
  for(int i=0;i<(yard?18:TRACE.length/3);i++){
   double side=i%2==0?.16:-.16;
   double x=yard?8718.4-.68*i:TRACE[3*i]+.5;
   double z=yard?8312.5+side+.2*Math.sin(i*.44):TRACE[3*i+2]+.5;
   float direction=90;
   if(!yard){
    int next=3*Math.min(i+1,TRACE.length/3-1);
    if(Math.abs(eye.x-x)>28||Math.abs(eye.z-z)>28)continue;
    double vx=TRACE[next]-TRACE[3*i],vz=TRACE[next+2]-TRACE[3*i+2];
    direction=(float)Math.toDegrees(Math.atan2(vx,vz));x+=side*vz;z-=side*vx;
   }
   for(int y=yard?72:TRACE[i*3+1]+1;y>=(yard?69:TRACE[i*3+1]-(z>=8403?2:0));y--){
    var at=BlockPos.ofFloored(x,y,z);
    var state=world.getBlockState(at);
    if(state.isAir())continue;
    var shape=state.getOutlineShape(world,at);
    if(shape.isEmpty())continue;
    if(yard&&!state.isOf(net.minecraft.block.Blocks.SNOW)&&!state.isOf(net.minecraft.block.Blocks.SNOW_BLOCK)&&!state.isOf(net.minecraft.block.Blocks.COARSE_DIRT)&&!state.isOf(net.minecraft.block.Blocks.GRASS_BLOCK)&&!state.isOf(net.minecraft.block.Blocks.DIRT)&&!state.isOf(net.minecraft.block.Blocks.SPRUCE_PLANKS))break;
    var m=c.matrixStack();m.push();m.translate(x-eye.x,y+shape.getMax(Direction.Axis.Y)+.014-eye.y,z-eye.z);
    m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(direction+(i%2==0?5:-6)));
    m.scale(1.25f,1,i%2==0?1.75f:1.05f);
    boot.render(m,buf,LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,0xda364352);
    m.pop();break;
   }
  }
 }
 private static void render(WorldRenderContext c){
  if(c.consumers()!=null&&scene.isEmpty()){
    MomentView.render(c);
    var observer=MinecraftClient.getInstance().player;
    if(observer!=null&&figure!=null&&observer.age<figureUntil&&!StoryDialogueHud.speaking())
     actor(c,observer.getUuid(),figure,(float)Math.toRadians(observer.getYaw()+180),0,0,0,false);
    if(MomentView.cycle==4){
     var eye=c.camera().getPos();
     if(eye.distanceTo(new Vec3d(8326,72,8654))<26){
      var buf=c.consumers().getBuffer(RenderLayer.getEntityTranslucent(SNOW));
      for(int i=0;i<12;i++){
       int x=8319+i,y=x<=8322?73:x<=8325?72:71;
       var pos=new BlockPos(x,y,8654);
       var world=MinecraftClient.getInstance().world;
       var shape=world.getBlockState(pos).getOutlineShape(world,pos);
       var m=c.matrixStack();m.push();m.translate(x+.5-eye.x,y+(shape.isEmpty()?0:shape.getMax(Direction.Axis.Y))+.02-eye.y,8654.5-eye.z+(i%2==0?.13:-.13));
       m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90));boot.render(m,buf,0xf000f0,OverlayTexture.DEFAULT_UV,0xc04c4140);m.pop();
      }
     }
    }
    trailPrints(c);
    var p=MinecraftClient.getInstance().player;
    if(p!=null&&MomentView.cycle==8&&p.age<MomentView.until)
     actor(c,p.getUuid(),new Vec3d(8713.5,73,9158.85),3.14f,0,0,0,false);
    if(p!=null&&p.age<sleeveUntil&&sleeveUntil-p.age<=67&&c.camera().getPos().distanceTo(new Vec3d(9178.5,80,8767.5))<20){
     float elapsed=67-(sleeveUntil-p.age);
     actor(c,p.getUuid(),new Vec3d(9177.85+smooth(elapsed/64)*1.7,79.15,8768.45),0,elapsed*.17f,.12f,.82f,false);
    }
   }
  if(scene.isEmpty()||c.consumers()==null)return;
  var eye=c.camera().getPos();
  float t=age(c.tickCounter().getTickDelta(false));
  if(scene.equals("S2")){
   if(eye.z>9400&&t<28)thermos(c,new Vec3d(8313.5,73,9567.5+(MusicProbe.sessionTwo?27:0)),.86f);
   if(eye.z<8400&&t>=28){
    double z=8319.6+Math.min(8.7,Math.max(0,t-32)*.182);
    actor(c,self,new Vec3d(8310.5+.33*Math.sin(t*.09),71.03+smooth((float)((z-8323.75)/1.9)),z),MathHelper.PI,t,.47f*(1-smooth((t-75)/4)),0,true);
   }
  }else if(scene.equals("D3")&&t>=8){
   float walk=Math.max(0,t-9);
   double x=8318.8+smooth((walk-10)/24)*2.2;
   actor(c,right?other:self,new Vec3d(x,73,9567.15+(MusicProbe.sessionTwo?27:0)+Math.max(0,walk-9)*.21),MathHelper.PI,t,walk<9?0:.48f,1-smooth((walk-7)/4),false);
   actor(c,right?self:other,new Vec3d(8321.38,73,9566.85+(MusicProbe.sessionTwo?27:0)+walk*.215),MathHelper.PI,t,.48f,0,false);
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
  float swing=stride*MathHelper.sin(t*1.28f);
  b.leftLeg.pitch=b.leftPants.pitch=swing;b.rightLeg.pitch=b.rightPants.pitch=-swing;
  b.leftArm.pitch=b.leftSleeve.pitch=-swing-1.35f*hold;
  b.rightArm.pitch=b.rightSleeve.pitch=flask?.08f:swing;
  b.leftArm.roll=b.leftSleeve.roll=-hold*.75f-.07f;
  b.head.pitch=b.hat.pitch=.04f*MathHelper.sin(t*.42f);
  var v=at.subtract(c.camera().getPos());var m=c.matrixStack();
  m.push();m.translate(v.x,v.y+swing*swing*.09,v.z);
  m.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));m.scale(-.9375f,-.9375f,.9375f);m.translate(0,-1.5,0);
  var buf=c.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(skin.texture()));
  if(scene.isEmpty()&&MomentView.cycle!=8){
   for(var part:new ModelPart[]{b.leftArm,b.leftSleeve,b.body,b.jacket})
    part.render(m,buf,0xb00090,OverlayTexture.DEFAULT_UV,0xff63333a);
   m.pop();return;
  }
  for(var part:new ModelPart[]{b.head,b.hat,b.body,b.jacket,b.leftLeg,b.rightLeg,b.leftPants,b.rightPants,b.leftArm,b.leftSleeve,b.rightArm,b.rightSleeve})
   part.render(m,buf,0xe000d0,OverlayTexture.DEFAULT_UV,0xffdfe6eb);
  m.pop();
  if(flask)thermos(c,at.add(-.39,.4,0),.68f);
 }
}
