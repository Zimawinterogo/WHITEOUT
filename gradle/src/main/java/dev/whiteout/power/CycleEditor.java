package dev.whiteout.power;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import static com.mojang.brigadier.arguments.IntegerArgumentType.*;
import static net.minecraft.server.command.CommandManager.*;

public final class CycleEditor {
 private CycleEditor(){}
 public record Settings(int cycle,long start,long thermos){}

 private static int show(ServerCommandSource source,int cycle){
  return show(source,cycle,"");
 }
 private static int show(ServerCommandSource source,int cycle,String message){
  String status=LakeStory.cycleStatus(source.getWorld(),cycle);
  if(source.getEntity() instanceof net.minecraft.server.network.ServerPlayerEntity player &&
     net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player,FieldMenuPacket.ID)){
   var defaults=LakeStory.journalSettings(source.getWorld());
   long here=player.getBlockPos().asLong();
   net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player,new FieldMenuPacket(cycle,
    defaults==null?here:defaults.start(),defaults==null?here:defaults.thermos(),cycle>=2&&cycle<=10?SignalStory.sites(source.getWorld(),cycle):message));
   return 1;
  }
  source.sendFeedback(()->Text.literal(status),false);
  return 1;
 }
 static void register(){
  FieldMenuPacket.register();
  CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->
   dispatcher.register(literal("whiteout").then(literal("menu").executes(ctx->show(ctx.getSource(),0)))));
  CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->
   dispatcher.register(literal("whiteout").then(literal("cycle")
    .requires(source->source.hasPermissionLevel(2)&&source.getWorld().getRegistryKey().equals(World.OVERWORLD))
    .executes(ctx->show(ctx.getSource(),1))
    .then(argument("cycle",integer(1,15))
     .executes(ctx->show(ctx.getSource(),getInteger(ctx,"cycle")))
     .then(literal("set").then(argument("start",BlockPosArgumentType.blockPos())
      .then(argument("thermos",BlockPosArgumentType.blockPos()).executes(ctx->{
       var source=ctx.getSource();
       int cycle=getInteger(ctx,"cycle");
       if(cycle!=1){source.sendError(Text.literal("В этом цикле пока нет сюжетных точек."));return 0;}
       BlockPos start=BlockPosArgumentType.getBlockPos(ctx,"start");
       BlockPos thermos=BlockPosArgumentType.getBlockPos(ctx,"thermos");
       String error=LakeStory.configureCycle(source.getWorld(),start,thermos);
       if(error!=null){source.sendError(Text.literal(error));show(source,cycle,error);return 0;}
       return show(source,cycle,"Точки сохранены.");
      }))))))));
 }
}
