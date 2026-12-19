package dev.whiteout.power;

import java.util.*;

/**
 * Data-driven, easily editable anomaly foundation for the Weather Station (Session 02).
 *
 * <p>PRELIMINARY scenario: events are represented as plain records loadable from key=value
 * overrides without rewriting the runtime. Intentionally NOT a full weather simulator.
 */
public final class WeatherStationPolicy {
 public static final String SCENARIO_STATUS = "PRELIMINARY";
 public static final int SCHEMA_VERSION = 1;

 public enum AnomalyKind {
  TEMP_DROP,
  WIND_SPIKE,
  PRESSURE_DIP,
  SENSOR_FREEZE,
  GUST_REVERSAL,
  SILENT_CALM
 }

 public record AnomalySpec(
  int cycle,
  String id,
  AnomalyKind kind,
  float deltaTempC,
  int windPercent,
  int pressureHpa,
  boolean sensorFrozen,
  String soundId,
  String note
 ) {}

 private static final List<AnomalySpec> DEFAULT_SPECS = List.of(
  new AnomalySpec(1, "ws_01_baseline_dip", AnomalyKind.TEMP_DROP, -3.5f, 35, 1004, false, "old_window_rattle", "Предварительно: лёгкое падение температуры"),
  new AnomalySpec(2, "ws_02_pressure_step", AnomalyKind.PRESSURE_DIP, -4.0f, 40, 996, false, "door_ice_crack", "Предварительно: резкий сдвиг давления"),
  new AnomalySpec(3, "ws_03_gust_pulse", AnomalyKind.WIND_SPIKE, -5.0f, 65, 992, false, "old_window_rattle", "Предварительно: короткий порыв у лесопилки"),
  new AnomalySpec(4, "ws_04_sensor_lag", AnomalyKind.SENSOR_FREEZE, -6.0f, 50, 990, true, "fuse_click", "Предварительно: зависание показаний на 3 секунды"),
  new AnomalySpec(5, "ws_05_blizzard_peak", AnomalyKind.WIND_SPIKE, -9.0f, 90, 982, false, "radio_wind_static", "Предварительно: плотный буран на подходе"),
  new AnomalySpec(6, "ws_06_false_calm", AnomalyKind.SILENT_CALM, -4.5f, 10, 998, false, "old_house_creak", "Предварительно: подозрительное затишье"),
  new AnomalySpec(7, "ws_07_frost_lock", AnomalyKind.SENSOR_FREEZE, -11.0f, 45, 988, true, "door_ice_crack", "Предварительно: обмерзание датчика"),
  new AnomalySpec(8, "ws_08_chase_gust", AnomalyKind.GUST_REVERSAL, -12.0f, 100, 976, false, "old_door_slam", "Предварительно: разворот ветра на просеке"),
  new AnomalySpec(9, "ws_09_baro_drop", AnomalyKind.PRESSURE_DIP, -10.5f, 70, 971, true, "generator_fail", "Предварительно: обвал барометра перед отключением"),
  new AnomalySpec(10, "ws_10_still_threshold", AnomalyKind.SILENT_CALM, -8.0f, 15, 1002, false, "fuse_click", "Предварительно: тишина на пороге финала")
 );

 private WeatherStationPolicy() {}

 public static List<AnomalySpec> defaultSpecs() {
  return DEFAULT_SPECS;
 }

 public static AnomalySpec specForCycle(List<AnomalySpec> specs, int cycle) {
  List<AnomalySpec> source = (specs == null || specs.isEmpty()) ? DEFAULT_SPECS : specs;
  for (AnomalySpec s : source) {
   if (s.cycle() == cycle) return s;
  }
  return null;
 }

