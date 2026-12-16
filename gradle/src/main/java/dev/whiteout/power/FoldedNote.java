package dev.whiteout.power;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

final class FoldedNote extends SharpScreen {
 private final String message;
 FoldedNote(String message){super(Text.literal("Записка под крышкой"));this.message=message;}
 @Override public boolean shouldPause(){return false;}
 @Override public boolean mouseClicked(double x,double y,int button){close();return true;}
 @Override public void render(DrawContext g,int mx,int my,float delta){
  int w=Math.min(235,width-32),x=(width-w)/2;
  var rows=textRenderer.wrapLines(Text.literal(message),w-40);
  int h=86+rows.size()*13,y=(height-h)/2;
  var m=g.getMatrices();m.push();m.translate(width/2f,height/2f,0);
  m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(-2));
  m.translate(-width/2f,-height/2f,0);
  g.fill(x+3,y+4,x+w+4,y+h+5,0x74080401);
  FieldMaterials.draw(g,FieldMaterials.Surface.PAPER,x,y,w,h);
  for(int i=0;i<w;i+=3){
   int nick=(i*11+i*i)%5;
   g.fill(x+i,y+h-1,x+i+3,y+h+nick,0xffb2a283);
   g.fill(x+i,y,x+i+3,y+nick,0x50493727);
  }
  g.fill(x+w/2,y,x+w/2+1,y+h,0x335b391c);
  g.fill(x+w/2+1,y,x+w/2+2,y+h,0x49fff9d1);
  g.drawText(textRenderer,title,x+19,y+17,0xff583e2c,false);
  g.fill(x+19,y+31,x+w-19,y+32,0x74573825);
  int line=y+43;
  for(var row:rows){g.drawText(textRenderer,row,x+19,line,0xff302a22,false);line+=13;}
  g.drawText(textRenderer,"[Esc]  Сложить",x+w-19-textRenderer.getWidth("[Esc]  Сложить"),y+h-21,0xff594933,false);
  m.pop();
 }
}
