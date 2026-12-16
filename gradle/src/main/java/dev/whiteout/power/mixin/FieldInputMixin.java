package dev.whiteout.power.mixin;

import dev.whiteout.power.FieldMaterials;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TextFieldWidget.class)
public abstract class FieldInputMixin {
 @Redirect(method="renderWidget",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V"))
 private void whiteout$field(DrawContext ctx,Identifier sprite,int x,int y,int w,int h){
  var screen=MinecraftClient.getInstance().currentScreen;
  if(screen==null||!screen.getClass().getName().startsWith("dev.whiteout.")){
   ctx.drawGuiTexture(sprite,x,y,w,h);
   return;
  }
  FieldMaterials.draw(ctx,FieldMaterials.Surface.SLATE,x,y,w,h);
  ctx.fillGradient(x,y,x+w,y+h,0x70403d31,0x10040302);
  var field=(TextFieldWidget)(Object)this;
  ctx.drawBorder(x,y,w,h,field.isFocused()?0xffd6b578:0xff857c64);
 }
}
