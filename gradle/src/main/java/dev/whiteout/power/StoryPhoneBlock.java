package dev.whiteout.power;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

/** Interactive rotary desk telephone block: right-click toggles handset on/off cradle. */
public final class StoryPhoneBlock extends StoryPropBlock {
 public static final BooleanProperty HUNG = BooleanProperty.of("hung");

 public StoryPhoneBlock(Settings settings, VoxelShape shape) {
  super(settings, shape);
  setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(HUNG, false));
 }

 @Override
 protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
  super.appendProperties(builder);
  builder.add(HUNG);
 }

 @Override
 protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
  if (!world.isClient) {
   boolean nextHung = !state.get(HUNG);
   world.setBlockState(pos, state.with(HUNG, nextHung), Block.NOTIFY_ALL);
   if (nextHung) {
    world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 0.7f, 0.75f);
    player.sendMessage(Text.literal("Трубка снята — в линии только тихий гудок."), true);
   } else {
    world.playSound(null, pos, SoundEvents.BLOCK_WOODEN_PRESSURE_PLATE_CLICK_OFF, SoundCategory.BLOCKS, 0.8f, 1.15f);
    player.sendMessage(Text.literal("Трубка на рычаге."), true);
   }
  }
  return ActionResult.SUCCESS;
 }
}