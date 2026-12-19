package dev.whiteout.power.mixin;
import dev.whiteout.power.StoryCompass;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
abstract class CompassDropMixin {
 @Inject(method="dropSelectedItem",at=@At("HEAD"),cancellable=true)
 private void whiteout$selected(boolean all,CallbackInfoReturnable<Boolean> ci){
  var p=(ServerPlayerEntity)(Object)this;
  if(StoryCompass.is(p.getMainHandStack())){p.currentScreenHandler.syncState();ci.setReturnValue(false);}
 }
 @Inject(method="dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/ItemEntity;",at=@At("HEAD"),cancellable=true)
 private void whiteout$death(ItemStack s,boolean random,boolean retain,CallbackInfoReturnable<ItemEntity> ci){
  if(StoryCompass.is(s))ci.setReturnValue(null);
 }
}
