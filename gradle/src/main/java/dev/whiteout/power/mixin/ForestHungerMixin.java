package dev.whiteout.power.mixin;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(PlayerEntity.class)
abstract class ForestHungerMixin {
 // Ease sustained sprint cost. Keep regeneration and sprint jumps at full cost.
 @ModifyVariable(method="addExhaustion",at=@At("HEAD"),argsOnly=true)
 private float whiteout$runningCost(float amount){
  PlayerEntity p=(PlayerEntity)(Object)this;
  return amount>0 && amount<.1f && p.isSprinting() && dev.whiteout.power.ForestEffort.inside(p) ? amount*.75f : amount;
 }
}

