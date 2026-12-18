package dev.whiteout.power;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import com.google.gson.Gson;

/** Escape postpones the choice. The server validates every button against its own offer. */
final class SignalCard extends SharpScreen {
 private static final Identifier PHOTO_PORCH_EVENING = Identifier.of("whiteout", "textures/gui/photos/photo_porch_evening.png");
 private static final Identifier PHOTO_PIER_EAST = Identifier.of("whiteout", "textures/gui/photos/photo_pier_east.png");
 private static final Identifier PHOTO_PIER_WEST = Identifier.of("whiteout", "textures/gui/photos/photo_pier_west.png");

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
   d.drawTexture(PHOTO_PORCH_EVENING,x+3,y+3,0f,0f,80,54,80,54);
  }else if(photo){
   d.fill(x,y,x+86,y+59,0xffeee2c8);
   Identifier tex=content[0].endsWith("запад")?PHOTO_PIER_WEST:PHOTO_PIER_EAST;
   d.drawTexture(tex,x+3,y+3,0f,0f,80,53,80,53);
  }
  int inset=chess?70:photo||content[0].equals("Вечер на крыльце")?91:0;
  d.drawTextWrapped(textRenderer,Text.literal(content[1]),x+inset,y+5,w-inset,0xff403a32);
  super.render(d,mx,my,delta);
 }
}