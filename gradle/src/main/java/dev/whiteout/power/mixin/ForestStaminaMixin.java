package dev.whiteout.power.mixin;
import dev.whiteout.SurvivalMeter;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=SurvivalMeter.class,remap=false)
abstract class ForestStaminaMixin {
 @ModifyConstant(method="tick",constant=@Constant(floatValue=.3f))
 private float whiteout$drain(float base){
  return dev.whiteout.power.ForestEffort.inside(MinecraftClient.getInstance().player)?.25f:base;
 }
 @ModifyConstant(method="tick",constant=@Constant(floatValue=.45f))
 private float whiteout$recover(float base){
  var p=MinecraftClient.getInstance().player;
  return dev.whiteout.power.ForestEffort.inside(p)&&p.getHungerManager().getFoodLevel()>=12?.5f:base;
 }
}

