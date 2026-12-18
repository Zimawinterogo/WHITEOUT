package dev.whiteout.power.mixin;
import dev.whiteout.power.MomentView;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.client.sound.SoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundSystem.class)
public abstract class QuietWindMixin {
 @Inject(method="getAdjustedVolume(Lnet/minecraft/client/sound/SoundInstance;)F",at=@At("RETURN"),cancellable=true)
 private void whiteout$wind(SoundInstance s,CallbackInfoReturnable<Float> cir){
  var id=s.getId();
  if(!id.getNamespace().equals("whiteout"))return;
  switch(id.getPath()){
   case "winter_wind","shelter_wind","forest_creak","house_creak","owl","wolf_howl","branch_snap" ->
    cir.setReturnValue(cir.getReturnValueF()*MomentView.ambience());
  }
 }
}
