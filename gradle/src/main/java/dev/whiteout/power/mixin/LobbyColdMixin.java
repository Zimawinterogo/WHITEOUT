package dev.whiteout.power.mixin;
import dev.whiteout.client.*;
import dev.whiteout.power.lobby.Balance;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=SurvivalState.class,remap=false)
public abstract class LobbyColdMixin{
 @ModifyArg(method="tick",at=@At(value="INVOKE",target="Ldev/whiteout/SurvivalMeter;tick(FFZZZ)V"),index=0)
 private static float whiteout$exposure(float exposure){
  if(dev.whiteout.power.MusicProbe.lobby)return 0;
  var b=Balance.get(Bridge.snapshot);var p=MinecraftClient.getInstance().player;if(p==null||exposure<=0)return exposure;
  exposure=dev.whiteout.power.ShelterRest.exposure(exposure,dev.whiteout.power.EnvironmentClient.warm(p));
  if(dev.whiteout.power.ForestEffort.inside(p))exposure*=1.75f;
  if(b==null)return exposure;
  var z=WeatherState.weatherAt(p.getX(),p.getY(),p.getZ(),p.getWorld().getRegistryKey().getValue().toString());
  boolean storm=z!=null&&z.blizzard;return exposure*200f/(storm?1.4f*b.stormSeconds():b.snowSeconds());
 }
}
