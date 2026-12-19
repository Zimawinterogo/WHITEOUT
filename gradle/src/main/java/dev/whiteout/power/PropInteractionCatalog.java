package dev.whiteout.power;

/**
 * Rich, non-mandatory cycle-aware interactions for existing Session 02 props (Session 03).
 *
 * <p>Gives players concise atmospheric feedback and lore fragments without adding fetch quests
 * or artificially slowing down the main progression.
 */
public final class PropInteractionCatalog {
 public record InteractionText(String actionBar, String thought) {}

 private PropInteractionCatalog() {}

 public static InteractionText radio(int cycle, boolean powered) {
  if (!powered && cycle != 1 && cycle != 5 && cycle != 10) {
   return new InteractionText(
    "Радиоприёмник · питания нет",
    "Шкала мёртвая. Без сети только сухой щелчок реле."
   );
  }
  return switch (cycle) {
   case 1 -> new InteractionText("104.2 MHz · пустая несущая", "В эфире один ровный шум. Как будто станция ждёт смену.");
   case 2 -> new InteractionText("104.2 MHz · двойной щелчок", "Такое чувство, что там только что положили трубку.");
   case 3 -> new InteractionText("98.6 MHz · сбой сигнала", "Частота лесопилки. Кто-то всё ещё держит кнопку передачи.");
   case 4 -> new InteractionText("98.6 MHz · задержка 3 с", "Я услышал собственный выдох через три секунды.");
   case 5 -> new InteractionText("91.4 MHz · прорыв ветра", "Из динамика тянет холодом, хотя окно закрыто.");
   case 6 -> new InteractionText("91.4 MHz · вчерашний тон", "Этот сигнал калибровки я уже слышал. Даже помеха в том же месте.");
   case 7 -> new InteractionText("87.9 MHz · тишина", "Впервые эфир просто молчит. Странно, но от этого спокойнее.");
   case 8 -> new InteractionText("87.9 MHz · перегрузка", "Стрелка шкалы дёргается быстрее, чем у меня сердце.");
   case 9 -> new InteractionText("104.2 MHz · петля записи", "Фрагмент обрывается ровно перед тем, как я собираюсь ответить.");
   case 10 -> new InteractionText("0.0 MHz · выключено", "Всё. На этой частоте больше некому отвечать.");
   default -> new InteractionText("Радиоприёмник · статический шум", "");
  };
 }

 public static InteractionText phone(int cycle, DispatchOfficePolicy.PhoneState state) {
  return switch (state) {
   case RINGING -> new InteractionText("Телефон · звонит", "В трубке ветер и короткий стук, как по стеклу.");
   case OFF_HOOK -> new InteractionText("Телефон · трубка снята", "Линия открыта. На том конце кто-то дышит — или это просто лента.");
   case IDLE -> switch (cycle) {
    case 1, 2 -> new InteractionText("Телефон · гудка нет", "Провод уходит в снег. Странно, что аппарат вообще чистый.");
    case 3, 4 -> new InteractionText("Телефон · короткий фон", "Кажется, в трубке слышен гул цеха, хотя дверь закрыта.");
    case 5, 6 -> new InteractionText("Телефон · занято", "Линия занята. Кем — в пустой диспетчерской?");
    case 7 -> new InteractionText("Телефон · тишина", "Даже статического треска нет.");
    case 8, 9 -> new InteractionText("Телефон · слабый щелчок", "Как будто кто-то только что нажал рычаг на соседнем посту.");
    case 10 -> new InteractionText("Телефон · отключён", "Аппарат на месте. Выход уже рядом.");
    default -> new InteractionText("Телефон · тишина", "");
   };
  };
 }

 public static InteractionText map(int cycle, DispatchOfficePolicy.MapRouteState route) {
  return switch (route) {
   case NONE -> new InteractionText("Карта леса · меток нет", "Обычная схема участка. Озеро, лесопилка, пост, выезд.");
   case ROUTE_1 -> new InteractionText("Карта леса · маршрут 1", "Кто-то провёл карандашом от моего дома к цеху.");
   case ROUTE_2 -> new InteractionText("Карта леса · маршрут 2", "Линия от поста возвращается к дому рыбака. Так не бывает.");
   case ROUTE_3 -> new InteractionText("Карта леса · финальный выход", "Осталась одна стрелка — прямо за последнюю дверь.");
   case ALL -> new InteractionText("Карта леса · все маршруты", "Все тропы сходятся в одной точке. Как будто лес сложили пополам.");
  };
 }

 public static InteractionText board(int cycle, int shiftIndex) {
  return switch (shiftIndex) {
   case 0 -> new InteractionText("Доска смен · утренняя", "На доске знакомые фамилии. Моя написана в самом низу.");
   case 1 -> new InteractionText("Доска смен · отметка сдвинута", "Фамилия Ильи обведена дважды. Напротив — вчерашняя дата.");
   case 2 -> new InteractionText("Доска смен · ночная закрыта", "Мел свежий. Написано: «Последнему — не оборачиваться».");
   default -> new InteractionText("Доска смен · пусто", "Все смены закрыты. Кроме одной.");
  };
 }

 public static InteractionText transformer(int cycle, boolean powered, boolean fault) {
  if (fault) {
   return new InteractionText(
    "Трансформатор · перегрузка",
    "Корпус дрожит, но снег на нём даже не тает."
   );
  }
  if (powered) {
   return new InteractionText(
    "Трансформатор · под нагрузкой",
    "Ровный низкий гул. Линия тянет к посту и станции."
   );
  }
  return new InteractionText(
   "Трансформатор · обесточен",
   "Тихо. Щиток холодный — питание ещё не подано."
  );
 }

 public static InteractionText mug(int cycle, boolean steaming) {
  if (steaming) {
   return new InteractionText("Кружка · ещё горячая", "Над чаем идёт пар. Кто-то ушёл отсюда меньше минуты назад.");
  }
  return new InteractionText("Кружка · ледяная", "Тонкая корка льда у края. Как будто её оставили вчера.");
 }
}
