package dev.whiteout.power;

import java.util.List;

/** Bounded chronological history of entries actually delivered in one SOLO run. */
public final class NarrativeHistory {
 public static final int LIMIT=256;
 private NarrativeHistory(){}
 public record Entry(int cycle,String kind,String speaker,String text){}
 public static boolean append(List<Entry> entries,int cycle,String kind,String speaker,String text){
  if(cycle<1||cycle>10||!("dialogue".equals(kind)||"note".equals(kind))
    ||speaker==null||speaker.length()>128||text==null||text.isBlank()||text.length()>512)return false;
  var entry=new Entry(cycle,kind,speaker,text);
  if(entries.contains(entry))return false;
  while(entries.size()>=LIMIT)entries.removeFirst();
  entries.add(entry);return true;
 }
 public static int index(int requested,int total){return total<=0?0:Math.max(0,Math.min(total-1,requested));}
}
