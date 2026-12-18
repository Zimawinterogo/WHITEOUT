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
 static void clear(){cycle=mask=until=0;}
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
  return MathHelper.clamp((float)(p.getPos().distanceTo(new Vec3d(8331.5,71,9422.5))-2)/8,0,1);
 }
 private static void phone(WorldRenderContext c){
  var mc=MinecraftClient.getInstance();
  var offset=new Vec3d(8719.5,74,8774.5).subtract(c.camera().getPos());
  if(offset.lengthSquared()>900)return;
  var m=c.matrixStack();
  double shift=hung?.33:0;
  double[][] pieces={{0,0,0,.64,.19,.49},{0,.19,.08,.48,.1,.26},
   {shift,.29,-.05,.13,.1,.65},{shift,.21,-.32,.22,.14,.18},{shift,.21,.22,.22,.14,.18}};
  for(var v:pieces){
   m.push();m.translate(offset.x+v[0]-v[3]/2,offset.y+v[1],offset.z+v[2]-v[5]/2);
   m.scale((float)v[3],(float)v[4],(float)v[5]);
   mc.getBlockRenderManager().renderBlockAsEntity(net.minecraft.block.Blocks.POLISHED_BLACKSTONE.getDefaultState(),m,c.consumers(),0xd000d0,OverlayTexture.DEFAULT_UV);
   m.pop();
  }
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
  if(cycle>=2)prop(c,Items.CHEST,8304.5,73.52,8310.83,.53f);
  if(cycle>=4)prop(c,Items.DAYLIGHT_DETECTOR,8408.5,73.07,8382.7,.64f);
  switch(cycle){
   case 1 -> {if(!seen(Moment.ROD))prop(c,Items.FISHING_ROD,8409.5,72.35,8382.5,.86f);}
   case 2 -> {
    prop(c,Items.FLOWER_POT,8316.17,73.17,8306.12,.38f);
    prop(c,Items.FLOWER_POT,8316.15,73.17,8306.87,.38f);
    if(!second)prop(c,Items.LANTERN,8316.6,73.85,8306.7,.53f);
   }
   case 3 -> {
    prop(c,Items.WRITABLE_BOOK,8387.4,73.35,8420.96,.55f);
    prop(c,Items.LEATHER_CHESTPLATE,8356.5,73.48,8432.5,.87f);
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
    if(power&&!hung)prop(c,Items.LEATHER_HELMET,8333.5,74.38,8395.6,.7f);
   }
   case 6 -> {
    prop(c,Items.LEATHER_BOOTS,8287.5,74.3,8345.97,.56f);
    prop(c,Items.LEATHER_BOOTS,8292.93,73.5,8343.5,.56f);
    prop(c,Items.TRIPWIRE_HOOK,8328.5,74.3,8395.5,.57f);
    if(!seen(Moment.OTHER))prop(c,Items.PAPER,8415.5,73.25,8382.87,.5f);
    for(int i=0;i<3;i++)if(seen(Moment.SIGNAL)||((MinecraftClient.getInstance().world.getTime()%100)-15*i+100)%100<35)
     prop(c,Items.LANTERN,8327.15,74.52,8392.5+i,.58f);
   }
   case 7 -> {
    prop(c,Items.MAP,8316.4,73.5,8306.96,.56f);
    prop(c,seen(Moment.CUP)?Items.FLOWER_POT:Items.BOOK,8305.5,73,8304.5,.45f);
    prop(c,seen(Moment.BOOK)?Items.BOOK:Items.FLOWER_POT,8306.5,73,8302.5,.45f);
   }
   case 8 -> prop(c,Items.AMETHYST_SHARD,8329.16,74.18,8388.9,.24f);
   case 9 -> {
    prop(c,Items.LANTERN,8290.5,75.7,8339.7,.92f);
    prop(c,Items.BOWL,8293.5,74.25,8345.5,.55f);
   }
   case 10 -> prop(c,thaw?Items.CHEST:Items.WHITE_CANDLE,8331.5,71.45,8270.5,.9f);
  }
 }
}
