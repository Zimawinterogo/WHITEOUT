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
  int y=height/2-64;
  boolean chess=content[0].startsWith("Партия · ");
  boolean photo=content[0].startsWith("Снимок · ");
  if(chess){
   int n=content[0].charAt(content[0].length()-1)-'0';
   char[] board=("rnbqkbnrpppppppp"+".".repeat(32)+"PPPPPPPPRNBQKBNR").toCharArray();
   int[] from={52,12,62,1,61,8},to={36,28,45,18,25,16};
   for(int i=0;i<n;i++){board[to[i]]=board[from[i]];board[from[i]]='.';}
   for(int i=0;i<64;i++){
    int a=x+8*(i%8),b=y+8*(i/8);
    d.fill(a,b,a+8,b+8,(i+i/8)%2==0?0xffbaad90:0xff796551);
    if(board[i]!='.'){
     int ink=Character.isUpperCase(board[i])?0xfff8f4dd:0xff201b1a;
     int r=Character.toLowerCase(board[i])=='p'?2:3;
     d.fill(a+4-r,b+4-r,a+4+r,b+4+r,ink);
    }
   }
  }else if(content[0].equals("Вечер на крыльце")){
   d.fill(x,y,x+86,y+60,0xffd4c7a6);
   d.fill(x+3,y+3,x+83,y+57,0xff736253);
   d.fill(x+32,y+24,x+56,y+45,0xffb49474);
   d.fill(x+8,y+26,x+27,y+46,0xff482e22);
   d.fill(x+35,y+6,x+55,y+21,0xff482e22);
   d.fill(x+12,y+30,x+21,y+40,0xffe5d5bb);
   d.fill(x+21,y+32,x+24,y+38,0xffe5d5bb);
   d.fill(x+38,y+8,x+52,y+18,0xff8e4940);
   d.fill(x+40,y+8,x+41,y+18,0xfff2dfac);
  }else if(photo){
   d.fill(x,y,x+86,y+59,0xffeee2c8);d.fill(x+3,y+3,x+83,y+56,0xffa5a598);
   for(int i=0;i<80;i++){
    int h=13+(int)(7*Math.sin(i*.13)+3*Math.sin(i*.33));
    d.fill(x+3+i,y+h,x+4+i,y+34,0xff60655e);
   }
   d.fill(x+3,y+34,x+83,y+56,0xff737e7c);
   d.fill(x+14,y+30,x+50,y+34,0xff392e23);
   for(int i=0;i<3;i++)d.fill(x+16+i*15,y+33,x+18+i*15,y+41,0xff403a32);
   int boat=x+(content[0].endsWith("запад")?8:56);
   for(int i=0;i<5;i++)d.fill(boat+i,y+44+i,boat+19-i,y+45+i,0xff392e23);
   d.fill(boat+8,y+34,boat+9,y+44,0xff392e23);
  }
  int inset=chess?70:photo||content[0].equals("Вечер на крыльце")?91:0;
  d.drawTextWrapped(textRenderer,Text.literal(content[1]),x+inset,y+5,w-inset,0xff403a32);
  super.render(d,mx,my,delta);
 }
}
