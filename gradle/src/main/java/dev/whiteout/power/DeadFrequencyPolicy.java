package dev.whiteout.power;

import java.util.*;

/**
 * Pure-Java narrative state machine for the Radio Tower — "Мёртвая частота" (Session 02).
 *
 * <p>Covers all 10 cycles with one-shot deduplication, power gating, cooldown enforcement,
 * and deterministic save/restore serialization. Uses only existing registered sound IDs.
 */
public final class DeadFrequencyPolicy {
 public static final String SOUND_STATIC = "radio_wind_static";
 public static final String SOUND_CREAK = "old_house_creak";
 public static final String SOUND_RATTLE = "old_window_rattle";
 public static final String SOUND_ICE_CRACK = "door_ice_crack";
 public static final String SOUND_FUSE = "fuse_click";
 public static final String SOUND_GEN_FAIL = "generator_fail";
 public static final String SOUND_DOOR_SLAM = "old_door_slam";

 public enum ReceiverMode {
  OFF("off"),
  ON("on"),
  SIGNAL("signal"),
  INTERFERENCE("interference");

  public final String id;

  ReceiverMode(String id) {
   this.id = id;
  }

  public static ReceiverMode byId(String id) {
   if (id == null) return OFF;
   for (ReceiverMode m : values()) {
    if (m.id.equalsIgnoreCase(id)) return m;
   }
   return OFF;
  }
 }

 public record RadioEvent(
  int cycle,
  String id,
  String frequencyLabel,
  ReceiverMode targetState,
  String soundId,
  boolean requiresPower,
  int minCooldownTicks,
  int priority,
  String summary
 ) {}

 private static final List<RadioEvent> EVENTS = List.of(
  new RadioEvent(1, "df_01_carrier", "104.2 MHz", ReceiverMode.INTERFERENCE, SOUND_STATIC, false, 40, 1,
   "Пустая несущая с коротким треском статики"),
  new RadioEvent(2, "df_02_echo_click", "104.2 MHz", ReceiverMode.ON, SOUND_FUSE, true, 60, 1,
   "Двойной щелчок реле на частоте дежурного поста"),
  new RadioEvent(3, "df_03_shift_hum", "98.6 MHz", ReceiverMode.INTERFERENCE, SOUND_STATIC, true, 80, 2,
   "Перебой сигнала во время смены на лесопилке"),
  new RadioEvent(4, "df_04_delay_burst", "98.6 MHz", ReceiverMode.SIGNAL, SOUND_STATIC, true, 80, 3,
   "Сигнал с трёхсекундной задержкой приёма"),
  new RadioEvent(5, "df_05_storm_bleed", "91.4 MHz", ReceiverMode.INTERFERENCE, SOUND_RATTLE, false, 60, 2,
   "Прорыв ветра и дребезга через канал приёмника"),
  new RadioEvent(6, "df_06_yesterdays_tone", "91.4 MHz", ReceiverMode.SIGNAL, SOUND_ICE_CRACK, true, 80, 3,
   "Вчерашний тон калибровки с хрустом льда"),
  new RadioEvent(7, "df_07_dead_air", "87.9 MHz", ReceiverMode.OFF, SOUND_CREAK, true, 100, 2,
   "Внезапное затухание несущей в мёртвую тишину"),
  new RadioEvent(8, "df_08_overload_spike", "87.9 MHz", ReceiverMode.INTERFERENCE, SOUND_GEN_FAIL, true, 60, 4,
   "Пик помех и сбой питания при погоне"),
  new RadioEvent(9, "df_09_loop_fragment", "104.2 MHz", ReceiverMode.SIGNAL, SOUND_DOOR_SLAM, true, 80, 4,
   "Повтор фрагмента старой записи за три секунды до отключения"),
  new RadioEvent(10, "df_10_silent_lock", "0.0 MHz", ReceiverMode.OFF, SOUND_FUSE, false, 60, 5,
   "Окончательная фиксация мёртвой частоты перед финалом")
 );

