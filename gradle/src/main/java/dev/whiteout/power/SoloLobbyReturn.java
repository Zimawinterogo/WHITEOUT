package dev.whiteout.power;

import com.google.gson.Gson;
import dev.whiteout.Store;
import dev.whiteout.power.lobby.LobbyState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import java.nio.file.*;

/** Explicit author-owned return position, separate from the board's campaign start. */
final class SoloLobbyReturn {
 private static final Gson JSON=new Gson();
 private SoloLobbyReturn(){}
 record Target(double x,double y,double z,float yaw,float pitch){
  boolean valid(){return SoloReplayPolicy.validPosition(x,y,z,yaw,pitch);}
 }
 private static Path file(MinecraftServer server){return server.getSavePath(WorldSavePath.ROOT).resolve("whiteout-solo-lobby-return.json");}
 private static final java.util.Map<MinecraftServer,Target> cached=new java.util.WeakHashMap<>();
 static Target readCached(MinecraftServer s){
  if(!cached.containsKey(s)||s.getTicks()%100==0)cached.put(s,read(s));
  return cached.get(s);
 }
 static Target read(MinecraftServer server){
  try{
   if(!Files.isRegularFile(file(server)))return null;
   var t=JSON.fromJson(Files.readString(file(server)),Target.class);
   return t!=null&&t.valid()?t:null;
  }catch(Exception ex){return null;}
 }
 static boolean configured(ServerPlayerEntity p){
  var d=LobbyState.get(Store.get(p.getServer()));
  return d!=null&&d.started()&&d.mode()==LobbyState.Mode.SOLO&&p.getUuid().equals(d.first())
   &&d.start()!=null&&"minecraft:overworld".equals(d.start().dimension())&&read(p.getServer())!=null;
 }
 static boolean safe(ServerPlayerEntity p,Target target){
  if(target==null||!target.valid())return false;
  var world=p.getServer().getOverworld();var pos=BlockPos.ofFloored(target.x(),target.y(),target.z());
  if(world.isOutOfHeightLimit(pos)||!world.getWorldBorder().contains(pos))return false;
  world.getChunk(pos.getX()>>4,pos.getZ()>>4);
  return !world.getBlockState(pos.down()).getCollisionShape(world,pos.down()).isEmpty()
   &&world.getFluidState(pos).isEmpty()&&world.getFluidState(pos.up()).isEmpty()
   &&world.isSpaceEmpty(p,p.getBoundingBox().offset(target.x()-p.getX(),target.y()-p.getY(),target.z()-p.getZ()));
 }
 static void configure(ServerPlayerEntity p)throws java.io.IOException{
  if(!p.isCreative()||!p.hasPermissionLevel(2)||p.getServerWorld()!=p.getServer().getOverworld())
   throw new IllegalStateException("Creative + OP in overworld required");
  var t=new Target(p.getX(),p.getY(),p.getZ(),p.getYaw(),p.getPitch());
  if(!safe(p,t))throw new IllegalStateException("Unsafe lobby return point");
  GridFileIO.writeAtomic(file(p.getServer()),JSON.toJson(t));
 }
}
