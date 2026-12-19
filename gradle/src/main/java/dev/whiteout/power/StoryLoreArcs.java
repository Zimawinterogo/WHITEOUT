package dev.whiteout.power;

/**
 * Multi-beat core-story lore expansions across cycles 2..10 (Session 03).
 *
 * <p>Deepens WHITEOUT's narrative independently of the note correspondence system:
 * - opening reflection (why the hero is here / what changed since the previous morning)
 * - mid-cycle observation (tied to the hero advancing to the next objective / landmark)
 * - closing reflection (tied to completing the cycle's core interaction)
 */
public final class StoryLoreArcs {
 public record LoreBeat(String id, String speaker, String text) {}

 private StoryLoreArcs() {}

 public static LoreBeat opening(int cycle) {
  return switch (cycle) {
   case 2 -> new LoreBeat("lore_c2_open", "Я", "Я ведь только занёс термос рыбаку. А двор снова ровный — кроме одной борозды у калитки.");
   case 3 -> new LoreBeat("lore_c3_open", "Я", "Лесопилку законсервировали ещё до первых заморозков. В цехе не может идти смена.");
   case 4 -> new LoreBeat("lore_c4_open", "Я", "Илья уходил на обход линии до метели. Если связь пропала, он оставил журнал в лесничестве.");
   case 5 -> new LoreBeat("lore_c5_open", "Я", "Белые метки на столбах ставили для ночного выхода. Но кто-то обновляет их свежей краской.");
   case 6 -> new LoreBeat("lore_c6_open", "Я", "Все тропы между домом рыбака, цехом и вышкой стягиваются обратно, будто лес сложили вдвое.");
   case 7 -> new LoreBeat("lore_c7_open", "Я", "Здесь впервые тихо. Почти верится, что это просто длинная зима и утром можно вернуться домой.");
   case 8 -> new LoreBeat("lore_c8_open", "Я", "Я перестал отличать эхо собственных шагов от того, кто идёт следом.");
   case 9 -> new LoreBeat("lore_c9_open", "Я", "Ретранслятор держит не только звук — он собирает каждую сказанную нами фразу.");
   case 10 -> new LoreBeat("lore_c10_open", "Я", "За последней дверью нет ветра. Но кто-то всё ещё ждёт, пока я отпущу тягу.");
   default -> null;
  };
 }

 public static LoreBeat afterStep(int cycle, int completedStep) {
  return switch (cycle) {
   case 2 -> completedStep == 1
    ? new LoreBeat("lore_c2_gate", "Я", "Калитка не скрипит — значит, её открывали совсем недавно. Только следы уходят в обе стороны.")
    : null;
   case 3 -> completedStep == 1
    ? new LoreBeat("lore_c3_call", "Я", "«Последний вызов» записан вчерашним вечером. Но я точно помню, что вчера был дома.")
    : null;
   case 4 -> completedStep == 1
    ? new LoreBeat("lore_c4_log", "Я", "Илья писал про старую линию и трёхсекундную задержку. Он тоже слышал свой голос раньше, чем должен был.")
    : null;
   case 5 -> completedStep == 1
    ? new LoreBeat("lore_c5_post", "Я", "На посту сухо и тепло, хотя печь не топили. Кто-то ушёл отсюда ровно перед моим приходом.")
    : null;
   case 6 -> completedStep == 1
    ? new LoreBeat("lore_c6_cabin", "Я", "Я помню, как мы сидели здесь с рыбаком до темноты. Тогда он ещё не знал, что мост занесёт.")
    : completedStep == 2
    ? new LoreBeat("lore_c6_window", "Я", "Стекло целое. Значит, разбилось оно не здесь — а в том утре, которое лес не отпускает.")
    : null;
   case 7 -> completedStep == 1
    ? new LoreBeat("lore_c7_notice", "Я", "Памятка написана чьей-то твёрдой рукой. «По одному — через ближнюю калитку». Как будто автор знал, что я останусь один.")
    : null;
   case 8 -> completedStep == 1
    ? new LoreBeat("lore_c8_station", "Я", "Замок сработал. Но по ту сторону двери не стало тише — там просто перестали дышать.")
    : null;
   case 9 -> completedStep == 1
    ? new LoreBeat("lore_c9_panel", "Я", "Лампы погасли. Впервые за всё время тишина не кажется записью.")
    : null;
   default -> null;
  };
 }

 public static String questPayoff(String questId) {
  return switch (questId) {
   case "sq_lost_dispatch" -> "На схеме, доске и в телефоне одна и та же смена. Она закончилась ещё вчера — но линия всё ещё ждёт ответа.";
   case "sq_frozen_signal" -> "Трансформатор, радио и метеостанция сбиты на одну и ту же задержку. Лес транслирует вчерашний день вместо сегодняшнего.";
   case "sq_cold_tea" -> "Горячая кружка, свежая метка на карте и мел на доске — кто-то ушёл отсюда меньше минуты назад.";
   default -> "";
  };
 }
}
