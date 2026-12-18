package dev.whiteout.power;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.text.OrderedText;
import java.util.List;

/** Read-only pages; navigation requests only the owner's actual server-side history. */
final class NarrativeHistoryScreen extends SharpScreen {
 private final LakeStoryPackets.HistoryPage page;
 String pageText(){return page.text();}
 private int scroll;
 private List<OrderedText> lines=List.of();
 NarrativeHistoryScreen(LakeStoryPackets.HistoryPage page){super(Text.literal("История диалогов"));this.page=page;}
 private int panelWidth(){return Math.min(width-16,420);}
 private int left(){return (width-panelWidth())/2;}
 private int visible(){return Math.max(1,(height-104)/12);}
 private void ask(int index){
  if(client.getNetworkHandler()!=null)client.getNetworkHandler().sendChatCommand("whiteout signal history "+index);
 }
 private ButtonWidget button(String label,int x,int y,int w,Runnable action){
  return addDrawableChild(ButtonWidget.builder(Text.literal(label),b->action.run()).dimensions(x,y,w,20).build());
 }
 @Override protected void init(){
  int x=left()+8,w=panelWidth()-16,y=height-34;
  lines=textRenderer.wrapLines(Text.literal(page.total()==0?"Здесь появятся услышанные реплики и найденные записки.":page.text()),Math.max(30,w-24));
  scroll=Math.max(0,Math.min(scroll,lines.size()-visible()));
  button("‹",x,y,32,()->ask(page.index()-1)).active=page.index()>0;
  button("›",x+36,y,32,()->ask(page.index()+1)).active=page.index()+1<page.total();
  if(w>=265)button(StoryVoice.label(),x+w-161,y,89,()->{StoryVoice.toggle();clearChildren();init();});
  button("Закрыть",x+w-68,y,68,this::close);
  if(lines.size()>visible()){
   button("↑",x+w-20,48,20,()->scroll=Math.max(0,scroll-1));
   button("↓",x+w-20,71,20,()->scroll=Math.min(lines.size()-visible(),scroll+1));
  }
 }
 @Override public void render(DrawContext d,int mx,int my,float delta){
  FieldMaterials.backdrop(d,width,height);
  int x=left(),w=panelWidth();
  FieldMaterials.draw(d,FieldMaterials.Surface.PAPER,x,8,w,height-16);
  d.drawText(textRenderer,title,x+12,17,0xff393127,false);
  String subtitle=page.total()==0?"Нет записей":("Цикл "+page.cycle()+" · "+(page.kind().equals("note")?"Записка":page.speaker()));
  d.drawTextWrapped(textRenderer,Text.literal(subtitle),x+12,33,w-24,0xff615446);
  for(int i=scroll;i<Math.min(scroll+visible(),lines.size());i++)d.drawText(textRenderer,lines.get(i),x+12,51+(i-scroll)*12,0xff403a32,false);
  d.drawCenteredTextWithShadow(textRenderer,page.total()==0?"0 / 0":(page.index()+1)+" / "+page.total(),width/2,height-29,0xff403a32);
  super.render(d,mx,my,delta);
 }
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
  if(vertical==0)return false;
  int dir=vertical>0?-1:1;
  int next=Math.max(0,Math.min(scroll+dir,lines.size()-visible()));
  if(next!=scroll)scroll=next;
  else if(page.index()+dir>=0&&page.index()+dir<page.total())ask(page.index()+dir);
  return true;
 }
 @Override public boolean shouldPause(){return false;}
}
