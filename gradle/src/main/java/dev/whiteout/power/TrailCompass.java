package dev.whiteout.power;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Position packets expire if a scene ends or the player leaves the party. */
final class TrailCompass {
 private static int x,z,expires;
 private static String goal="";
 private static String sideTitle="",sideHint="";
 static void updateSide(String data){
  sideTitle="";sideHint="";
  if(data==null||data.isEmpty())return;
  var parts=data.split("\\n",2);
  sideTitle=parts[0];
  sideHint=parts.length>1?parts[1]:"";
 }
 static void update(String data){
  goal="";
  var p=MinecraftClient.getInstance().player;
  if(p==null||data.isEmpty())return;
  var parts=data.split("\\n",3);
  if(parts.length!=3)return;
  x=Integer.parseInt(parts[0]);z=Integer.parseInt(parts[1]);
  goal=parts[2];expires=p.age+35;
 }
 static void draw(DrawContext g,MinecraftClient mc){
  var p=mc.player;
  if(goal.isEmpty()||p==null||p.age>expires||mc.currentScreen!=null||mc.options.hudHidden)return;
  var font=mc.textRenderer;
  int width=mc.getWindow().getScaledWidth();
  int w=Math.min(210,width/2),left=9,top=10;
  boolean search=goal.startsWith("?");
  var rows=font.wrapLines(Text.literal(search?goal.substring(1):goal),w-42);
  int h=24+rows.size()*10;
  double dx=x+.5-p.getX(),dz=z+.5-p.getZ();
  double angle=Math.atan2(-dx,dz)-Math.toRadians(p.getYaw());
  var m=g.getMatrices();
  m.push();m.translate(left,top,0);
  g.fill(1,2,w+1,h+2,0x48000000);
  g.fill(0,0,w,h,0xcd101b21);
  g.fill(0,0,w,1,0x998ea4a6);
  g.fill(0,1,31,h,0xb51e3037);
  for(int i=2;i<h;i+=3)g.fill(0,i,w,i+1,0x092d535f);
  int cy=h/2;
  for(int i=0;i<32;i++){
   double r=i*Math.PI/16;
   int u=15+(int)Math.round(11*Math.sin(r)),v=cy+(int)Math.round(11*Math.cos(r));
   g.fill(u,v,u+1,v+1,i%8==0?0xffeee7cf:0x9babc4c6);
  }
  if(!search)for(int i=-6;i<=9;i++){
   int u=15+(int)Math.round(Math.sin(angle)*i),v=cy-(int)Math.round(Math.cos(angle)*i);
   int radius=Math.abs(i)<4?1:0;
   g.fill(u-radius,v-radius,u+radius+1,v+radius+1,i>0?0xffedab74:0xff8ba3ab);
  }
  g.fill(14,cy-1,17,cy+2,0xfff4ebd9);
  g.drawTextWithShadow(font,"ОСНОВНОЕ",37,6,0xff9cb6bc);
  String dist=search?"ПОИСК":Math.round(Math.hypot(dx,dz))+" м";
  g.drawTextWithShadow(font,dist,w-6-font.getWidth(dist),6,0xffedbe89);
  int y=18;
  for(var row:rows){g.drawTextWithShadow(font,row,37,y,0xffedf0ea);y+=10;}
  m.pop();
  if(!sideTitle.isEmpty()){
   int sy=top+h+5;
   var sRows=font.wrapLines(Text.literal(sideHint.isEmpty()?sideTitle:sideTitle+" — "+sideHint),w-14);
   int sh=16+sRows.size()*9;
   g.fill(left,sy,left+w,sy+sh,0xaa0f181d);
   g.fill(left,sy,left+2,sy+sh,0xffc7a668);
   g.drawTextWithShadow(font,"ПОБОЧНОЕ",left+7,sy+4,0xffd7b97a);
   int rowY=sy+14;
   for(var sr:sRows){g.drawTextWithShadow(font,sr,left+7,rowY,0xffd9e1e2);rowY+=9;}
  }
 }
}
