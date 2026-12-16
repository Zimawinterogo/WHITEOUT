package dev.whiteout.power;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

public final class StarterScreen extends SharpScreen {
 public final BlockPos pos;private long epoch;private int progress,status;private boolean waiting;private ButtonWidget pull;
 public StarterScreen(PowerNetwork.Starter v){super(Text.translatable("screen.whiteout.starter"));pos=v.pos();epoch=v.start();progress=v.progress();status=v.status();}
 @Override protected void init(){pull=addDrawableChild(ButtonWidget.builder(Text.translatable("screen.whiteout.pull"),b->pull()).dimensions(width/2-100,height/2+55,200,22).build());}
 public void update(PowerNetwork.Starter v){epoch=v.start();progress=v.progress();status=v.status();waiting=false;if(status==3||status==4)close();}
 private boolean worn(){return client!=null&&client.world!=null&&client.world.isChunkLoaded(pos)&&client.world.getBlockState(pos).isOf(PowerDevices.OLD_GENERATOR);}
 private int period(){return worn()?WornStarterLogic.period(progress):StarterLogic.period(progress);}
 private int windowStart(){return worn()?WornStarterLogic.windowStart(progress):StarterLogic.windowStart(progress);}
 private int windowEnd(){return worn()?WornStarterLogic.windowEnd(progress):StarterLogic.windowEnd(progress);}
 private int phase(long ticks){return worn()?WornStarterLogic.phase(ticks,progress):StarterLogic.phase(ticks,progress);}
 private void pull(){if(waiting||client==null||client.world==null||client.world.getTime()<epoch)return;waiting=true;ClientPlayNetworking.send(new PowerNetwork.Action(pos,1));}
 @Override public void tick(){
  if(client==null||client.world==null||client.player==null||!client.player.isAlive()||client.player.squaredDistanceTo(pos.toCenterPos())>36||!(client.world.getBlockEntity(pos) instanceof DeviceEntity)){close();return;}
  pull.active=!waiting&&client.world.getTime()>=epoch;
 }
 @Override public boolean shouldPause(){return false;}
 @Override public void close(){if(client!=null){if(client.getNetworkHandler()!=null)ClientPlayNetworking.send(new PowerNetwork.Action(pos,2));client.setScreen(null);}}
 @Override public boolean keyPressed(int key,int scancode,int modifiers){if(key==GLFW.GLFW_KEY_SPACE){pull();return true;}return super.keyPressed(key,scancode,modifiers);}
 @Override public void render(DrawContext c,int mouseX,int mouseY,float delta){
  int span=Math.min(300,width-40),x=(width-span)/2,y=height/2;
  FieldMaterials.panel(c,worn()?FieldMaterials.Surface.OXIDE:FieldMaterials.Surface.STEEL,x-12,y-88,span+24,178);
  for(int sx:new int[]{x-6,x+span+2})for(int sy:new int[]{y-82,y+80}){
   c.fill(sx,sy,sx+4,sy+4,0xffc4bda2);c.fill(sx,sy+2,sx+4,sy+3,0xff56594e);
  }
  c.fill(x-3,y-21,x+span+3,y+18,0xff202b29);
  for(int n=0;n<=40;n++){int tick=x+n*span/40;c.fill(tick,y+16-(n%5==0?5:2),tick+1,y+16,0xffaaa790);}
  c.drawCenteredTextWithShadow(textRenderer,title,width/2,y-72,0xE4ECEB);
  var help=textRenderer.wrapLines(Text.translatable(worn()?"screen.whiteout.worn_instruction":"screen.whiteout.instruction"),span-10);
  int row=y-46-(help.size()-1)*6;
  for(var line:help){c.drawTextWithShadow(textRenderer,line,(width-textRenderer.getWidth(line))/2,row,0xCED6D7);row+=11;}
  c.fill(x,y-10,x+span,y+10,0xFF303B41);
  c.fill(x+span*windowStart()/period(),y-10,x+span*windowEnd()/period(),y+10,0xFF577D55);
  if(client!=null&&client.world!=null){long elapsed=client.world.getTime()-epoch;float phase=elapsed<0?0:(phase(elapsed)+delta)/period();int marker=x+(int)(phase*span);c.fill(marker-2,y-15,marker+2,y+15,0xFFF0D8A2);}
  c.drawCenteredTextWithShadow(textRenderer,Text.translatable("screen.whiteout.progress",progress,worn()?WornStarterLogic.PULLS:StarterLogic.PULLS),width/2,y+23,0xE4ECEB);
  if(status==2)c.drawCenteredTextWithShadow(textRenderer,Text.translatable("screen.whiteout.miss"),width/2,y+39,0xD58A75);
  int count=worn()?WornStarterLogic.PULLS:StarterLogic.PULLS;
  for(int i=0;i<count;i++){int xx=width/2-count*6+i*12;c.fill(xx,y+35,xx+9,y+38,i<progress?0xffdfc18a:0xff3e4337);}
  super.render(c,mouseX,mouseY,delta);
 }
}
