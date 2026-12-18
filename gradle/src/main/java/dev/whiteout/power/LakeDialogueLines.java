package dev.whiteout.power;

import java.util.List;

/** Stable lake-chapter IDs and verbatim author-provided fallback lines. */
public final class LakeDialogueLines {
 private LakeDialogueLines(){}
 public static final String ARRIVAL="lake_01_arrival";
 public static final String LOCKED_DOOR="lake_02_locked_door";
 public static final String FOUND_GENERATOR="lake_03_found_generator";
 public static final String FAILED_START="lake_04_failed_start";
 public static final String TO_SAWMILL="lake_05_to_sawmill";
 public static final String SAWMILL_ARRIVAL="lake_06_sawmill_arrival";
 public static final String BRICK_ROOM="lake_07_brick_room";
 public static final String RESERVE_STARTED="lake_08_reserve_started";
 public static final String DECAYED_HOUSE="lake_09_decayed_house";
 public static final String GLASS_FINALE="lake_10_glass_finale";
 public static final String THERMOS="lake_11_thermos", TRACKS="lake_12_tracks";
 public record Entry(String id,String text){}
 private static final List<Entry> ENTRIES=List.of(
  new Entry(THERMOS,"Блин, термос. Обещал же сегодня занести."),
  new Entry(TRACKS,"Следы… Левую ногу тащил. Уходят за лесопилку. Если потороплюсь, догоню."),
  new Entry(ARRIVAL,"Холодина, блин. Надеюсь, он дома."),
  new Entry(LOCKED_DOOR,"Опять заело?.. Даже не щёлкает. Пойду гляну, что там с генератором."),
  new Entry(FOUND_GENERATOR,"Вот же… Может, просто бензин кончился?"),
  new Entry(FAILED_START,"Да чтоб тебя. Даже не схватывает."),
  new Entry(TO_SAWMILL,"На лесопилке вроде был запасной. Блин, опять через этот снег."),
  new Entry(SAWMILL_ARRIVAL,"Света нет и здесь…"),
  new Entry(BRICK_ROOM,"Надо найти резервный генератор. А вот и ключ на бочке… «Верхний настил»."),
  new Entry(RESERVE_STARTED,"Завёлся, чёрт! Теперь обратно к рыбаку."),
  new Entry(DECAYED_HOUSE,"Какого хрена… Я вчера тут был. Пол был целый."),
  new Entry(GLASS_FINALE,"Стекло… Наверху! Эй, ты там?")
 );
 public static List<Entry> entries(){return ENTRIES;}
 public static String defaultText(String id){
  if(id==null)return null;
  for(Entry entry:ENTRIES)if(entry.id().equals(id))return entry.text();
  return null;
 }
 public static boolean isLakeId(String id){return defaultText(id)!=null;}
}
