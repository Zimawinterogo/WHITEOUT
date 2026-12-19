package dev.whiteout.power;

import java.util.*;

/**
 * Pure-Java state machine for two-way note correspondence with an unknown stranger (Session 03).
 *
 * <p>No physical NPCs are added. Players find notes at configurable world anchors across cycles 2..10,
 * choose one of 2..4 replies (or decline to answer), and receive reactive follow-up notes on later cycles.
 *
 * <p>Supports:
 * - choice history, trust tracking, and reactive message branching (without ending explosion)
 * - duplicate-reply protection per cycle
 * - deterministic Properties-style serialization/deserialization for server restarts
 * - complete reset for new playthroughs
 * - configurable per-cycle anchor coordinates (never invented in code)
 */
public final class CorrespondencePolicy {
 public static final int FIRST_CYCLE = 2;
 public static final int LAST_CYCLE = 10;
 public static final String DECLINE_ID = "decline";

 public record ReplyOption(String id, String label, int trustDelta, String flag) {}

 public record NoteTemplate(
  int cycle,
  String title,
  String defaultBody,
  List<ReplyOption> options
 ) {}

 public record HistoryEntry(int cycle, String noteTitle, String noteBody, String replyId, String replyLabel) {}

 public record ActiveNoteView(int cycle, String title, String body, List<ReplyOption> options, boolean answered) {}

 private static final Map<Integer, NoteTemplate> TEMPLATES = new LinkedHashMap<>();

