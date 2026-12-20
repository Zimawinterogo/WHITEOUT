package review;
import dev.whiteout.power.GlassFrostOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;
public class ThreatCheck implements ClientModInitializer {
 int t;
 public void onInitializeClient(){ClientTickEvents.END_CLIENT_TICK.register(c->{
  var p=c.field_1724;var s=c.method_1576();
  if(p==null||s==null){if(t>=1080 && ++t>1610 && c.method_18506()==null)c.method_1592();return;}
  t++;
  if(t%40==0)System.out.println("REJOIN "+t+" "+p.method_19538()+" "+c.field_1755+" wipe="+GlassFrostOverlay.canWipe());
  if(t==140)s.execute(()->s.method_3734().method_44252(s.method_3739(),"tp @p 7837.5 66.1 8284.5 -90 0"));
  if(t==250){
   var b=new class_2338(7840,67,8284);
   c.field_1761.method_2896(p,class_1268.field_5808,new class_3965(new class_243(7840.9,67.5,8284.5),class_2350.field_11036,b,false));
  }
  if(t==285||t==440||t==510)class_318.method_22690(c.field_1697,"replay"+t+".png",c.method_1522(),msg->{});
  if(t==305&&c.field_1755!=null){
   try{
    for(var m:c.field_1755.getClass().getDeclaredMethods())if(m.getName().equals("send")&&m.getParameterCount()==1){m.setAccessible(true);m.invoke(c.field_1755,new Object[]{null});break;}
   }catch(Exception ex){throw new RuntimeException(ex);}
  }
  if(t==360)c.method_1507(null);
  if(t==460)System.out.println("REPLAY thermos "+c.field_1687.method_8320(new class_2338(8309,73,8316)));
  if(t==540||t==790){
   int n=t==540?5:8;
   c.method_1507(null);s.execute(()->{try{
    var f=dev.whiteout.power.SignalStory.class.getDeclaredField("RUNS");f.setAccessible(true);
    var run=((java.util.Map)f.get(null)).get(s);
    var r=run.getClass().getDeclaredField("state");r.setAccessible(true);var state=r.get(run);
    for(String key:new String[]{"cycle","step"}){var v=state.getClass().getDeclaredField(key);v.setAccessible(true);v.setInt(state,key.equals("cycle")?n:0);}
    s.method_3734().method_44252(s.method_3739(),"tp @p 8704.5 72.5 "+(n==5?"8708.5":"9093.5")+" 0 0");
   }catch(Exception e){System.out.println("FAULT "+e);}});
  }
  if(t>=560&&t<1070&&t%20==0){
    s.execute(()->{try{
     var f=dev.whiteout.power.SignalStory.class.getDeclaredField("RUNS");f.setAccessible(true);
     var run=((java.util.Map)f.get(null)).get(s);var r=run.getClass().getDeclaredField("state");r.setAccessible(true);var state=r.get(run);
     var id=state.getClass().getDeclaredField("actor");id.setAccessible(true);
     var events=state.getClass().getDeclaredField("events");events.setAccessible(true);
     if(id.get(state)!=null){var actor=s.method_30002().method_14190((java.util.UUID)id.get(state));
      if(actor!=null)System.out.println("SIGHT "+t+" "+actor.method_19538()+" seen="+events.get(state).toString().contains("seen.echo."+(t<790?5:8)));}
    }catch(Exception ex){System.out.println("FAULT "+ex);}});
    System.out.println("ACTOR "+t+" "+dev.whiteout.client.WhiteoutClient.viewDistance+" "+c.method_47599());
    class_318.method_22690(c.field_1697,"threat"+t+".png",c.method_1522(),msg->{});
  }
  if(t==1080){s.method_3747(false);c.method_18099();c.method_1507(new class_442());}
 });}
}
