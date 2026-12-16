package dev.whiteout.power;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Field equipment controls and high-contrast editor surfaces. */
public final class WhiteoutTheme {
 private WhiteoutTheme(){}
 public static final int INK=0xF20A121B, PANEL=0xF344483E, EDGE=0xFF627B88;
 public static final int ICE=0xFFDEC394, SNOW=0xFFF3EFDD, MUTED=0xFFCDCAB4, WARN=0xFFFFA19C;

 public static void backdrop(DrawContext ctx,int width,int height){
  FieldMaterials.backdrop(ctx,width,height);
 }
 public static void panel(DrawContext ctx,int x,int y,int w,int h,String heading){
  FieldMaterials.panel(ctx,FieldMaterials.Surface.SLATE,x,y,w,h);
  ctx.fill(x+10,y+30,x+w-10,y+31,0x88999177);
  if(heading!=null&&!heading.isBlank())
   ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer,Text.literal(heading),x+13,y+12,SNOW);
 }
 /** Called only while a Whiteout Screen is open, by the PressableWidget mixin. */
 public static void button(DrawContext ctx, net.minecraft.client.gui.widget.PressableWidget button){
  int x=button.getX(),y=button.getY(),w=button.getWidth(),h=button.getHeight();
  boolean on=button.active,hover=button.isHovered()||button.isFocused();
  boolean down=button.isHovered()&&org.lwjgl.glfw.GLFW.glfwGetMouseButton(MinecraftClient.getInstance().getWindow().getHandle(),0)==org.lwjgl.glfw.GLFW.GLFW_PRESS;
  FieldMaterials.key(ctx,x,y,w,h,on,hover,down,false);
  var tr=MinecraftClient.getInstance().textRenderer;
  var styled=button.getMessage().copy().styled(s->s.withFont(PowerDevices.id("field")));var label=tr.trimToWidth(styled,Math.max(8,w-12)).getString();var caption=Text.literal(label).styled(s->s.withFont(PowerDevices.id("field")));
  ctx.drawText(tr,caption,x+(w-tr.getWidth(caption))/2,y+(h-9)/2+(down?1:0),on?0xff30372f:0xff56594f,false);
 }
}