 static {
  TEMPLATES.put(2, new NoteTemplate(
   2,
   "Записка у дороги",
   "Ты тоже заметил, что дорога приводит обратно?",
   List.of(
    new ReplyOption("c2_time", "Да. Сколько времени ты здесь?", 1, "asked_time"),
    new ReplyOption("c2_who", "Кто ты?", 0, "asked_who"),
    new ReplyOption("c2_exit", "Ты знаешь, как отсюда выбраться?", 1, "asked_exit"),
    new ReplyOption(DECLINE_ID, "Не отвечать", -1, "silent_c2")
   )
  ));
  TEMPLATES.put(3, new NoteTemplate(
   3,
   "Ответ на обороте бланка",
   "Если ты это читаешь — значит, лист остался на месте.",
   List.of(
    new ReplyOption("c3_same", "Мы оба видим одни и те же смены.", 1, "shared_loop"),
    new ReplyOption("c3_doubt", "Как я могу быть уверен, что ты не шутишь?", -1, "doubted_c3"),
    new ReplyOption("c3_where", "Оставь знак, где тебя искать.", 0, "asked_location"),
    new ReplyOption(DECLINE_ID, "Не отвечать", -1, "silent_c3")
   )
  ));
  TEMPLATES.put(4, new NoteTemplate(
   4,
   "Записка у лесничества",
   "Я тоже отмечаю столбы. Каждый раз их на один больше, чем вчера.",
   List.of(
    new ReplyOption("c4_relay", "На столе есть журнал. Слышал задержку в рации?", 1, "mentioned_relay"),
    new ReplyOption("c4_ilya", "Ты знаешь Илью?", 1, "asked_ilya"),
    new ReplyOption("c4_stop", "Перестань ходить за мной.", -1, "pushed_back"),
    new ReplyOption(DECLINE_ID, "Не отвечать", -1, "silent_c4")
   )
  ));
  TEMPLATES.put(5, new NoteTemplate(
   5,
   "Скомканный листок",
   "Не ходи вдоль столбов после темноты. Я вышел оттуда вчера… или позавчера. Дата на моём листке не совпадает с твоей.",
   List.of(
    new ReplyOption("c5_date", "Какая у тебя дата?", 1, "checked_date"),
    new ReplyOption("c5_contradict", "Ты сам раньше писал, что отмечаешь столбы.", 0, "caught_contradiction"),
    new ReplyOption("c5_leave", "Хватит загадок. Кто за нами идёт?", -1, "pressed_c5"),
    new ReplyOption(DECLINE_ID, "Не отвечать", -1, "silent_c5")
   )
  ));
  TEMPLATES.put(6, new NoteTemplate(
   6,
   "Записка под камнем",
   "Ты зря включил прожектор. Окно у рыбака не разбивалось — это просто память о нём.",
   List.of(
    new ReplyOption("c6_how", "Откуда ты знаешь про прожектор?", 0, "asked_how_knows"),
    new ReplyOption("c6_window", "Я сам слышал звон стекла.", 1, "defended_memory"),
    new ReplyOption("c6_trust", "Ладно. Скажи, что делать дальше.", 1, "trusted_c6"),
    new ReplyOption(DECLINE_ID, "Не отвечать", -1, "silent_c6")
   )
  ));
  TEMPLATES.put(7, new NoteTemplate(
   7,
   "Тёплый листок у печки",
   "Здесь тише. Выдохни. Я просто устал считать, сколько раз мы начинали с одного и того же утра.",
   List.of(
    new ReplyOption("c7_stay", "Я тоже устал. Посиди здесь немного.", 2, "empathy_c7"),
    new ReplyOption("c7_promise", "Если выберусь — вытащу и тебя.", 2, "promised_help"),
    new ReplyOption("c7_focus", "Отдохнём позже. Что с дверью на выезде?", 0, "stayed_focused"),
    new ReplyOption(DECLINE_ID, "Не отвечать", -1, "silent_c7")
   )
  ));
  TEMPLATES.put(8, new NoteTemplate(
   8,
   "Разорванный край",
   "НЕ ОГЛЯДЫВАЙСЯ НА ЗАПИСКУ. Я ещё не оставлял это здесь. Почему бумага уже мокрая от твоего снега?",
   List.of(
    new ReplyOption("c8_run", "Беги к станции!", 1, "warned_c8"),
    new ReplyOption("c8_who", "Ты это я? Скажи прямо.", 0, "asked_self")
   )
  ));
  TEMPLATES.put(9, new NoteTemplate(
   9,
   "Чистый лист",
   "Станция не слушает нас. Она собирает то, что уже сказано, и отдаёт назад через три секунды. Отключи передачу, пока она не запомнила и последний твой выбор.",
   List.of(
    new ReplyOption("c9_accept", "Я понял. Дойду до двери.", 1, "accepted_c9"),
    new ReplyOption("c9_last", "Если останешься — я вернусь.", 2, "vowed_return"),
    new ReplyOption(DECLINE_ID, "Не отвечать", -1, "silent_c9")
   )
  ));
  TEMPLATES.put(10, new NoteTemplate(
   10,
   "Последняя записка",
   "Фиксатор один. Решай сам, кого ты вынесешь из этого леса — себя или того, кто всё это время отвечал.",
   List.of()
  ));
 }

 private CorrespondencePolicy() {}

 public static boolean hasNote(int cycle) {
  return TEMPLATES.containsKey(cycle);
 }

 public static NoteTemplate template(int cycle) {
  return TEMPLATES.get(cycle);
 }

 public static List<Integer> noteCycles() {
  return List.copyOf(TEMPLATES.keySet());
 }

