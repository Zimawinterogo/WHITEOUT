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
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Vintage dispatch office mug with toggleable rising steam particles.
 * Distinct from the static {@code whiteout:story_mug} decorative prop.
 */
public final class SteamingMugBlock extends StoryPropBlock {
 public static final BooleanProperty STEAMING = BooleanProperty.of("steaming");

 private static final VoxelShape SHAPE = Block.createCuboidShape(5.5, 0.0, 5.5, 10.5, 5.0, 10.5);

 public SteamingMugBlock(Settings settings) {
  super(settings, SHAPE);
  setDefaultState(getStateManager().getDefaultState()
   .with(FACING, Direction.NORTH)
   .with(STEAMING, true));
 }

 @Override
 protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
  super.appendProperties(builder);
  builder.add(STEAMING);
 }

 @Override
 protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
  return SHAPE;
 }

 @Override
 protected VoxelShape getCullingShape(BlockState state, BlockView world, BlockPos pos) {
  return VoxelShapes.empty();
 }

 @Override
 public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
  if (!state.get(STEAMING)) return;
  if (random.nextInt(3) == 0) {
   world.addParticle(
    ParticleTypes.CAMPFIRE_COSY_SMOKE,
    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.14,
    pos.getY() + 0.34,
    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.14,
    (random.nextDouble() - 0.5) * 0.004,
    0.018 + random.nextDouble() * 0.008,
    (random.nextDouble() - 0.5) * 0.004
   );
  }
 }

 @Override
 protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
  if (!world.isClient && world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
   if (InteractivePropsApi.dispatchMugInteract(serverWorld, pos, state, serverPlayer)) {
    return ActionResult.SUCCESS;
   }
   boolean next = !state.get(STEAMING);
   world.setBlockState(pos, state.with(STEAMING, next), Block.NOTIFY_ALL);
   world.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.35f, next ? 1.35f : 0.8f);
   player.sendMessage(Text.translatable("message.whiteout.steaming_mug." + (next ? "hot" : "cold")), true);
  }
  return ActionResult.SUCCESS;
 }
}
