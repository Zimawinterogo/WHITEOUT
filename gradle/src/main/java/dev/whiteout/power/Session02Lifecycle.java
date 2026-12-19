package dev.whiteout.power;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

/**
 * Coordinates automatic lifecycle (startup load, anchor loading, per-second tick,
 * save, reset, unload) of all Session 02 software subsystems inside {@link LakeStory}.
 *
 * <p>Never invents world coordinates: physical prop anchors are loaded strictly from
 * {@code <world>/whiteout-session02-anchors.properties} when present, or bound by Codex
 * via {@code bindAnchor} / {@code bindAnchors}.
 *
 * <p>Never requires manual commands at the start of a new playthrough: all states load
 * automatically on server start, advance with {@link SignalStory#activeCycle}, save on
 * change/shutdown, and reset automatically on replay or full restart.
 */
public final class Session02Lifecycle {
 private static final String WEATHER_FILE = "whiteout-weather-station.properties";
 private static final String WEATHER_OVERRIDES_FILE = "whiteout-weather-anomalies.txt";
 private static final String ANCHORS_FILE = "whiteout-session02-anchors.properties";
 private static final String DIRECTOR_FILE = "whiteout-horror-director.properties";

 private static final Map<MinecraftServer, WeatherStationPolicy.State> WEATHER_STATES = new WeakHashMap<>();
 private static final Map<MinecraftServer, List<WeatherStationPolicy.AnomalySpec>> WEATHER_SPECS = new WeakHashMap<>();
 private static final Map<MinecraftServer, AudioHorrorDirectorPolicy.State> DIRECTOR_STATES = new WeakHashMap<>();
 private static final Random RANDOM = new Random();

 private Session02Lifecycle() {}

 private static Path worldFile(MinecraftServer server, String name) {
  return server.getSavePath(WorldSavePath.ROOT).resolve(name);
 }

 public static WeatherStationPolicy.State weatherState(MinecraftServer server) {
  if (server == null) return new WeatherStationPolicy.State();
  return WEATHER_STATES.computeIfAbsent(server, Session02Lifecycle::loadWeather);
 }

 public static List<WeatherStationPolicy.AnomalySpec> weatherSpecs(MinecraftServer server) {
  if (server == null) return WeatherStationPolicy.defaultSpecs();
  return WEATHER_SPECS.computeIfAbsent(server, Session02Lifecycle::loadWeatherSpecs);
 }

 public static AudioHorrorDirectorPolicy.State directorState(MinecraftServer server) {
  if (server == null) return new AudioHorrorDirectorPolicy.State();
  return DIRECTOR_STATES.computeIfAbsent(server, Session02Lifecycle::loadDirector);
 }

 private static AudioHorrorDirectorPolicy.State loadDirector(MinecraftServer server) {
  try {
   Path p = worldFile(server, DIRECTOR_FILE);
   if (Files.isRegularFile(p)) return AudioHorrorDirectorPolicy.State.deserialize(Files.readString(p));
  } catch (Exception ex) {
   System.err.println("[Whiteout HorrorDirector] Failed to load state: " + ex);
  }
  return new AudioHorrorDirectorPolicy.State();
 }

 public static void saveDirector(MinecraftServer server) {
  if (server == null) return;
  AudioHorrorDirectorPolicy.State s = DIRECTOR_STATES.get(server);
  if (s == null) return;
  try {
   GridFileIO.writeAtomic(worldFile(server, DIRECTOR_FILE), s.serialize());
  } catch (Exception ex) {
   System.err.println("[Whiteout HorrorDirector] Failed to save state: " + ex);
  }
 }

 private static WeatherStationPolicy.State loadWeather(MinecraftServer server) {
  try {
   Path p = worldFile(server, WEATHER_FILE);
   if (Files.isRegularFile(p)) {
    return WeatherStationPolicy.State.deserialize(Files.readString(p));
   }
  } catch (Exception ex) {
   System.err.println("[Whiteout WeatherStation] Failed to load state: " + ex);
  }
  return new WeatherStationPolicy.State();
 }

 private static List<WeatherStationPolicy.AnomalySpec> loadWeatherSpecs(MinecraftServer server) {
  try {
   Path p = worldFile(server, WEATHER_OVERRIDES_FILE);
   if (Files.isRegularFile(p)) {
    return WeatherStationPolicy.parseOverrides(Files.readString(p));
   }
  } catch (Exception ex) {
   System.err.println("[Whiteout WeatherStation] Failed to load overrides: " + ex);
  }
  return WeatherStationPolicy.defaultSpecs();
 }

