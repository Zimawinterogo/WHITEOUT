package dev.whiteout.power;
import dev.whiteout.Store;
import dev.whiteout.power.lobby.LobbyState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import java.util.WeakHashMap;

final class LobbyBounds {
 private static final WeakHashMap<ServerPlayerEntity,Vec3d> last=new WeakHashMap<>();
 static boolean inside(Vec3d v){
  return v.x>=7780.3&&v.x<=7853.7&&v.y>=64&&v.y<=97.2&&v.z>=8246.3&&v.z<=8322.7;
 }
 private static final WeakHashMap<ServerPlayerEntity,String> cues=new WeakHashMap<>();
 static void music(ServerPlayerEntity p,String cue){
  if(!cue.equals(cues.put(p,cue)))net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new LakeStoryPackets.Story(17,cue));
 }
 static void register(){
  ServerTickEvents.END_SERVER_TICK.register(s->{
   if(StoryPause.active(s)){
    for(var p:s.getPlayerManager().getPlayerList())music(p,"");
    return;
   }
   if(LakeStory.recoveryPending(s))return;
   var state=LobbyState.get(Store.get(s));
   if(state==null||state.started()||state.second()!=null){last.clear();return;}
   var t=SoloLobbyReturn.readCached(s);if(t==null||!inside(new Vec3d(t.x(),t.y(),t.z())))return;
   var w=s.getOverworld();
   for(var p:s.getPlayerManager().getPlayerList()){
    if(!p.isAlive())continue;
    music(p,ShelterPlaylist.score(0,0,0,false));
    var v=p.getPos();
    if(w==p.getServerWorld()&&inside(v)){
     if(p.isOnGround()&&w.isSpaceEmpty(p,p.getBoundingBox()))last.put(p,v);
     continue;
    }
    var dest=last.get(p);
    if(dest==null||!w.isSpaceEmpty(p,p.getBoundingBox().offset(dest.subtract(v)))){
     if(!SoloLobbyReturn.safe(p,t))continue;
     dest=new Vec3d(t.x(),t.y(),t.z());
    }
    p.teleport(w,dest.x,dest.y,dest.z,p.getYaw(),p.getPitch());
    p.setVelocity(Vec3d.ZERO);p.velocityModified=true;p.fallDistance=0;
   }
  });
 }
}
