import com.google.gson.*;
import dev.whiteout.*;
import dev.whiteout.power.*;
import java.util.*;

public final class ZoneBulkPolicyTest {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static Zone zone(String id,boolean enabled){
  Zone z=new Zone();z.id=id;z.name="zone-"+id;z.enabled=enabled;return z;
 }
 public static void main(String[] args){
  Zone a=zone("a",true),b=zone("b",false),c=zone("c",true);
  List<Zone> input=List.of(a,b,c);
  JsonObject before=ZoneBulkPolicy.snapshot(input),off=before.deepCopy();
  check(ZoneBulkPolicy.setAll(off,false)==2,"two changed");
  check(ZoneBulkPolicy.setAll(off,false)==0,"idempotent disable");
  List<Zone> disabled=ZoneBulkPolicy.apply(input,off);
  check(disabled.stream().noneMatch(z->z.enabled),"all off");
  check(a.enabled&&!b.enabled&&c.enabled,"original objects retained");
  for(int i=0;i<input.size();i++){
   JsonObject original=Store.GSON.toJsonTree(input.get(i)).getAsJsonObject();
   JsonObject changed=Store.GSON.toJsonTree(disabled.get(i)).getAsJsonObject();
   original.remove("enabled");changed.remove("enabled");
   check(original.equals(changed),"other fields unchanged");
  }
  EditorDelta delta=new EditorDelta(before,off);
  List<Zone> live=new ArrayList<>(disabled);Zone added=zone("new",true);live.add(added);
  List<Zone> restored=ZoneBulkPolicy.apply(live,delta.undo(ZoneBulkPolicy.snapshot(live)));
  check(restored.get(0).enabled&&!restored.get(1).enabled&&restored.get(2).enabled,"restore mixed state");
  check(restored.get(3)==added&&added.enabled,"unrelated newly added zone unchanged");
  JsonObject conflict=ZoneBulkPolicy.snapshot(disabled);
  conflict.getAsJsonObject("enabledZones").addProperty("a",true);
  try{delta.undo(conflict);throw new AssertionError("conflicting edit accepted");}
  catch(IllegalStateException expected){}
  JsonObject on=ZoneBulkPolicy.snapshot(restored);
  check(ZoneBulkPolicy.setAll(on,true)==1,"one changed on enable");
  check(ZoneBulkPolicy.apply(restored,on).stream().allMatch(z->z.enabled),"all on");
  System.out.println("PASS ZoneBulkPolicyTest: flags only, no-op, mixed undo, conflict, added zone");
 }
}
