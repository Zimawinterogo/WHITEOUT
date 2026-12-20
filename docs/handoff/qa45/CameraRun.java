package review;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.*;
public class CameraRun implements ClientModInitializer {
 int ticks;
 String[] views={"7833 68 8272 -10 -6","8280 77 8345 135 10","8361 79 8344 -86 16","8320 73 8416 175 3","8320 74 8422 -6 6","8237 73.4 8388 42 6","8310 72 8309 0 0","8402 73 8393 180 12","8385 73 8417 -40 7","8320 72 8318 180 0"};
 void command(class_310 client,String line){
  var server=client.method_1576();
  server.execute(()->server.method_3734().method_44252(server.method_3739(),line));
 }
 long last;
 java.util.List<Double> samples=new java.util.ArrayList<>();
 public void onInitializeClient(){
  WorldRenderEvents.END.register(ctx->{
   long now=System.nanoTime();
   if(last!=0)samples.add((now-last)/1e6);
   last=now;
  });
  ClientTickEvents.END_CLIENT_TICK.register(client->{
   if(client.field_1724==null||client.method_1576()==null){if(ticks>100 && ++ticks>views.length*120+560 && client.method_18506()==null)client.method_1592();return;}
   client.field_1690.field_1842=true;
   if(++ticks==25){
    client.method_1507(null); command(client,"whiteout debug story pause");command(client,"gamemode spectator @p");
    command(client,"weather clear");command(client,"time set 3000");command(client,"gamerule doDaylightCycle false");
   }
   if(ticks<60)return;
   int index=(ticks-60)/120,k=(ticks-60)%120;
   if(index>=views.length){client.method_1576().method_3747(false);client.method_18099();client.method_1507(new class_442());return;}
   if(k==0)command(client,"tp @p "+views[index]);
   if(k==65){last=0;samples.clear();}
   if(k==116&&samples.size()>0){
    samples.sort(null);double avg=samples.stream().mapToDouble(Double::doubleValue).average().getAsDouble();
    System.out.println("MATCH "+index+" "+samples.size()+" "+1000/avg+" "+avg+" "+samples.get((int)(samples.size()*.95))+" "+dev.whiteout.client.WhiteoutClient.viewDistance+" "+dev.whiteout.client.WhiteoutClient.fogAmount+" "+dev.whiteout.power.ForestEffort.covered(client.field_1724));
    class_318.method_22690(client.field_1697,"view"+index+".png",client.method_1522(),message->{});
   }
  });
 }
}
