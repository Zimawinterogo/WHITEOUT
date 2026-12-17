package dev.whiteout.power;

import com.google.gson.*;
import dev.whiteout.Zone;
import java.util.*;

/** Changes only the top-level enabled flag; no mutation of input zones. */
public final class ZoneBulkPolicy {
 private ZoneBulkPolicy(){}
 public static JsonObject snapshot(List<Zone> zones){
  JsonObject root=new JsonObject(),flags=new JsonObject();
  for(Zone z:zones)if(z!=null&&z.id!=null)flags.addProperty(z.id,z.enabled);
  root.add("enabledZones",flags);return root;
 }
 public static int setAll(JsonObject snapshot,boolean enabled){
  int changed=0;
  for(var entry:snapshot.getAsJsonObject("enabledZones").entrySet())
   if(entry.getValue().getAsBoolean()!=enabled){entry.setValue(new JsonPrimitive(enabled));changed++;}
  return changed;
 }
 public static List<Zone> apply(List<Zone> zones,JsonObject snapshot){
  JsonObject flags=snapshot.getAsJsonObject("enabledZones");
  List<Zone> next=new ArrayList<>(zones.size());
  for(Zone z:zones){
   if(z==null||z.id==null||!flags.has(z.id)||z.enabled==flags.get(z.id).getAsBoolean()){next.add(z);continue;}
   Zone copy=z.copy();copy.enabled=flags.get(z.id).getAsBoolean();next.add(copy);
  }
  return next;
 }
}
