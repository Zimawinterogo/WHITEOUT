package dev.whiteout.power;

import java.util.*;

/**
 * Pure-Java state, indicator, spatial hum, and narrative anomaly policy for the
 * {@code whiteout:electrical_transformer} block (Session 02).
 */
public final class TransformerNetworkPolicy {
 public static final double MAX_HUM_DISTANCE = 20.0;

 public enum Mode {
  DEENERGIZED("deenergized", 0, 0x6b7280, 0.0f, 1.0f),
  ENERGIZED("energized", 3, 0x4ade80, 0.42f, 0.92f),
  FAULTY("faulty", 5, 0xf87171, 0.68f, 0.65f);

  public final String id;
  public final int luminance;
  public final int indicatorRgb;
  public final float baseHumVolume;
  public final float humPitch;

  Mode(String id, int luminance, int indicatorRgb, float baseHumVolume, float humPitch) {
   this.id = id;
   this.luminance = luminance;
   this.indicatorRgb = indicatorRgb;
   this.baseHumVolume = baseHumVolume;
   this.humPitch = humPitch;
  }

  public static Mode byId(String id) {
   if (id == null) return DEENERGIZED;
   for (Mode m : values()) {
    if (m.id.equalsIgnoreCase(id)) return m;
   }
   return DEENERGIZED;
  }
 }

 public record TransformerAnomaly(
  int cycle,
  String id,
  Mode triggerMode,
  int durationTicks,
  String soundId,
  String summary
 ) {}

 private static final List<TransformerAnomaly> ANOMALIES = List.of(
  new TransformerAnomaly(1, "tr_01_cold_idle", Mode.DEENERGIZED, 0, "fuse_click",
   "Холодный простой перед подачей питания"),
  new TransformerAnomaly(2, "tr_02_relay_snap", Mode.FAULTY, 40, "fuse_click",
   "Короткий щелчок и искра при включении цепи"),
  new TransformerAnomaly(3, "tr_03_sawmill_dip", Mode.FAULTY, 80, "generator_fail",
   "Просадка напряжения при нагрузке лесопилки"),
  new TransformerAnomaly(4, "tr_04_harmonic_hum", Mode.ENERGIZED, 120, "old_generator_loop",
   "Ровный низкий гул на стабильной фазе"),
  new TransformerAnomaly(5, "tr_05_frost_arc", Mode.FAULTY, 100, "door_ice_crack",
   "Треск наледи на керамических изоляторах"),
  new TransformerAnomaly(6, "tr_06_false_trip", Mode.DEENERGIZED, 60, "fuse_click",
   "Ложное отключение защиты с самовосстановлением"),
  new TransformerAnomaly(7, "tr_07_quiet_load", Mode.ENERGIZED, 120, "modern_generator_loop",
   "Тихий устойчивый режим перед погоней"),
  new TransformerAnomaly(8, "tr_08_chase_surge", Mode.FAULTY, 140, "generator_fail",
   "Аварийная перегрузка и дуга во время погони"),
  new TransformerAnomaly(9, "tr_09_delayed_drop", Mode.DEENERGIZED, 60, "old_generator_stop",
   "Отключение с задержкой в три секунды"),
  new TransformerAnomaly(10, "tr_10_final_hold", Mode.ENERGIZED, 160, "old_generator_loop",
   "Удержание последнего контура до выбора на воротах")
 );

 private static final Map<Integer, TransformerAnomaly> BY_CYCLE = new LinkedHashMap<>();

 static {
  for (TransformerAnomaly a : ANOMALIES) BY_CYCLE.put(a.cycle(), a);
 }

 private TransformerNetworkPolicy() {}

 public static List<TransformerAnomaly> allAnomalies() {
  return ANOMALIES;
 }

 public static TransformerAnomaly anomalyForCycle(int cycle) {
  return BY_CYCLE.get(cycle);
 }

 /** Resolves transformer visual/electrical mode from live circuit state and active fault flags. */
 public static Mode resolveMode(boolean circuitPowered, boolean circuitFault, boolean anomalyFaultActive) {
  if (circuitFault || anomalyFaultActive) return Mode.FAULTY;
  return circuitPowered ? Mode.ENERGIZED : Mode.DEENERGIZED;
 }

