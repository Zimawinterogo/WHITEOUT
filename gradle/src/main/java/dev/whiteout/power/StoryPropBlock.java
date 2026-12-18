package dev.whiteout.power;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Standalone placeable WHITEOUT story prop block with horizontal facing and real hitbox. */
public class StoryPropBlock extends Block {
 public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
 private final VoxelShape shape;

 public StoryPropBlock(Settings settings, VoxelShape shape) {
  super(settings);
  this.shape = shape;
  setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
 }

 @Override
 protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
  builder.add(FACING);
 }

 @Override
 public BlockState getPlacementState(ItemPlacementContext ctx) {
  return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
 }

 @Override
 protected BlockState rotate(BlockState state, BlockRotation rotation) {
  return state.with(FACING, rotation.rotate(state.get(FACING)));
 }

 @Override
 protected BlockState mirror(BlockState state, BlockMirror mirror) {
  return state.rotate(mirror.getRotation(state.get(FACING)));
 }

 @Override
 protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
  return shape;
 }
}