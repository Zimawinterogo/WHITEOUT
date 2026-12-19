package dev.whiteout.power;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

/**
 * Thin Minecraft runtime adapter for {@link DeadFrequencyPolicy}.
 *
 * <p>Uses existing {@code whiteout:radio_receiver} via {@link InteractivePropsApi} and never
 * invents physical coordinates: bind an anchor explicitly via {@link #bindAnchor(MinecraftServer, BlockPos)}
 * once world layout is finalized by Codex.
 */
public final class DeadFrequencyRuntime {
 private static final String FILE_NAME = "whiteout-dead-frequency.properties";
 private static final Map<MinecraftServer, DeadFrequencyPolicy.State> STATES = new WeakHashMap<>();
 private static final Map<MinecraftServer, BlockPos> ANCHORS = new WeakHashMap<>();

 private DeadFrequencyRuntime() {}

 private static Path file(MinecraftServer server) {
  return server.getSavePath(WorldSavePath.ROOT).resolve(FILE_NAME);
 }

 public static DeadFrequencyPolicy.State state(MinecraftServer server) {
  if (server == null) return new DeadFrequencyPolicy.State();
  return STATES.computeIfAbsent(server, DeadFrequencyRuntime::load);
 }

 public static void bindAnchor(MinecraftServer server, BlockPos pos) {
  if (server == null) return;
  if (pos == null) ANCHORS.remove(server);
  else ANCHORS.put(server, pos.toImmutable());
 }

 public static BlockPos anchor(MinecraftServer server) {
  return server == null ? null : ANCHORS.get(server);
 }

 private static DeadFrequencyPolicy.State load(MinecraftServer server) {
  try {
   Path p = file(server);
   if (Files.isRegularFile(p)) {
    return DeadFrequencyPolicy.State.deserialize(Files.readString(p));
   }
  } catch (Exception ex) {
   System.err.println("[Whiteout DeadFrequency] Failed to load state: " + ex);
  }
  return new DeadFrequencyPolicy.State();
 }

 public static void save(MinecraftServer server) {
  if (server == null) return;
  DeadFrequencyPolicy.State s = STATES.get(server);
  if (s == null) return;
  try {
   GridFileIO.writeAtomic(file(server), s.serialize());
  } catch (Exception ex) {
   System.err.println("[Whiteout DeadFrequency] Failed to save state: " + ex);
  }
 }

 public static Optional<DeadFrequencyPolicy.RadioEvent> triggerCycle(
  MinecraftServer server, int cycle, boolean powered
 ) {
  if (server == null || StoryPause.active(server)) return Optional.empty();
  ServerWorld world = server.getOverworld();
  DeadFrequencyPolicy.State s = state(server);
  Optional<DeadFrequencyPolicy.RadioEvent> fired = s.tryTrigger(cycle, powered, StoryPause.active(server), world.getTime());
  if (fired.isEmpty()) return fired;

  DeadFrequencyPolicy.RadioEvent event = fired.get();
  BlockPos pos = ANCHORS.get(server);
  if (pos != null && world.isChunkLoaded(pos)) {
   InteractivePropsApi.setRadioState(world, pos, mapMode(event.targetState()));
   if(cycle==2||cycle==4||cycle==8)world.playSound(
    null, pos, SoundEvent.of(PowerDevices.id(event.soundId())),
    SoundCategory.BLOCKS, 0.24f, event.targetState() == DeadFrequencyPolicy.ReceiverMode.INTERFERENCE ? 0.85f : 1.0f
   );
  }
  save(server);
  return fired;
 }

 public static void reset(MinecraftServer server) {
  if (server == null) return;
  DeadFrequencyPolicy.State s = state(server);
  s.reset();
  BlockPos pos = ANCHORS.get(server);
  if (pos != null) {
   ServerWorld world = server.getOverworld();
   if (world != null && world.isChunkLoaded(pos)) {
    InteractivePropsApi.setRadioState(world, pos, RadioReceiverBlock.RadioState.OFF);
   }
  }
  save(server);
 }

 public static void unload(MinecraftServer server) {
  if (server == null) return;
  save(server);
  STATES.remove(server);
  ANCHORS.remove(server);
 }

 private static RadioReceiverBlock.RadioState mapMode(DeadFrequencyPolicy.ReceiverMode mode) {
  return switch (mode) {
   case OFF -> RadioReceiverBlock.RadioState.OFF;
   case ON -> RadioReceiverBlock.RadioState.ON;
   case SIGNAL -> RadioReceiverBlock.RadioState.SIGNAL;
   case INTERFERENCE -> RadioReceiverBlock.RadioState.INTERFERENCE;
  };
 }
}