 private static final Map<Integer, RadioEvent> BY_CYCLE = new LinkedHashMap<>();

 static {
  for (RadioEvent e : EVENTS) BY_CYCLE.put(e.cycle(), e);
 }

 private DeadFrequencyPolicy() {}

 public static List<RadioEvent> allEvents() {
  return EVENTS;
 }

 public static RadioEvent eventForCycle(int cycle) {
  return BY_CYCLE.get(cycle);
 }

 public static final class State {
  private final LinkedHashSet<String> triggered = new LinkedHashSet<>();
  private ReceiverMode currentMode = ReceiverMode.OFF;
  private int lastCycle = 0;
  private long lastTriggerTick = -1L;

  public Set<String> triggered() {
   return Collections.unmodifiableSet(triggered);
  }

  public boolean isTriggered(String eventId) {
   return eventId != null && triggered.contains(eventId);
  }

  public ReceiverMode currentMode() {
   return currentMode;
  }

  public int lastCycle() {
   return lastCycle;
  }

  public long lastTriggerTick() {
   return lastTriggerTick;
  }

  /**
   * Attempts to trigger the event for {@code cycle}. Enforces:
   * - valid cycle 1..10
   * - story pause gate
   * - no infinite / duplicate repeats
   * - power requirement
   * - cooldown since last radio event
   */
  public Optional<RadioEvent> tryTrigger(int cycle, boolean powered, boolean paused, long nowTick) {
   if (paused) return Optional.empty();
   RadioEvent event = eventForCycle(cycle);
   if (event == null) return Optional.empty();
   if (triggered.contains(event.id())) return Optional.empty();
   if (event.requiresPower() && !powered) return Optional.empty();
   if (!AtmosphereSoundPolicy.canTriggerEventSound(lastTriggerTick, nowTick, event.minCooldownTicks())) {
    return Optional.empty();
   }
   triggered.add(event.id());
   currentMode = event.targetState();
   lastCycle = cycle;
   lastTriggerTick = Math.max(0L, nowTick);
   return Optional.of(event);
  }

  public void reset() {
   triggered.clear();
   currentMode = ReceiverMode.OFF;
   lastCycle = 0;
   lastTriggerTick = -1L;
  }

  public String serialize() {
   StringBuilder sb = new StringBuilder();
   sb.append("mode=").append(currentMode.id).append('\n');
   sb.append("lastCycle=").append(lastCycle).append('\n');
   sb.append("lastTriggerTick=").append(lastTriggerTick).append('\n');
   sb.append("triggered=").append(String.join(",", triggered)).append('\n');
   return sb.toString();
  }

  public static State deserialize(String text) {
   State s = new State();
   if (text == null || text.isBlank()) return s;
   for (String raw : text.split("\\r?\\n")) {
    String line = raw.trim();
    if (line.isEmpty() || line.startsWith("#")) continue;
    int eq = line.indexOf('=');
    if (eq <= 0) continue;
    String k = line.substring(0, eq).trim();
    String v = line.substring(eq + 1).trim();
    switch (k) {
     case "mode" -> s.currentMode = ReceiverMode.byId(v);
     case "lastCycle" -> s.lastCycle = parseInt(v, 0, 0, 10);
     case "lastTriggerTick" -> s.lastTriggerTick = parseLong(v, -1L, -1L, Long.MAX_VALUE);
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

  private static int parseInt(String v, int fallback, int min, int max) {
   try {
    int parsed = Integer.parseInt(v);
    return Math.max(min, Math.min(max, parsed));
   } catch (NumberFormatException ex) {
    return fallback;
   }
  }

  private static long parseLong(String v, long fallback, long min, long max) {
   try {
    long parsed = Long.parseLong(v);
    return Math.max(min, Math.min(max, parsed));
   } catch (NumberFormatException ex) {
    return fallback;
   }
  }
 }
}
