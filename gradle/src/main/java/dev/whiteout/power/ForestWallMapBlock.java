package dev.whiteout.power;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Old wall-mounted forestry terrain map with switchable marked routes.
 * Placed flat against a supporting wall, facing the player.
 */
public final class ForestWallMapBlock extends StoryPropBlock {
 public enum MapRoute implements StringIdentifiable {
  NONE("none"),
  ROUTE_1("route_1"),
  ROUTE_2("route_2"),
  ROUTE_3("route_3"),
  ALL("all");

  private final String id;

  MapRoute(String id) {
   this.id = id;
  }

  @Override
  public String asString() {
   return id;
  }

  public MapRoute next() {
   MapRoute[] values = values();
   return values[(ordinal() + 1) % values.length];
  }
 }

 public static final EnumProperty<MapRoute> ROUTE = EnumProperty.of("route", MapRoute.class);

 private static final VoxelShape SHAPE_NORTH = Block.createCuboidShape(0.0, 1.0, 14.0, 16.0, 15.0, 16.0);
 private static final VoxelShape SHAPE_SOUTH = Block.createCuboidShape(0.0, 1.0, 0.0, 16.0, 15.0, 2.0);
 private static final VoxelShape SHAPE_EAST = Block.createCuboidShape(0.0, 1.0, 0.0, 2.0, 15.0, 16.0);
 private static final VoxelShape SHAPE_WEST = Block.createCuboidShape(14.0, 1.0, 0.0, 16.0, 15.0, 16.0);

 public ForestWallMapBlock(Settings settings) {
  super(settings, SHAPE_NORTH);
  setDefaultState(getStateManager().getDefaultState()
   .with(FACING, Direction.NORTH)
   .with(ROUTE, MapRoute.NONE));
 }

 @Override
 protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
  super.appendProperties(builder);
  builder.add(ROUTE);
 }

 @Override
 protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
  return switch (state.get(FACING)) {
   case SOUTH -> SHAPE_SOUTH;
   case EAST -> SHAPE_EAST;
   case WEST -> SHAPE_WEST;
   default -> SHAPE_NORTH;
  };
 }

 @Override
 protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
  return VoxelShapes.empty();
 }

 @Override
 protected VoxelShape getCullingShape(BlockState state, BlockView world, BlockPos pos) {
  return VoxelShapes.empty();
 }

 @Override
 protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
  if (!world.isClient && world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
   if (InteractivePropsApi.dispatchMapInteract(serverWorld, pos, state, serverPlayer)) {
    return ActionResult.SUCCESS;
   }
   MapRoute next = state.get(ROUTE).next();
   world.setBlockState(pos, state.with(ROUTE, next), Block.NOTIFY_ALL);
   world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 0.7f, 0.95f);
   player.sendMessage(Text.translatable("message.whiteout.forest_wall_map.route." + next.asString()), true);
  }
  return ActionResult.SUCCESS;
 }
}
