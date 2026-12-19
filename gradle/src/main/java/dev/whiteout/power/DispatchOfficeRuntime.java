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
 * Thin Minecraft runtime adapter for {@link DispatchOfficePolicy}.
 *
 * <p>Controls existing physical models via {@link InteractivePropsApi} without inventing
 * physical coordinates or replacing physical events with notes/dialogues.
 */
public final class DispatchOfficeRuntime {
 public record Anchors(BlockPos phone, BlockPos mug, BlockPos map, BlockPos board) {}

 private static final String FILE_NAME = "whiteout-dispatch-office.properties";
 private static final Map<MinecraftServer, DispatchOfficePolicy.State> STATES = new WeakHashMap<>();
 private static final Map<MinecraftServer, Anchors> ANCHORS = new WeakHashMap<>();

 private DispatchOfficeRuntime() {}

 private static Path file(MinecraftServer server) {
  return server.getSavePath(WorldSavePath.ROOT).resolve(FILE_NAME);
 }

 public static DispatchOfficePolicy.State state(MinecraftServer server) {
  if (server == null) return new DispatchOfficePolicy.State();
  return STATES.computeIfAbsent(server, DispatchOfficeRuntime::load);
 }

 public static void bindAnchors(MinecraftServer server, Anchors anchors) {
  if (server == null) return;
  if (anchors == null) ANCHORS.remove(server);
  else ANCHORS.put(server, anchors);
 }

 public static Anchors anchors(MinecraftServer server) {
  return server == null ? null : ANCHORS.get(server);
 }

 private static DispatchOfficePolicy.State load(MinecraftServer server) {
  try {
   Path p = file(server);
   if (Files.isRegularFile(p)) {
    return DispatchOfficePolicy.State.deserialize(Files.readString(p));
   }
  } catch (Exception ex) {
   System.err.println("[Whiteout DispatchOffice] Failed to load state: " + ex);
  }
  return new DispatchOfficePolicy.State();
 }

 public static void save(MinecraftServer server) {
  if (server == null) return;
  DispatchOfficePolicy.State s = STATES.get(server);
  if (s == null) return;
  try {
   GridFileIO.writeAtomic(file(server), s.serialize());
  } catch (Exception ex) {
   System.err.println("[Whiteout DispatchOffice] Failed to save state: " + ex);
  }
 }

 public static Optional<DispatchOfficePolicy.DispatchEvent> triggerCycle(MinecraftServer server, int cycle) {
  if (server == null || StoryPause.active(server)) return Optional.empty();
  DispatchOfficePolicy.State s = state(server);
  Optional<DispatchOfficePolicy.DispatchEvent> fired = s.tryTrigger(cycle, false);
  if (fired.isEmpty()) return fired;
  applyProps(server.getOverworld(), ANCHORS.get(server), s, fired.get().soundId());
  save(server);
  return fired;
 }

 public static void reset(MinecraftServer server) {
  if (server == null) return;
  DispatchOfficePolicy.State s = state(server);
  s.reset();
  applyProps(server.getOverworld(), ANCHORS.get(server), s, null);
  save(server);
 }

 public static void unload(MinecraftServer server) {
  if (server == null) return;
  save(server);
  STATES.remove(server);
  ANCHORS.remove(server);
 }

 private static void applyProps(ServerWorld world, Anchors a, DispatchOfficePolicy.State s, String soundId) {
  if (world == null || a == null) return;
  if (a.mug() != null && world.isChunkLoaded(a.mug())) {
   InteractivePropsApi.setMugSteaming(world,a.mug(),LoopPolicy.plotAt(a.mug().getX(),a.mug().getZ())==2);
  }
  if (a.map() != null && world.isChunkLoaded(a.map())) {
   InteractivePropsApi.setMapRoute(world,a.map(),switch(LoopPolicy.plotAt(a.map().getX(),a.map().getZ())){
    case 3 -> ForestWallMapBlock.MapRoute.ROUTE_1;
    case 9 -> ForestWallMapBlock.MapRoute.ROUTE_3;
    default -> ForestWallMapBlock.MapRoute.NONE;
   });
  }
  if (soundId != null && !soundId.isBlank() && SignalStory.activeCycle(world.getServer())==8) {
   BlockPos soundPos = a.phone() != null ? a.phone() : (a.map() != null ? a.map() : a.mug());
   if (soundPos != null && world.isChunkLoaded(soundPos)) {
    world.playSound(null, soundPos, SoundEvent.of(PowerDevices.id(soundId)), SoundCategory.BLOCKS, 0.65f, 1.0f);
   }
  }
 }

 private static ForestWallMapBlock.MapRoute mapRoute(DispatchOfficePolicy.MapRouteState route) {
  return switch (route) {
   case NONE -> ForestWallMapBlock.MapRoute.NONE;
   case ROUTE_1 -> ForestWallMapBlock.MapRoute.ROUTE_1;
   case ROUTE_2 -> ForestWallMapBlock.MapRoute.ROUTE_2;
   case ROUTE_3 -> ForestWallMapBlock.MapRoute.ROUTE_3;
   case ALL -> ForestWallMapBlock.MapRoute.ALL;
  };
 }
}
