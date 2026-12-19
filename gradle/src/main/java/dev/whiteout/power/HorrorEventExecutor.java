package dev.whiteout.power;

import java.util.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.RedstoneLampBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Executable in-world handlers for every {@link AudioHorrorDirectorPolicy.Category} (Session 03).
 *
 * <p>Never creates permanent world damage and never leaves stray entities behind:
 * temporary silhouettes and light flickers are tracked per server and restored/discarded
 * automatically on tick expiry, reset, and server shutdown.
 */
public final class HorrorEventExecutor {
 private static final class ActiveSilhouette {
  final UUID entityId;
  final long expireTick;
  ActiveSilhouette(UUID entityId, long expireTick) {
   this.entityId = entityId;
   this.expireTick = expireTick;
  }
 }

 private static final class ActiveFlicker {
  final BlockPos pos;
  final boolean originalLit;
  final long restoreTick;
  ActiveFlicker(BlockPos pos, boolean originalLit, long restoreTick) {
   this.pos = pos;
   this.originalLit = originalLit;
   this.restoreTick = restoreTick;
  }
 }

 private static final Map<MinecraftServer, List<ActiveSilhouette>> SILHOUETTES = new WeakHashMap<>();
 private static final Map<MinecraftServer, List<ActiveFlicker>> FLICKERS = new WeakHashMap<>();
 private static final Random RANDOM = new Random();

 private HorrorEventExecutor() {}

 public static void execute(MinecraftServer server, ServerPlayerEntity player, int cycle,
                            AudioHorrorDirectorPolicy.AmbientHorrorEvent event, float intensity) {
  ServerWorld world = server.getOverworld();
  if (world == null || player == null) return;
  long now = world.getTime();
  float vol = Math.clamp(intensity * 0.42f, 0.12f, 0.38f);
  BlockPos behind = player.getBlockPos().offset(player.getHorizontalFacing().getOpposite(), 5);

  switch (event.category()) {
   case ATMOSPHERE -> {
    playCustom(world, behind, event.soundId(), vol, 0.9f + RANDOM.nextFloat() * 0.2f);
   }
   case PHANTOM_FOOTSTEPS -> {
    Direction back = player.getHorizontalFacing().getOpposite();
    Direction side = RANDOM.nextBoolean() ? back.rotateYClockwise() : back.rotateYCounterclockwise();
    for (int i = 0; i < 3; i++) {
     BlockPos stepPos = player.getBlockPos().offset(back, 3 + i * 2).offset(side, i % 2);
     world.playSound(null, stepPos, SoundEvents.BLOCK_SNOW_STEP, SoundCategory.AMBIENT, vol * (1f - i * 0.2f), 0.72f + i * 0.06f);
     world.spawnParticles(player, ParticleTypes.SNOWFLAKE, false,
      stepPos.getX() + 0.5, stepPos.getY() + 0.2, stepPos.getZ() + 0.5, 4, 0.25, 0.1, 0.25, 0.01);
    }
   }
   case DOOR_WINDOW_KNOCK -> {
    BlockPos knockAt = nearestWallOrProp(server, player, behind);
    world.playSound(null, knockAt, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.AMBIENT, vol, 0.55f);
    world.playSound(null, knockAt, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.AMBIENT, vol * 0.75f, 0.62f);
    playCustom(world, knockAt, event.soundId(), vol * 0.7f, 0.92f);
   }
   case RADIO_INTRUSION -> {
    BlockPos radio = DeadFrequencyRuntime.anchor(server);
    BlockPos at = (radio != null && radio.isWithinDistance(player.getBlockPos(), 32)) ? radio : behind;
    playCustom(world, at, event.soundId(), vol, 0.8f + RANDOM.nextFloat() * 0.3f);
    player.sendMessage(Text.literal("…помехи…"), true);
   }
   case PROP_ANOMALY -> {
    var office = DispatchOfficeRuntime.anchors(server);
    BlockPos at = behind;
    if (office != null && office.phone() != null && office.phone().isWithinDistance(player.getBlockPos(), 28)) {
     at = office.phone();
    } else if (office != null && office.board() != null && office.board().isWithinDistance(player.getBlockPos(), 28)) {
     at = office.board();
    }
    playCustom(world, at, event.soundId(), vol, 0.78f);
    world.spawnParticles(player, ParticleTypes.ASH, false,
     at.getX() + 0.5, at.getY() + 0.8, at.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.01);
   }
   case LIGHT_FLICKER -> {
    playCustom(world, behind, event.soundId(), vol, 0.85f);
    flickerNearbyLamp(server, world, player.getBlockPos(), now);
    sendVisual(player, 4);
   }
   case ENVIRONMENT_SHIFT -> {
    playCustom(world, behind, event.soundId(), vol, 0.65f + RANDOM.nextFloat() * 0.2f);
    world.spawnParticles(player, ParticleTypes.SNOWFLAKE, false,
     player.getX(), player.getY() + 1.8, player.getZ(), 45, 3.5, 1.5, 3.5, 0.14);
    if (event.visualCue()) sendVisual(player, 4);
   }
   case SILHOUETTE_DISTANT -> {
    playCustom(world, behind, event.soundId(), vol * 0.8f, 0.72f);
    spawnTemporarySilhouette(server, world, player, 16, 65L); // ~3.2s distant glimpse
    sendVisual(player, 5);
   }
   case BRIEF_ENTITY_GLIMPSE -> {
    playCustom(world, behind, event.soundId(), vol, 0.58f);
    spawnTemporarySilhouette(server, world, player, 11, 28L); // ~1.4s short late-cycle flash
    sendVisual(player, 5);
   }
   case CORRESPONDENCE_ECHO -> {
    world.playSound(null, behind, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.AMBIENT, vol, 0.82f);
    world.playSound(null, behind, SoundEvents.BLOCK_SNOW_STEP, SoundCategory.AMBIENT, vol * 0.7f, 0.75f);
    player.sendMessage(Text.literal("«Будто кто-то только что забрал листок…»"), true);
   }
  }
 }