 /** Resolves reactive note body based on earlier choices and trust level. */
 public static String resolveBody(int cycle, State state) {
  NoteTemplate t = TEMPLATES.get(cycle);
  if (t == null) return "";
  if (state == null) return t.defaultBody();
  Set<String> f = state.flags();
  int trust = state.trust();
  return switch (cycle) {
   case 2 -> t.defaultBody();
   case 3 -> {
    if (f.contains("asked_time")) yield "Дольше, чем работает эта дорога. Сначала я считал утра, потом бросил. " + t.defaultBody();
    if (f.contains("asked_who")) yield "Не тот, кто тебе мешает. И не тот, кого ты ждёшь у проходной. " + t.defaultBody();
    if (f.contains("asked_exit")) yield "Если бы знал наверняка — не писал бы тебе на обороте старого бланка. " + t.defaultBody();
    if (f.contains("silent_c2")) yield "Ты не ответил. Понимаю — я бы тоже не стал доверять бумаге в пустом лесу. Но лист всё ещё здесь.";
    yield t.defaultBody();
   }
   case 4 -> {
    if (f.contains("doubted_c3")) yield "Проверять полезно. Только посмотри на столбы: каждый раз их на один больше, чем вчера.";
    if (f.contains("asked_location")) yield "Не ищи меня по следам — они расходятся. Я тоже отмечаю столбы: каждый раз их на один больше.";
    if (f.contains("silent_c3")) yield "Снова тишина. Всё равно предупрежу: на столбах белые метки, но их каждый раз на одну больше.";
    yield t.defaultBody();
   }
   case 5 -> {
    String prefix = f.contains("mentioned_relay") ? "Я слышал тот же трёхсекундный отклик. "
     : f.contains("asked_ilya") ? "Илья ушёл проверять линию раньше нас обоих. "
     : f.contains("pushed_back") ? "Я не иду за тобой — мы просто попадаем на одни и те же места. "
     : "";
    yield prefix + t.defaultBody();
   }
   case 6 -> {
    String suffix = f.contains("caught_contradiction")
     ? " И не лови меня на словах — память здесь плывёт быстрее снега."
     : f.contains("checked_date")
     ? " На моём листке уже стоит завтрашнее число."
     : "";
    yield t.defaultBody() + suffix;
   }
   case 7 -> {
    if (trust >= 3) yield "Здесь тише. Выдохни. Спасибо, что всё ещё отвечаешь — так легче не забыть, что утро вообще бывает разным.";
    if (trust <= -2) yield "Можешь молчать и дальше. Но здесь хотя бы тепло — переведи дух, пока дорога отпускает.";
    yield t.defaultBody();
   }
   case 8 -> {
    if (f.contains("promised_help")) yield "НЕ ОБЕЩАЙ ТОГО, ЧЕГО НЕ УСПЕЕШЬ. " + t.defaultBody();
    yield t.defaultBody();
   }
   case 9 -> {
    if (f.contains("asked_self")) yield "Не важно, один мы человек или нет. " + t.defaultBody();
    if (f.contains("warned_c8")) yield "Я успел. Почти. " + t.defaultBody();
    yield t.defaultBody();
   }
   case 10 -> {
    if (trust >= 4) yield "Я оставил дверь открытой на ширину ладони. Какой бы выбор ты ни сделал — спасибо, что не дал этому лесу говорить со мной в одиночку.";
    if (f.contains("vowed_return")) yield "Ты обещал вернуться. Фиксатор один — не трать его впустую на слова.";
    if (trust <= -2) yield "Ты почти не писал. Может, так и проще — уйти и не оглядываться на того, кто остался за стеклом.";
    yield t.defaultBody();
   }
   default -> t.defaultBody();
  };
 }

 public static final class State {
  private final Set<Integer> discovered = new LinkedHashSet<>();
  private final Map<Integer, String> answers = new LinkedHashMap<>();
  private final Set<String> flags = new LinkedHashSet<>();
  private final List<HistoryEntry> history = new ArrayList<>();
  private int trust = 0;

  public Set<Integer> discovered() { return Collections.unmodifiableSet(discovered); }
  public Map<Integer, String> answers() { return Collections.unmodifiableMap(answers); }
  public Set<String> flags() { return Collections.unmodifiableSet(flags); }
  public List<HistoryEntry> history() { return Collections.unmodifiableList(history); }
  public int trust() { return trust; }

  public boolean isDiscovered(int cycle) { return discovered.contains(cycle); }
  public boolean isAnswered(int cycle) { return answers.containsKey(cycle); }

  public boolean markDiscovered(int cycle) {
   if (!hasNote(cycle)) return false;
   return discovered.add(cycle);
  }