 public static void saveWeather(MinecraftServer server) {
  if (server == null) return;
  WeatherStationPolicy.State s = WEATHER_STATES.get(server);
  if (s == null) return;
  try {
   GridFileIO.writeAtomic(worldFile(server, WEATHER_FILE), s.serialize());
  } catch (Exception ex) {
   System.err.println("[Whiteout WeatherStation] Failed to save state: " + ex);
  }
 }

 /** Automatically loads persisted states and optional real anchor positions on server start. */
 public static void onServerStarted(MinecraftServer server) {
  if (server == null) return;
  loadAnchors(server);
  DeadFrequencyRuntime.state(server);
  TransformerNetworkRuntime.state(server);
  DispatchOfficeRuntime.state(server);
  weatherState(server);
  weatherSpecs(server);
  directorState(server);
  CorrespondenceRuntime.onServerStarted(server);
 }

 private static final Map<MinecraftServer,Integer> bound=new WeakHashMap<>();
 static BlockPos station(MinecraftServer s){return stations.get(s);}
 private static final Map<MinecraftServer,BlockPos> stations=new WeakHashMap<>();
 private static void loadAnchors(MinecraftServer server) {
  loadAnchors(server,1);
 }
 private static void loadAnchors(MinecraftServer server,int cycle) {
  Path p = worldFile(server, ANCHORS_FILE);
  if (!Files.isRegularFile(p)) return;
  try {
   BlockPos radio = null, transformer = null, phone = null, mug = null, map = null, board = null;
   for (String raw : Files.readString(p).split("\\r?\\n")) {
    String line = raw.trim();
    if (line.isEmpty() || line.startsWith("#")) continue;
    int eq = line.indexOf('=');
    if (eq <= 0) continue;
    String k = line.substring(0, eq).trim().toLowerCase();
    BlockPos pos = parsePos(line.substring(eq + 1).trim());
    if (pos == null) continue;
    pos=pos.add((cycle-1)%3*384,0,(cycle-1)/3*384);
    switch (k) {
     case "weather" -> stations.put(server,pos);
     case "radio" -> radio = pos;
     case "transformer" -> transformer = pos;
     case "phone" -> phone = pos;
     case "mug" -> mug = pos;
     case "map" -> map = pos;
     case "board" -> board = pos;
     default -> {}
    }
   }
   bound.put(server,cycle);
   if (radio != null) DeadFrequencyRuntime.bindAnchor(server, radio);
   if (transformer != null) TransformerNetworkRuntime.bindAnchor(server, transformer);
   if (phone != null || mug != null || map != null || board != null) {
    DispatchOfficeRuntime.bindAnchors(server, new DispatchOfficeRuntime.Anchors(phone, mug, map, board));
   }
  } catch (Exception ex) {
   System.err.println("[Whiteout Session02] Failed to read anchors file: " + ex);
  }
 }

 private static BlockPos parsePos(String text) {
  String[] parts = text.split(",");
  if (parts.length != 3) return null;
  try {
   return new BlockPos(
    Integer.parseInt(parts[0].trim()),
    Integer.parseInt(parts[1].trim()),
    Integer.parseInt(parts[2].trim())
   );
  } catch (NumberFormatException ex) {
   return null;
  }
 }