 /** Expires temporary silhouettes and restores flickered lamps automatically. */
 public static void tick(MinecraftServer server) {
  if (server == null) return;
  ServerWorld world = server.getOverworld();
  if (world == null) return;
  long now = world.getTime();

  var silList = SILHOUETTES.get(server);
  if (silList != null && !silList.isEmpty()) {
   var it = silList.iterator();
   while (it.hasNext()) {
    ActiveSilhouette s = it.next();
    if (now >= s.expireTick) {
     var e = world.getEntity(s.entityId);
     if (e != null) e.discard();
     it.remove();
    }
   }
  }

  var flkList = FLICKERS.get(server);
  if (flkList != null && !flkList.isEmpty()) {
   var it = flkList.iterator();
   while (it.hasNext()) {
    ActiveFlicker f = it.next();
    if (now >= f.restoreTick) {
     if (world.isChunkLoaded(f.pos)) {
      var st = world.getBlockState(f.pos);
      if (st.isOf(Blocks.REDSTONE_LAMP) && st.get(RedstoneLampBlock.LIT) != f.originalLit) {
       world.setBlockState(f.pos, st.with(RedstoneLampBlock.LIT, f.originalLit), Block.NOTIFY_LISTENERS);
      }
     }
     it.remove();
    }
   }
  }
 }

