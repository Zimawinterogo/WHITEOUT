package dev.whiteout.power.mixin;

import dev.whiteout.StoryRules;
import dev.whiteout.forest.*;
import dev.whiteout.power.LakeStory;
import dev.whiteout.power.SignalStory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Map;

@Mixin(value=ForestLoop.class,remap=false)
public abstract class ForestCycleMixin {
 @Inject(method="attempt",at=@At("HEAD"),cancellable=true)
 private static void whiteout$gate(ServerPlayerEntity player,@Coerce Object state,ForestRoute route,Vec3d from,
                                  Map<String,StoryRules.Value> flags,CallbackInfo ci){
  if(SignalStory.stopRoute(player,route.id))ci.cancel();
 }
 // Only the final return follows the teleport. Unsafe arrivals return earlier.
 @Inject(method="attempt",at=@At("TAIL"))
 private static void whiteout$exit(ServerPlayerEntity player,@Coerce Object state,ForestRoute route,Vec3d from,
                                  Map<String,StoryRules.Value> flags,CallbackInfo ci){
  if("plot_01_next".equals(route.id)&&!route.gateBlocked(flags))LakeStory.crossedForestExit(player);
  if(!route.gateBlocked(flags))SignalStory.crossRoute(player,route.id);
 }
}
