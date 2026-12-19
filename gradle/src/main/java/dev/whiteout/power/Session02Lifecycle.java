package dev.whiteout.power;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

/**
 * Coordinates lifecycle (load/save/reset/unload) of all Session 02 software subsystems
 * from a single hook point inside {@link LakeStory}.
 *
 * <p>Does not invent world coordinates or replace existing Story/Lobby/Power engines.
 */
public final class Session02Lifecycle {
 private static final String WEATHER_FILE = "whiteout-weather-station.properties";
 private static final Map<MinecraftServer, WeatherStationPolicy.State> WEATHER_STATES = new WeakHashMap<>();
 private static final Map<MinecraftServer, AudioHorrorDirectorPolicy.State> DIRECTOR_STATES = new WeakHashMap<>();

 private Session02Lifecycle() {}

 private static Path weatherFile(MinecraftServer server) {
  return server.getSavePath(WorldSavePath.ROOT).resolve(WEATHER_FILE);
 }

 public static WeatherStationPolicy.State weatherState(MinecraftServer server) {
  if (server == null) return new WeatherStationPolicy.State();
  return WEATHER_STATES.computeIfAbsent(server, Session02Lifecycle::loadWeather);
 }

 public static AudioHorrorDirectorPolicy.State directorState(MinecraftServer server) {
  if (server == null) return new AudioHorrorDirectorPolicy.State();
  return DIRECTOR_STATES.computeIfAbsent(server, s -> new AudioHorrorDirectorPolicy.State());
 }

 private static WeatherStationPolicy.State loadWeather(MinecraftServer server) {
  try {
   Path p = weatherFile(server);
   if (Files.isRegularFile(p)) {
    return WeatherStationPolicy.State.deserialize(Files.readString(p));
   }
  } catch (Exception ex) {
   System.err.println("[Whiteout WeatherStation] Failed to load state: " + ex);
  }
  return new WeatherStationPolicy.State();
 }

 public static void saveWeather(MinecraftServer server) {
  if (server == null) return;
  WeatherStationPolicy.State s = WEATHER_STATES.get(server);
  if (s == null) return;
  try {
   GridFileIO.writeAtomic(weatherFile(server), s.serialize());
  } catch (Exception ex) {
   System.err.println("[Whiteout WeatherStation] Failed to save state: " + ex);
  }
 }

 /** Resets all Session 02 narrative/prop/audio states during replay or full restart. */
 public static void reset(MinecraftServer server) {
  if (server == null) return;
  DeadFrequencyRuntime.reset(server);
  TransformerNetworkRuntime.reset(server);
  DispatchOfficeRuntime.reset(server);
  weatherState(server).reset();
  saveWeather(server);
  directorState(server).reset();
 }

 /** Saves and releases per-server state maps on server shutdown. */
 public static void unload(MinecraftServer server) {
  if (server == null) return;
  DeadFrequencyRuntime.unload(server);
  TransformerNetworkRuntime.unload(server);
  DispatchOfficeRuntime.unload(server);
  saveWeather(server);
  WEATHER_STATES.remove(server);
  DIRECTOR_STATES.remove(server);
 }
}
