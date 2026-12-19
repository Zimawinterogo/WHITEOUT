package dev.whiteout.power;

/**
 * Pure-Java stalled-progress hint escalation policy (Session 03).
 *
 * <p>Emits at most two subtle, non-spoilery reminders per (cycle, step) after extended lack of
 * progress, keeping the player oriented without turning WHITEOUT into a casual hand-holding game.
 */
public final class HintEscalationPolicy {
 /** SignalStory ticks every 5 server ticks (4 Hz), so 180 = 45 seconds, 360 = 90 seconds. */
 public static final int FIRST_HINT_CYCLES = 180;
 public static final int SECOND_HINT_CYCLES = 360;

 public static final class State {
  private int lastCycle = -1;
  private int lastStep = -1;
  private int idleCount = 0;
  private int tierSent = 0;

  public int idleCount() { return idleCount; }
  public int tierSent() { return tierSent; }

  /**
   * Advances idle tracking for the current step.
   * Returns 0 (no hint), 1 (gentle directional reminder), or 2 (clearer interaction reminder).
   */
  public int tick(int cycle, int step, boolean paused, boolean inLobby, boolean inFinale, boolean inDialogue) {
   if (paused || inLobby || inFinale || cycle < 1 || cycle > 10) return 0;
   if (cycle != lastCycle || step != lastStep) {
    lastCycle = cycle;
    lastStep = step;
    idleCount = 0;
    tierSent = 0;
    return 0;
   }
   if (inDialogue) return 0;
   idleCount++;
   if (tierSent == 0 && idleCount >= FIRST_HINT_CYCLES) {
    tierSent = 1;
    return 1;
   }
   if (tierSent == 1 && idleCount >= SECOND_HINT_CYCLES) {
    tierSent = 2;
    return 2;
   }
   return 0;
  }

  public void reset() {
   lastCycle = -1;
   lastStep = -1;
   idleCount = 0;
   tierSent = 0;
  }
 }

 public static String hintFor(int cycle, int step, int tier) {
  if (tier <= 0) return "";
  return switch (cycle) {
   case 2 -> step == 0
    ? (tier == 1 ? "Стоит оглядеть снег у самой калитки дома." : "Подойди к калитке на выходе со двора.")
    : (tier == 1 ? "Калитка на выходе со двора должна открыться." : "Нажми ПКМ по калитке, чтобы выйти на тропу.");
   case 3 -> step == 0
    ? (tier == 1 ? "Гул станков идёт со стороны кирпичного цеха." : "Пройди к проходной кирпичного цеха.")
    : (tier == 1 ? "У проходной цеха есть рычаг вызова смены." : "Проверь рычаг вызова или автомат питания у входа.");
   case 4 -> switch (step) {
    case 0 -> tier == 1 ? "Тропа ведёт к дому лесничества." : "Подойди ко входу в лесничество.";
    case 1 -> tier == 1 ? "На столе в лесничестве лежит журнал Ильи." : "Осмотри журнал на столе внутри дома.";
    default -> tier == 1 ? "На столе есть рация для связи с постом." : "Нажми кнопку рации и дождись ответного тона.";
   };
   case 5 -> step == 0
    ? (tier == 1 ? "Ищи столбы с белыми метками вдоль тропы." : "Двигайся от лесничества по столбам с метками.")
    : (tier == 1 ? "Впереди светится пост под вышкой." : "Доберись до освещённого поста и зайди внутрь.");
   case 6 -> switch (step) {
    case 0 -> tier == 1 ? "На посту есть прожектор." : "Включи прожектор, чтобы осмотреть дорогу к дому.";
    case 1 -> tier == 1 ? "Луч упёрся в сторону дома рыбака." : "Вернись по тропе к дому рыбака.";
    default -> tier == 1 ? "Подойди ближе к окну со стороны крыльца." : "Осмотри стекло у крыльца дома рыбака.";
   };
   case 7 -> step == 0
    ? (tier == 1 ? "Впереди сервисный домик — там тепло." : "Зайди внутрь сервисного домика.")
    : (tier == 1 ? "На кафедре в домике лежит памятка." : "Осмотри памятку, чтобы узнать порядок выхода.");
   case 8 -> step == 0
    ? (tier == 1 ? "На просеке виден сигнальный огонь." : "Беги к огню, не останавливайся.")
    : (tier == 1 ? "Станция впереди — там можно закрыть дверь." : "Доберись до входа на станцию.");
   case 9 -> switch (step) {
    case 0 -> tier == 1 ? "Внутри станции есть зал передачи." : "Пройди дальше в зал с лампами.";
    case 1 -> tier == 1 ? "Передачу можно отключить с пульта." : "Взаимодействуй с пультом в зале передачи.";
    default -> tier == 1 ? "У восточной двери станции остались следы." : "Осмотри участок сразу за восточной дверью.";
   };
   case 10 -> tier == 1 ? "Тропа выводит к последней двери." : "Дойди до двери и проверь привод калитки.";
   default -> "";
  };
 }

 private HintEscalationPolicy() {}
}
