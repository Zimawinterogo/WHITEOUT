package dev.whiteout.power.mixin;

import dev.whiteout.client.Bridge;
import dev.whiteout.client.director.DirectorPlayer;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Local camera shots do not own server actors. Leave authored event scenes to the director. */
@Mixin(value=Bridge.class,remap=false)
public abstract class CameraOnlyMixin {
 @Unique private static UUID whiteout$localCamera;
 @Inject(method="actorBegin",at=@At("HEAD"),cancellable=true)
 private static void whiteout$beginCamera(UUID token,CallbackInfo ci){
  var scene=DirectorPlayer.scene();
  if(scene!=null&&scene.id!=null&&scene.id.startsWith("wo_signal18_")&&scene.events.isEmpty()){
   whiteout$localCamera=token;
   ci.cancel();
  }
 }
 @Inject(method="actorStop",at=@At("HEAD"),cancellable=true)
 private static void whiteout$stopCamera(UUID token,CallbackInfo ci){
  if(token!=null&&token.equals(whiteout$localCamera)){
   whiteout$localCamera=null;
   ci.cancel();
  }
 }
}
