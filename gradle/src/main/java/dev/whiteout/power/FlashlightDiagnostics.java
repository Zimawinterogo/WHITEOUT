package dev.whiteout.power;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

/**
 * Diagnostic helper for investigating flashlight translucent square/cube artifacts
 * on packed_ice under Sodium/Iris (e.g. AMD RX 580). Never alters world ice blocks.
 */
public final class FlashlightDiagnostics {
 private static boolean registered;

 private FlashlightDiagnostics() {}

 public static boolean isReflectiveOrIce(Block b) {
  return b == Blocks.ICE || b == Blocks.PACKED_ICE || b == Blocks.BLUE_ICE
   || b == Blocks.FROSTED_ICE || b == Blocks.GLASS || b == Blocks.GLASS_PANE
   || b == Blocks.SNOW || b == Blocks.SNOW_BLOCK;
 }

 public static void register() {
  if (registered) return;
  registered = true;
  ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
   dispatcher.register(ClientCommandManager.literal("whiteout-flashlight-diag")
    .then(ClientCommandManager.argument("action", StringArgumentType.word()).executes(c -> {
     String action = StringArgumentType.getString(c, "action").toLowerCase();
     MinecraftClient mc = MinecraftClient.getInstance();
     if (mc.world == null || mc.player == null) {
      c.getSource().sendError(Text.literal("Join a world first."));
      return 0;
     }
     if (action.equals("report")) {
      boolean sodium = FabricLoader.getInstance().isModLoaded("sodium");
      boolean iris = FabricLoader.getInstance().isModLoaded("iris");
      BlockPos foot = mc.player.getBlockPos().down();
      Block footBlock = mc.world.getBlockState(foot).getBlock();
      String target = "none";
      if (mc.crosshairTarget instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
       Block tb = mc.world.getBlockState(bhr.getBlockPos()).getBlock();
       target = tb.getTranslationKey() + " @ " + bhr.getBlockPos().toShortString()
        + " (ice/translucent=" + isReflectiveOrIce(tb) + ")";
      }
      int lightBlocks = 0;
      BlockPos p = mc.player.getBlockPos();
      for (BlockPos check : BlockPos.iterate(p.add(-8, -3, -8), p.add(8, 3, 8))) {
       if (mc.world.getBlockState(check).isOf(Blocks.LIGHT)) lightBlocks++;
      }
      c.getSource().sendFeedback(Text.literal(
       "[FLASHLIGHT DIAG] sodium=" + sodium + " iris=" + iris
       + " | foot=" + footBlock.getTranslationKey()
       + " | target=" + target
       + " | nearbyLightBlocks=" + lightBlocks
       + " | trackedTempLight=" + LastLight.hasTempLight()));
      return 1;
     }
     c.getSource().sendError(Text.literal("Usage: /whiteout-flashlight-diag report"));
     return 0;
    }))));
 }
}