package dev.whiteout.power;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
public final class FuseSettingsScreen extends SharpScreen {
 private PowerNetwork.FuseSettings data;
 public FuseSettingsScreen(PowerNetwork.FuseSettings data){super(Text.translatable("screen.whiteout.fuse_settings"));this.data=data;}
 public void update(PowerNetwork.FuseSettings data){this.data=data;clearAndInit();}
 private void change(int delta){ClientPlayNetworking.send(new PowerNetwork.Action(data.pos(),100+Math.max(0,Math.min(100,data.percent()+delta))));}
 @Override protected void init(){
  int size=Math.min(240,Math.max(120,width-24)),x=(width-size)/2,y=height/2;
  addDrawableChild(ButtonWidget.builder(Text.literal("− 5%"),b->change(-5)).dimensions(x,y,size/2-3,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("+ 5%"),b->change(5)).dimensions(x+size/2+3,y,size/2-3,20).build());
  addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"),b->close()).dimensions(x,y+26,size,20).build());
 }
 @Override public void render(DrawContext c,int mx,int my,float delta){
  dev.whiteout.power.FieldMaterials.backdrop(c,width,height);
  int w=Math.min(240,Math.max(120,width-24)),x=(width-w)/2,y=height/2;
  FieldMaterials.panel(c,FieldMaterials.Surface.STEEL,x-6,y-60,w+12,114);
  c.drawCenteredTextWithShadow(textRenderer,title,width/2,y-52,WhiteoutTheme.SNOW);
  c.drawCenteredTextWithShadow(textRenderer,data.percent()+" %",width/2,y-37,WhiteoutTheme.ICE);
  c.fill(x,y-21,x+w,y-9,0xff282f29);
  int filled=(w-4)*Math.clamp(data.percent(),0,100)/100;
  c.fill(x+2,y-19,x+2+filled,y-11,0xffd3ad69);
  for(int i=1;i<10;i++){int tick=x+w*i/10;c.fill(tick,y-15,tick+1,y-9,0xff646553);}
  super.render(c,mx,my,delta);
 }
 @Override public boolean shouldPause(){return false;}
}
