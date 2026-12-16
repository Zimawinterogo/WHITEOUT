package dev.whiteout.echo.mixin;

import java.util.List;
import dev.whiteout.echo.Vision;
import dev.whiteout.echo.Encounter;
import net.minecraft.util.math.BlockPos;
import dev.whiteout.power.SignalScript;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="dev.whiteout.power.SignalStory",remap=false)
abstract class StoryMixin {
    @Shadow private List<ServerPlayerEntity> players(){throw new AssertionError();}
    @Shadow private boolean roleB(ServerPlayerEntity player){throw new AssertionError();}
    @Shadow private BlockPos point(int cycle,String key){throw new AssertionError();}
    @Shadow private void save(){throw new AssertionError();}
    @Unique private Encounter echoEncounter;

    @Inject(method="moveActor",at=@At("HEAD"),cancellable=true)
    private void echoMovement(CallbackInfo callback){
        if(echoEncounter==null)echoEncounter=new Encounter(this);
        int current=echoEncounter.chapter();
        if(current==4||current==6||current==7)
            echoEncounter.roadside(players(),point(current,current==6?"cabin":"entry"),this::save);
        int cycle=echoEncounter.activeCycle();
        if(cycle!=5 && cycle!=8)return;
        echoEncounter.update(players(),point(cycle,cycle==5?"track":"chase"),point(cycle,"entry"),this::save);
        callback.cancel();
    }

    @Inject(method="completeBeat",at=@At("HEAD"))
    private void echoAtPost(SignalScript.Beat beat,CallbackInfo info){
        if(!beat.point().equals("light"))return;
        var group=players();
        for(var viewer:group){
            if(roleB(viewer)||!ServerPlayNetworking.canSend(viewer,Vision.ID))continue;
            var source=group.stream().filter(this::roleB).findFirst().orElse(viewer);
            ServerPlayNetworking.send(viewer,new Vision(source.getUuid()));
        }
    }
}