 /**
  * Parses simple line-based overrides:
  * {@code cycle|id|KIND|deltaTempC|windPercent|pressureHpa|sensorFrozen|soundId|note}
  */
 public static List<AnomalySpec> parseOverrides(String text) {
  Map<Integer, AnomalySpec> merged = new LinkedHashMap<>();
  for (AnomalySpec d : DEFAULT_SPECS) merged.put(d.cycle(), d);
  if (text == null || text.isBlank()) return new ArrayList<>(merged.values());
  for (String raw : text.split("\\r?\\n")) {
   String line = raw.trim();
   if (line.isEmpty() || line.startsWith("#")) continue;
   String[] parts = line.split("\\|", 9);
   if (parts.length < 8) continue;
   try {
    int cycle = Math.max(1, Math.min(10, Integer.parseInt(parts[0].trim())));
    String id = parts[1].trim();
    AnomalyKind kind = AnomalyKind.valueOf(parts[2].trim().toUpperCase(Locale.ROOT));
    float deltaTemp = Float.parseFloat(parts[3].trim());
    int wind = Math.max(0, Math.min(100, Integer.parseInt(parts[4].trim())));
    int pressure = Math.max(900, Math.min(1060, Integer.parseInt(parts[5].trim())));
    boolean frozen = Boolean.parseBoolean(parts[6].trim());
    String sound = parts[7].trim();
    String note = parts.length >= 9 ? parts[8].trim() : "";
    if (!id.isEmpty()) {
     merged.put(cycle, new AnomalySpec(cycle, id, kind, deltaTemp, wind, pressure, frozen, sound, note));
    }
   } catch (Exception ignored) {
    // Keep default spec on malformed override line.
   }
  }
  return new ArrayList<>(merged.values());
 }

 public static final class State {
  private final LinkedHashSet<String> triggered = new LinkedHashSet<>();
  private int lastCycle = 0;
  private float lastTempDelta = 0f;
  private int lastWindPercent = 0;
  private int lastPressureHpa = 1013;
  private boolean sensorFrozen = false;

  public Set<String> triggered() {
   return Collections.unmodifiableSet(triggered);
  }

  public int lastCycle() { return lastCycle; }
  public float lastTempDelta() { return lastTempDelta; }
  public int lastWindPercent() { return lastWindPercent; }
  public int lastPressureHpa() { return lastPressureHpa; }
  public boolean sensorFrozen() { return sensorFrozen; }

  public Optional<AnomalySpec> tryTrigger(List<AnomalySpec> specs, int cycle, boolean paused) {
   if (paused) return Optional.empty();
   AnomalySpec spec = specForCycle(specs, cycle);
   if (spec == null || triggered.contains(spec.id())) return Optional.empty();
   triggered.add(spec.id());
   lastCycle = cycle;
   lastTempDelta = spec.deltaTempC();
   lastWindPercent = spec.windPercent();
   lastPressureHpa = spec.pressureHpa();
   sensorFrozen = spec.sensorFrozen();
   return Optional.of(spec);
  }

  public void reset() {
   triggered.clear();
   lastCycle = 0;
   lastTempDelta = 0f;
   lastWindPercent = 0;
   lastPressureHpa = 1013;
   sensorFrozen = false;
  }

  public String serialize() {
   return "schema=" + SCHEMA_VERSION + "\n"
    + "status=" + SCENARIO_STATUS + "\n"
    + "lastCycle=" + lastCycle + "\n"
    + "lastTempDelta=" + lastTempDelta + "\n"
    + "lastWindPercent=" + lastWindPercent + "\n"
    + "lastPressureHpa=" + lastPressureHpa + "\n"
    + "sensorFrozen=" + sensorFrozen + "\n"
    + "triggered=" + String.join(",", triggered) + "\n";
  }

  public static State deserialize(String text) {
   State s = new State();
   if (text == null || text.isBlank()) return s;
   for (String raw : text.split("\\r?\\n")) {
    String line = raw.trim();
    int eq = line.indexOf('=');
    if (eq <= 0 || line.startsWith("#")) continue;
    String k = line.substring(0, eq).trim();
    String v = line.substring(eq + 1).trim();
    switch (k) {
     case "lastCycle" -> {
      try { s.lastCycle = Math.max(0, Math.min(10, Integer.parseInt(v))); } catch (NumberFormatException ignored) {}
     }
     case "lastTempDelta" -> {
      try { s.lastTempDelta = Float.parseFloat(v); } catch (NumberFormatException ignored) {}
     }
     case "lastWindPercent" -> {
      try { s.lastWindPercent = Math.max(0, Math.min(100, Integer.parseInt(v))); } catch (NumberFormatException ignored) {}
     }
     case "lastPressureHpa" -> {
      try { s.lastPressureHpa = Math.max(900, Math.min(1060, Integer.parseInt(v))); } catch (NumberFormatException ignored) {}
     }
     case "sensorFrozen" -> s.sensorFrozen = Boolean.parseBoolean(v);
     case "triggered" -> {
      if (!v.isEmpty()) {
       for (String id : v.split(",")) {
        String trimmed = id.trim();
        if (!trimmed.isEmpty()) s.triggered.add(trimmed);
       }
      }
     }
     default -> {}
    }
   }
   return s;
  }
 }
}
