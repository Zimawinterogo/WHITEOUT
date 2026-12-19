package dev.whiteout.power;

/**
 * Concise, grounded protagonist thoughts triggered once per cycle transition (Session 03).
 *
 * <p>Deepens WHITEOUT's core story independently of the note correspondence system:
 * - why the protagonist entered the forest
 * - how his perception shifts across repeating mornings
 * - history and connections between house, sawmill, ranger post, weather station, and relay
 */
public final class NarrativeMoments {
 private NarrativeMoments() {}

 public static String cycleOpeningThought(int cycle) {
  return switch (cycle) {
   case 2 -> "Я ведь только отнёс термос рыбаку. А двор снова чистый — кроме одного следа у калитки.";
   case 3 -> "Лесопилка закрылась ещё до снегопадов. Почему там снова ровно гудит смена?";
   case 4 -> "Илья всегда проверял линию между цехом и постом. Если он здесь, журнал должен быть на столе.";
   case 5 -> "Белые метки на столбах ставили для ночного обхода. Я перестал понимать, кто идёт впереди.";
   case 6 -> "Дом рыбака, лесопилка, вышка — тропы ведут кругом. Словно лес запоминает только одну зиму.";
   case 7 -> "Странно тихо. На минуту кажется, что всё это просто затянувшаяся смена, и утром можно домой.";
   case 8 -> "Я уже не уверен, слышу я эхо своих шагов или кто-то просто повторяет их раньше меня.";
   case 9 -> "Ретранслятор тянет звук из всех прошлых дней. Если его выключить, может, дорога наконец отпустит.";
   case 10 -> "Последняя дверь. Впервые за всё время за ней не слышно ветра.";
   default -> "";
  };
 }
}
