package dev.whiteout.power;

import java.util.*;

/**
 * Pure-Java side-quest catalog and tracker for Session 03.
 *
 * <p>Groups existing {@link Moment} interactions and Session 02 props into cohesive optional
 * investigations instead of repetitive item hunts. Never blocks main story progression.
 */
public final class SideQuestPolicy {
 public enum Status {
  UNDISCOVERED,
  ACTIVE,
  COMPLETED
 }

 public record SideQuestDef(
  String id,
  String title,
  String objectiveHint,
  int minCycle,
  int maxCycle,
  Set<String> discoveryTriggers,
  Set<String> completionTriggers
 ) {}

 private static final List<SideQuestDef> DEFS = List.of(
  new SideQuestDef(
   "sq_fisherman_key",
   "Ключ рыбака",
   "Проверь, что открывает ключ с удочки у причала",
   1, 4,
   Set.of("ROD"),
   Set.of("CAMP")
  ),
  new SideQuestDef(
   "sq_shift_record",
   "Запись в журнале смены",
   "Сверь фамилию в журнале цеха с курткой в коридоре",
   3, 3,
   Set.of("LOG"),
   Set.of("COAT")
  ),
  new SideQuestDef(
   "sq_torn_photo",
   "Оборванный снимок",
   "Найди вторую половину надорванного снимка",
   3, 6,
   Set.of("HALF"),
   Set.of("OTHER")
  ),
  new SideQuestDef(
   "sq_dead_line",
   "Мёртвая линия",
   "После щелчка выключателя проверь звонящий телефон",
   5, 5,
   Set.of("EXTRA"),
   Set.of("PHONE")
  ),
  new SideQuestDef(
   "sq_twin_gloves",
   "Лишняя пара",
   "Осмотри соседнюю полку в доме рыбака",
   6, 6,
   Set.of("PAIR", "TWIN"),
   Set.of("PAIR+TWIN")
  ),
  new SideQuestDef(
   "sq_reserve_room",
   "Запертый резерв",
   "Открой щиток резерва и осмотри комнату у цеха",
   6, 6,
   Set.of("SIGNAL"),
   Set.of("inside.reserve")
  ),
  new SideQuestDef(
   "sq_porch_evening",
   "Вечер на крыльце",
   "Поставь чашку и книгу так, как на старом снимке",
   7, 7,
   Set.of("PRINT"),
   Set.of("CUP+BOOK")
  ),
  new SideQuestDef(
   "sq_chess_match",
   "Неоконченная партия",
   "Сделай следующий ход на шахматной доске",
   4, 9,
   Set.of("board.4", "board.5", "board.6"),
   Set.of("board.8", "board.9")
  ),
  new SideQuestDef(
   "sq_correspondence",
   "Незнакомые записки",
   "Найди записку в мире и проверь историю переписки [N]",
   2, 10,
   Set.of("note.c2", "note.c3", "note.c4"),
   Set.of("note.c9", "note.c10")
  ),
  new SideQuestDef(
   "sq_lost_dispatch",
   "Потерянная смена",
   "Сверь маршрут на карте с доской смен и проверь телефон диспетчерской",
   2, 9,
   Set.of("prop.map"),
   Set.of("prop.map+prop.board+prop.phone")
  ),
  new SideQuestDef(
   "sq_frozen_signal",
   "Замёрзшая частота",
   "Проверь трансформатор, настрой радио и сверь показания метеостанции",
   2, 9,
   Set.of("prop.transformer"),
   Set.of("prop.transformer+prop.radio+prop.weather")
  ),
  new SideQuestDef(
   "sq_cold_tea",
   "Остывший чай",
   "От горячей кружки проследи маршрут на карте и запись на доске смен",
   2, 9,
   Set.of("prop.mug"),
   Set.of("prop.mug+prop.map+prop.board")
  )
 );

 private static final Map<String, SideQuestDef> BY_ID = new LinkedHashMap<>();

 static {
  for (SideQuestDef d : DEFS) BY_ID.put(d.id(), d);
 }

 private SideQuestPolicy() {}

 public static List<SideQuestDef> all() { return DEFS; }
 public static SideQuestDef byId(String id) { return id == null ? null : BY_ID.get(id); }

 /** Evaluates whether a composite trigger expression like "CUP+BOOK" is satisfied by {@code flags}. */
 static boolean triggerMet(String expr, Set<String> flags) {
  if (expr == null || expr.isBlank() || flags == null) return false;
  for (String part : expr.split("\\+")) {
   if (!flags.contains(part.trim())) return false;
  }
  return true;
 }

