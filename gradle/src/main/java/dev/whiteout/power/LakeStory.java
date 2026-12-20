package dev.whiteout.power;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.text.Text;
import static net.minecraft.server.command.CommandManager.literal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.List;

/**
 * Chapter one: Lake cabin -> broken generator -> sawmill -> remote reserve -> lake cabin.
 * Opt-in ONLY via whiteout-lake-scene.json in the save root. All block positions are
 * preflighted against the supplied map. A fresh world is never affected.
 */
public final class LakeStory {
 private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
 private static final String CONFIG="whiteout-lake-scene.json";
 private static final Map<MinecraftServer,State> STATES=new WeakHashMap<>();
 private static final RegistryKey<net.minecraft.world.World> OVERWORLD=RegistryKey.of(RegistryKeys.WORLD,Identifier.of("minecraft","overworld"));
 // The actual short spruce-plank bridge approaches the cabin from the north.
 private static final BlockPos BRIDGE=new BlockPos(8381,72,8366);
 private static final BlockPos HOME=new BlockPos(8407,71,8382);
 private static final BlockPos DOOR=new BlockPos(8411,72,8383);
 private static final BlockPos HOME_GEN=new BlockPos(8404,71,8392);
 private static final BlockPos HOME_PANEL=new BlockPos(8402,72,8392);
 private static final BlockPos MILL_ENTRY=new BlockPos(8390,71,8425);
 private static final BlockPos MILL_PANEL=new BlockPos(8357,73,8436);
 private static final BlockPos MILL_GEN=new BlockPos(8355,72,8436);
 // The barrel is inside the brick workshop. The lock is on the elevated mill deck.
 private static final BlockPos KEY_BARREL=new BlockPos(8357,72,8432);
 private static final BlockPos LOCK=new BlockPos(8359,73,8421);
 private static final BlockPos RESERVE=new BlockPos(8357,73,8422);
 private static final BlockPos LAMP=new BlockPos(8357,75,8422);
 private static final BlockPos OLD_RESERVE=new BlockPos(8385,72,8409);
 private static final BlockPos OLD_LAMP=new BlockPos(8383,72,8411);
 private static final BlockPos SOUND_ORIGIN=new BlockPos(8410,80,8383);
 private static final List<BlockPos> WINDOWS=List.of(SOUND_ORIGIN,SOUND_ORIGIN.up());
 private static final int ONE_CAN=DeviceEntity.CAN_TICKS;
 private static int globalTicks;
 private LakeStory(){}

 // A confirmed SOLO reset is journaled before touching Store, progress or blocks.
 // worldReady means the restored world and first-cycle files have been flushed.
 private record ReplayIntent(java.util.UUID owner,long epoch,SoloLobbyReturn.Target target,boolean worldReady){
  ReplayIntent{if(owner==null||epoch<=0||target!=null&&!target.valid())throw new IllegalArgumentException("Invalid SOLO reset intent");}
 }
 private static final class State {
  int version=1;
  Map<Long,CycleEditor.Settings> cycles=new java.util.HashMap<>();

