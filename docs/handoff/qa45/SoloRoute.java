package review;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;
public class SoloRoute implements ClientModInitializer{
 volatile int t,serverTicks; int previous;
 void log(Object v){System.out.println("QA02 "+t+" "+v);}
 public void onInitializeClient(){net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s->{
 serverTicks++;
 if(t<890||t>=1640||t>=1010&&t<1370)return;
 try{
  var w=s.method_30002();var sp=s.method_3760().method_14571().getFirst();
  boolean home=t<1010;
  var gen=(dev.whiteout.power.DeviceEntity)w.method_8321(home?new class_2338(8404,71,8392):new class_2338(8357,73,8422));
  if(gen==null||field(gen,"operator").get(gen)==null)return;
  long dt=w.method_8510()-field(gen,"epoch").getLong(gen);
  int progress=field(gen,"progress").getInt(gen);
  if(dt>=0&&(home||dev.whiteout.power.WornStarterLogic.hit(dt,progress))){
   log("PULL "+home+" "+progress+" fuel "+gen.fuel);gen.pull(sp);
  }
 }catch(Exception e){log("FAULT "+e);}
});
ClientTickEvents.END_CLIENT_TICK.register(c->{
 try{
 var p=c.field_1724;var s=c.method_1576();

 if(p==null||s==null){if(t>=7900 && ++t>8410 && c.method_18506()==null)c.method_1592();return;}
 if(previous==serverTicks)return;previous=serverTicks;t++;
 if(t%20==0)log(p.method_19538()+" "+c.field_1755);
 if(t==80)c.method_1507(null); if(t==140||t==450||t==1945)class_318.method_22690(c.field_1697,"extra"+t+".png",c.method_1522(),msg->{});
 if(t>=100&&t<=300&&(t-100)%36==0){
 int i=(t-100)/36;var b=new class_2338(7840,67+i/3,8284+i%3);
 log("part "+i+" "+c.field_1687.method_8320(b));
 log(c.field_1761.method_2896(p,class_1268.field_5808,new class_3965(new class_243(7840.9,67.5+i/3,8284.5+i%3),class_2350.field_11036,b,false)));
 }
 if(t>=120&&t<=320&&(t-120)%36==0){
 log("board "+c.field_1755);
 if(t==300&&c.field_1755!=null){
 for(var m:c.field_1755.getClass().getDeclaredMethods())if(m.getName().equals("send")&&m.getParameterCount()==1){m.setAccessible(true);m.invoke(c.field_1755,new Object[]{null});break;}
 }else c.method_1507(null);
 }
 if(t==350)c.method_1507(null);

 if(t==360)s.execute(()->s.method_3734().method_44252(s.method_3739(),"tp @p 8309.5 72 8314.5 0 10"));
 if(t==400){
  var b=new class_2338(8309,73,8316);
  log("thermos "+c.field_1687.method_8320(b));
  log(c.field_1761.method_2896(p,class_1268.field_5808,new class_3965(new class_243(8309.5,73.4,8316.2),class_2350.field_11036,b,false)));
 }
 if(t==460||t==490){
  String key=t==460?"EQUIP":"GOGGLES";
  s.execute(()->{try{
   var m=dev.whiteout.net.WhiteoutNetwork.class.getDeclaredMethod("handle",class_3222.class,dev.whiteout.net.WhiteoutActionPayload.class);
   m.setAccessible(true);m.invoke(null,s.method_3760().method_14571().getFirst(),new dev.whiteout.net.WhiteoutActionPayload(key,new byte[0]));
   var data=dev.whiteout.Store.get(s).data;log(key+" "+data.accessories.size()+" "+data.goggles.size());
  }catch(Exception ex){log(ex);}});
 }
 if(t>=540&&t<2040){
 for(String action:new String[]{"540 8381 73 8366 0 5","625 8411 72 8381 0 12","705 8403 72 8390 0 10","815 8403 72 8390 0 10","1010 8403 72 8390 30 10","1080 8390 72 8425 0 10","1150 8356 73 8433 180 15","1240 8360 73 8421 90 0","1320 8357 74 8421 0 25","1640 8411 72 8385 180 10","1890 8411 78 8385 180 22","1940 8412 78 8384 180 26","1980 8411 78 8385 180 32"}){
  String[] v=action.split(" ");if(t!=Integer.parseInt(v[0]))continue;
  c.method_1507(null);String pos=v[1]+".5 "+v[2]+" "+v[3]+".5 "+v[4]+" "+v[5];
  s.execute(()->s.method_3734().method_44252(s.method_3739(),"tp @p "+pos));
 }
 for(int[] v:new int[][]{{680,8411,72,8383},{750,8402,71,8388},{855,8404,71,8392},{890,8404,71,8392},{1040,8402,72,8392},{1200,8357,72,8432},{1280,8359,73,8421},{1370,8357,73,8422}}){
  if(t!=v[0])continue;
  if(t==750)for(int slot=0;slot<9;slot++)if(p.method_31548().method_5438(slot).method_7960()){p.method_31548().field_7545=slot;break;}
  c.method_1507(null);var b=new class_2338(v[1],v[2],v[3]);log("DEVICE "+b+" "+c.field_1687.method_8320(b));
  c.field_1761.method_2896(p,class_1268.field_5808,new class_3965(new class_243(v[1]+.5,v[2]+(t==750?.84:.5),v[3]+(t==750?.75:.5)),class_2350.field_11036,b,false));
 }
 if(t==775)c.method_1507(null);
 if(t==780){
  log("picked "+p.method_6047());
  for(int slot=0;slot<9;slot++)if(p.method_31548().method_5438(slot).method_31574(dev.whiteout.power.PowerDevices.FUEL))p.method_31548().field_7545=slot;
 }
 if(t==1005)p.method_31548().field_7545=0;
 if(t%50==0||t==1905)class_318.method_22690(c.field_1697,"lake"+t+".png",c.method_1522(),msg->{});
 return;
}
int time=t-1500;
for(String line: new String[]{"540 1 begin 8320 71 8422",
   "565 1 clue15 8409 74 8380",
   "616 1 cross 8320 71 8425",
   "703 2 begin 8704 71 8422",
   "728 2 house 8707 72 8310",
   "776 2 gate 8709 71 8312",
   "824 2 clue15 8708 72 8315",
   "875 2 clue145 8770 73 8420",
   "926 2 clue277 8741 72 8432",
   "977 2 cross 8704 71 8425",
   "1064 3 begin 9088 71 8422",
   "1089 3 mill 9157 72 8421",
   "1137 3 breaker 9153 73 8417",
   "1185 3 call 9154 73 8420",
   "1233 3 clue15 9154 73 8420",
   "1284 3 clue146 9153 73 8417",
   "1335 3 cross 9088 71 8425",
   "1422 4 begin 8320 71 8806",
   "1447 4 entry 8290 73 8724",
   "1496 4 clue 8288 73 8727",
   "1544 4 model 8290 74 8730",
   "1699 4 model 8290 74 8730",
   "1854 4 clue15 8292 74 8730",
   "1905 4 clue153 8287 74 8728",
   "1956 4 cross 8320 71 8809",
   "2043 5 begin 8704 71 8806",
   "2068 5 track 8704 72 8708",
   "2160 5 entry 8690 73 8758",
   "2209 5 clue15 8690 74 8763",
   "2260 5 clue133 8691 74 8761",
   "2311 5 clue263 8691 79 8764",
   "2362 5 cross 8704 71 8809",
   "2449 6 begin 9088 71 8806",
   "2474 6 light 9180 79 8756",
   "2522 6 cabin 9179 72 8767",
   "2570 6 window 9178 72 8765",
   "2655 6 clue15 9177 74 8764",
   "2706 6 clue173 9170 72 8776",
   "2757 6 cross 9088 71 8809",
   "2844 7 begin 8320 71 9190",
   "2869 7 entry 8290 73 9108",
   "2918 7 notice 8288 73 9111",
   "2966 7 model 8290 74 9114",
   "3015 7 replica 8292 74 9114",
   "3063 7 clue15 8287 74 9112",
   "3114 7 clue170 8290 74 9114",
   "3165 7 cross 8320 71 9193",
   "3252 8 begin 8704 71 9190",
   "3277 8 chase 8704 72 9093",
   "3369 8 entry 8716 73 9160",
   "3418 8 clue15 8719 74 9160",
   "3469 8 clue147 8714 73 9160",
   "3520 8 clue295 8716 74 9163",
   "3571 8 cross 8704 71 9193",
   "3658 9 begin 9088 71 9190",
   "3683 9 entry 9100 73 9160",
   "3808 9 panel 9100 74 9163",
   "3911 9 side 9106 73 9159",
   "3959 9 clue15 9103 74 9160",
   "4010 9 clue166 9100 74 9163",
   "4061 9 cross 9088 71 9193",
   "4148 10 begin 8320 71 9574",
   "4173 10 entry 8320 73 9584",
   "4222 10 clue15 8316 74 9590",
   "4273 10 clue149 8320 74 9589",
   "4324 10 knock 8313 73 9593",
   "4450 10 left 8318 74 9589"}){
 String[] a=line.split(" ");int age=time-Integer.parseInt(a[0]);
 if(age<0||age>85)continue;
 int n=Integer.parseInt(a[1]),x=Integer.parseInt(a[3]),y=Integer.parseInt(a[4]),z=Integer.parseInt(a[5]);
 String k=a[2];boolean cross=k.equals("cross"),start=k.equals("begin");
 if(age==0){c.method_1507(null);s.execute(()->{try{
 var f=dev.whiteout.power.SignalStory.class.getDeclaredField("RUNS");f.setAccessible(true);
 var run=((java.util.Map)f.get(null)).get(s);Object state=field(run,"state").get(run);
 int cycle=field(state,"cycle").getInt(state);
 var sp=s.method_3760().method_14571().getFirst();
 log("ROUTE "+n+" "+k+" actual="+cycle+" step="+field(state,"step").get(state)+" done="+dev.whiteout.power.Investigation.pending(cycle,(java.util.Set)field(state,"events").get(state))+" at="+sp.method_19538()+" delayed="+field(state,"delayed").get(state));
 if(start&&n==1){
  for(var m:dev.whiteout.power.LakeStory.class.getDeclaredMethods())if(m.getName().equals("scene")&&m.getParameterCount()==1){
   m.setAccessible(true);Object lake=m.invoke(null,s.method_30002());
   for(String key:new String[]{"thermosTaken","stage","tracksFound","finalPhase","reserveUnlocked","reserveKey"})log("LAKE "+key+" "+field(lake,key).get(lake));break;
  }
 }
 if(start&&n!=cycle){log("FAULT cycle "+n);t=7899;return;}
 s.method_3734().method_44252(s.method_3739(),"tp @p "+(x+.5)+" "+(y+(start||cross?0:.5))+" "+(z+.5)+" 0 85");
 }catch(Exception e){log("FAULT "+e);}});}
 if(cross&&age==20)s.execute(()->s.method_3734().method_44252(s.method_3739(),"tp @p "+(x+.5)+" "+y+" "+(z+2.5)+" 0 4"));
 if(age==29&&!start&&!cross&&!java.util.Set.of("entry","window","mill","house","track","cabin","chase","side").contains(k)){
 var b=new class_2338(x,y,z);log("USE "+n+" "+k+" "+c.field_1687.method_8320(b));
 c.field_1761.method_2896(p,class_1268.field_5808,new class_3965(new class_243(x+.5,y+.2,z+.5),class_2350.field_11036,b,false));
 }
 if(age==41&&java.util.Set.of("knock","panel","left").contains(k)||age==78&&k.equals("left"))s.execute(()->{try{
 var f=dev.whiteout.power.SignalStory.class.getDeclaredField("RUNS");f.setAccessible(true);var run=((java.util.Map)f.get(null)).get(s);
 var offer=((java.util.Map)field(run,"offers").get(run)).values().iterator().next();
 var choices=(java.util.Map<?,?>)field(offer,"choices").get(offer);
 for(var m:run.getClass().getDeclaredMethods())if(m.getName().equals("select")){
  m.setAccessible(true);for(var key:choices.keySet())if((k.equals("knock")?"knock/2":k.equals("panel")?"tape/off":age==41?"choose/first":"commit/first").equals(choices.get(key)))m.invoke(run,s.method_3760().method_14571().getFirst(),field(offer,"nonce").get(offer),key);
 }
 }catch(Exception e){log("FAULT "+e);}});
 if(age==40&& (start||k.equals("track")||k.equals("chase")||k.equals("left")||k.equals("cross")))class_318.method_22690(c.field_1697,"c"+n+k+".png",c.method_1522(),message->{});
 }
 if(time==4530)c.method_1507(null);
 if(time==4490||time==4510||time==4720||time==5270||time==5420||time==5790||time==6100||time==6360)class_318.method_22690(c.field_1697,"final"+t+".png",c.method_1522(),message->{});
 if(t==7900){log("END "+c.field_1755);s.method_3747(false);c.method_18099();c.method_1507(new class_442());}
 }catch(Throwable e){log(e);}
 });}
 static java.lang.reflect.Field field(Object obj,String key)throws Exception{var f=obj.getClass().getDeclaredField(key);f.setAccessible(true);return f;}
}
