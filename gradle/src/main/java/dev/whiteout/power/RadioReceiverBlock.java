package dev.whiteout.power;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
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
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Soviet/post-Soviet analog radio receiver block with 4 persistent states.
 * Right-click dispatches {@link InteractivePropsApi} listeners first and cycles
 * states by default when no story listener handles the interaction.
 */
public final class RadioReceiverBlock extends StoryPropBlock {
 public enum RadioState implements StringIdentifiable {
  OFF("off", 0),
  ON("on", 2),
  SIGNAL("signal", 4),
  INTERFERENCE("interference", 3);

  private final String id;
  private final int luminance;

  RadioState(String id, int luminance) {
   this.id = id;
   this.luminance = luminance;
  }

  @Override
  public String asString() {
   return id;
  }

  public int luminance() {
   return luminance;
  }

  public RadioState next() {
   RadioState[] values = values();
   return values[(ordinal() + 1) % values.length];
  }
 }

 public static final EnumProperty<RadioState> STATE = EnumProperty.of("state", RadioState.class);

 private static final VoxelShape SHAPE_NS = VoxelShapes.union(
  Block.createCuboidShape(2.0, 0.0, 5.0, 14.0, 7.0, 11.0),
  Block.createCuboidShape(12.0, 7.0, 7.0, 13.0, 13.5, 8.0)
 );
 private static final VoxelShape SHAPE_EW = VoxelShapes.union(
  Block.createCuboidShape(5.0, 0.0, 2.0, 11.0, 7.0, 14.0),
  Block.createCuboidShape(8.0, 7.0, 12.0, 9.0, 13.5, 13.0)
 );

 public RadioReceiverBlock(Settings settings) {
  super(settings, SHAPE_NS);
  setDefaultState(getStateManager().getDefaultState()
   .with(FACING, Direction.NORTH)
   .with(STATE, RadioState.OFF));
 }

 @Override
 protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
  super.appendProperties(builder);
  builder.add(STATE);
 }

 @Override
 protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
  return switch (state.get(FACING)) {
   case EAST, WEST -> SHAPE_EW;
   default -> SHAPE_NS;
  };
 }

 @Override
 protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
  return getOutlineShape(state, world, pos, ctx);
 }

 @Override
 protected VoxelShape getCullingShape(BlockState state, BlockView world, BlockPos pos) {
  return VoxelShapes.empty();
 }

 @Override
 public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
  RadioState radioState = state.get(STATE);
  if (radioState == RadioState.INTERFERENCE && random.nextInt(5) == 0) {
   world.addParticle(
    ParticleTypes.ELECTRIC_SPARK,
    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3,
    pos.getY() + 0.55 + random.nextDouble() * 0.25,
    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3,
    0.0, 0.02, 0.0
   );
  }
 }

 @Override
 protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
  if (!world.isClient && world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
   if (InteractivePropsApi.dispatchRadioInteract(serverWorld, pos, state, serverPlayer)) {
    return ActionResult.SUCCESS;
   }
   RadioState next = state.get(STATE).next();
   world.setBlockState(pos, state.with(STATE, next), Block.NOTIFY_ALL);
   float pitch = switch (next) {
    case OFF -> 0.65f;
    case ON -> 1.0f;
    case SIGNAL -> 1.25f;
    case INTERFERENCE -> 0.8f;
   };
   world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.6f, pitch);
   player.sendMessage(Text.translatable("message.whiteout.radio_receiver.state." + next.asString()), true);
  }
  return ActionResult.SUCCESS;
 }
}
