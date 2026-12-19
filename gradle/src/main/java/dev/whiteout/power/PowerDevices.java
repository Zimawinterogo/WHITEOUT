package dev.whiteout.power;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class PowerDevices implements ModInitializer {
 public static Identifier id(String path){return Identifier.of("whiteout",path);}
 // Registered on both sides so the particle atlas can load custom feathered sprites.
 public static final SimpleParticleType GROUND_SNOW_PARTICLE=Registry.register(Registries.PARTICLE_TYPE,id("ground_snow_wisp"),FabricParticleTypes.simple());
 public static final PoweredLantern LINKED_LANTERN=Registry.register(Registries.BLOCK,id("linked_lantern"),new PoweredLantern(AbstractBlock.Settings.copy(Blocks.LANTERN).luminance(s->s.get(PoweredLantern.LIT)?15:0)));
 public static final DeviceBlock GENERATOR=block("generator",0);
 public static final DeviceBlock OLD_GENERATOR=block("old_generator",3);
 public static final DeviceBlock PANEL=block("fuse_panel",1);
 public static final DeviceBlock SHELF=block("storage_shelf",2);
 public static final Item FUEL=item("fuel_canister",new Item(new Item.Settings().maxCount(1)));
 public static final Item EMPTY_CAN=item("empty_canister",new Item(new Item.Settings().maxCount(16)));
 public static final Item FUSE=item("fuse",new Item(new Item.Settings().maxCount(16)));
 public static final Item UNSTABLE_FUSE=item("unstable_fuse",new Item(new Item.Settings().maxCount(16)));
 // Creator-only wireless binding tool. No power radius: each target is linked by position.
 public static final Item CIRCUIT_LINKER=item("circuit_linker",new Item(new Item.Settings().maxCount(1)));
 // Visual-only inventory-less representation rendered in the installed panel.
 public static final Item BURNT_FUSE=item("burnt_fuse",new Item(new Item.Settings().maxCount(1)));
 // The original 32x32 spruce plank pattern, aged for abandoned fishing cabins.
 public static final Block ROTTEN_SPRUCE_PLANKS=buildingBlock("rotten_spruce_planks",new Block(AbstractBlock.Settings.copy(Blocks.SPRUCE_PLANKS)));
 public static final PowerSwitchBlock POWER_SWITCH=Registry.register(Registries.BLOCK,id("power_switch"),new PowerSwitchBlock(AbstractBlock.Settings.copy(Blocks.LEVER).nonOpaque()));
 public static final BackupLampBlock EMERGENCY_LAMP=Registry.register(Registries.BLOCK,id("emergency_lamp"),new BackupLampBlock(AbstractBlock.Settings.copy(Blocks.REDSTONE_LAMP).nonOpaque().luminance(s->s.get(BackupLampBlock.LIT)?10:0)));
 public static final BlockEntityType<DeviceEntity> ENTITY=Registry.register(Registries.BLOCK_ENTITY_TYPE,id("power_device"),FabricBlockEntityTypeBuilder.create(DeviceEntity::new,GENERATOR,PANEL,SHELF,OLD_GENERATOR).build());
 public static final BlockEntityType<BackupLampEntity> EMERGENCY_LAMP_ENTITY=Registry.register(Registries.BLOCK_ENTITY_TYPE,id("emergency_lamp_entity"),FabricBlockEntityTypeBuilder.create(BackupLampEntity::new,EMERGENCY_LAMP).build());
 public static final Block RIME_GLASS_PANE=buildingBlock("rime_glass_pane",new PaneBlock(AbstractBlock.Settings.copy(Blocks.GLASS_PANE).nonOpaque()));
 public static final Block FROST_WINDOW=buildingBlock("frost_window",new FrostWindowBlock(AbstractBlock.Settings.copy(Blocks.GLASS).nonOpaque().ticksRandomly()));
 public static final dev.whiteout.power.lobby.BoardBlock STORY_BOARD=Registry.register(Registries.BLOCK,id("story_board"),new dev.whiteout.power.lobby.BoardBlock(AbstractBlock.Settings.copy(Blocks.SPRUCE_PLANKS).nonOpaque().pistonBehavior(net.minecraft.block.piston.PistonBehavior.BLOCK)));
 public static final Item STORY_BOARD_ITEM=item("story_board",new dev.whiteout.power.lobby.BoardBlock.WallItem(STORY_BOARD));
 public static final Block CYCLE_BLOCK=buildingBlock("cycle_block",new Block(AbstractBlock.Settings.copy(Blocks.SPRUCE_PLANKS).pistonBehavior(net.minecraft.block.piston.PistonBehavior.BLOCK)));
 public static final Block FOLDED_NOTE=Registry.register(Registries.BLOCK,id("folded_note"),new Block(AbstractBlock.Settings.copy(Blocks.WHITE_CARPET).nonOpaque().noCollision().dropsNothing().strength(-1,3600000)){
  @Override protected net.minecraft.util.shape.VoxelShape getOutlineShape(BlockState state,net.minecraft.world.BlockView world,net.minecraft.util.math.BlockPos pos,ShapeContext ctx){
   return createCuboidShape(1,0,2,15,2,14);
  }
 });
 public static final Block THERMOS=Registry.register(Registries.BLOCK,id("story_thermos"),new Block(AbstractBlock.Settings.copy(Blocks.LANTERN).nonOpaque().noCollision().dropsNothing()){
  @Override protected net.minecraft.util.shape.VoxelShape getOutlineShape(BlockState state,net.minecraft.world.BlockView world,net.minecraft.util.math.BlockPos pos,ShapeContext ctx){
   return createCuboidShape(5,0,5,11,10,11);
  }
 });
 public static final Block THERMOMETER=buildingBlock("wall_thermometer",new ThermometerBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque()));
 public static final StoryPhoneBlock OLD_TELEPHONE=(StoryPhoneBlock)buildingBlock("old_telephone",new StoryPhoneBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.5f).nonOpaque(),Block.createCuboidShape(2,0,3,14,6,13)));
 public static final Block STORY_MUG=buildingBlock("story_mug",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(0.6f).nonOpaque(),Block.createCuboidShape(6,0,6,10,4,10)));
 public static final Block STORY_LANTERN=buildingBlock("story_lantern",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.LANTERN).nonOpaque().luminance(s->12),Block.createCuboidShape(5,0,5,11,8,11)));
 public static final Block EXCHANGE_BOX=buildingBlock("exchange_box",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.SPRUCE_PLANKS).strength(1.5f).nonOpaque(),Block.createCuboidShape(4,0,5,12,5,11)));
 public static final Block CHESSBOARD=buildingBlock("chessboard",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.DARK_OAK_PLANKS).strength(1.0f).nonOpaque(),Block.createCuboidShape(2,0,2,14,2,14)));
 public static final Block FIELD_JOURNAL=buildingBlock("field_journal",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(0.6f).nonOpaque(),Block.createCuboidShape(4,0,5,12,2,11)));
 public static final Block WORKER_JACKET=buildingBlock("worker_jacket",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.GRAY_WOOL).strength(0.6f).nonOpaque(),Block.createCuboidShape(3,0,4,13,3,12)));
 public static final Block HARD_HAT=buildingBlock("hard_hat",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(0.8f).nonOpaque(),Block.createCuboidShape(4,0,4,12,4,12)));
 public static final Block BOOT_PAIR=buildingBlock("boot_pair",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.BROWN_WOOL).strength(0.6f).nonOpaque(),Block.createCuboidShape(3,0,5,13,5,11)));
 public static final Block HOOK_KEY=buildingBlock("hook_key",new StoryPropBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(0.6f).nonOpaque(),Block.createCuboidShape(5,0,6,11,2,10)));
 public static final RadioReceiverBlock RADIO_RECEIVER=(RadioReceiverBlock)buildingBlock("radio_receiver",new RadioReceiverBlock(AbstractBlock.Settings.create().strength(2.0f).nonOpaque().sounds(net.minecraft.sound.BlockSoundGroup.METAL).luminance(s->s.get(RadioReceiverBlock.STATE).luminance())));
 public static final ElectricalTransformerBlock ELECTRICAL_TRANSFORMER=(ElectricalTransformerBlock)buildingBlock("electrical_transformer",new ElectricalTransformerBlock(AbstractBlock.Settings.create().strength(4.5f).nonOpaque().sounds(net.minecraft.sound.BlockSoundGroup.METAL).luminance(s->s.get(ElectricalTransformerBlock.STATE).luminance())));
 public static final ForestWallMapBlock FOREST_WALL_MAP=(ForestWallMapBlock)buildingBlock("forest_wall_map",new ForestWallMapBlock(AbstractBlock.Settings.copy(Blocks.SPRUCE_PLANKS).strength(1.0f).nonOpaque()));
 public static final SteamingMugBlock STEAMING_MUG=(SteamingMugBlock)buildingBlock("steaming_mug",new SteamingMugBlock(AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(0.6f).nonOpaque()));
 public static final SoundEvent ENGINE=sound("generator_engine"),PULL=sound("generator_pull"),START=sound("generator_start"),STOP=sound("generator_stop"),CLICK=sound("fuse_click"),FAIL=sound("generator_fail"),OLD_GEN_LOOP=sound("old_generator_loop"),OLD_GEN_START=sound("old_generator_start"),OLD_GEN_STOP=sound("old_generator_stop"),OLD_GEN_CATCH=sound("old_generator_catch"),OLD_GEN_FAIL=sound("old_generator_fail"),OLD_CREAK=sound("old_house_creak"),OLD_RATTLE=sound("old_window_rattle"),OLD_SLAM=sound("old_door_slam"),ICE_CRACK=sound("door_ice_crack");
 // Keep generator_fail unchanged: the electrical outage also uses that event.
 public static final SoundEvent MODERN_GEN_FAIL=sound("modern_generator_fail");
 static Block buildingBlock(String name,Block block){
  Registry.register(Registries.BLOCK,id(name),block);
  Registry.register(Registries.ITEM,id(name),new BlockItem(block,new Item.Settings()));
  return block;
 }
 static DeviceBlock block(String name,int kind){
  DeviceBlock b=Registry.register(Registries.BLOCK,id(name),new DeviceBlock(kind,AbstractBlock.Settings.create().strength(3.0f).nonOpaque().sounds(net.minecraft.sound.BlockSoundGroup.METAL).luminance(s->s.get(DeviceBlock.ACTIVE)?(kind==1?3:1):0)));
  Registry.register(Registries.ITEM,id(name),new BlockItem(b,new Item.Settings()));return b;
 }
 static Item item(String name,Item item){return Registry.register(Registries.ITEM,id(name),item);}
 static SoundEvent sound(String name){return Registry.register(Registries.SOUND_EVENT,id(name),SoundEvent.of(id(name)));}
 @Override public void onInitialize(){
  dev.whiteout.power.lobby.BoardNetwork.register();
  StoryAuthority.register();
  dev.whiteout.power.backpack.BackpackNetwork.register();
  Registry.register(Registries.ITEM,id("power_switch"),new BlockItem(POWER_SWITCH,new Item.Settings()));
  Registry.register(Registries.ITEM,id("emergency_lamp"),new BlockItem(EMERGENCY_LAMP,new Item.Settings()));
  Registry.register(Registries.ITEM_GROUP,id("power_objects"),FabricItemGroup.builder().displayName(Text.translatable("itemGroup.whiteout.power_objects")).icon(()->new ItemStack(GENERATOR)).entries((c,e)->{e.add(GENERATOR);e.add(OLD_GENERATOR);e.add(PANEL);e.add(SHELF);e.add(EMERGENCY_LAMP);e.add(POWER_SWITCH);e.add(ELECTRICAL_TRANSFORMER);e.add(RADIO_RECEIVER);e.add(FUEL);e.add(EMPTY_CAN);e.add(FUSE);e.add(UNSTABLE_FUSE);e.add(CIRCUIT_LINKER);}).build());
  Registry.register(Registries.ITEM_GROUP,id("building_materials"),FabricItemGroup.builder().displayName(Text.translatable("itemGroup.whiteout.building_materials")).icon(()->new ItemStack(ROTTEN_SPRUCE_PLANKS)).entries((c,e)->{e.add(ROTTEN_SPRUCE_PLANKS);e.add(RIME_GLASS_PANE);e.add(FROST_WINDOW);e.add(THERMOMETER);e.add(STORY_BOARD_ITEM);}).build());
  Registry.register(Registries.ITEM_GROUP,id("story_props"),FabricItemGroup.builder().displayName(Text.translatable("itemGroup.whiteout.story_props")).icon(()->new ItemStack(OLD_TELEPHONE)).entries((c,e)->{e.add(OLD_TELEPHONE);e.add(RADIO_RECEIVER);e.add(ELECTRICAL_TRANSFORMER);e.add(FOREST_WALL_MAP);e.add(STEAMING_MUG);e.add(STORY_MUG);e.add(STORY_LANTERN);e.add(EXCHANGE_BOX);e.add(CHESSBOARD);e.add(FIELD_JOURNAL);e.add(WORKER_JACKET);e.add(HARD_HAT);e.add(BOOT_PAIR);e.add(HOOK_KEY);}).build());
  EnvironmentNetwork.register();
  ForestEffort.register();
  WorldAtmosphere.register();
  PowerNetwork.register();
  // Vanilla skips the block's use handler when crouching with an item in hand.
  net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player,world,hand,hit)->{
   if(hand!=net.minecraft.util.Hand.MAIN_HAND||!player.isCreative()||!player.isSneaking()||
      !player.hasPermissionLevel(2)||player.getStackInHand(hand).isEmpty()||
      !world.getBlockState(hit.getBlockPos()).isOf(PANEL))return net.minecraft.util.ActionResult.PASS;
   if(player instanceof net.minecraft.server.network.ServerPlayerEntity author &&
      author.canInteractWithBlockAt(hit.getBlockPos(),0)&&world.getBlockEntity(hit.getBlockPos()) instanceof DeviceEntity panel)
    panel.interact(author,hand,hit);
   return net.minecraft.util.ActionResult.SUCCESS;
  });
  PowerDiagnostics.register();
  DevToolkit.register();
  PassportNetwork.register();
  DialogueRouteNetwork.register();
  GridManager.register();
  WhiteoutWorldState.register();
  CrisisRuntime.register();
  CycleEditor.register();
  LakeStory.register();
  PowerSwitches.register();
  ElectricDoors.register();
  AutoClosingDoors.register();
  WindMovement.register();
  DoorGateSync.register();
  ZoneFolders.register();
  EditorNetwork.register();
  ZoneSettingsCopy.register();
 }
}