 /** Removes all active silhouettes and restores flickered lamps on reset or server shutdown. */
 public static void cleanup(MinecraftServer server) {
  if (server == null) return;
  ServerWorld world = server.getOverworld();
  var silList = SILHOUETTES.remove(server);
  if (silList != null && world != null) {
   for (ActiveSilhouette s : silList) {
    var e = world.getEntity(s.entityId);
    if (e != null) e.discard();
   }
  }
  var flkList = FLICKERS.remove(server);
  if (flkList != null && world != null) {
   for (ActiveFlicker f : flkList) {
    if (world.isChunkLoaded(f.pos)) {
     var st = world.getBlockState(f.pos);
     if (st.isOf(Blocks.REDSTONE_LAMP) && st.get(RedstoneLampBlock.LIT) != f.originalLit) {
      world.setBlockState(f.pos, st.with(RedstoneLampBlock.LIT, f.originalLit), Block.NOTIFY_LISTENERS);
     }
    }
   }
  }
 }

 private static void playCustom(ServerWorld world, BlockPos at, String soundId, float vol, float pitch) {
  if (soundId == null || soundId.isBlank()) return;
  world.playSound(null, at, SoundEvent.of(PowerDevices.id(soundId)), SoundCategory.AMBIENT, vol, pitch);
 }

 private static void sendVisual(ServerPlayerEntity player, int type) {
  if (ServerPlayNetworking.canSend(player, LakeStoryPackets.Story.ID)) {
   ServerPlayNetworking.send(player, new LakeStoryPackets.Story(18, Integer.toString(type)));
  }
 }

 private static BlockPos nearestWallOrProp(MinecraftServer server, ServerPlayerEntity player, BlockPos fallback) {
  var office = DispatchOfficeRuntime.anchors(server);
  if (office != null && office.phone() != null && office.phone().isWithinDistance(player.getBlockPos(), 16)) {
   return office.phone();
  }
  return fallback;
 }

 private static void flickerNearbyLamp(MinecraftServer server, ServerWorld world, BlockPos origin, long now) {
  for (int dx = -8; dx <= 8; dx += 2) {
   for (int dy = -2; dy <= 5; dy++) {
    for (int dz = -8; dz <= 8; dz += 2) {
     BlockPos p = origin.add(dx, dy, dz);
     if (!world.isChunkLoaded(p)) continue;
     var st = world.getBlockState(p);
     if (st.isOf(Blocks.REDSTONE_LAMP)) {
      boolean orig = st.get(RedstoneLampBlock.LIT);
      world.setBlockState(p, st.with(RedstoneLampBlock.LIT, !orig), Block.NOTIFY_LISTENERS);
      FLICKERS.computeIfAbsent(server, k -> new ArrayList<>()).add(new ActiveFlicker(p, orig, now + 18L));
      return;
     }
    }
   }
  }
 }

 private static void spawnTemporarySilhouette(MinecraftServer server, ServerWorld world,
                                              ServerPlayerEntity player, int distance, long durationTicks) {
  int angleOffset = RANDOM.nextBoolean() ? 22 : -22;
  Vec3d forward = Vec3d.fromPolar(0, player.getYaw() + angleOffset);
  BlockPos base = BlockPos.ofFloored(player.getPos().add(forward.multiply(distance)));
  for (int dy : new int[]{0, 1, -1, 2, -2}) {
   BlockPos candidate = base.up(dy);
   if (!world.isChunkLoaded(candidate)) continue;
   BlockPos floor = candidate.down();
   if (world.getBlockState(floor).getCollisionShape(world, floor).isEmpty()) continue;
   var stand = new ArmorStandEntity(world, candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5);
   stand.setNoGravity(true);
   stand.setInvulnerable(true);
   stand.setSilent(true);
   stand.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.WITHER_SKELETON_SKULL));
   stand.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
   stand.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
   stand.equipStack(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
   stand.addCommandTag("whiteout_horror_silhouette");
   stand.setYaw(player.getYaw() + angleOffset + 180f);
   if (world.isSpaceEmpty(stand, stand.getBoundingBox()) && world.spawnEntity(stand)) {
    SILHOUETTES.computeIfAbsent(server, k -> new ArrayList<>())
     .add(new ActiveSilhouette(stand.getUuid(), world.getTime() + durationTicks));
    return;
   }
  }
 }
}
