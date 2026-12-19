package dev.whiteout.power;

import java.util.*;

/**
 * Pure-Java state machine for the Dispatch Office — 10 approved physical story events (Session 02).
 *
 * <p>Operates strictly on the 4 physical props (existing custom models):
 * <ul>
 *   <li>Telephone ({@code old_telephone} — on-hook / off-hook / ringing)</li>
 *   <li>Mug ({@code whiteout:steaming_mug} — steaming true/false)</li>
 *   <li>Forest wall map ({@code whiteout:forest_wall_map} — route none/1/2/3/all)</li>
 *   <li>Shift board ({@code whiteout:story_board} — shift mark state 0..3)</li>
 * </ul>
 * Physical events are never replaced with notes or dialogue lines.
 */
public final class DispatchOfficePolicy {
 public enum Prop {
  PHONE, MUG, MAP, BOARD
 }

 public enum PhoneState {
  IDLE("idle"),
  RINGING("ringing"),
  OFF_HOOK("off_hook");

  public final String id;

  PhoneState(String id) {
   this.id = id;
  }

  public static PhoneState byId(String id) {
   if (id == null) return IDLE;
   for (PhoneState p : values()) {
    if (p.id.equalsIgnoreCase(id)) return p;
   }
   return IDLE;
  }
 }

 public enum MapRouteState {
  NONE("none"),
  ROUTE_1("route_1"),
  ROUTE_2("route_2"),
  ROUTE_3("route_3"),
  ALL("all");

  public final String id;

  MapRouteState(String id) {
   this.id = id;
  }

  public static MapRouteState byId(String id) {
   if (id == null) return NONE;
   for (MapRouteState r : values()) {
    if (r.id.equalsIgnoreCase(id)) return r;
   }
   return NONE;
  }
 }

 public record DispatchEvent(
  int cycle,
  String id,
  Prop primaryProp,
  PhoneState phoneState,
  Boolean mugSteaming,
  MapRouteState mapRoute,
  Integer boardShiftIndex,
  String soundId,
  String summary
 ) {}

 /** Baseline state restored on every new playthrough. */
 public static final PhoneState INITIAL_PHONE = PhoneState.IDLE;
 public static final boolean INITIAL_MUG_STEAMING = false;
 public static final MapRouteState INITIAL_MAP_ROUTE = MapRouteState.NONE;
 public static final int INITIAL_BOARD_SHIFT = 0;

 private static final List<DispatchEvent> EVENTS = List.of(
  new DispatchEvent(1, "disp_01_fresh_mug", Prop.MUG, null, true, null, null, "old_house_creak",
   "Кружка на столе внезапно снова горячая и парит"),
  new DispatchEvent(2, "disp_02_route_1_mark", Prop.MAP, null, null, MapRouteState.ROUTE_1, null, "fuse_click",
   "На настенной карте леса проявляется первый маршрут"),
  new DispatchEvent(3, "disp_03_shift_flip_1", Prop.BOARD, null, null, null, 1, "old_house_creak",
   "На доске смен меняется отметка дежурного"),
  new DispatchEvent(4, "disp_04_phone_ring_short", Prop.PHONE, PhoneState.RINGING, null, null, null, "fuse_click",
   "Короткий звонок телефона в пустой диспетчерской"),
  new DispatchEvent(5, "disp_05_cold_mug", Prop.MUG, null, false, null, null, "door_ice_crack",
   "Пар над кружкой резко обрывается — чай ледяной"),
  new DispatchEvent(6, "disp_06_route_2_mark", Prop.MAP, null, null, MapRouteState.ROUTE_2, null, "old_window_rattle",
   "На карте леса перестраивается второй маршрут"),
  new DispatchEvent(7, "disp_07_phone_off_hook", Prop.PHONE, PhoneState.OFF_HOOK, null, null, null, "radio_wind_static",
   "Трубка оказывается снятой с рычага при возвращении"),
  new DispatchEvent(8, "disp_08_shift_flip_2", Prop.BOARD, null, null, null, 2, "old_door_slam",
   "Доска смен сдвигается на закрытую ночную смену"),
  new DispatchEvent(9, "disp_09_route_3_all", Prop.MAP, null, null, MapRouteState.ALL, null, "generator_fail",
   "На настенной карте одновременно подсвечиваются все маршруты"),
  new DispatchEvent(10, "disp_10_final_reset_props", Prop.PHONE, PhoneState.IDLE, false, MapRouteState.ROUTE_3, 3, "fuse_click",
   "Трубка возвращается на место, карта фиксирует финальный выход")
 );

 private static final Map<Integer, DispatchEvent> BY_CYCLE = new LinkedHashMap<>();

 static {
  for (DispatchEvent e : EVENTS) BY_CYCLE.put(e.cycle(), e);
 }

 private DispatchOfficePolicy() {}

 public static List<DispatchEvent> allEvents() {
  return EVENTS;
 }

 public static DispatchEvent eventForCycle(int cycle) {
  return BY_CYCLE.get(cycle);
 }

 public static final class State {
  private final LinkedHashSet<String> triggered = new LinkedHashSet<>();
  private PhoneState phone = INITIAL_PHONE;
  private boolean mugSteaming = INITIAL_MUG_STEAMING;
  private MapRouteState mapRoute = INITIAL_MAP_ROUTE;
  private int boardShift = INITIAL_BOARD_SHIFT;

  public Set<String> triggered() {
   return Collections.unmodifiableSet(triggered);
  }

  public PhoneState phone() {
   return phone;
  }

  public boolean mugSteaming() {
   return mugSteaming;
  }

  public MapRouteState mapRoute() {
   return mapRoute;
  }

  public int boardShift() {
   return boardShift;
  }

  public Optional<DispatchEvent> tryTrigger(int cycle, boolean paused) {
   if (paused) return Optional.empty();
   DispatchEvent event = eventForCycle(cycle);
   if (event == null || triggered.contains(event.id())) return Optional.empty();
   triggered.add(event.id());
   if (event.phoneState() != null) phone = event.phoneState();
   if (event.mugSteaming() != null) mugSteaming = event.mugSteaming();
   if (event.mapRoute() != null) mapRoute = event.mapRoute();
   if (event.boardShiftIndex() != null) boardShift = event.boardShiftIndex();
   return Optional.of(event);
  }

  /** Restores exact baseline state of all 4 physical props for a new playthrough. */
  public void reset() {
   triggered.clear();
   phone = INITIAL_PHONE;
   mugSteaming = INITIAL_MUG_STEAMING;
   mapRoute = INITIAL_MAP_ROUTE;
   boardShift = INITIAL_BOARD_SHIFT;
  }

  public String serialize() {
   return "phone=" + phone.id + "\n"
    + "mugSteaming=" + mugSteaming + "\n"
    + "mapRoute=" + mapRoute.id + "\n"
    + "boardShift=" + boardShift + "\n"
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
     case "phone" -> s.phone = PhoneState.byId(v);
     case "mugSteaming" -> s.mugSteaming = Boolean.parseBoolean(v);
     case "mapRoute" -> s.mapRoute = MapRouteState.byId(v);
     case "boardShift" -> {
      try { s.boardShift = Math.max(0, Math.min(3, Integer.parseInt(v))); } catch (NumberFormatException ignored) {}
     }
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
