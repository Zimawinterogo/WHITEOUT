package dev.whiteout.power;

import java.util.List;

/** Stable lake-chapter IDs and grounded fallback lines. */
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
  new Entry(THERMOS,"Чёрт, термос забыл. Обещал же сегодня занести."),
  new Entry(TRACKS,"Следы свежие, левую ногу волочит. Уходят за лесопилку — может, ещё догоню."),
  new Entry(ARRIVAL,"Ну и дубак. Хоть бы дома был."),
  new Entry(LOCKED_DOOR,"Опять заело, даже не щёлкает. Ладно, пойду генератор гляну."),
  new Entry(FOUND_GENERATOR,"Глухо. Может, просто бензин кончился?"),
  new Entry(FAILED_START,"Да чтоб тебя, даже не схватывает."),
  new Entry(TO_SAWMILL,"На лесопилке вроде запасной стоял. Опять по этому снегу тащиться."),
  new Entry(SAWMILL_ARRIVAL,"И тут света нет."),
  new Entry(BRICK_ROOM,"Нужен резервный генератор. О, ключ на бочке — «Генераторная»."),
  new Entry(RESERVE_STARTED,"Завёлся. Теперь к рыбаку."),
  new Entry(DECAYED_HOUSE,"Какого хрена. Я ж вчера тут был, пол целый был."),
  new Entry(GLASS_FINALE,"Стекло! Наверху — эй, ты там?")
 );
 public static List<Entry> entries(){return ENTRIES;}
 public static String defaultText(String id){
  if(id==null)return null;
  for(Entry entry:ENTRIES)if(entry.id().equals(id))return entry.text();
  return null;
 }
 public static boolean isLakeId(String id){return defaultText(id)!=null;}
}