 /** Distance-attenuated spatial hum volume (0 when deenergized or beyond MAX_HUM_DISTANCE). */
 public static float humVolume(Mode mode, double distanceBlocks, boolean indoorsMuffled, float atmosphereVolume) {
  if (mode == null || mode == Mode.DEENERGIZED) return 0.0f;
  if (!Double.isFinite(distanceBlocks) || distanceBlocks < 0.0 || distanceBlocks >= MAX_HUM_DISTANCE) return 0.0f;
  float distFactor = (float) (1.0 - (distanceBlocks / MAX_HUM_DISTANCE));
  float attenuated = mode.baseHumVolume * distFactor * distFactor;
  float muffled = AtmosphereSoundPolicy.indoorWindFactor(attenuated, indoorsMuffled);
  float vol = Float.isFinite(atmosphereVolume) ? Math.max(0.0f, Math.min(1.0f, atmosphereVolume)) : 1.0f;
  return Math.max(0.0f, Math.min(1.0f, muffled * vol));
 }

 public static final class State {
  private final LinkedHashSet<String> triggeredAnomalies = new LinkedHashSet<>();
  private Mode mode = Mode.DEENERGIZED;
  private long anomalyUntilTick = -1L;
  private String activeAnomalyId = "";

  public Mode mode() {
   return mode;
  }

  public Set<String> triggeredAnomalies() {
   return Collections.unmodifiableSet(triggeredAnomalies);
  }

  public String activeAnomalyId() {
   return activeAnomalyId;
  }

  public boolean isAnomalyActive(long nowTick) {
   return !activeAnomalyId.isEmpty() && nowTick >= 0 && nowTick <= anomalyUntilTick;
  }

  public Mode update(boolean circuitPowered, boolean circuitFault, boolean paused, long nowTick) {
   if (paused) return mode;
   if (!activeAnomalyId.isEmpty() && nowTick > anomalyUntilTick) {
    activeAnomalyId = "";
    anomalyUntilTick = -1L;
   }
   boolean anomalyFault = isAnomalyActive(nowTick) && activeMode() == Mode.FAULTY;
   boolean anomalyForcedOff = isAnomalyActive(nowTick) && activeMode() == Mode.DEENERGIZED;
   if (anomalyForcedOff) {
    mode = Mode.DEENERGIZED;
   } else {
    mode = resolveMode(circuitPowered, circuitFault, anomalyFault);
   }
   return mode;
  }

  private Mode activeMode() {
   for (TransformerAnomaly a : ANOMALIES) {
    if (a.id().equals(activeAnomalyId)) return a.triggerMode();
   }
   return mode;
  }

  public Optional<TransformerAnomaly> tryTriggerAnomaly(int cycle, boolean paused, long nowTick) {
   if (paused) return Optional.empty();
   TransformerAnomaly a = anomalyForCycle(cycle);
   if (a == null || triggeredAnomalies.contains(a.id())) return Optional.empty();
   triggeredAnomalies.add(a.id());
   activeAnomalyId = a.durationTicks() > 0 ? a.id() : "";
   anomalyUntilTick = a.durationTicks() > 0 ? Math.max(0L, nowTick) + a.durationTicks() : -1L;
   mode = a.triggerMode();
   return Optional.of(a);
  }

  public void reset() {
   triggeredAnomalies.clear();
   mode = Mode.DEENERGIZED;
   anomalyUntilTick = -1L;
   activeAnomalyId = "";
  }

  public String serialize() {
   return "mode=" + mode.id + "\n"
    + "activeAnomalyId=" + activeAnomalyId + "\n"
    + "anomalyUntilTick=" + anomalyUntilTick + "\n"
    + "triggered=" + String.join(",", triggeredAnomalies) + "\n";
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
     case "mode" -> s.mode = Mode.byId(v);
     case "activeAnomalyId" -> s.activeAnomalyId = v;
     case "anomalyUntilTick" -> {
      try { s.anomalyUntilTick = Long.parseLong(v); } catch (NumberFormatException ignored) {}
     }
     case "triggered" -> {
      if (!v.isEmpty()) {
       for (String id : v.split(",")) {
        String trimmed = id.trim();
        if (!trimmed.isEmpty()) s.triggeredAnomalies.add(trimmed);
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