 /**
  * Called automatically once per second (every 20 ticks) from {@link LakeStory}.
  * Strictly no-op during {@link StoryPause}, lobby, recovery, or finale.
  */
 public static void tick(MinecraftServer server) {
  if (server == null || StoryPause.active(server) || LakeStory.recoveryPending(server)) return;
  ServerWorld world = server.getOverworld();
  if (world == null) return;
  var players = server.getPlayerManager().getPlayerList();
  if (players.isEmpty()) return;

  int cycle = SignalStory.activeCycle(server);
  boolean inLobby = SignalStory.inLobby(server);
  boolean inFinale = SignalStory.inFinale(server);
  if (cycle < 1 || cycle > 10 || inLobby || inFinale) return;

  if(!SignalStory.soloReady(server))return;

  var player=players.getFirst();
  if(player.getServerWorld()!=world)return;
  if(server.getTicks()%100==0)CorrespondenceRuntime.sendTrackedSideQuest(player);
  CorrespondenceRuntime.tickDiscovery(server,player,cycle);
  if(cycle>=2&&cycle<=9)nearbyLeads(server,player,cycle);
  if(!bound.containsKey(server))return;
  if(bound.get(server)!=cycle)loadAnchors(server,cycle);
  var tower=DeadFrequencyRuntime.anchor(server);
  var office=DispatchOfficeRuntime.anchors(server);
  var station=stations.get(server);
  if(tower!=null&&player.getPos().squaredDistanceTo(tower.toCenterPos())<36){
   boolean powered=GridManager.networkPowered(server,cycle==1?"main":String.format(java.util.Locale.ROOT,"plot_%02d_home",cycle));
   TransformerNetworkRuntime.syncCircuit(server,powered,cycle==6||cycle==9);
   if(cycle>1&&cycle<10)TransformerNetworkRuntime.triggerAnomaly(server,cycle);
   if(cycle>1&&cycle<10)DeadFrequencyRuntime.triggerCycle(server,cycle,powered);
  }
  if(office!=null&&office.phone()!=null&&player.getPos().squaredDistanceTo(office.phone().toCenterPos())<36)
   DispatchOfficeRuntime.triggerCycle(server,cycle);
  if(station!=null&&player.getPos().squaredDistanceTo(station.toCenterPos())<25){
   var spec=weatherState(server).tryTrigger(weatherSpecs(server),cycle,false);
   if(spec.isPresent()){
    saveWeather(server);

    if(cycle!=10)world.playSound(null,station,SoundEvent.of(PowerDevices.id(spec.get().soundId())),SoundCategory.WEATHER,.18f,1f);
   }
  }
 }

 private static void nearbyLeads(MinecraftServer s,ServerPlayerEntity player,int c){
  var here=player.getBlockPos().add(-((c-1)%3)*384,0,-((c-1)/3)*384);
  String lead=here.isWithinDistance(new BlockPos(8238,74,8389),14)?
    (c==2?"На столе у телефона ещё дымится чай.":"На стене диспетчерской карта и список дежурных."):
    here.isWithinDistance(new BlockPos(8238,73,8245),14)?"Под приёмником гудит трансформатор. На нём номер метеостанции.":
    here.isWithinDistance(new BlockPos(8391,72,8247),12)?"На приёмнике метеостанции осталась лента.":"";
  if(!lead.isEmpty() && leads.computeIfAbsent(s,k->new java.util.HashSet<>()).add(lead))
   player.sendMessage(net.minecraft.text.Text.literal(lead),false);
 }
 private static final Map<MinecraftServer,java.util.Set<String>> leads=new WeakHashMap<>();
 static boolean ambient(MinecraftServer server,ServerPlayerEntity player,int cycle){
  return ambient(server,player,cycle,false);
 }

 static boolean ambient(MinecraftServer server,ServerPlayerEntity player,int cycle,boolean inDialogue){
  var world=server.getOverworld();
  boolean noteRecent=CorrespondenceRuntime.noteRecentlyAnswered(server,world.getTime());
  var ctx=new AudioHorrorDirectorPolicy.Context(cycle,false,SignalStory.inLobby(server),ForestEffort.covered(player),
    SignalStory.inFinale(server),world.getTime(),0,inDialogue,noteRecent);
  var event=directorState(server).selectEvent(ctx,RANDOM.nextDouble());
  if(event.isEmpty())return false;
  saveDirector(server);
  float level=AudioHorrorDirectorPolicy.effectiveIntensity(cycle,world.getTime());
  HorrorEventExecutor.execute(server,player,cycle,event.get(),level);
  return true;
 }

 /** Resets all Session 02 & 03 narrative/prop/audio states during replay or full restart. */
 public static void reset(MinecraftServer server) {
  if (server == null) return;
  leads.remove(server);HorrorEventExecutor.cleanup(server);
  DeadFrequencyRuntime.reset(server);
  TransformerNetworkRuntime.reset(server);
  DispatchOfficeRuntime.reset(server);
  weatherState(server).reset();
  saveWeather(server);
  directorState(server).reset();
  saveDirector(server);
  CorrespondenceRuntime.reset(server);
 }

 /** Saves and releases per-server state maps on server shutdown. */
 public static void unload(MinecraftServer server) {
  bound.remove(server);stations.remove(server);
  if (server == null) return;
  leads.remove(server);HorrorEventExecutor.cleanup(server);
  DeadFrequencyRuntime.unload(server);
  TransformerNetworkRuntime.unload(server);
  DispatchOfficeRuntime.unload(server);
  saveWeather(server);
  saveDirector(server);
  CorrespondenceRuntime.unload(server);
  WEATHER_STATES.remove(server);
  WEATHER_SPECS.remove(server);
  DIRECTOR_STATES.remove(server);
 }
}
