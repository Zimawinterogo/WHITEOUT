package dev.whiteout.power;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import static net.minecraft.server.command.CommandManager.literal;

public final class StoryPause {
 private static volatile MinecraftServer paused;
 private StoryPause(){}
 public static boolean active(MinecraftServer s){return s!=null&&paused==s;}
 static void register(){
  LobbyBounds.register();
  ServerLifecycleEvents.SERVER_STOPPED.register(s->{if(active(s))paused=null;});
  ServerPlayConnectionEvents.JOIN.register((h,sender,s)->{if(active(s))sync(h.getPlayer(),true);});
  CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("whiteout").then(literal("debug")
   .then(literal("story").requires(src->src.hasPermissionLevel(2))
    .then(literal("pause").executes(c->change(c.getSource(),true)))
    .then(literal("resume").executes(c->change(c.getSource(),false)))))));
 }
 private static void sync(ServerPlayerEntity p,boolean value){
  ServerPlayNetworking.send(p,new LakeStoryPackets.Story(LakeStoryPackets.PAUSE,Boolean.toString(value)));
 }
 private static int change(ServerCommandSource src,boolean value){
  var s=src.getServer();
  if(active(s)!=value){
   paused=value?s:null;
   for(var p:s.getPlayerManager().getPlayerList())sync(p,value);
   if(value)LakeStory.pauseTimer(s);
   else {SignalStory.refreshViews(s);LakeStory.refreshGoal(s);}
  }
  src.sendFeedback(()->Text.literal(value?"WHITEOUT | Сюжет на паузе до resume или закрытия сервера.":"WHITEOUT | Сюжет возобновлён."),true);
  return 1;
 }
}
