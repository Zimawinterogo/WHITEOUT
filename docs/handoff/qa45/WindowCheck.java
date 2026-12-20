package review;
import dev.whiteout.client.DialogueManager;
import dev.whiteout.client.DialogueScreen;
import dev.whiteout.power.StoryDialogueHud;
import dev.whiteout.power.GlassFrostOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;
public class WindowCheck implements ClientModInitializer {
 int t;
 public void onInitializeClient(){ClientTickEvents.END_CLIENT_TICK.register(c->{
  var p=c.field_1724;var s=c.method_1576();
  if(p==null||s==null){if(t>=900 && ++t>1430 && c.method_18506()==null)c.method_1592();return;}
  t++;
  if(t%40==0)System.out.println("REJOIN "+t+" "+p.method_19538()+" "+c.field_1755+" wipe="+GlassFrostOverlay.canWipe());
  if(t==250){
   var b=new class_2338(7840,67,8284);
   c.field_1761.method_2896(p,class_1268.field_5808,new class_3965(new class_243(7840.9,67.5,8284.5),class_2350.field_11036,b,false));
  }
  if(t==300){c.method_1507(null);s.execute(()->{
   for(String cmd:new String[]{"whiteout debug story pause","gamemode spectator @p","tp @p 8412.5 78 8384.5 180 26"})s.method_3734().method_44252(s.method_3739(),cmd);
  });}
  if(t==450)s.execute(()->s.method_3734().method_44252(s.method_3739(),"tp @p 8412.5 78 8384.5 180 26"));
  if(t==600){
   try{
    var pause=Class.forName("dev.whiteout.power.LakeStoryClient").getDeclaredField("paused");
    pause.setAccessible(true);pause.setBoolean(null,false);
   }catch(Exception e){throw new IllegalStateException(e);}
   var line=new DialogueManager.Line("Я","Следы свежие, левую ногу волочит. Уходят за лесопилку — может, ещё догоню.","Я",0xFFE1E8F3,"player","",java.util.List.of(),null);
   var script=new DialogueManager.Script("whiteout_signal",java.util.List.of(),java.util.List.of(),java.util.List.of(line));
   StoryDialogueHud.route(c,new DialogueScreen(script,null,140));
  }
  if(t==120||t==280||t==570||t==630||t==840)class_318.method_22690(c.field_1697,"ui"+t+".png",c.method_1522(),msg->{});
  if(t==900){s.method_3747(false);c.method_18099();c.method_1507(new class_442());}
 });}
}