  public Optional<ActiveNoteView> openNote(int cycle) {
   NoteTemplate t = TEMPLATES.get(cycle);
   if (t == null) return Optional.empty();
   discovered.add(cycle);
   String body = resolveBody(cycle, this);
   return Optional.of(new ActiveNoteView(cycle, t.title(), body, t.options(), answers.containsKey(cycle)));
  }

  /**
   * Submits a reply for {@code cycle}. Refuses duplicate replies, unknown cycles, or unknown option IDs.
   * Returns true if the reply was accepted and recorded.
   */
  public boolean submitReply(int cycle, String optionId) {
   NoteTemplate t = TEMPLATES.get(cycle);
   if (t == null || optionId == null || optionId.isBlank()) return false;
   if (answers.containsKey(cycle)) return false; // duplicate reply protection
   if (t.options().isEmpty()) return false;
   ReplyOption chosen = null;
   for (ReplyOption opt : t.options()) {
    if (opt.id().equals(optionId)) {
     chosen = opt;
     break;
    }
   }
   if (chosen == null) return false;
   String body = resolveBody(cycle, this);
   discovered.add(cycle);
   answers.put(cycle, chosen.id());
   trust = Math.max(-3, Math.min(5, trust + chosen.trustDelta()));
   if (chosen.flag() != null && !chosen.flag().isBlank()) flags.add(chosen.flag());
   history.add(new HistoryEntry(cycle, t.title(), body, chosen.id(), chosen.label()));
   return true;
  }

  public void reset() {
   discovered.clear();
   answers.clear();
   flags.clear();
   history.clear();
   trust = 0;
  }

  public String serialize() {
   StringBuilder sb = new StringBuilder();
   sb.append("trust=").append(trust).append('\n');
   sb.append("discovered=").append(joinInts(discovered)).append('\n');
   sb.append("flags=").append(String.join(",", flags)).append('\n');
   StringBuilder ans = new StringBuilder();
   for (var e : answers.entrySet()) {
    if (!ans.isEmpty()) ans.append(',');
    ans.append(e.getKey()).append(':').append(e.getValue());
   }
   sb.append("answers=").append(ans).append('\n');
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
     case "trust" -> {
      try { s.trust = Math.max(-3, Math.min(5, Integer.parseInt(v))); } catch (NumberFormatException ignored) {}
     }
     case "discovered" -> {
      if (!v.isEmpty()) for (String part : v.split(",")) {
       try { int c = Integer.parseInt(part.trim()); if (hasNote(c)) s.discovered.add(c); } catch (NumberFormatException ignored) {}
      }
     }
     case "flags" -> {
      if (!v.isEmpty()) for (String part : v.split(",")) {
       String f = part.trim();
       if (!f.isEmpty()) s.flags.add(f);
      }
     }
     case "answers" -> {
      if (!v.isEmpty()) for (String pair : v.split(",")) {
       int colon = pair.indexOf(':');
       if (colon <= 0) continue;
       try {
        int c = Integer.parseInt(pair.substring(0, colon).trim());
        String optId = pair.substring(colon + 1).trim();
        NoteTemplate t = TEMPLATES.get(c);
        if (t != null && !optId.isEmpty()) {
         s.answers.put(c, optId);
         s.discovered.add(c);
         String label = optId;
         for (ReplyOption opt : t.options()) if (opt.id().equals(optId)) { label = opt.label(); break; }
         s.history.add(new HistoryEntry(c, t.title(), t.defaultBody(), optId, label));
        }
       } catch (NumberFormatException ignored) {}
      }
     }
     default -> {}
    }
   }
   return s;
  }

  private static String joinInts(Collection<Integer> ints) {
   StringBuilder sb = new StringBuilder();
   for (Integer i : ints) {
    if (!sb.isEmpty()) sb.append(',');
    sb.append(i);
   }
   return sb.toString();
  }
 }
}
