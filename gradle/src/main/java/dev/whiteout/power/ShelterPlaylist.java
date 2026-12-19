package dev.whiteout.power;

import dev.whiteout.Zone;
import java.util.Objects;
import java.util.regex.Pattern;

/** Only the repeated slot-14 template shipped with the SOLO map is a playlist. */
public final class ShelterPlaylist {
 private static final Pattern TEMPLATE=Pattern.compile("(Дом|Рыбак|Станция|Лесничество|Резерв|Цех) · (0[1-9]|10)");
 private Zone view;
 private Zone source;
 private String sourceName;
 private int first;
 public Zone select(Zone zone){
  if(zone==null||zone.music!=14||!zone.enabled||!zone.shelter||!zone.repeat||zone.priority!=40||zone.name==null)return zone;
  if(source!=zone||!Objects.equals(sourceName,zone.name)){
   var m=TEMPLATE.matcher(zone.name);
   if(!m.matches())return zone;
   int place=switch(m.group(1)){
    case "Дом"->0;case "Рыбак"->1;case "Станция"->2;case "Лесничество"->3;case "Резерв"->4;default->5;
   };
   int start=1+(6+place+Integer.parseInt(m.group(2))-1)%7;
   if(view==null||!Objects.equals(view.id,zone.id)||first!=start){
    view=new Zone();view.id=zone.id;view.name=zone.name;view.music=first=start;
   }
   source=zone;sourceName=zone.name;
  }
  // ZoneAudio reads only these playback fields. Never mutate the shared map snapshot.
  view.repeat=true;view.volume=zone.volume;view.delay=zone.delay;
  return view;
 }
 public void ended(Zone current,boolean interrupted){
  if(view!=null&&current==view&&!interrupted)view.music=view.music%7+1;
 }
}