  boolean reserveKey,reserveUnlocked;
  boolean equipPending=false;
  boolean introStarted=false, thermosTaken=false, tracksFound=false, forestExited=false;
  LakeBlockJournal journal=new LakeBlockJournal();
  int finalPhase=0;
  boolean resetPending=false;
  ReplayIntent replayIntent;
  boolean decayPrepared=false;
  String conflict="";
  transient boolean recovering=true;
  boolean homeFueled=false,homeAttempted=false;
  int homePulls=0;
  java.util.Set<String> waitingExit=new java.util.HashSet<>();
  transient java.util.Set<String> inside=new java.util.HashSet<>();
  boolean enabled=true;
  int stage=0;
  boolean localPrepared=false, reserveInstalled=false, millActivated=false, decayApplied=false;
  boolean rearmAfterExit=false;
  boolean millSnapshotValid=false, millWasRunning=false;
  boolean millFuseBefore=false, millBurntBefore=false, millUnstableBefore=false;
  int millFuelBefore=0;
  long finalSoundAt=0;
  Long pausedSoundDelay;
  transient String loadError;
  transient int resendProp;
 }
 private static Path file(MinecraftServer server){return server.getSavePath(WorldSavePath.ROOT).resolve(CONFIG);}
 private static State load(MinecraftServer server){
  if(!Files.isRegularFile(file(server)))return null;
  try{
   State state=JSON.fromJson(Files.readString(file(server)),State.class);
   if(state!=null&&state.stage==7)state.stage=6; // resume the obsolete intermediate stage at the brick room
   if(state==null||state.version!=1||state.stage<0||state.stage>11)throw new IOException("invalid chapter configuration");
   if(state.journal==null||state.journal.changes==null||state.waitingExit==null)throw new IOException("invalid scene journal");
   if(state.finalPhase<0||state.finalPhase>3)throw new IOException("invalid final phase");
   for(var change:state.journal.changes){change.before.state();change.after.state();}
   // Before 3.13.3 these keys held the editor block position.
   Map<Long,CycleEditor.Settings> byCycle=new java.util.HashMap<>();
   for(var setting:state.cycles.values())byCycle.put((long)setting.cycle(),setting);
   state.cycles=byCycle;
   return state;
  }catch(Exception ex){
   System.err.println("[Whiteout Lake] Disabled, preserving invalid scene file: "+ex);
   State disabled=new State();disabled.enabled=false;disabled.loadError=ex.toString();return disabled;
  }
 }
 private static void save(MinecraftServer server,State state){
  if(state==null||state.loadError!=null)return;
  try{
   GridFileIO.writeAtomic(file(server),JSON.toJson(state));
  }
  catch(Exception ex){state.loadError=ex.toString();throw new IllegalStateException("Lake scene stopped: original save preserved",ex);}
 }
 private static void next(MinecraftServer server,State state,int stage){
  if(stage<=state.stage)return;
  if(!LakeStoryPolicy.transition(state.stage,stage))throw new IllegalStateException("Invalid lake transition "+state.stage+" -> "+stage);
  state.stage=stage;save(server,state);
 }
 private static void goal(MinecraftServer server,String name){
  for(ServerPlayerEntity player:server.getPlayerManager().getPlayerList())if(participant(player)&&player.getServerWorld().getRegistryKey().equals(OVERWORLD))
   ServerPlayNetworking.send(player,new LakeStoryPackets.Story(LakeStoryPackets.OBJECTIVE,name));
 }
 private static void speak(MinecraftServer server,String line){
  for(ServerPlayerEntity player:server.getPlayerManager().getPlayerList())if(participant(player)&&player.getServerWorld().getRegistryKey().equals(OVERWORLD))
   {ServerPlayNetworking.send(player,new LakeStoryPackets.Story(LakeStoryPackets.DIALOGUE,line));SignalStory.rememberLake(player,line);}
 }
 private static void clear(MinecraftServer server){
  for(ServerPlayerEntity player:server.getPlayerManager().getPlayerList())
   ServerPlayNetworking.send(player,new LakeStoryPackets.Story(LakeStoryPackets.CLEAR,""));
 }
 private static String activeGoal(int stage){return LakeStoryPolicy.objective(stage);}
 private static boolean inStart(ServerPlayerEntity player){
  return !player.isSpectator()&&player.getServerWorld().getRegistryKey().equals(OVERWORLD)
   &&LakeStoryPolicy.inStart(player.getX(),player.getY(),player.getZ());
 }
 private static State scene(net.minecraft.world.World world){
  if(StoryPause.active(world.getServer()))return null;
  if(!(world instanceof ServerWorld sw)||!sw.getRegistryKey().equals(OVERWORLD))return null;
  State state=STATES.get(sw.getServer());return state!=null&&state.enabled?state:null;
 }
 public static boolean blocked(net.minecraft.world.World world,BlockPos pos){State s=scene(world);
  return s!=null&&pos.equals(RESERVE)&&!LakeStoryPolicy.reserveAllowed(s.stage,s.reserveUnlocked);}
 public static boolean brokenHome(net.minecraft.world.World world,BlockPos pos){return scene(world)!=null&&pos.equals(HOME_GEN);}
 public static void refueled(DeviceEntity device){
  State state=scene(device.getWorld());
  if(state==null||!device.getPos().equals(HOME_GEN)||device.fuel<=0)return;
  if(!state.homeFueled){state.homeFueled=true;var server=((ServerWorld)device.getWorld()).getServer();save(server,state);
    if(state.stage==3)goal(server,"Вернуть свет в дом");}
 }
 /** Called only after DeviceEntity authenticated the starter operator, range, fuel and cooldown. */
 public static boolean homePull(DeviceEntity device,ServerPlayerEntity player){
  State state=scene(device.getWorld());
  if(state==null||!device.getPos().equals(HOME_GEN))return false;
  if(participant(player)&&state.loadError==null&&!state.resetPending&&state.stage==3&&state.homeFueled&&device.fuel>0){
   state.homePulls=Math.min(3,state.homePulls+1);
   if(LakeStoryPolicy.afterPull(state.stage,true,state.homePulls)==4){
    state.homeAttempted=true;next(((ServerWorld)device.getWorld()).getServer(),state,4);
    speak(player.getServer(),LakeDialogueLines.FAILED_START);goal(player.getServer(),cycleGoal(state));
   }else save(((ServerWorld)device.getWorld()).getServer(),state);
  }
  return true;
 }
 public static boolean homeAttemptComplete(DeviceEntity device){State s=scene(device.getWorld());return s!=null&&s.homeAttempted;}
 public static boolean cabinLocked(ServerWorld world,BlockPos pos){
  State s=scene(world);return s!=null&&sameDoor(pos)&&s.stage<8;
 }
 /** Scene-only reserve feed. Circuit ownership, fuses and quest fields are never rewritten. */
 static Boolean circuitPower(MinecraftServer server,GridManager.Config grid){
  State s=STATES.get(server);if(s==null||!s.enabled||!"minecraft:overworld".equals(grid.dimension))return null;
  if(grid.panelBound&&grid.generatorBound&&grid.panel().equals(HOME_PANEL)&&grid.generator().equals(RESERVE))
   return LakeStoryPolicy.reserveAllowed(s.stage,s.reserveUnlocked)?null:Boolean.FALSE;
  return null;
 }
 private static boolean close(ServerPlayerEntity player,BlockPos target,int radius){
  if(!player.getServerWorld().getRegistryKey().equals(OVERWORLD)||player.isSpectator())return false;
  double dx=player.getX()-target.getX()-.5,dz=player.getZ()-target.getZ()-.5;
  return Math.abs(player.getY()-target.getY())<=3&&dx*dx+dz*dz<=radius*radius;
 }
 private static boolean at(ServerPlayerEntity player,BlockPos pos){
  if(!player.getServerWorld().getRegistryKey().equals(OVERWORLD))return false;
  return !player.isSpectator()&&player.canInteractWithBlockAt(pos,0);
 }
 private static boolean sameDoor(BlockPos clicked){return clicked.equals(DOOR)||clicked.equals(DOOR.up());}
 private static DeviceEntity device(ServerWorld world,BlockPos pos){
  return world.isChunkLoaded(pos)&&world.getBlockEntity(pos) instanceof DeviceEntity dev?dev:null;
 }
 private static void prepareLocal(MinecraftServer server,State state,ServerWorld world){
  if(state.localPrepared||!world.isChunkLoaded(HOME_GEN)||!world.isChunkLoaded(HOME_PANEL))return;
  DeviceEntity gen=device(world,HOME_GEN),panel=device(world,HOME_PANEL);
  if(gen==null||panel==null||gen.kind()!=3||panel.kind()!=1){
   System.err.println("[Whiteout Lake] Expected cabin generator/panel missing. Scene configuration preserved.");return;
  }
  gen.emergencyStop();gen.fuel=0;gen.sync();
  // Normal fuse, not an unstable fuse. Without the remote generator this remains OFF.
  panel.sync();
  state.localPrepared=true;save(server,state);GridManager.refresh(server);
 }
 private static void installReserve(MinecraftServer server,State state,ServerWorld world){
  // Placement is handled by the separately verified map copy. Runtime never erases
  // a same-type player block at an old test position or silently claims ownership.
  if(!world.isChunkLoaded(RESERVE))return;
  DeviceEntity reserve=device(world,RESERVE);
  if(reserve!=null&&reserve.kind()==3&&GridManager.lakeReserveBound(server)&&!state.reserveInstalled){
   state.reserveInstalled=true;save(server,state);
  }
 }
 private static void conflict(MinecraftServer server,State state,String message){
  if(message.equals(state.conflict))return;
  state.conflict=message;save(server,state);System.err.println("[Whiteout Lake] "+message);
 }
 private static void ageHouse(MinecraftServer server,State state,ServerWorld world){
  if(state.decayApplied)return;
  List<BlockPos> rotten=List.of(
   new BlockPos(8413,71,8385),new BlockPos(8409,71,8385),new BlockPos(8412,71,8390),
   new BlockPos(8410,71,8391),new BlockPos(8415,71,8388),new BlockPos(8405,72,8384),
   new BlockPos(8417,72,8387),new BlockPos(8417,72,8390),new BlockPos(8408,72,8393),new BlockPos(8410,72,8393));
  for(BlockPos pos:rotten)if(!world.isChunkLoaded(pos))return;
  for(BlockPos pos:SCENE_COBWEBS)if(!world.isChunkLoaded(pos))return;
  if(!state.decayPrepared){
   for(BlockPos pos:rotten)if(world.getBlockState(pos).isOf(Blocks.SPRUCE_PLANKS)&&world.getBlockEntity(pos)==null)
    state.journal.add(world,pos,PowerDevices.ROTTEN_SPRUCE_PLANKS.getDefaultState(),"decay");
   for(BlockPos pos:SCENE_COBWEBS)if(world.getBlockState(pos).isAir()&&world.getBlockEntity(pos)==null)
    state.journal.add(world,pos,Blocks.COBWEB.getDefaultState(),"decay");
   state.decayPrepared=true;save(server,state); // write-ahead, once rather than every retry
  }
  if(!state.journal.apply(world,"decay")){conflict(server,state,"Decoration changed; preserving player blocks");return;}
  // Three durable transaction boundaries per playthrough (decay, glass, explicit
  // reset), never a tick loop. Completed edits must not be replayed over later builds.
  world.getChunkManager().save(true);
  state.decayApplied=true;save(server,state);
 }
 private static boolean glass(BlockState block){
  String id=net.minecraft.registry.Registries.BLOCK.getId(block.getBlock()).toString();
  return id.equals("minecraft:glass")||id.equals("minecraft:glass_pane")||
   (id.startsWith("minecraft:")&&(id.endsWith("_stained_glass")||id.endsWith("_stained_glass_pane")))||
   id.equals("whiteout:rime_glass")||id.equals("whiteout:rime_glass_pane");
 }
 private static void playFinalSound(MinecraftServer server,State state,ServerWorld world){
  for(BlockPos pos:WINDOWS)if(!world.isChunkLoaded(pos))return;
  if(state.finalPhase==0){
   for(BlockPos pos:WINDOWS)if(!glass(world.getBlockState(pos))||world.getBlockEntity(pos)!=null){
    conflict(server,state,"Window preflight failed at "+pos.toShortString()+": "+world.getBlockState(pos));return;
   }
   for(BlockPos pos:WINDOWS)state.journal.add(world,pos,Blocks.AIR.getDefaultState(),"glass");
   state.finalPhase=1;save(server,state);
  }
  if(state.finalPhase==1){
   if(!state.journal.apply(world,"glass")){conflict(server,state,"Window replaced after snapshot; finale paused");return;}
   world.getChunkManager().save(true);
   state.finalPhase=2;state.finalSoundAt=world.getTime()+35;save(server,state);
   // Two powerful, spatially accurate breaks at the upper windows.
   world.playSound(null,SOUND_ORIGIN,SoundEvents.BLOCK_GLASS_BREAK,SoundCategory.BLOCKS,8f,.80f);
   world.playSound(null,SOUND_ORIGIN.up(),SoundEvents.BLOCK_GLASS_BREAK,SoundCategory.BLOCKS,7f,1.13f);
   for(var change:state.journal.changes)if(change.group.equals("glass")){
    BlockPos pos=change.pos();
    world.spawnParticles(new net.minecraft.particle.BlockStateParticleEffect(net.minecraft.particle.ParticleTypes.BLOCK,change.before.state()),
     pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,35,.35,.45,.25,.12);
   }
   return;
  }
  if(state.finalPhase==2&&world.getTime()>=state.finalSoundAt){
   state.finalPhase=3;next(server,state,11);
   speak(server,LakeDialogueLines.GLASS_FINALE);clear(server);
   if(firstCycle(state)!=null)goal(server,cycleGoal(state));
  }
 }
 private static CycleEditor.Settings firstCycle(State state){
  return state.cycles.get(1L);
 }
 static CycleEditor.Settings journalSettings(ServerWorld world){
  State state=scene(world);
  return state==null||state.loadError!=null?null:firstCycle(state);
 }
 static String cycleStatus(ServerWorld world,int cycle){
  if(cycle!=1)return "Цикл "+cycle+" · без сюжета.";
  State state=scene(world);
  if(state==null||state.loadError!=null)return "Сцена у речки недоступна в этом мире.";
  var current=firstCycle(state);
  String points=current==null?"Точки ещё не заданы.":"Старт: "+BlockPos.fromLong(current.start()).toShortString()+" · Термос: "+BlockPos.fromLong(current.thermos()).toShortString();
  return "Цикл 1 · Рыбак. "+points+"\n/whiteout cycle 1 set <X Y Z старта> <X Y Z термоса>";
 }
 private static void removeProp(ServerWorld world,CycleEditor.Settings setting){
  if(setting==null||setting.cycle()!=1)return;
  var pos=BlockPos.fromLong(setting.thermos());
  if(world.getBlockState(pos).isOf(PowerDevices.THERMOS))world.removeBlock(pos,false);
 }
 static String configureCycle(ServerWorld world,BlockPos start,BlockPos prop){
  State state=scene(world);
  if(state==null||recoveryPending(world.getServer()))return "Сцена недоступна.";
  for(var pos:List.of(start,prop))
   if(world.isOutOfHeightLimit(pos)||!world.getWorldBorder().contains(pos))return "Точка за границей мира.";
  var previous=firstCycle(state);
  var at=world.getBlockState(prop);
  if(!at.isAir()&&!(previous!=null&&previous.thermos()==prop.asLong()&&at.isOf(PowerDevices.THERMOS)))
   return "Место для термоса занято. Укажи свободный блок над столом.";
  var values=new CycleEditor.Settings(1,start.asLong(),prop.asLong());
  if(previous!=null&&previous.thermos()!=values.thermos())removeProp(world,previous);
  state.cycles.put(1L,values);save(world.getServer(),state);
  placeProp(world,state,values);
  return null;
 }
 private static void placeProp(ServerWorld world,State state,CycleEditor.Settings values){
  if(values.cycle()!=1||state.stage!=0||state.thermosTaken)return;
  var pos=BlockPos.fromLong(values.thermos());
  if(world.isChunkLoaded(pos)&&world.getBlockState(pos).isAir())world.setBlockState(pos,PowerDevices.THERMOS.getDefaultState());
 }
 static boolean interactionTarget(ServerPlayerEntity p){
  State s=scene(p.getWorld());
  if(s==null||s.equipPending)return false;
  return switch(LakeStoryPolicy.target(s.stage,s.introStarted,s.thermosTaken,s.reserveKey,s.reserveUnlocked,s.tracksFound)){
   case THERMOS,HOME_GEN,PANEL,KEY,LOCK,RESERVE -> true;
   case DOOR -> s.stage!=0;
   default -> false;
  };
 }
 static BlockPos destination(ServerPlayerEntity p,BlockPos exit){
  State s=scene(p.getWorld());
  if(s==null||firstCycle(s)==null)return null;
  if(s.stage==0&&s.equipPending)return BlockPos.fromLong(firstCycle(s).thermos());
  if(s.stage==3&&!s.homeFueled){
   var pos=new BlockPos(8402,71,8388);
   var shelf=device(p.getServerWorld(),pos);
   if(shelf!=null&&shelf.kind()==2&&shelf.stacks.stream().anyMatch(stack->stack.isOf(PowerDevices.FUEL)))return pos;
  }
  return switch(LakeStoryPolicy.target(s.stage,s.introStarted,s.thermosTaken,s.reserveKey,s.reserveUnlocked,s.tracksFound)){
   case START -> BlockPos.fromLong(firstCycle(s).start());
   case THERMOS -> BlockPos.fromLong(firstCycle(s).thermos());
   case DOOR -> DOOR;
   case HOME_GEN -> HOME_GEN;
   case PANEL -> HOME_PANEL;
   case BRICK -> new BlockPos(8356,72,8435);
   case KEY -> KEY_BARREL;
   case LOCK -> LOCK;
   case RESERVE -> RESERVE;
   case WINDOW -> SOUND_ORIGIN;
   case EXIT -> exit;
   case WAIT -> null;
  };
 }
 static String objective(ServerPlayerEntity p){State s=scene(p.getWorld());return s==null?"":cycleGoal(s);}
 private static final String FUEL_GOAL="Возьми канистру пустой рукой с верхней полки у входа. Заправь генератор.";
 private static String cycleGoal(State state){
  if(firstCycle(state)==null)return "";
  if(state.stage==0&&state.equipPending)return "H · Надень очки и налобный фонарь";
  if(state.stage==0)return state.thermosTaken?"Вернуть термос рыбаку (через мост)":state.introStarted?"Забрать термос с комода между окнами":"Осмотреть свой дом";
  if(state.stage==1)return "Проверь входную дверь дома рыбака";
  if(state.stage==3)return state.homeFueled?"Запусти генератор у дома рыбака":FUEL_GOAL;
  if(state.stage==4)return "Проверь щиток в доме рыбака";
  if(state.stage==5||state.stage==6)return "Пройди к кирпичному цеху на лесопилке";
  if(state.stage==8)return state.reserveUnlocked?"Запусти резервный генератор в цехе":state.reserveKey?"Открой генераторную на лесопилке":"Найди ключ на бочке у цеха";
  if(state.stage==11&&!state.forestExited)return state.tracksFound?"Иди по следам за лесопилку":"Поднимись к разбитому окну наверху";
  return activeGoal(state.stage);
 }
 private static boolean upstairs(ServerPlayerEntity p){
  return !p.isSpectator()&&p.isAlive()&&p.getX()>8408&&p.getX()<8413&&p.getZ()>8383&&p.getZ()<8386.5&&p.getY()>=77&&p.getY()<81&&p.getRotationVec(1).z<-.42&&p.getPitch()>8;
 }
 public static boolean recoveryPending(MinecraftServer server){
  var state=STATES.get(server);return state!=null&&(state.resetPending||state.replayIntent!=null||state.loadError!=null);
 }
 static boolean trailVisible(ServerPlayerEntity p){
  State s=scene(p.getWorld());
  return s!=null&&s.stage==11&&s.finalPhase==3&&s.tracksFound&&!s.forestExited;
 }
 static boolean canExitLake(ServerPlayerEntity p){
  State state=scene(p.getWorld());
  return state!=null&&!recoveryPending(p.getServer())&&state.thermosTaken&&state.stage==11&&state.tracksFound;
 }
 public static void crossedForestExit(ServerPlayerEntity p){
  State state=scene(p.getWorld());
  if(state==null||!canExitLake(p)||firstCycle(state)==null)return;
  // Both arrivals must reach SignalStory, including after loading a partially crossed DUO save.
  if(!SignalStory.finishLake(p)||state.forestExited)return;
  state.forestExited=true;save(p.getServer(),state);goal(p.getServer(),"");clear(p.getServer());
 }
 private static boolean participant(ServerPlayerEntity p){
  return p.isAlive()&&!p.isSpectator()&&DuoTestMode.active(p)==null&&SignalStory.storyActive(p);
 }
 private static void tick(MinecraftServer server,State state){
  if(!state.enabled||state.loadError!=null)return;
  ServerWorld world=server.getWorld(OVERWORLD);
  if(world==null)return;
  if(state.replayIntent!=null){resumeReplay(server,state,world);return;}
  if(state.resetPending){
   if(!SignalStory.available(server)&&Files.isRegularFile(server.getSavePath(WorldSavePath.ROOT).resolve("whiteout-signal-sites.json")))return;
   loadResetChunks(state,world);finishReset(server,state,world);return;
  }
  var players=world.getPlayers().stream().filter(LakeStory::participant).toList();
  if(players.isEmpty()){
   if(state.stage==10&&state.pausedSoundDelay==null){
    state.pausedSoundDelay=Math.max(0,state.finalSoundAt-world.getTime());save(server,state);
   }
   return;
  }
  if(state.pausedSoundDelay!=null){
   state.finalSoundAt=world.getTime()+state.pausedSoundDelay;state.pausedSoundDelay=null;save(server,state);
  }
  if(state.recovering){
   for(var change:state.journal.changes)if(!world.isChunkLoaded(change.pos()))return;
   if((!state.decayApplied&&!state.journal.apply(world,"decay"))||(state.finalPhase==1&&!state.journal.apply(world,"glass")))
    conflict(server,state,"Journal recovery conflict: preserving changed blocks");
   state.recovering=false;
  }
  var cycle=firstCycle(state);
  if(cycle!=null&&state.stage==0){
   placeProp(world,state,cycle);
   if(state.resendProp>0&&!state.thermosTaken){
    var at=BlockPos.fromLong(cycle.thermos());
    if(world.isChunkLoaded(at)&&world.getBlockState(at).isOf(PowerDevices.THERMOS)){
     if(state.resendProp==8||state.resendProp==5||state.resendProp==1)
      for(var p:players)if(close(p,at,32))p.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket(world,at));
     state.resendProp--;
    }
   }
   if(!state.introStarted){
    if(players.stream().noneMatch(p->close(p,BlockPos.fromLong(cycle.start()),3)))return;
    state.introStarted=true;save(server,state);goal(server,cycleGoal(state));
   }
  }
  if(cycle!=null&&state.stage==11&&!state.forestExited){
   if(!state.tracksFound&&players.stream().anyMatch(LakeStory::upstairs)){
    state.tracksFound=true;save(server,state);speak(server,LakeDialogueLines.TRACKS);goal(server,cycleGoal(state));
   }

  }
  prepareLocal(server,state,world);
  installReserve(server,state,world);
  if(state.stage>=9)ageHouse(server,state,world);
  if(cycle!=null&&state.stage==0&&!state.thermosTaken)return;
  if(state.stage==0&&state.equipPending){
   var gear=dev.whiteout.Store.get(server).data;
   if(players.isEmpty())return;
   var player=players.getFirst();
   String id=player.getUuidAsString();
   boolean glasses=gear.goggles.contains(id),lamp=gear.accessories.contains(id);
   if(!glasses||!lamp){
    if(server.getTicks()%40==0)player.sendMessage(Text.literal("H · Надень "+(glasses?"налобный фонарь":lamp?"очки":"очки и налобный фонарь")),true);
    return;
   }
   state.equipPending=false;save(server,state);goal(server,cycleGoal(state));
   player.sendMessage(Text.literal("Теперь через мост к дому рыбака. Фонарь включается на V."),true);
  }
  if(state.stage==10){
   if(world.getTime()>=state.finalSoundAt&&state.decayApplied&&players.stream().anyMatch(p->
     p.getX()>8407&&p.getX()<8417&&p.getZ()>8383&&p.getZ()<8393&&p.getY()>71)){
    playFinalSound(server,state,world);
   }
   return;
  }
  for(ServerPlayerEntity player:players){
   if(state.stage==0){
    String id=player.getUuidAsString();boolean inside=inStart(player)||(state.thermosTaken&&close(player,DOOR,5));
    if(state.rearmAfterExit&&!state.waitingExit.contains(id)&&inside){state.waitingExit.add(id);save(server,state);}
    if(!inside){
     state.inside.remove(id);
     if(state.waitingExit.remove(id)){state.rearmAfterExit=false;save(server,state);}
     continue;
    }
    boolean entered=state.inside.add(id);
    if(entered&&!state.waitingExit.contains(id)){
     next(server,state,1);if(cycle!=null)removeProp(world,cycle);
     speak(server,LakeDialogueLines.ARRIVAL);return;
    }
   }
   if(state.stage==1&&at(player,DOOR)&&lookingAt(player,DOOR,true)){
    // ElectricDoors or another mod can consume a locked-door use packet.
    // Proximity is the reliable trigger: an impossible successful opening
    // is never required to continue the chapter.
    enterLockedDoor(server,state);return;
   }
   if(state.stage==2&&close(player,HOME_GEN,4)){
    next(server,state,3);speak(server,LakeDialogueLines.FOUND_GENERATOR);
    goal(server,state.homeFueled?cycleGoal(state):FUEL_GOAL);
    return;
   }
   if(LakeStoryPolicy.afterPanel(state.stage,state.homeAttempted)==5&&at(player,HOME_PANEL)&&lookingAt(player,HOME_PANEL,false)){
    used(player,world,HOME_PANEL);return;
   }
   if(state.stage==5&&close(player,MILL_ENTRY,4)){
    next(server,state,6);
    world.playSound(null,new BlockPos(8378,73,8420),PowerDevices.OLD_CREAK,SoundCategory.BLOCKS,.8f,.83f);
    speak(server,LakeDialogueLines.SAWMILL_ARRIVAL);goal(server,cycleGoal(state));return;
   }
   if(visitBrick(player,state))return;
   if(!SignalStory.soloReady(server)&&state.stage==8&&!state.reserveKey&&close(player,KEY_BARREL,4)&&server.getTicks()%20==0)
    world.spawnParticles(net.minecraft.particle.ParticleTypes.WAX_ON,8357.5,73.15,8432.5,3,.14,.05,.14,.01);
   if(state.stage==8&&state.reserveUnlocked){
    DeviceEntity gen=device(world,RESERVE);
    if(gen!=null&&gen.active()&&GridManager.lakeReserveBound(server)&&GridManager.networkPowered(server,"circuit_3")){
     next(server,state,9);ageHouse(server,state,world);
     speak(server,LakeDialogueLines.RESERVE_STARTED);goal(server,"Вернуться к дому");return;
    }
   }
   if(state.stage==9&&close(player,DOOR,4)&&player.getBlockPos().getZ()>DOOR.getZ()){
    // Only progress after the player is inside the cabin, not from a nearby yard.
    if(player.getX()>8407&&player.getX()<8417&&player.getZ()>8383&&player.getZ()<8393&&player.getY()>71&&player.getY()<76){
     state.finalSoundAt=world.getTime()+150;next(server,state,10);
     speak(server,LakeDialogueLines.DECAYED_HOUSE);
     clear(server);return;
    }
   }
  }
 }
 private static boolean visitBrick(ServerPlayerEntity p,State state){
  if(!LakeStoryPolicy.canVisitBrick(state.stage)||!LakeStoryPolicy.inBrickRoom(p.getX(),p.getY(),p.getZ()))return false;
  MinecraftServer server=p.getServer();
  if(state.stage==5)next(server,state,6);
  next(server,state,8);
  speak(server,LakeDialogueLines.BRICK_ROOM);goal(server,cycleGoal(state));
  return true;
 }
 private static void openReserve(ServerWorld world,boolean open){
  for(BlockPos at:List.of(LOCK,LOCK.up(),LOCK.south(),LOCK.south().up())){
   BlockState st=world.getBlockState(at);
   if(st.isOf(Blocks.IRON_DOOR)&&st.get(Properties.OPEN)!=open)
    world.setBlockState(at,st.with(Properties.OPEN,open),Block.NOTIFY_ALL);
  }
 }
 private static boolean reserveUse(ServerPlayerEntity p,ServerWorld world,BlockPos pos){
  State s=scene(world);
  if(s==null||!participant(p)||recoveryPending(world.getServer())||!p.canInteractWithBlockAt(pos,0))return false;
  if(pos.equals(KEY_BARREL)&&world.getBlockState(pos).isOf(Blocks.BARREL)){
   visitBrick(p,s);
   if(!LakeStoryPolicy.inBrickRoom(p.getX(),p.getY(),p.getZ()))return false;
   if(s.reserveKey&&!s.forestExited&&!p.isSneaking()){
    return SignalStory.keyNote(p);
   }
   if(s.stage!=8||s.reserveKey)return false;
   SignalStory.keyNote(p);
   s.reserveKey=true;save(world.getServer(),s);
   p.sendMessage(Text.literal("Взято · Ключ от генераторной"),true);
   world.playSound(null,pos,SoundEvents.ENTITY_ITEM_PICKUP,SoundCategory.PLAYERS,.7f,.85f);
   goal(world.getServer(),cycleGoal(s));return true;
  }
  // A pre-update save can still have the open deck. Use the key directly on the unit there.
  boolean doorPart=pos.equals(LOCK)||pos.equals(LOCK.up())||pos.equals(LOCK.south())||pos.equals(LOCK.south().up());
  if(!doorPart&&!pos.equals(RESERVE))return false;
  boolean hasDoor=world.getBlockState(LOCK).isOf(Blocks.IRON_DOOR);
  if(!hasDoor){
   if(!pos.equals(RESERVE)||s.stage!=8||!s.reserveKey||s.reserveUnlocked)return false;
  }else if(!doorPart)return false;
  if(s.stage<9&&!s.reserveUnlocked){
   if(s.stage!=8||!s.reserveKey){
    p.sendMessage(Text.literal("Заперто. Ключ хранится в кирпичном здании у лесопилки."),true);return true;
   }
   s.reserveUnlocked=true;save(world.getServer(),s);goal(world.getServer(),cycleGoal(s));
  }
  if(!hasDoor)return true;
  openReserve(world,true);
  world.playSound(null,LOCK,SoundEvents.BLOCK_IRON_DOOR_OPEN,SoundCategory.BLOCKS,.7f,1f);
  return true;
 }
 private static void enterLockedDoor(MinecraftServer server,State state){
  if(state.stage!=1)return;
  next(server,state,2);
  speak(server,LakeDialogueLines.LOCKED_DOOR);
  goal(server,"Найти генератор");
 }
 private static boolean lookingAt(ServerPlayerEntity player,BlockPos pos,boolean door){
  var hit=player.raycast(3,0,false);
  return hit instanceof net.minecraft.util.hit.BlockHitResult block&&
   (block.getBlockPos().equals(pos)||(door&&block.getBlockPos().equals(pos.up())));
 }
 private static void supplyGear(ServerPlayerEntity player){
  var gear=dev.whiteout.Store.get(player.getServer()).data;
  String id=player.getUuidAsString();
  for(var item:java.util.List.of(dev.whiteout.Whiteout.GOGGLES,dev.whiteout.Whiteout.HEADLAMP)){
   if((item==dev.whiteout.Whiteout.GOGGLES?gear.goggles:gear.accessories).contains(id))continue;
   var stack=new net.minecraft.item.ItemStack(item);
   if(player.getInventory().contains(stack))continue;
   if(!player.getServerWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class,player.getBoundingBox().expand(5),e->e.getStack().isOf(item)).isEmpty())continue;
   if(!player.getInventory().insertStack(stack))player.dropItem(stack,false);
  }
 }
 private static void used(ServerPlayerEntity player,ServerWorld world,BlockPos pos){
  MinecraftServer server=player.getServer();State state=STATES.get(server);
  if(state==null||!state.enabled||recoveryPending(server)||!participant(player)||!world.getRegistryKey().equals(OVERWORLD))return;
  var cycle=firstCycle(state);
  if(cycle!=null&&state.stage==0&&state.introStarted){
   var at=BlockPos.fromLong(cycle.thermos());
   if(state.equipPending&&pos.equals(at.down())&&player.canInteractWithBlockAt(pos,0)){
    supplyGear(player);return;
   }
   if(!state.thermosTaken&&(pos.equals(at)||pos.equals(at.down()))&&
      world.getBlockState(at).isOf(PowerDevices.THERMOS)&&player.canInteractWithBlockAt(at,0)){
   if(SignalStory.soloReady(server)){
    state.equipPending=true;supplyGear(player);
    player.sendMessage(Text.literal("Взял очки и налобный фонарь. Нажми H и надень оба предмета перед выходом."),false);
   }
   state.thermosTaken=true;save(server,state);removeProp(world,cycle);
   SignalStory.thermos(player);speak(server,LakeDialogueLines.THERMOS);goal(server,cycleGoal(state));return;
   }
  }
  if(state.stage==1&&sameDoor(pos)&&at(player,DOOR)){
   enterLockedDoor(server,state);return;
  }
  if(LakeStoryPolicy.afterPanel(state.stage,state.homeAttempted)==5&&pos.equals(HOME_PANEL)&&at(player,HOME_PANEL)){
   next(server,state,5);speak(server,LakeDialogueLines.TO_SAWMILL);goal(server,cycleGoal(state));return;
  }
 }
 private static final List<BlockPos> SCENE_COBWEBS=List.of(new BlockPos(8416,75,8384),new BlockPos(8416,75,8391));
 private static void ensureChunk(ServerWorld world,BlockPos pos){world.getChunk(pos.getX()>>4,pos.getZ()>>4);}
 private static void loadResetChunks(State state,ServerWorld world){
  for(BlockPos pos:List.of(HOME_GEN,HOME_PANEL,RESERVE,MILL_GEN))ensureChunk(world,pos);
  for(var change:state.journal.changes)ensureChunk(world,change.pos());
 }
 private static void finishReset(MinecraftServer server,State state,ServerWorld world){
  // Never clear lake progress if the authored signal save is already unavailable.
  if(!SignalStory.available(server)&&Files.isRegularFile(server.getSavePath(WorldSavePath.ROOT).resolve("whiteout-signal-sites.json")))return;
  // The caller loads the bounded set of authored reset chunks.
  for(BlockPos pos:List.of(HOME_GEN,HOME_PANEL,RESERVE,MILL_GEN))if(!world.isChunkLoaded(pos))return;
  for(var change:state.journal.changes)if(!world.isChunkLoaded(change.pos()))return;
  int conflicts=state.journal.restore(world);
  for(BlockPos pos:List.of(RESERVE,HOME_GEN,MILL_GEN)){
   DeviceEntity gen=device(world,pos);if(gen!=null&&gen.kind()==3){gen.emergencyStop();if(pos.equals(HOME_GEN))gen.fuel=0;gen.sync();}
  }
  openReserve(world,false);
  state.reserveKey=false;state.reserveUnlocked=false;state.introStarted=false;state.thermosTaken=false;state.equipPending=false;state.tracksFound=false;state.forestExited=false;
  SignalStory.reset(server);
  if(!SignalStory.available(server)&&Files.isRegularFile(server.getSavePath(WorldSavePath.ROOT).resolve("whiteout-signal-sites.json")))return;
  state.stage=0;state.localPrepared=true;state.millActivated=false;state.millSnapshotValid=false;
  state.decayApplied=false;state.decayPrepared=false;state.finalSoundAt=0;state.finalPhase=0;state.pausedSoundDelay=null;
  state.homeFueled=false;state.homeAttempted=false;state.homePulls=0;
  state.waitingExit.clear();state.inside.clear();state.rearmAfterExit=false;
  for(ServerPlayerEntity p:server.getPlayerManager().getPlayerList())if(inStart(p)){state.waitingExit.add(p.getUuidAsString());state.inside.add(p.getUuidAsString());}
  world.getChunkManager().save(true);
  state.journal.changes.clear();state.resetPending=false;state.recovering=false;
  state.conflict=conflicts==0?"":"Reset preserved "+conflicts+" player replacements";
  save(server,state);GridManager.refresh(server);
  for(ServerPlayerEntity p:server.getPlayerManager().getPlayerList())ServerPlayNetworking.send(p,new LakeStoryPackets.Story(LakeStoryPackets.RESET,""));
 }
 private static int reset(net.minecraft.server.command.ServerCommandSource source){return reset(source,false);}
 private static int replay(net.minecraft.server.command.ServerCommandSource source,boolean toLobby){
  try{
   var p=source.getPlayerOrThrow();
   if(!SignalStory.canReplay(p)){source.sendError(Text.literal("Повторный запуск доступен только после завершения одиночной истории."));return 0;}
   SoloLobbyReturn.Target target=null;
   if(toLobby){
    target=SoloLobbyReturn.read(p.getServer());
    if(!SoloLobbyReturn.configured(p)||!SoloLobbyReturn.safe(p,target)){
     source.sendError(Text.literal("Точка лобби не настроена или занята. Можно начать историю заново."));return 0;
    }
   }
   var server=p.getServer();var state=STATES.get(server);var store=dev.whiteout.Store.get(server);
   if(state==null||!state.enabled||recoveryPending(server)||firstCycle(state)==null||store.error!=null)
    throw new IllegalStateException("Story unavailable");
   var cycle=firstCycle(state);var world=server.getOverworld();
   // Validate the start and prop before recording any reset request.
   replayStart(p,world,cycle);checkReplayProp(world,cycle);
   state.replayIntent=new ReplayIntent(p.getUuid(),Math.addExact((long)store.data.storyResetEpoch,1L),target,false);
   save(server,state);
   resumeReplay(server,state,world);return state.replayIntent==null&&state.loadError==null?1:0;
  }catch(Exception ex){source.sendError(Text.literal("Повторный запуск остановлен. Проверь журнал сервера."));System.err.println("[Whiteout] SOLO replay: "+ex);return 0;}
 }
 private static double replayStart(ServerPlayerEntity p,ServerWorld world,CycleEditor.Settings cycle){
  var start=BlockPos.fromLong(cycle.start());ensureChunk(world,start);
  var floor=world.getBlockState(start).getCollisionShape(world,start);
  double y=start.getY()+(floor.isEmpty()?0:floor.getMax(net.minecraft.util.math.Direction.Axis.Y));
  if(y>=start.getY()+1||world.getBlockState(start.down()).getCollisionShape(world,start.down()).isEmpty()||
    !world.isSpaceEmpty(p,p.getBoundingBox().offset(start.getX()+.5-p.getX(),y-p.getY(),start.getZ()+.5-p.getZ())))
   throw new IllegalStateException("Unsafe first-cycle start");
  return y;
 }
 private static void checkReplayProp(ServerWorld world,CycleEditor.Settings cycle){
  var prop=BlockPos.fromLong(cycle.thermos());ensureChunk(world,prop);
  var at=world.getBlockState(prop);
  if(!at.isAir()&&!at.isOf(PowerDevices.THERMOS))throw new IllegalStateException("Thermos position occupied");
 }
 private static void resumeReplay(MinecraftServer server,State state,ServerWorld world){
  var intent=state.replayIntent;var store=dev.whiteout.Store.get(server);
  var p=server.getPlayerManager().getPlayer(intent.owner());
  if(!ReplayRecoveryPolicy.mayResume(p!=null,server.getPlayerManager().getPlayerList().size()==1,
     p!=null&&p.isAlive()&&!p.isSpectator()&&p.getServerWorld()==world,store.error==null&&SignalStory.available(server)))return;
  try{
   var cycle=firstCycle(state);if(cycle==null)throw new IllegalStateException("Missing first cycle");
   double landingY=replayStart(p,world,cycle);checkReplayProp(world,cycle);
   var storeStep=ReplayRecoveryPolicy.storeStep(store.data.storyResetEpoch,intent.epoch());
   if(storeStep==ReplayRecoveryPolicy.StoreStep.CONFLICT)throw new IllegalStateException("Replay epoch conflict");
   if(storeStep==ReplayRecoveryPolicy.StoreStep.APPLY){
    var data=store.data;var backup=store.snapshot();
    try{
     data.storyVariables.clear();data.completedEvents.clear();data.storyResetEpoch++;
     if((long)data.storyResetEpoch!=intent.epoch())throw new IllegalStateException("Replay epoch overflow");
     dev.whiteout.power.lobby.LobbyState.stageSoloReplay(store,p.getUuid(),false);
     data.activeObjective="";data.checkpoints.clear();ScopedStory.profiles(data).clear();
     for(var goal:data.objectives.values()){
      goal.status=dev.whiteout.ObjectiveRules.Status.INACTIVE;
      dev.whiteout.ObjectiveRules.initializeVars(data.storyVariables,goal);
     }
     data.objectiveEventSerial++;data.objectiveEventType="RESET";data.objectiveEventId="";data.objectiveEventText="";
     store.save();
    }catch(Exception ex){store.data=backup;throw ex;}
   }
   if(!intent.worldReady()){
    state.resetPending=true;save(server,state);
    SignalStory.resetProps(server,List.of(p));loadResetChunks(state,world);
    finishReset(server,state,world);
    if(state.resetPending||!SignalStory.available(server))throw new IllegalStateException("World reset incomplete");
    ensureChunk(world,new BlockPos(8402,71,8388));
    var shelf=device(world,new BlockPos(8402,71,8388));
    if(shelf!=null&&shelf.kind()==2&&shelf.stacks.stream().noneMatch(stack->stack.isOf(PowerDevices.FUEL))){
     for(int i:new int[]{4,0,1,2,3,5})if(shelf.stacks.get(i).isEmpty()){shelf.stacks.set(i,new net.minecraft.item.ItemStack(PowerDevices.FUEL));shelf.sync();break;}
    }
    var reserve=device(world,RESERVE);if(reserve!=null&&reserve.kind()==3){reserve.fuel=2*ONE_CAN;reserve.sync();}
    dev.whiteout.forest.ForestLoop.clear(server);
    Session02Lifecycle.reset(server);
    placeProp(world,state,cycle);state.resendProp=8;
    server.saveAll(false,true,false);
    intent=new ReplayIntent(intent.owner(),intent.epoch(),intent.target(),true);
    state.replayIntent=intent;save(server,state);
   }
   var target=intent.target();var board=dev.whiteout.power.lobby.LobbyState.get(store);
   boolean alreadyReleased=target!=null&&board!=null&&!board.started()&&board.first()==null&&board.second()==null;
   if(target!=null&&!SoloLobbyReturn.safe(p,target)){
    if(alreadyReleased)throw new IllegalStateException("Released lobby return point is obstructed");
    // Persist the fallback BEFORE moving, so recovery has the same destination.
    target=null;intent=new ReplayIntent(intent.owner(),intent.epoch(),null,true);
    state.replayIntent=intent;save(server,state);
    p.sendMessage(Text.literal("Лобби недоступно. Начинаем с первого цикла."),false);
   }
   var start=BlockPos.fromLong(cycle.start());
   // A confirmed SOLO replay must not inherit starvation, cold or an old rest timer.
   ForestEffort.resetForReplay(p);
   if(target==null)p.teleport(world,start.getX()+.5,landingY,start.getZ()+.5,10,5);
   else p.teleport(world,target.x(),target.y(),target.z(),target.yaw(),target.pitch());
   p.fallDistance=0;
   double dx=p.getX()-(target==null?start.getX()+.5:target.x());
   double dy=p.getY()-(target==null?landingY:target.y());
   double dz=p.getZ()-(target==null?start.getZ()+.5:target.z());
   boolean landed=p.getServerWorld()==world&&dx*dx+dy*dy+dz*dz<1;
   if(!ReplayRecoveryPolicy.mayRelease(intent.worldReady(),landed,target==null||SoloLobbyReturn.safe(p,target)))
    throw new IllegalStateException("Replay teleport not completed");
   server.saveAll(false,true,false);
   if(target!=null&&!alreadyReleased){
    var backup=store.snapshot();
    try{dev.whiteout.power.lobby.LobbyState.stageSoloReplay(store,p.getUuid(),true);store.save();}
    catch(Exception ex){store.data=backup;throw ex;}
   }
   state.replayIntent=null;save(server,state);
   dev.whiteout.net.WhiteoutNetwork.syncAll(server);
   ServerPlayNetworking.send(p,new LakeStoryPackets.Story(LakeStoryPackets.RESET,""));
   p.sendMessage(Text.literal(target==null?"Сюжет сброшен до первого цикла.":"Возврат в лобби."),false);
  }catch(Exception ex){
   // Leave the last durable intent intact. Restart retries the interrupted phase.
   state.loadError=ex.toString();System.err.println("[Whiteout] SOLO reset paused: "+ex);
   p.sendMessage(Text.literal("Сброс приостановлен. Проверь журнал сервера и перезапусти мир для восстановления."),false);
  }
 }
 private static int reset(net.minecraft.server.command.ServerCommandSource source,boolean full){
  MinecraftServer server=source.getServer();State state=STATES.get(server);
  if(state!=null&&state.replayIntent!=null){source.sendError(Text.literal("Сначала завершите ожидающий SOLO-сброс перезапуском мира."));return 0;}
  if(state!=null&&state.loadError!=null&&state.enabled){
   var retry=load(server);
   if(retry!=null&&retry.enabled&&retry.loadError==null){state=retry;STATES.put(server,state);}
  }
  if(state==null||state.loadError!=null||!state.enabled||state.replayIntent!=null){source.sendError(Text.literal("Сцена недоступна или ожидает восстановления SOLO-сброса"));return 0;}
  ServerWorld world=server.getWorld(OVERWORLD);if(world==null)return 0;
  var cycle=firstCycle(state);
  if(full&&(cycle==null||!SignalStory.available(server))){
   source.sendError(Text.literal("Полный сброс недоступен. Проверь точки старта и файл сюжетного прогресса."));return 0;
  }
  double landingY=0;
  var group=full?SignalStory.participants(server):List.<ServerPlayerEntity>of();
  if(full){
   var store=dev.whiteout.Store.get(server);
   if(store.error!=null){source.sendError(Text.literal("Ошибка хранилища Whiteout. Сброс отменён."));return 0;}
   var start=BlockPos.fromLong(cycle.start());ensureChunk(world,start);
   var prop=BlockPos.fromLong(cycle.thermos());ensureChunk(world,prop);
   var at=world.getBlockState(prop);
   if(!at.isAir()&&!at.isOf(PowerDevices.THERMOS)){source.sendError(Text.literal("Место термоса занято. Сброс отменён."));return 0;}
   var floor=world.getBlockState(start).getCollisionShape(world,start);
   landingY=start.getY()+(floor.isEmpty()?0:floor.getMax(net.minecraft.util.math.Direction.Axis.Y));
   if(landingY>=start.getY()+1||world.getBlockState(start.down()).getCollisionShape(world,start.down()).isEmpty()){
    source.sendError(Text.literal("Проверь пол в точке старта. Сброс отменён."));return 0;
   }
   for(var p:group)if(!world.isSpaceEmpty(p,p.getBoundingBox().offset(start.getX()+.5-p.getX(),landingY-p.getY(),start.getZ()+.5-p.getZ()))){
    source.sendError(Text.literal("Точка старта занята. Сброс отменён."));return 0;
   }
   var data=store.data;
   var backup=store.snapshot();
   try{
    data.storyVariables.clear();data.completedEvents.clear();data.storyResetEpoch++;
    var lobby=dev.whiteout.power.lobby.LobbyState.get(store);
    if(lobby!=null&&lobby.started())data.completedEvents.add(dev.whiteout.power.lobby.LobbyState.STARTED);
    data.activeObjective="";data.checkpoints.clear();ScopedStory.profiles(data).clear();
    for(var goal:data.objectives.values()){
     goal.status=dev.whiteout.ObjectiveRules.Status.INACTIVE;
     dev.whiteout.ObjectiveRules.initializeVars(data.storyVariables,goal);
    }
    data.objectiveEventSerial++;data.objectiveEventType="RESET";data.objectiveEventId="";data.objectiveEventText="";
    store.save();
   }catch(Exception e){store.data=backup;source.sendError(Text.literal("Не удалось сохранить сброс: "+e.getMessage()));return 0;}
   SignalStory.resetProps(server,group);
   Session02Lifecycle.reset(server);
  }
  state.resetPending=true;save(server,state);
  for(BlockPos pos:List.of(HOME_GEN,HOME_PANEL,RESERVE,MILL_GEN))ensureChunk(world,pos);
  for(var change:state.journal.changes)ensureChunk(world,change.pos());
  finishReset(server,state,world);
  if(state.resetPending||!SignalStory.available(server)&&full){source.sendError(Text.literal("Сброс не завершён. Проверь журнал сервера."));return 0;}
  final String resetConflict=state.conflict;
  if(full){
   ensureChunk(world,new BlockPos(8402,71,8388));
   var shelf=device(world,new BlockPos(8402,71,8388));
   if(shelf!=null&&shelf.kind()==2&&shelf.stacks.stream().noneMatch(stack->stack.isOf(PowerDevices.FUEL))){
    for(int i:new int[]{4,0,1,2,3,5})if(shelf.stacks.get(i).isEmpty()){shelf.stacks.set(i,new net.minecraft.item.ItemStack(PowerDevices.FUEL));shelf.sync();break;}
   }
   var reserve=device(world,RESERVE);if(reserve!=null&&reserve.kind()==3){reserve.fuel=2*ONE_CAN;reserve.sync();}
   dev.whiteout.forest.ForestLoop.clear(server);
   ensureChunk(world,BlockPos.fromLong(cycle.thermos()));
   placeProp(world,state,cycle);
   state.resendProp=8;
   var start=BlockPos.fromLong(cycle.start());
   for(var p:group){p.teleport(world,start.getX()+.5,landingY,start.getZ()+.5,10,5);p.fallDistance=0;}
   server.saveAll(false,true,false);
   dev.whiteout.net.WhiteoutNetwork.syncAll(server);
   source.sendFeedback(()->Text.literal("[Whiteout] Сюжет сброшен до первого цикла. "+resetConflict),true);return 1;
  }
  source.sendFeedback(()->Text.literal("[Whiteout] Сцена сброшена. Выйди из зоны 8381 72 8366 ±3 и войди снова. "+resetConflict),false);return 1;
 }
 private static String status(MinecraftServer server,State state){
  if(state==null)return "не установлена";
  ServerWorld world=server.getWorld(OVERWORLD);
  DeviceEntity home=world==null?null:device(world,HOME_GEN),reserve=world==null?null:device(world,RESERVE);
  return "stage="+state.stage+", waitingExit="+state.waitingExit+", resetPending="+state.resetPending+", replayIntent="+(state.replayIntent!=null)+
   ", fueled="+state.homeFueled+", homeFuel="+(home==null?"unloaded":home.fuel)+", pulls="+state.homePulls+
   ", attempted="+state.homeAttempted+", reserveActive="+(reserve==null?"unloaded":reserve.active())+
   ", finalPhase="+state.finalPhase+", finalLine="+(state.finalPhase==3)+", windows="+
   WINDOWS.stream().map(pos->world==null||!world.isChunkLoaded(pos)?"unloaded":world.getBlockState(pos).toString()).toList()+
   ", key="+state.reserveKey+", unlocked="+state.reserveUnlocked+", objective="+cycleGoal(state)+", conflict="+state.conflict+", error="+state.loadError;
 }
 static void pauseTimer(MinecraftServer server){
  State state=STATES.get(server);
  if(state!=null&&state.enabled&&state.stage==10&&state.pausedSoundDelay==null)
   state.pausedSoundDelay=Math.max(0,state.finalSoundAt-server.getOverworld().getTime());
 }
 static void refreshGoal(MinecraftServer server){
  State state=STATES.get(server);
  if(state==null||!state.enabled||recoveryPending(server))return;
  String current=cycleGoal(state);
  if(current.isEmpty())current=activeGoal(state.stage);
  if(!current.isEmpty())goal(server,current);
 }
 public static void register(){
  StoryPause.register();
  CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->
   dispatcher.register(literal("whiteout")
    .then(literal("solo-replay").then(literal("confirm").executes(c->replay(c.getSource(),false))))
    .then(literal("solo-lobby").then(literal("return").then(literal("confirm").executes(c->replay(c.getSource(),true))))
     .then(literal("set").requires(c->c.hasPermissionLevel(2)).executes(c->{
      try{SoloLobbyReturn.configure(c.getSource().getPlayerOrThrow());
       c.getSource().sendFeedback(()->Text.literal("Точка возврата в лобби сохранена."),false);return 1;
      }catch(Exception ex){c.getSource().sendError(Text.literal("Не удалось сохранить безопасную точку лобби: "+ex.getMessage()));return 0;}
     })))
    .then(literal("restart").requires(source->source.hasPermissionLevel(2))
     .executes(context->{context.getSource().sendFeedback(()->Text.literal("Сбросить сюжет, улики, цели и контрольные точки для всех игроков мира? Подтверди командой /whiteout restart confirm"),false);return 1;})
     .then(literal("confirm").executes(context->reset(context.getSource(),true))))
    .then(literal("lake").requires(source->source.hasPermissionLevel(2))
     .then(literal("reset").executes(context->reset(context.getSource())))
     .then(literal("status").executes(context->{
      State state=STATES.get(context.getSource().getServer());
      context.getSource().sendFeedback(()->Text.literal("[Whiteout Lake] "+status(context.getSource().getServer(),state)),false);
      return 1;
     })))));
  LakeStoryPackets.register();SignalStory.register();
  ServerLifecycleEvents.SERVER_STARTED.register(server->{State state=load(server);if(state!=null)STATES.put(server,state);Session02Lifecycle.onServerStarted(server);});
  ServerLifecycleEvents.SERVER_STOPPING.register(server->{Session02Lifecycle.unload(server);State state=STATES.remove(server);if(state!=null)save(server,state);});
  ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->{
  if(StoryPause.active(server))return;
   State state=STATES.get(server);
   if(state!=null&&state.enabled&&!recoveryPending(server)&&SignalStory.storyActive(handler.getPlayer())){
    state.resendProp=8;
    String current=cycleGoal(state);
    if(current.isEmpty())current=activeGoal(state.stage);
    if(!current.isEmpty()&&!SignalStory.finished(handler.getPlayer()))ServerPlayNetworking.send(handler.getPlayer(),new LakeStoryPackets.Story(LakeStoryPackets.OBJECTIVE,current));
   }
  });
  UseBlockCallback.EVENT.register((player,world,hand,hit)->{
  if(StoryPause.active(world.getServer()))return ActionResult.PASS;
   if(world instanceof ServerWorld sw&&player instanceof ServerPlayerEntity sp){
    if(hand==Hand.MAIN_HAND&&reserveUse(sp,sw,hit.getBlockPos()))return ActionResult.SUCCESS;
    if(blocked(world,hit.getBlockPos())){
     sp.sendMessage(Text.literal("Сначала открой генераторную ключом из кирпичного здания."),true);
     return ActionResult.SUCCESS;
    }
   }
   if(!world.isClient&&hand==Hand.MAIN_HAND&&player instanceof ServerPlayerEntity serverPlayer&&world instanceof ServerWorld serverWorld){
    var before=STATES.get(serverPlayer.getServer());
    boolean taken=before!=null&&before.thermosTaken;
    used(serverPlayer,serverWorld,hit.getBlockPos());
    if(before!=null&&!taken&&before.thermosTaken)return ActionResult.SUCCESS;
   }
   return ActionResult.PASS;
  });
  ServerTickEvents.END_SERVER_TICK.register(server->{
   if(StoryPause.active(server)||++globalTicks%5!=0)return;
   if(globalTicks%20==0)try{Session02Lifecycle.tick(server);}catch(RuntimeException ex){System.err.println("[Whiteout Session02] Tick paused safely: "+ex);}
   State state=STATES.get(server);if(state!=null)try{tick(server,state);}catch(RuntimeException ex){
    state.loadError=ex.toString();System.err.println("[Whiteout Lake] Scene paused safely: "+ex);
   }
  });
 }
}
