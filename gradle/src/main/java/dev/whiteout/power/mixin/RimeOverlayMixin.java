package dev.whiteout.power.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.whiteout.client.FrostOverlay;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=FrostOverlay.class,remap=false)
abstract class RimeOverlayMixin {
 @Unique private static final Identifier WHITEOUT_RIME=Identifier.of("whiteout","textures/gui/rime_edge.png");
 @Unique private static void whiteout$rime(DrawContext ctx,int w,int h,float opacity){
  if(opacity<=.005f)return;
  RenderSystem.enableBlend();
  RenderSystem.defaultBlendFunc();
  try{
   RenderSystem.setShaderColor(1,1,1,Math.min(1,opacity));
   ctx.drawTexture(WHITEOUT_RIME,0,0,w,h,0f,0f,1024,576,1024,576);
  }finally{
   RenderSystem.setShaderColor(1,1,1,1);
   RenderSystem.disableBlend();
  }
 }
 @Inject(method="renderBareIce",at=@At("HEAD"),cancellable=true)
 private static void whiteout$bare(DrawContext ctx,int w,int h,float frost,CallbackInfo ci){
  whiteout$rime(ctx,w,h,(frost-.012f)/.94f);
  ci.cancel();
 }
 @Inject(method="renderGoggleIce",at=@At("HEAD"),cancellable=true)
 private static void whiteout$lens(DrawContext ctx,int w,int h,float ice,float mist,CallbackInfo ci){
  whiteout$rime(ctx,w,h,.84f*ice+.16f*mist);
  ci.cancel();
 }
}
