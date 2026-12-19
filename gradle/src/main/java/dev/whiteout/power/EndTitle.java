package dev.whiteout.power;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
final class EndTitle extends SharpScreen {
 private final boolean replay,lobby;
 private int lobbyWait=200;
 @Override public void tick(){
  super.tick();
  if(lobby&&confirm.isEmpty()&&!LakeStoryClient.paused&&--lobbyWait==0){
   confirm="whiteout solo-lobby return confirm";
   action(confirm);
  }
 }
 private String confirm="";
 EndTitle(String mode){super(Text.literal("WHITEOUT"));lobby="lobby".equals(mode);replay=lobby||"replay".equals(mode);}
 private void action(String command){
  if(!command.equals(confirm)){confirm=command;clearAndInit();return;}
  if(client.getNetworkHandler()==null)return;
  client.getNetworkHandler().sendChatCommand(command);
  // Let server errors be visible in chat; successful reset clears overlays.
  close();
 }
 private void button(String label,int y,Runnable action){
  int w=Math.min(width-12,190);
  addDrawableChild(ButtonWidget.builder(Text.literal(label),b->action.run()).dimensions((width-w)/2,y,w,20).build());
 }
 @Override protected void init(){
  int y=panelTop()+68;
  if(replay){button(confirm.equals("whiteout solo-replay confirm")?"Подтвердить новую игру":"Начать заново",y,()->action("whiteout solo-replay confirm"));y+=23;}
  if(lobby){button(confirm.equals("whiteout solo-lobby return confirm")?"Подтвердить возврат":"Вернуться в лобби",y,()->action("whiteout solo-lobby return confirm"));y+=23;}
  button("В главное меню",y,()->{
   if(client.world!=null)client.world.disconnect();
   client.disconnect();
   client.setScreen(new TitleScreen());
  });
 }
 private int panelTop(){return Math.max(0,Math.min(height/2-46,height-150));}
 @Override public void render(DrawContext g,int x,int y,float delta){
  g.fill(0,0,width,height,0xff0b1217);
  int panelW=Math.min(width-24,240),panelH=150;
  int px=(width-panelW)/2,py=panelTop();
  g.fill(px,py,px+panelW,py+panelH,0xcd101b21);
  g.fill(px,py,px+panelW,py+1,0x998ea4a6);
  g.fill(px,py+panelH-1,px+panelW,py+panelH,0x448ea4a6);
  g.drawCenteredTextWithShadow(textRenderer,"W H I T E O U T",width/2,py+14,0xffeef4f6);
  g.fill(width/2-18,py+32,width/2+18,py+33,0xff9cb6bc);
  g.drawCenteredTextWithShadow(textRenderer,"К О Н Е Ц",width/2,py+41,0xff9cb6bc);
  super.render(g,x,y,delta);
 }
 // Escape used to strand the player in the finished world without replay controls.
 @Override public boolean shouldCloseOnEsc(){return false;}
 @Override public boolean shouldPause(){return false;}
}
