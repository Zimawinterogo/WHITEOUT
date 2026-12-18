package dev.whiteout.power;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.item.*;
import net.minecraft.util.math.*;


/** Transient decorations. No client block replacements or spawned item entities. */
public final class MomentView {
 static int cycle,mask,turn,until;
 static boolean second,power,thaw,hung;
 static void clear(){cycle=mask=until=0;props.clear();}
 static boolean seen(Moment m){return (mask&(1<<m.ordinal()))!=0;}
 static void receive(String data){
  String[] a=data.split(" ");
  cycle=Integer.parseInt(a[0]);mask=Integer.parseInt(a[1]);turn=Integer.parseInt(a[2]);
  second=Boolean.parseBoolean(a[3]);power=Boolean.parseBoolean(a[4]);
  thaw=Boolean.parseBoolean(a[5]);hung=Boolean.parseBoolean(a[6]);
 }
 public static float ambience(){
  if(cycle!=10||thaw)return 1;
  var p=MinecraftClient.getInstance().player;
  if(p==null)return 1;
  double dx=p.getX()-8331.5,dy=p.getY()-71.0,dz=p.getZ()-9422.5;
  return MathHelper.clamp((float)(Math.sqrt(dx*dx+dy*dy+dz*dz)-2.0)/8.0f,0f,1f);
 }
 private static int lightAt(WorldRenderContext c,double wx,double wy,double wz){
  var world=c.world();
  if(world==null)return LightmapTextureManager.MAX_LIGHT_COORDINATE;
  return WorldRenderer.getLightmapCoordinates(world,BlockPos.ofFloored(wx,wy,wz));
 }
 private static void custom(WorldRenderContext c,double x,double y,double z,float size,float yawDeg,
  CustomDraw draw){
  double wx=x+(cycle-1)%3*384,wz=z+(cycle-1)/3*384;
  var offset=new Vec3d(wx,y,wz).subtract(c.camera().getPos());
  if(offset.lengthSquared()>48*48||c.consumers()==null)return;
  var m=c.matrixStack();
  m.push();
  m.translate(offset.x,offset.y,offset.z);
  if(yawDeg!=0f)m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDeg));
  if(size!=1f)m.scale(size,size,size);
  draw.render(m,c.consumers(),lightAt(c,wx,y,wz));
  m.pop();
 }
 @FunctionalInterface
 private interface CustomDraw{
  void render(net.minecraft.client.util.math.MatrixStack m,VertexConsumerProvider consumers,int light);
 }
 private static void phone(WorldRenderContext c){
  var offset=new Vec3d(8719.5,74,8774.5).subtract(c.camera().getPos());
  if(offset.lengthSquared()>900||c.consumers()==null)return;
  var m=c.matrixStack();
  m.push();
  m.translate(offset.x,offset.y,offset.z);
  MomentPropModels.phone(m,c.consumers(),lightAt(c,8719.5,74,8774.5),hung);
  m.pop();
 }
 private static final java.util.Map<Item,ItemStack> props=new java.util.HashMap<>();
 private static void prop(WorldRenderContext c,Item item,double x,double y,double z,float size){
  var d=new Vec3d(x+(cycle-1)%3*384,y,z+(cycle-1)/3*384).subtract(c.camera().getPos());
  if(d.lengthSquared()>48*48)return;
  var m=c.matrixStack();m.push();m.translate(d.x,d.y,d.z);
  m.multiply(RotationAxis.POSITIVE_Y.rotation((float)Math.atan2(-d.x,-d.z)));
  m.scale(size,size,size);
  var mc=MinecraftClient.getInstance();
  mc.getItemRenderer().renderItem(props.computeIfAbsent(item,ItemStack::new),ModelTransformationMode.FIXED,
    LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,m,c.consumers(),mc.world,0);
  m.pop();
 }
 static void render(WorldRenderContext c){
  if(cycle<1||cycle>10)return;
  if(cycle>=2)custom(c,8304.5,73.38,8310.83,1.05f,0f,MomentPropModels::exchangeBox);
  if(cycle>=4)custom(c,8408.5,73.02,8382.7,1.0f,0f,(m,v,l)->MomentPropModels.chessboard(m,v,l,turn));
  switch(cycle){
   case 1 -> {if(!seen(Moment.ROD))custom(c,8409.5,72.05,8382.5,1.0f,22f,MomentPropModels::fishingRod);}
   case 2 -> {
    custom(c,8316.17,73.08,8306.12,1.0f,15f,MomentPropModels::mug);
    custom(c,8316.15,73.08,8306.87,1.0f,-28f,MomentPropModels::mug);
    if(!second)custom(c,8316.6,73.68,8306.7,1.05f,0f,MomentPropModels::lantern);
   }
   case 3 -> {
    custom(c,8387.4,73.28,8420.96,1.1f,-12f,MomentPropModels::fieldJournal);
    custom(c,8356.5,73.38,8432.5,1.1f,8f,MomentPropModels::workerJacket);
    if(!seen(Moment.HALF))prop(c,Items.PAPER,8355.6,72.47,8435.5,.48f);
   }
   case 4 -> {
    prop(c,Items.CAMPFIRE,8331.5,71.34,8270.5,.66f);
    prop(c,Items.BROWN_BED,8330.4,71.34,8270.5,.86f);
    if(!seen(Moment.CAMP))prop(c,Items.BREAD,8330.9,71.36,8271.1,.43f);
   }
   case 5 -> {
    prop(c,Items.LEVER,8356.5,73.3,8432.5,.73f);
    phone(c);
    if(power&&!hung)custom(c,8333.5,74.26,8395.6,1.05f,-15f,MomentPropModels::hardHat);
   }
   case 6 -> {
    custom(c,8287.5,74.16,8345.97,1.0f,20f,MomentPropModels::bootPair);
    custom(c,8292.93,73.36,8343.5,1.0f,-35f,MomentPropModels::bootPair);
    custom(c,8328.5,74.26,8395.5,1.15f,30f,MomentPropModels::hookKey);
    if(!seen(Moment.OTHER))prop(c,Items.PAPER,8415.5,73.25,8382.87,.5f);
    long wt=c.world()==null?0L:c.world().getTime();
    for(int i=0;i<3;i++)if(seen(Moment.SIGNAL)||((wt%100)-15*i+100)%100<35)
     custom(c,8327.15,74.36,8392.5+i,1.1f,0f,MomentPropModels::lantern);
   }
   case 7 -> {
    prop(c,Items.MAP,8316.4,73.5,8306.96,.56f);
    if(seen(Moment.CUP))custom(c,8305.5,72.92,8304.5,1.0f,10f,MomentPropModels::mug);
    else custom(c,8305.5,72.92,8304.5,1.0f,18f,MomentPropModels::fieldJournal);
    if(seen(Moment.BOOK))custom(c,8306.5,72.92,8302.5,1.0f,-14f,MomentPropModels::fieldJournal);
    else custom(c,8306.5,72.92,8302.5,1.0f,-20f,MomentPropModels::mug);
   }
   case 8 -> prop(c,Items.AMETHYST_SHARD,8329.16,74.18,8388.9,.24f);
   case 9 -> {
    custom(c,8290.5,75.45,8339.7,1.4f,0f,MomentPropModels::lantern);
    prop(c,Items.BOWL,8293.5,74.25,8345.5,.55f);
   }
   case 10 -> prop(c,thaw?Items.CHEST:Items.WHITE_CANDLE,8331.5,71.45,8270.5,.9f);
  }
 }
}
