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
 * Industrial electrical transformer block for the radio tower and utility yards.
 * Features cooling fins, ceramic insulators, electrical contacts, cable stubs, and
 * three persistent states controlled via {@link InteractivePropsApi} or interaction.
 */
public final class ElectricalTransformerBlock extends StoryPropBlock {
 public enum TransformerState implements StringIdentifiable {
  DEENERGIZED("deenergized", 0),
  ENERGIZED("energized", 3),
  FAULTY("faulty", 5);

  private final String id;
  private final int luminance;

  TransformerState(String id, int luminance) {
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

  public TransformerState next() {
   TransformerState[] values = values();
   return values[(ordinal() + 1) % values.length];
  }
 }

 public static final EnumProperty<TransformerState> STATE = EnumProperty.of("state", TransformerState.class);

 private static final VoxelShape SHAPE_NS = VoxelShapes.union(
  Block.createCuboidShape(0.5, 0.0, 2.0, 15.5, 2.0, 14.0),
  Block.createCuboidShape(1.0, 2.0, 3.0, 15.0, 16.0, 13.0),
  Block.createCuboidShape(2.5, 16.0, 6.0, 13.5, 21.5, 10.0)
 );
 private static final VoxelShape SHAPE_EW = VoxelShapes.union(
  Block.createCuboidShape(2.0, 0.0, 0.5, 14.0, 2.0, 15.5),
  Block.createCuboidShape(3.0, 2.0, 1.0, 13.0, 16.0, 15.0),
  Block.createCuboidShape(6.0, 16.0, 2.5, 10.0, 21.5, 13.5)
 );

 public ElectricalTransformerBlock(Settings settings) {
  super(settings, SHAPE_NS);
  setDefaultState(getStateManager().getDefaultState()
   .with(FACING, Direction.NORTH)
   .with(STATE, TransformerState.DEENERGIZED));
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
  TransformerState transformerState = state.get(STATE);
  if (transformerState == TransformerState.FAULTY) {
   if (random.nextInt(3) == 0) {
    world.addParticle(
     ParticleTypes.ELECTRIC_SPARK,
     pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.65,
     pos.getY() + 1.05 + random.nextDouble() * 0.3,
     pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.65,
     (random.nextDouble() - 0.5) * 0.08, 0.06, (random.nextDouble() - 0.5) * 0.08
    );
   }
   if (random.nextInt(4) == 0) {
    world.addParticle(
     ParticleTypes.SMOKE,
     pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4,
     pos.getY() + 1.15,
     pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4,
     0.0, 0.03, 0.0
    );
   }
  } else if (transformerState == TransformerState.ENERGIZED && random.nextInt(24) == 0) {
   world.addParticle(
    ParticleTypes.ELECTRIC_SPARK,
    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.45,
    pos.getY() + 1.25,
    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.45,
    0.0, 0.02, 0.0
   );
  }
 }

 @Override
 protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
  if (!world.isClient && world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
   if (InteractivePropsApi.dispatchTransformerInteract(serverWorld, pos, state, serverPlayer)) {
    return ActionResult.SUCCESS;
   }
   TransformerState next = state.get(STATE).next();
   world.setBlockState(pos, state.with(STATE, next), Block.NOTIFY_ALL);
   float pitch = switch (next) {
    case DEENERGIZED -> 0.55f;
    case ENERGIZED -> 1.0f;
    case FAULTY -> 0.4f;
   };
   world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.65f, pitch);
   player.sendMessage(Text.translatable("message.whiteout.electrical_transformer.state." + next.asString()), true);
  }
  return ActionResult.SUCCESS;
 }
}
