package dev.whiteout.power;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

public final class FieldJournalScreen extends SharpScreen {
 private static final Identifier PAGE=PowerDevices.id("textures/gui/field/journal.png");
 private final String[] values=new String[6];
 private final TextFieldWidget[] fields=new TextFieldWidget[6];
 private int cycle;
 private float scale;
 private int left,top;
 private final BlockPos aim;
 private String notice="";
 private boolean saving;

 private FieldJournalScreen(FieldMenuPacket packet,BlockPos aim){
  super(Text.literal("Полевой журнал"));cycle=packet.cycle();this.aim=aim;
  setPoint(0,BlockPos.fromLong(packet.start()));setPoint(3,BlockPos.fromLong(packet.thermos()));
  notice=packet.message();
 }
 static void register(){
  ClientPlayNetworking.registerGlobalReceiver(FieldMenuPacket.ID,(p,ctx)->ctx.client().execute(()->{
   var mc=ctx.client();
   if(p.cycle()==0){mc.setScreen(new FieldCommandsScreen());return;}
   if(mc.currentScreen instanceof FieldJournalScreen journal && journal.saving){
    journal.saving=false;journal.notice=p.message();return;
   }
   BlockPos aim=mc.crosshairTarget instanceof BlockHitResult h && h.getType()==HitResult.Type.BLOCK?h.getBlockPos().offset(h.getSide()):null;
   mc.setScreen(new FieldJournalScreen(p,aim));
  }));
 }
 private static Text lettering(String value){return Text.literal(value).styled(style->style.withFont(PowerDevices.id("field")));}
 private void setPoint(int i,BlockPos p){
  int[] xyz={p.getX(),p.getY(),p.getZ()};
  for(int j=0;j<3;j++){values[i+j]=Integer.toString(xyz[j]);if(fields[i+j]!=null)fields[i+j].setText(values[i+j]);}
 }
 private int x(int v){return left+Math.round(v*scale);}
 private int y(int v){return top+Math.round(v*scale);}
 private int size(int v){return Math.max(1,Math.round(v*scale));}
 private void hotspot(String label,int px,int py,int w,int h,Runnable click){
  addDrawableChild(new ButtonWidget(x(px),y(py),size(w),size(h),Text.literal(label),b->click.run(),s->s.get()){
   @Override protected void renderWidget(DrawContext d,int mx,int my,float delta){
    if(isHovered()||isFocused()){
     int xx=getX(),yy=getY();d.fill(xx,yy,xx+getWidth(),yy+getHeight(),0x39e9b45d);
     d.drawBorder(xx,yy,getWidth(),getHeight(),0xff986731);
    }
   }
  });
 }
 private void page(int dir){
  client.getNetworkHandler().sendChatCommand("whiteout cycle "+(Math.floorMod(cycle-1+dir,15)+1));
 }
 @Override protected void init(){
  scale=Math.min(width/880f,height/540f);left=(width-size(880))/2;top=(height-size(540))/2;
  hotspot("Предыдущий цикл",494,78,43,38,()->page(-1));
  hotspot("Следующий цикл",704,78,44,38,()->page(1));
  if(cycle!=1)return;
  for(int i=0;i<6;i++){
   final int index=i;int px=449+i%3*113,py=220+i/3*90;
   var f=new TextFieldWidget(textRenderer,x(px),y(py),size(86),Math.max(12,size(27)),Text.literal((i<3?"Старт ":"Термос ")+"XYZ".charAt(i%3)));
   f.setRenderTextProvider((v,offset)->lettering(v).asOrderedText());f.setDrawsBackground(false);f.setMaxLength(10);f.setEditableColor(0xff334e62);f.setText(values[i]);
   f.setChangedListener(v->values[index]=v);fields[i]=addDrawableChild(f);
  }
  hotspot("Где я стою",609,180,156,39,()->{setPoint(0,client.player.getBlockPos());notice="";});
  hotspot("С прицела",609,270,156,39,()->{
   if(aim==null){notice="Наведи прицел на стол перед открытием журнала.";return;}
   setPoint(3,aim);notice="";
  });
  hotspot("Сохранить точки",583,386,184,52,this::save);
 }
 private void save(){
  if(saving)return;
  try{for(String v:values)Integer.parseInt(v);}
  catch(NumberFormatException ex){notice="Для каждой оси нужно целое число.";return;}
  saving=true;
  client.getNetworkHandler().sendChatCommand("whiteout cycle 1 set "+String.join(" ",values));
 }
 @Override public void render(DrawContext d,int mx,int my,float dt){
  FieldMaterials.backdrop(d,width,height);
  d.drawTexture(PAGE,left,top,size(880),size(540),0,0,880,540,880,540);
  d.drawText(textRenderer,lettering((cycle<10?"0":"")+cycle+" / 15"),x(552),y(90),0xff374c55,false);
  d.drawText(textRenderer,lettering(cycle<=10?SignalScript.TITLES[cycle]:"Пустой цикл"),x(430),y(144),0xff303a37,false);
  if(cycle!=1){
   FieldMaterials.draw(d,FieldMaterials.Surface.PAPER,x(420),y(183),size(365),size(262));
   d.drawTextWrapped(textRenderer,Text.literal(cycle<=10?notice:"Свободный участок."),x(430),y(207),size(325),0xff42483c);
  }
  for(var f:fields)if(f!=null)f.setVisible(cycle==1 && f.isFocused());
  super.render(d,mx,my,dt);
  if(cycle==1)for(var f:fields)if(f!=null&&!f.isFocused()){
   d.drawText(textRenderer,lettering(f.getText()),f.getX(),f.getY(),0xff334e62,false);
   f.setVisible(true);
  }
  if(cycle==1&&!notice.isBlank()){
   int h=textRenderer.getWrappedLinesHeight(notice,Math.max(32,size(337)))+8;
   int yy=y(378)-h;
   d.fill(x(426),yy,x(775),yy+h,0xffe7dec4);
   d.drawTextWrapped(textRenderer,Text.literal(notice),x(431),yy+3,size(337),0xff773b2d);
  }
 }
}
