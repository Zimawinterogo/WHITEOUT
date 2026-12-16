package dev.whiteout.power.mixin;
import dev.whiteout.power.LastLight;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
abstract class LastLightHudMixin {
 @Inject(method="render",at=@At("HEAD"),cancellable=true)
 private void whiteout$scene(DrawContext g,RenderTickCounter ticks,CallbackInfo ci){
  if(LastLight.active()&&net.minecraft.client.MinecraftClient.getInstance().currentScreen==null){
   LastLight.renderHud(g,ticks);ci.cancel();
  }
 }
}
