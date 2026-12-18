package dev.whiteout.power;

import java.util.Set;

/**
 * Gradual, non-spoiling navigation hints for mandatory beats in cycles 1..10.
 * Fires only after sustained inactivity; never exposes optional events or markers.
 */
public final class NavigationHintPolicy {
 public static final int OBSERVATION_SECONDS = 60;
 public static final int DIRECTION_SECONDS = 120;

 private NavigationHintPolicy(){}

 public record Hint(String key, int stage, String speaker, String text){}

 /**
  * Returns a contextual hint if the player has been stuck on the current mandatory beat
  * long enough and has not already received that stage's hint.
  */
 public static Hint nextHint(int cycle, int step, int idleSeconds, Set<String> shownKeys){
  if(cycle<1||cycle>10||step<0||idleSeconds<OBSERVATION_SECONDS)return null;
  int stage = idleSeconds>=DIRECTION_SECONDS ? 2 : 1;
  String key = cycle+":"+step+":"+stage;
  if(shownKeys!=null&&shownKeys.contains(key))return null;
  String text = textFor(cycle, step, stage);
  if(text.isEmpty())return null;
  return new Hint(key, stage, "Я", text);
 }

 private static String textFor(int cycle, int step, int stage){
  return switch(cycle){
   case 1 -> stage==1 ? "Кажется, отсюда видно, куда уходит след." : "Если держаться следов у кромки леса, выйду на тропу.";
   case 2 -> step==0
    ? (stage==1 ? "Снег у калитки сдвинут совсем недавно." : "Стоит подойти ближе к двору дома и посмотреть у калитки.")
    : (stage==1 ? "Звук всё-таки идёт со стороны дома." : "Подойду к калитке — оттуда слышно лучше.");
   case 3 -> step==0
    ? (stage==1 ? "Свет и гул идут с одной стороны — не из леса." : "Попробую подойти к проходной цеха на звук станков.")
    : (stage==1 ? "На стене у входа что-то вроде переговорной панели." : "Нужно проверить вызов смены прямо у проходной.");
   case 4 -> step==0
    ? (stage==1 ? "На столе внутри должно быть что-то от Ильи." : "Зайду в здание лесничества и осмотрю стол.")
    : step==1
     ? (stage==1 ? "Карта и куртка здесь — значит, и записи рядом." : "Посмотрю журнал Ильи в лесничестве.")
     : (stage==1 ? "Модель связи стоит совсем рядом с журналом." : "Проверю пост через старую модель связи.");
   case 5 -> step==0
    ? (stage==1 ? "В метели легко сбиться, если не смотреть на лампы." : "Держусь линии белых меток до следующей лампы.")
    : (stage==1 ? "Свет вышки уже близко, ветер там слабее." : "Иду к освещённому посту под вышкой.");
   case 6 -> step==0
    ? (stage==1 ? "С поста дорога должна быть видна целиком." : "Осмотрю дорогу от окна поста.")
    : step==1
     ? (stage==1 ? "Где-то по тропе стоит знакомый дом." : "Пойду обратно к дому, где мы сидели вчера.")
     : (stage==1 ? "Со стеклом что-то не так — надо взглянуть ближе." : "Подойду прямо к окну дома.");
   case 7 -> step==0
    ? (stage==1 ? "В такую погоду лучше зайти под крышу." : "Сервисный домик рядом — зайду погреться.")
    : (stage==1 ? "Если здесь кто-то бывал, он оставил записку на виду." : "Прочитаю памятку внутри сервисного домика.");
   case 8 -> step==0
    ? (stage==1 ? "На просеке мелькает сигнальный огонь." : "Двигаюсь прямо на огонь вдоль просеки.")
    : (stage==1 ? "Дверь станции уже рядом." : "Нужно добраться до входа на станцию.");
   case 9 -> step==0
    ? (stage==1 ? "Внутри станции ровно гудят лампы." : "Зайду в зал передачи.")
    : step==1
     ? (stage==1 ? "Где-то здесь панель управления передачей." : "Попробую отключить передачу на панели станции.")
     : (stage==1 ? "Показалось, что рядом кто-то прошёл." : "Проверю, куда ушёл человек от станции.");
   case 10 -> stage==1 ? "Тропа всё равно ведёт к одной двери." : "Подойду к двойным створкам в конце тропы.";
   default -> "";
  };
 }
}