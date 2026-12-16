package dev.whiteout.power;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import com.google.gson.Gson;

/** Escape postpones the choice. The server validates every button against its own offer. */
final class SignalCard extends SharpScreen {
 private final String[] content;
 private SignalCard(String[] data){super(Text.literal(data[0]));content=data;}
 static void open(MinecraftClient mc,String payload){
  String[] data=new Gson().fromJson(payload,String[].class);
  if(data!=null&&data.length>=3&&data.length<=14)mc.setScreen(new SignalCard(data));
 }
 @Override protected void init(){
  int w=Math.min(width-24,320),left=(width-w)/2;
  int top=height/2+5;
  for(int i=3;i<content.length;i++){
   final int index=i-3;
   addDrawableChild(ButtonWidget.builder(Text.literal(content[i]),button->{
    client.getNetworkHandler().sendChatCommand("whiteout signal answer "+content[2]+" "+index);close();
   }).dimensions(left,top+index*21,w,19).build());
  }
 }
 @Override public boolean shouldPause(){return false;}
 @Override public void render(DrawContext d,int mx,int my,float delta){
  int w=Math.min(width-24,320),x=(width-w)/2;
  FieldMaterials.draw(d,FieldMaterials.Surface.PAPER,x-6,Math.max(1,height/2-90),w+12,96+21*(content.length-3));
  d.drawText(textRenderer,title,x,height/2-77,0xff393127,false);
  d.drawTextWrapped(textRenderer,Text.literal(content[1]),x,height/2-54,w,0xff403a32);
  super.render(d,mx,my,delta);
 }
}
