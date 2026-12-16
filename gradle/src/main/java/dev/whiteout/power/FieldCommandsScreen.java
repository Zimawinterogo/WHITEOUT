package dev.whiteout.power;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;
import java.util.*;

public final class FieldCommandsScreen extends SharpScreen {
 private final List<String> path=new ArrayList<>();
 private int page;
 FieldCommandsScreen(){super(Text.literal("Команды Whiteout"));}
 private void button(int x,int y,int w,String label,Runnable action){
  addDrawableChild(ButtonWidget.builder(Text.literal(label),b->action.run()).dimensions(x,y,w,20).build());
 }
 private String command(){return "/"+String.join(" ",path);}
 @Override protected void init(){
  var root=client.getNetworkHandler().getCommandDispatcher().getRoot();
  CommandNode<CommandSource> node=root;
  for(String part:path){node=node.getChild(part);if(node==null)return;}
  var children=node.getChildren().stream().filter(n->!path.isEmpty()||n.getName().startsWith("whiteout")||n.getName().equals("winteraction")).sorted(Comparator.comparing(CommandNode::getName)).toList();
  int rows=Math.max(1,Math.min(8,(height-125)/23)),per=rows*2;
  int x=width/2-Math.min(170,width/2-8),w=(width/2-x)*2,gap=5;
  page=Math.max(0,Math.min(page,(children.size()-1)/per));
  for(int i=page*per;i<Math.min((page+1)*per,children.size());i++){
   var child=children.get(i);boolean literal=child instanceof LiteralCommandNode;
   String name=child.getName();int slot=i-page*per;
   button(x+slot%2*(w+gap)/2,52+slot/2*23,(w-gap)/2,literal?name:"‹"+name+"›",()->{
    if(!literal){client.setScreen(new ChatScreen(command()+" "));return;}
    if(path.size()==1&&name.equals("cycle")){client.getNetworkHandler().sendChatCommand("whiteout cycle");return;}
    path.add(name);page=0;
    if(child.getChildren().isEmpty())client.setScreen(new ChatScreen(command()));else clearAndInit();
   });
  }
  int y=height-54;
  if(page>0)button(x,y,34,"‹",()->{page--;clearAndInit();});
  if((page+1)*per<children.size())button(x+39,y,34,"›",()->{page++;clearAndInit();});
  button(x+w-140,y,140,"Открыть в чате",()->client.setScreen(new ChatScreen(command()+" ")));
  if(!path.isEmpty())button(x,height-28,85,"Назад",()->{path.removeLast();page=0;clearAndInit();});
 }
 @Override public void render(DrawContext d,int mx,int my,float dt){
  WhiteoutTheme.backdrop(d,width,height);int w=Math.min(354,width-8);FieldMaterials.panel(d,FieldMaterials.Surface.SLATE,(width-w)/2,4,w,height-8);
  d.drawCenteredTextWithShadow(textRenderer,title,width/2,10,WhiteoutTheme.SNOW);
  d.drawCenteredTextWithShadow(textRenderer,command(),width/2,29,WhiteoutTheme.MUTED);
  super.render(d,mx,my,dt);
 }
}
