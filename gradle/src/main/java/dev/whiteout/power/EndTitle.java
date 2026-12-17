package dev.whiteout.power;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
final class EndTitle extends SharpScreen {
 private final boolean replay,lobby;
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
  int y=height/2+22;
  if(replay){button(confirm.equals("whiteout solo-replay confirm")?"Подтвердить новую игру":"Начать заново",y,()->action("whiteout solo-replay confirm"));y+=23;}
  if(lobby){button(confirm.equals("whiteout solo-lobby return confirm")?"Подтвердить возврат":"Вернуться в лобби",y,()->action("whiteout solo-lobby return confirm"));y+=23;}
  button("В главное меню",y,()->{
   if(client.world!=null)client.world.disconnect();
   client.disconnect();
   client.setScreen(new TitleScreen());
  });
 }
 @Override public void render(DrawContext g,int x,int y,float delta){
  g.fill(0,0,width,height,0xff05090c);
  g.drawCenteredTextWithShadow(textRenderer,"W H I T E O U T",width/2,height/2-32,0xffe1e5e5);
  g.fill(width/2-14,height/2-14,width/2+14,height/2-13,0xff526269);
  g.drawCenteredTextWithShadow(textRenderer,"К О Н Е Ц",width/2,height/2-5,0xff95a6ab);
  super.render(g,x,y,delta);
 }
 @Override public boolean shouldPause(){return false;}
}
