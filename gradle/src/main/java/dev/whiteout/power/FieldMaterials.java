package dev.whiteout.power;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Materials rendered behind native widgets, in Minecraft GUI coordinates. */
public final class FieldMaterials {
 public enum Surface {
  KEYCAP("keycap"), CANVAS("canvas"), PAPER("paper"), SLATE("slate"), STEEL("steel"), OXIDE("oxide"), CORK("cork");
  final Identifier texture;
  Surface(String name){texture=PowerDevices.id("textures/gui/field/"+name+".png");}
 }
 private FieldMaterials(){}
 public static void draw(DrawContext d,Surface surface,int x,int y,int w,int h){
  if(w<=0||h<=0)return;
  d.drawTexture(surface.texture,x,y,w,h,0,0,256,128,256,128);
  if(surface==Surface.PAPER){
   // Keep the original paper fibre visible through the cooler wash.
   d.fillGradient(x,y,x+w,y+h,0x646e8da6,0x37667e91);
   d.fill(x,y,x+2,y+h,0x23333f43);
   d.fill(x+w-2,y,x+w,y+h,0x1e354248);
  }
 }
 public static void backdrop(DrawContext d,int w,int h){
  draw(d,Surface.CANVAS,0,0,w,h);
  d.fillGradient(0,0,w,h,0x100c0c08,0x6a11120e);
  for(int x=6;x<w-7;x+=7){d.fill(x,4,x+3,5,0x758b8971);d.fill(x,h-5,x+3,h-4,0x658b8971);}
 }
 public static void panel(DrawContext d,Surface surface,int x,int y,int w,int h){
  d.fill(x+2,y+3,x+w+2,y+h+3,0x440d161d);
  draw(d,surface,x,y,w,h);
  d.drawBorder(x,y,w,h,0xff505654);
  d.fill(x+1,y+1,x+w-1,y+2,0x55e9eff0);
 }
 public static void key(DrawContext d,int x,int y,int w,int h,boolean active,boolean focus,boolean down,boolean stamp){
  int top=y+(down?2:0);
  d.fill(x,y+2,x+w,y+h,0xff403f34);
  draw(d,Surface.KEYCAP,x,top,w,h-(top-y)-2);
  int tint=!active?0x99898677:stamp?0xe3914136:focus?0xb1e9c58a:0x3360869c;
  d.fill(x,top,x+w,y+h-2,tint);
  d.fill(x+1,top,x+w-1,top+1,0xadafa98f);
  d.fill(x+1,y+h-3,x+w-1,y+h-2,0xff867e66);
  if(focus)d.drawBorder(x,top,w,h-(top-y)-1,0xff9b5338);
 }
 // The binary base module supplies several editors. Keep foregrounds, markers
 // and alpha overlays intact, and replace their large flat dark plates in-place.
 public static void legacyFill(DrawContext d,int x,int y,int right,int bottom,int color){
  if(right-x>=100&&bottom-y>=36&&(color>>>24)>=128&&((color>>16)&255)<76&&((color>>8)&255)<90&&(color&255)<105){
   if(x==0&&y==0)backdrop(d,right,bottom);
   else panel(d,Surface.SLATE,x,y,right-x,bottom-y);
  }else d.fill(x,y,right,bottom,color);
 }
}
