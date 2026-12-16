package dev.whiteout.power;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
final class EndTitle extends SharpScreen {
 EndTitle(){super(Text.literal("WHITEOUT"));}
 @Override protected void init(){
  addDrawableChild(ButtonWidget.builder(Text.translatable("menu.returnToMenu"),b->{
   if(client.world!=null)client.world.disconnect();
   client.disconnect();
   client.setScreen(new TitleScreen());
  }).dimensions(width/2-79,height/2+32,158,20).build());
 }
 @Override public void render(DrawContext g,int x,int y,float delta){
  g.fill(0,0,width,height,0xff05090c);
  g.drawCenteredTextWithShadow(textRenderer,"W H I T E O U T",width/2,height/2-12,0xffe1e5e5);
  g.fill(width/2-14,height/2+2,width/2+14,height/2+3,0xff526269);
  g.drawCenteredTextWithShadow(textRenderer,"К О Н Е Ц",width/2,height/2+10,0xff95a6ab);
  super.render(g,x,y,delta);
 }
 @Override public boolean shouldPause(){return false;}
}