 public record Transition(String questId, String title, Status from, Status to) {}

 public static final class State {
  private final Map<String, Status> statuses = new LinkedHashMap<>();
  private final Set<String> propFlags = new LinkedHashSet<>();
  private String trackedId = "";

  public Status status(String id) { return statuses.getOrDefault(id, Status.UNDISCOVERED); }
  public String trackedId() { return trackedId; }
  public Set<String> propFlags() { return Collections.unmodifiableSet(propFlags); }

  public boolean addPropFlag(String flag) {
   if (flag == null || flag.isBlank()) return false;
   return propFlags.add(flag.trim());
  }

  public boolean track(String id) {
   if (id == null || id.isBlank()) {
    trackedId = "";
    return true;
   }
   SideQuestDef d = byId(id);
   if (d == null) return false;
   if (status(id) != Status.ACTIVE) return false;
   trackedId = id;
   return true;
  }

  public Optional<SideQuestDef> trackedDef() {
   if (trackedId.isEmpty() || status(trackedId) != Status.ACTIVE) return Optional.empty();
   return Optional.ofNullable(byId(trackedId));
  }

  public List<SideQuestDef> activeQuests() {
   List<SideQuestDef> out = new ArrayList<>();
   for (SideQuestDef d : DEFS) {
    if (status(d.id()) == Status.ACTIVE) out.add(d);
   }
   return out;
  }

  public List<SideQuestDef> completedQuests() {
   List<SideQuestDef> out = new ArrayList<>();
   for (SideQuestDef d : DEFS) {
    if (status(d.id()) == Status.COMPLETED) out.add(d);
   }
   return out;
  }

  /**
   * Synchronizes quest states against current player flags and cycle.
   * Returns newly transitioned quests so callers can show crisp discovery/completion notifications.
   */
  public List<Transition> sync(int cycle, Set<String> flags) {
   List<Transition> transitions = new ArrayList<>();
   if (flags == null || cycle < 1 || cycle > 10) return transitions;
   for (SideQuestDef d : DEFS) {
    Status current = status(d.id());
    if (current == Status.COMPLETED) continue;
    boolean completed = false;
    for (String trig : d.completionTriggers()) {
     if (triggerMet(trig, flags)) { completed = true; break; }
    }
    if (completed) {
     statuses.put(d.id(), Status.COMPLETED);
     transitions.add(new Transition(d.id(), d.title(), current, Status.COMPLETED));
     if (d.id().equals(trackedId)) trackedId = "";
     continue;
    }
    if (current == Status.UNDISCOVERED) {
     boolean discovered = false;
     for (String trig : d.discoveryTriggers()) {
      if (triggerMet(trig, flags)) { discovered = true; break; }
     }
     if (discovered) {
      statuses.put(d.id(), Status.ACTIVE);
      transitions.add(new Transition(d.id(), d.title(), Status.UNDISCOVERED, Status.ACTIVE));
      if (trackedId.isEmpty()) trackedId = d.id();
     }
    }
   }
   if(trackedId.isEmpty()&&!transitions.isEmpty())activeQuests().stream().filter(d->cycle>=d.minCycle()&&cycle<=d.maxCycle()).findFirst().ifPresent(d->trackedId=d.id());
   return transitions;
  }

  public void reset() {
   statuses.clear();
   propFlags.clear();
   trackedId = "";
  }

  public String serialize() {
   StringBuilder sb = new StringBuilder();
   sb.append("tracked=").append(trackedId).append('\n');
   if (!propFlags.isEmpty()) {
    sb.append("pflags=").append(String.join(",", propFlags)).append('\n');
   }
   for (var e : statuses.entrySet()) {
    sb.append("q.").append(e.getKey()).append('=').append(e.getValue().name()).append('\n');
   }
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
    if (k.equals("tracked")) {
     s.trackedId = byId(v) != null ? v : "";
    } else if (k.equals("pflags")) {
     if (!v.isEmpty()) {
      for (String flag : v.split(",")) {
       String f = flag.trim();
       if (!f.isEmpty()) s.propFlags.add(f);
      }
     }
    } else if (k.startsWith("q.")) {
     String id = k.substring(2);
     if (byId(id) == null) continue;
     try { s.statuses.put(id, Status.valueOf(v)); } catch (IllegalArgumentException ignored) {}
    }
   }
   if (!s.trackedId.isEmpty() && s.status(s.trackedId) != Status.ACTIVE) s.trackedId = "";
   return s;
  }
 }
}
