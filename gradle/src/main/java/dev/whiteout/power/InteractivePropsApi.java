package dev.whiteout.power;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Public programmatic API for controlling WHITEOUT interactive story props
 * and hooking custom narrative handlers without coupling to block internals.
 *
 * <p>Listeners run on the server thread before default state cycling.
 * Returning {@code true} from a listener marks the interaction as handled
 * and suppresses the default state toggle.
 */
public final class InteractivePropsApi {
 @FunctionalInterface
 public interface PropInteractListener {
  boolean onInteract(ServerWorld world, BlockPos pos, BlockState state, ServerPlayerEntity player);
 }

 private static final List<PropInteractListener> RADIO_LISTENERS = new CopyOnWriteArrayList<>();
 private static final List<PropInteractListener> TRANSFORMER_LISTENERS = new CopyOnWriteArrayList<>();
 private static final List<PropInteractListener> MAP_LISTENERS = new CopyOnWriteArrayList<>();
 private static final List<PropInteractListener> MUG_LISTENERS = new CopyOnWriteArrayList<>();

 private InteractivePropsApi() {}

 public static void onRadioInteract(PropInteractListener listener) {
  if (listener != null) RADIO_LISTENERS.add(listener);
 }

 public static void onTransformerInteract(PropInteractListener listener) {
  if (listener != null) TRANSFORMER_LISTENERS.add(listener);
 }

 public static void onMapInteract(PropInteractListener listener) {
  if (listener != null) MAP_LISTENERS.add(listener);
 }

 public static void onMugInteract(PropInteractListener listener) {
  if (listener != null) MUG_LISTENERS.add(listener);
 }

 public static void clearListeners() {
  RADIO_LISTENERS.clear();
  TRANSFORMER_LISTENERS.clear();
  MAP_LISTENERS.clear();
  MUG_LISTENERS.clear();
 }

 static boolean dispatchRadioInteract(ServerWorld world, BlockPos pos, BlockState state, ServerPlayerEntity player) {
  return dispatch(RADIO_LISTENERS, world, pos, state, player);
 }

 static boolean dispatchTransformerInteract(ServerWorld world, BlockPos pos, BlockState state, ServerPlayerEntity player) {
  return dispatch(TRANSFORMER_LISTENERS, world, pos, state, player);
 }

 static boolean dispatchMapInteract(ServerWorld world, BlockPos pos, BlockState state, ServerPlayerEntity player) {
  return dispatch(MAP_LISTENERS, world, pos, state, player);
 }

 static boolean dispatchMugInteract(ServerWorld world, BlockPos pos, BlockState state, ServerPlayerEntity player) {
  return dispatch(MUG_LISTENERS, world, pos, state, player);
 }

 private static boolean dispatch(List<PropInteractListener> listeners, ServerWorld world, BlockPos pos, BlockState state, ServerPlayerEntity player) {
  for (PropInteractListener listener : listeners) {
   if (listener.onInteract(world, pos, state, player)) return true;
  }
  return false;
 }

 public static RadioReceiverBlock.RadioState getRadioState(World world, BlockPos pos) {
  BlockState state = world.getBlockState(pos);
  return state.getBlock() instanceof RadioReceiverBlock ? state.get(RadioReceiverBlock.STATE) : null;
 }

 public static boolean setRadioState(World world, BlockPos pos, RadioReceiverBlock.RadioState radioState) {
  if (world == null || pos == null || radioState == null) return false;
  BlockState state = world.getBlockState(pos);
  if (!(state.getBlock() instanceof RadioReceiverBlock)) return false;
  if (state.get(RadioReceiverBlock.STATE) == radioState) return true;
  return world.setBlockState(pos, state.with(RadioReceiverBlock.STATE, radioState), Block.NOTIFY_ALL);
 }

 public static ElectricalTransformerBlock.TransformerState getTransformerState(World world, BlockPos pos) {
  BlockState state = world.getBlockState(pos);
  return state.getBlock() instanceof ElectricalTransformerBlock ? state.get(ElectricalTransformerBlock.STATE) : null;
 }

 public static boolean setTransformerState(World world, BlockPos pos, ElectricalTransformerBlock.TransformerState transformerState) {
  if (world == null || pos == null || transformerState == null) return false;
  BlockState state = world.getBlockState(pos);
  if (!(state.getBlock() instanceof ElectricalTransformerBlock)) return false;
  if (state.get(ElectricalTransformerBlock.STATE) == transformerState) return true;
  return world.setBlockState(pos, state.with(ElectricalTransformerBlock.STATE, transformerState), Block.NOTIFY_ALL);
 }

 public static ForestWallMapBlock.MapRoute getMapRoute(World world, BlockPos pos) {
  BlockState state = world.getBlockState(pos);
  return state.getBlock() instanceof ForestWallMapBlock ? state.get(ForestWallMapBlock.ROUTE) : null;
 }

 public static boolean setMapRoute(World world, BlockPos pos, ForestWallMapBlock.MapRoute route) {
  if (world == null || pos == null || route == null) return false;
  BlockState state = world.getBlockState(pos);
  if (!(state.getBlock() instanceof ForestWallMapBlock)) return false;
  if (state.get(ForestWallMapBlock.ROUTE) == route) return true;
  return world.setBlockState(pos, state.with(ForestWallMapBlock.ROUTE, route), Block.NOTIFY_ALL);
 }

 public static Boolean isMugSteaming(World world, BlockPos pos) {
  BlockState state = world.getBlockState(pos);
  return state.getBlock() instanceof SteamingMugBlock ? state.get(SteamingMugBlock.STEAMING) : null;
 }

 public static boolean setMugSteaming(World world, BlockPos pos, boolean steaming) {
  if (world == null || pos == null) return false;
  BlockState state = world.getBlockState(pos);
  if (!(state.getBlock() instanceof SteamingMugBlock)) return false;
  if (state.get(SteamingMugBlock.STEAMING) == steaming) return true;
  return world.setBlockState(pos, state.with(SteamingMugBlock.STEAMING, steaming), Block.NOTIFY_ALL);
 }
}
