package dev.whiteout.power;

/** Deterministic chapter rules, independent of Minecraft and render frame rate. */
public final class LakeStoryPolicy {
 private LakeStoryPolicy() {}
 public static boolean inStart(double x,double y,double z) {
  return Math.abs(x-8381)<=3&&Math.abs(y-72)<=3&&Math.abs(z-8366)<=3;
 }
 /** Walkable interior of the brick generator room, verified against the save. */
 public static boolean inBrickRoom(double x,double y,double z){
  return x>=8354&&x<8358&&y>=72&&y<75&&z>=8432&&z<8437;
 }
 public static int afterPull(int stage,boolean fueled,int pulls) {
  return stage==3&&fueled&&pulls>=3?4:stage;
 }
 public static int afterPanel(int stage,boolean attempted) {return stage==4&&attempted?5:stage;}
 public enum Target { START, THERMOS, DOOR, HOME_GEN, PANEL, BRICK, KEY, LOCK, RESERVE, WINDOW, EXIT, WAIT }
 public static Target target(int stage,boolean intro,boolean taken,boolean key,boolean unlocked,boolean tracks){
  return switch(stage){
   case 0 -> taken?Target.DOOR:intro?Target.THERMOS:Target.START;
   case 1,9 -> Target.DOOR;
   case 2,3 -> Target.HOME_GEN;
   case 4 -> Target.PANEL;
   case 5,6 -> Target.BRICK;
   case 7,8 -> unlocked?Target.RESERVE:key?Target.LOCK:Target.KEY;
   case 11 -> tracks?Target.EXIT:Target.WINDOW;
   default -> Target.WAIT;
  };
 }
 public static boolean canVisitBrick(int stage){return stage==5||stage==6;}
 public static boolean reserveAllowed(int stage,boolean unlocked){return stage>8||stage==8&&unlocked;}
 public static boolean transition(int from,int to){
  return switch(from){case 0,1,2,3,4,5,8,9,10 -> to==from+1;case 6 -> to==8;default -> false;};
 }
 public static boolean shouldRestore(boolean matchesBefore,boolean matchesAfter,boolean hasBlockEntity){return !hasBlockEntity&&!matchesBefore&&matchesAfter;}
 public static String objective(int stage) {
  if(stage>=2&&stage<=4)return "Найти генератор";
  if(stage==5)return "Добраться до лесопилки";
  if(stage>=6&&stage<=8)return "Восстановить электроснабжение";
  return stage==9?"Вернуться к дому":"";
 }
 public static String description(String goal) {
  return switch(goal) {
   case "Забрать термос", "Забрать термос со стола" -> "Заберите термос с комода между окнами.";
   case "Вернуть термос рыбаку", "Вернуть термос рыбаку (через мост)", "Подойди к дому рыбака через мост" -> "Дойдите до дома рыбака у речки через мост.";
   case "Осмотреть свой дом" -> "Проверьте вещи в доме перед выходом к рыбаку.";
   case "Найди топливо рядом с генератором" -> "Осмотрите участок возле генератора у дома рыбака.";
   case "Запусти генератор у дома рыбака" -> "Попробуйте завести генератор после заправки.";
   case "Проверь щиток в доме рыбака" -> "Осмотрите электрощиток на стене дома.";
   case "Пройди к кирпичному цеху на лесопилке" -> "Направьтесь по тропе к кирпичному цеху за домом.";
   case "Найди ключ на бочке у цеха" -> "Осмотрите бочки у входа в кирпичный цех.";
   case "Открой генераторную на лесопилке" -> "Используйте найденный ключ на двери генераторной.";
   case "Запусти резервный генератор в цехе" -> "Включите резервный генератор внутри цеха.";
   case "Подняться к окну", "Поднимись к разбитому окну наверху" -> "Подойдите к разбитому окну наверху и посмотрите вниз.";
   case "Выйти из леса", "Иди по следам за лесопилку" -> "Идите по следам к проходу за лесопилкой.";
   case "Цикл 2" -> "Следы уходят дальше в лес.";
   case "Найти генератор" -> "Осмотрите участок возле дома рыбака.";
   case "Добраться до лесопилки" -> "Пройдите к лесопилке за домом.";
   case "Восстановить электроснабжение" -> "Выясните причину отключения света.";
   case "Вернуться к дому" -> "Вернитесь к рыбаку и проверьте дом.";
   default -> "";
  };
 }
 public static double ease(double value) {double t=Math.max(0,Math.min(1,value));return t*t*(3-2*t);}
 public static double opacity(double seconds) {return ease(seconds/.5)*(1-ease((seconds-8.3)/1.2));}
 public static double descriptionOpacity(double seconds) {return ease((seconds-.5)/.7)*opacity(seconds);}
 public static boolean finished(double seconds) {return seconds>=9.5;}
}
