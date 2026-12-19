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
 * Thin Minecraft runtime adapter for {@link TransformerNetworkPolicy}.
 *
 * <p>Controls the existing {@code whiteout:electrical_transformer} block via
 * {@link InteractivePropsApi} without inventing physical coordinates.
 */
public final class TransformerNetworkRuntime {
 private static final String FILE_NAME = "whiteout-transformer-state.properties";
 private static final Map<MinecraftServer, TransformerNetworkPolicy.State> STATES = new WeakHashMap<>();
 private static final Map<MinecraftServer, BlockPos> ANCHORS = new WeakHashMap<>();

 private TransformerNetworkRuntime() {}

 private static Path file(MinecraftServer server) {
  return server.getSavePath(WorldSavePath.ROOT).resolve(FILE_NAME);
 }

 public static TransformerNetworkPolicy.State state(MinecraftServer server) {
  if (server == null) return new TransformerNetworkPolicy.State();
  return STATES.computeIfAbsent(server, TransformerNetworkRuntime::load);
 }

 public static void bindAnchor(MinecraftServer server, BlockPos pos) {
  if (server == null) return;
  if (pos == null) ANCHORS.remove(server);
  else ANCHORS.put(server, pos.toImmutable());
 }

 public static BlockPos anchor(MinecraftServer server) {
  return server == null ? null : ANCHORS.get(server);
 }

 private static TransformerNetworkPolicy.State load(MinecraftServer server) {
  try {
   Path p = file(server);
   if (Files.isRegularFile(p)) {
    return TransformerNetworkPolicy.State.deserialize(Files.readString(p));
   }
  } catch (Exception ex) {
   System.err.println("[Whiteout Transformer] Failed to load state: " + ex);
  }
  return new TransformerNetworkPolicy.State();
 }

 public static void save(MinecraftServer server) {
  if (server == null) return;
  TransformerNetworkPolicy.State s = STATES.get(server);
  if (s == null) return;
  try {
   GridFileIO.writeAtomic(file(server), s.serialize());
  } catch (Exception ex) {
   System.err.println("[Whiteout Transformer] Failed to save state: " + ex);
  }
 }

 public static void syncCircuit(MinecraftServer server, boolean circuitPowered, boolean circuitFault) {
  if (server == null || StoryPause.active(server)) return;
  ServerWorld world = server.getOverworld();
  TransformerNetworkPolicy.State s = state(server);
  TransformerNetworkPolicy.Mode prev = s.mode();
  TransformerNetworkPolicy.Mode next = s.update(circuitPowered, circuitFault, false, world.getTime());
  if (prev != next) {
   applyBlockState(world, ANCHORS.get(server), next);
   save(server);
  }
 }

 public static Optional<TransformerNetworkPolicy.TransformerAnomaly> triggerAnomaly(MinecraftServer server, int cycle) {
  if (server == null || StoryPause.active(server)) return Optional.empty();
  ServerWorld world = server.getOverworld();
  TransformerNetworkPolicy.State s = state(server);
  Optional<TransformerNetworkPolicy.TransformerAnomaly> fired = s.tryTriggerAnomaly(cycle, false, world.getTime());
  if (fired.isEmpty()) return fired;
  TransformerNetworkPolicy.TransformerAnomaly a = fired.get();
  BlockPos pos = ANCHORS.get(server);
  applyBlockState(world, pos, a.triggerMode());
  if (pos != null && world.isChunkLoaded(pos)) {
   world.playSound(null, pos, SoundEvent.of(PowerDevices.id(a.soundId())),
    SoundCategory.BLOCKS, a.triggerMode().baseHumVolume > 0 ? a.triggerMode().baseHumVolume : 0.55f, a.triggerMode().humPitch);
  }
  save(server);
  return fired;
 }

 public static void reset(MinecraftServer server) {
  if (server == null) return;
  TransformerNetworkPolicy.State s = state(server);
  s.reset();
  ServerWorld world = server.getOverworld();
  applyBlockState(world, ANCHORS.get(server), TransformerNetworkPolicy.Mode.DEENERGIZED);
  save(server);
 }

 public static void unload(MinecraftServer server) {
  if (server == null) return;
  save(server);
  STATES.remove(server);
  ANCHORS.remove(server);
 }

 private static void applyBlockState(ServerWorld world, BlockPos pos, TransformerNetworkPolicy.Mode mode) {
  if (world == null || pos == null || !world.isChunkLoaded(pos)) return;
  ElectricalTransformerBlock.TransformerState blockState = switch (mode) {
   case DEENERGIZED -> ElectricalTransformerBlock.TransformerState.DEENERGIZED;
   case ENERGIZED -> ElectricalTransformerBlock.TransformerState.ENERGIZED;
   case FAULTY -> ElectricalTransformerBlock.TransformerState.FAULTY;
  };
  InteractivePropsApi.setTransformerState(world, pos, blockState);
 }
}
