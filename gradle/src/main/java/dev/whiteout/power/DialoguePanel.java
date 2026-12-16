package dev.whiteout.power;

import dev.whiteout.client.DialogueScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.text.*;
import net.minecraft.util.math.RotationAxis;
import java.util.List;

/** Wind-blown ink panel and taped photograph. All measurements in scaled GUI pixels. */
public final class DialoguePanel {
 private DialoguePanel(){}
 private static long started,changed,last;
 private static String previous="";
 static void reset(){started=changed=last=0;previous="";}
 // The base screen measures in GUI units, not framebuffer pixels. Recalculate on
 // every layout pass so resizing an open dialogue also updates its history.
 private static float panelScale(){
  var window=MinecraftClient.getInstance().getWindow();
  float fit=Math.min(window.getScaledWidth()/800f,window.getScaledHeight()/360f);
  float floor=window.getScaleFactor()<1.5?.90f:.68f;
  return Math.clamp(fit,floor,1f);
 }
 public static int width(int available){
  // Reserve the longest wind streak outside the right edge.
  return Math.min(332,(int)(available/panelScale()));
 }
 public static List<OrderedText> wrap(MutableText text,int w){
  return MinecraftClient.getInstance().textRenderer.wrapLines(text.styled(s->s.withFont(PowerDevices.id("dialogue"))),Math.min(186,(int)((w-119)/1.12f)));
 }
 public static int height(List<?> rows){return (int)Math.ceil(panelScale()*Math.max(70,rows.size()*14+18));}
 private static void rect(DrawContext c,int x,int y,int w,int h,int color){c.fill(x,y,x+w,y+h,color);}
 private static void backdrop(DrawContext c,int x,int y,int w,int h){
  rect(c,x+11,y+2,w-23,h,0x5103080b);
  rect(c,x+9,y,w-22,h,0xe20a1219);
  for(int i=0;i<h;i++){
   int grain=(i*37+i*i*13)%23;
   rect(c,x+10,y+i,w-25,1,((grain/3+2)<<24)|0x78909c);
  }
  rect(c,x+9,y,2,h,0xffbccdd0);
  rect(c,x+11,y,w-27,1,0x50547686);
  rect(c,x+11,y+h-1,w-27,1,0x6424313a);
  rect(c,x+9,y+4,2,8,0xffe3c289);
 }
 public static void draw(DialogueScreen screen,DrawContext c,Entity direct,String name,String avatar,
                         List<OrderedText> lines,int w,int center,int y,int distance){
  name=name==null?"":name;avatar=avatar==null?"":avatar;
  long now=System.nanoTime()/1000000L;
  boolean newest=distance==1;
  if(newest){
   String key=name+"\n"+avatar;
   if(last==0||now-last>450){started=now;changed=0;}
   else if(!key.equals(previous))changed=now;
   last=now;previous=key;
  }
  float a=newest?Math.min(1f,(now-started)/240f):1f;
  a=a*a*(3-2*a);
  if(a<.01f)return;
  float u=newest&&changed!=0?Math.min(1f,(now-changed)/620f):1f;
  float angle=-5.27f+(float)(5*Math.sin(3*Math.PI*u)*(1-u)*(1-u));
  float zoom=panelScale();
  int h=Math.max(70,lines.size()*14+18),occupied=height(lines);
  if(StoryDialogueHud.isDisplay(screen)){
   int bottomGap=Math.max(82,Math.round(c.getScaledWindowHeight()*.19f));
   y=Math.max(1,c.getScaledWindowHeight()-occupied-bottomGap);
  }
  // Anchor the pale rule, not the irregular brush fringe, to the left safe margin.
  int rule=Math.max(Math.round(22*zoom),Math.round(c.getScaledWindowWidth()*.055f));
  int cy=y+occupied/2,cx=rule+Math.round((w-78)*zoom);
  int x=cx-w+58;
  y=cy-h/2;
  var font=MinecraftClient.getInstance().textRenderer;
  var m=c.getMatrices();
  m.push();
  try{
   if(a<1){c.draw();c.setShaderColor(1,1,1,a);m.translate(0,(1-a)*5,0);}
   m.translate(cx,cy,0);m.scale(zoom,zoom,1);m.translate(-cx,-cy,0);
   backdrop(c,x,y+7,w,h-12);
   int ty=cy-(lines.size()*14)/2+2;
   m.push();
   m.translate(x+31,ty,0);m.scale(1.12f,1.12f,1);
   for(var row:lines){c.drawText(font,row,0,0,0xfff4f1e8,true);m.translate(0,12.5f,0);}
   m.pop();
   m.translate(cx,cy,1);m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));m.translate(-cx,-cy,0);
   rect(c,cx-24,cy-27,53,61,0x88080a0b);
   rect(c,cx-26,cy-29,53,61,0xffe1ddce);
   rect(c,cx-24,cy-26,48,48,0xff292826);
   c.draw();
   // Entity scissoring uses absolute GUI coordinates, outside the panel transform.
   int side=Math.round(44*zoom);
   m.push();
   m.translate(cx,cy,0);m.scale(1/zoom,1/zoom,1);m.translate(-cx,-cy,0);
   boolean shown;
   try{shown=StoryPortraits.drawPortrait(c,name,avatar,direct,screen,cx-side/2,cy-Math.round(24*zoom),side);}
   finally{m.pop();}
   if(!shown){
    rect(c,cx-24,cy-26,48,48,0xff000000);
    m.push();
    m.translate(cx,cy-2,0);m.scale(2f,2f,1);
    c.drawCenteredTextWithShadow(font,"?",0,-4,0xffffffff);
    m.pop();
   }
   rect(c,cx-15,cy-32,31,8,0xbfb5aa87);
   rect(c,cx-15,cy-31,31,1,0x52fff4d2);
   var caption=Text.literal(name).styled(s->s.withFont(PowerDevices.id("field")).withBold(true));
   float scale=Math.min(.85f,47f/Math.max(1,font.getWidth(caption)));
   if(scale<.6f){caption=Text.literal(font.trimToWidth(caption,66).getString()+"…").setStyle(caption.getStyle());scale=.6f;}
   m.translate(cx,cy+23,1);m.scale(scale,scale,1);
   c.drawText(font,caption,-font.getWidth(caption)/2,0,0xff302d26,false);
  }finally{
   m.pop();
   if(a<1){c.draw();c.setShaderColor(1,1,1,1);}
  }
 }
}