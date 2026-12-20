import dev.whiteout.power.LoopPolicy;
import java.nio.file.*;
import java.util.regex.*;

public class LoopPolicyTest {
 static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 static void target(int from,int cycle,boolean arrived,boolean member,int want){
  int got=LoopPolicy.target(from,cycle,arrived,member);
  check(got==want,"target "+from+"/"+cycle+": "+got+" != "+want);
 }
 static int number(String block,String key){
  var m=Pattern.compile("\""+key+"\"\\s*:\\s*(-?\\d+)").matcher(block);
  check(m.find(),"нет поля "+key);return Integer.parseInt(m.group(1));
 }
 public static void main(String[] args)throws Exception{
  var first=java.util.Set.of("a");
  check(LoopPolicy.partyArrived(first,"a",""),"solo exits immediately");
  check(!LoopPolicy.partyArrived(first,"a","b"),"first DUO arrival cannot close lake");
  check(!LoopPolicy.partyArrived(first,"b","a"),"either player may lead");
  check(LoopPolicy.partyArrived(java.util.Set.of("a","b"),"a","b"),"second arrival releases party");
  for(int c=1;c<=10;c++){
   check(LoopPolicy.assignedPlot(c,true)==Math.min(10,c+1),"waiting player bounds");
   check(LoopPolicy.assignedPlot(c,false)==c,"trailing player bounds");
  }
  for(int c=1;c<=10;c++){
   int x=8320+(c-1)%3*384,z=8320+(c-1)/3*384;
   for(int side=-10;side<=8;side++){
    check(LoopPolicy.beyondPostSensor(c,x+side,z+108)==(c<10),"post bypass or load behind gate");
    check(!LoopPolicy.beyondPostSensor(c,x+side,z+106),"road crossing must reach ForestLoop");
   }
   check(!LoopPolicy.beyondPostSensor(c,x,z+101),"safe return outside guard");
   check(!LoopPolicy.beyondPostSensor(c,x+37,z+115),"workshop must remain accessible");
   check(LoopPolicy.overflow(c,x,z+124.5,true)<0&&LoopPolicy.overflow(c,x,z+127,true)>0,"relocated post");
   check(LoopPolicy.overflow(c,x,z+105)<0,"exit corridor");
   check(LoopPolicy.overflow(c,x+37,z+112)<0,"brick workshop");
   check(LoopPolicy.overflow(c,x+126,z)>0,"east edge");
   check((LoopPolicy.overflow(c,x,z+120)<0)==(c==10),"final extension");
  }
  check(!LoopPolicy.bypassRoute(false,true,true),"creative participant must commit crossings");
  check(!LoopPolicy.bypassRoute(false,false,true),"survival participant must pass gates");
  check(LoopPolicy.bypassRoute(true,false,true),"spectator inspection");
  check(LoopPolicy.bypassRoute(false,true,false),"outside story editor");
  target(3,3,false,true,3);
  target(4,3,true,true,4);
  target(4,3,false,true,3);
  target(2,5,false,true,5);
  target(7,3,true,true,3);
  target(10,10,false,true,10);
  target(1,5,false,false,1);
  target(6,2,true,false,6);
  check(LoopPolicy.plotAt(8310.5,8309.5)==1,"first plot");
  check(LoopPolicy.plotAt(8704.5,8217.5)==2,"second arrival");
  check(LoopPolicy.plotAt(8320.5,8601.5)==4,"row wrap");
  check(LoopPolicy.arrived(3,8320.5,8601.5),"verified arrival after row wrap");
  check(!LoopPolicy.arrived(3,9088.5,8424.5),"cancelled teleport cannot advance");
  check(!LoopPolicy.arrived(10,8704.5,9377.5),"plot eleven never advances story");
  check(LoopPolicy.needsLocationRecovery(3,8704.5,8310.5),"stale previous plot");
  check(LoopPolicy.needsLocationRecovery(2,9088.5,8217.5),"uncommitted next plot");
  check(!LoopPolicy.needsLocationRecovery(2,8704.5,8310.5),"same plot");
  check(!LoopPolicy.needsLocationRecovery(2,0,0),"outside map not guessed");
  check(LoopPolicy.plotAt(Double.NaN,8310)==0,"non-finite");

  // Сверка точек возврата с картой. Запуск из папки gradle; проверяются координаты, не блоки.
  Path world=Path.of(System.getProperty("whiteout.testWorld","../saves/world"));
  String sites=Files.readString(world.resolve("whiteout-signal-sites.json"));
  var road=Pattern.compile("\"10\"\\s*:\\s*\\{[^}]*?\"road\"\\s*:\\s*\\[\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*,\\s*(-?\\d+)").matcher(sites);
  check(road.find(),"нет 10/road");
  double[] spare=LoopPolicy.point(10);
  check(LoopPolicy.plotAt(spare[0],spare[2])==10,"fallback on plot 10");
  check(LoopPolicy.plotAt(Integer.parseInt(road.group(1)),Integer.parseInt(road.group(3)))==10,"finale on plot 10");
  String routes=Files.readString(world.resolve("whiteout-forest-loop.json"));
  for(int c=1;c<=10;c++){
   var m=Pattern.compile("\\{[^{}]*\""+String.format("plot_%02d_next",c)+"\"[^{}]*\\}").matcher(routes);
   check(m.find(),"нет перехода "+c);
   check(LoopPolicy.point(c)[2]<number(m.group(),"z1"),"точка возврата "+c+" не перед зоной перехода");
   if(c<10){
    String route=m.group();
    double x=(number(route,"x1")+number(route,"x2"))/2.0+number(route,"dx");
    double z=(number(route,"z1")+number(route,"z2"))/2.0+number(route,"dz");
    check(LoopPolicy.arrived(c,x,z),"translated route must land on plot "+(c+1));
    check(!LoopPolicy.arrived(c,x-number(route,"dx"),z-number(route,"dz")),"untranslated route "+c);
   }
  }
  // Full 1..10 progression transition checks including invalid sequences.
  int[] requiredBeats = {0, 0, 2, 2, 3, 2, 3, 2, 2, 3, 1};
  for (int c = 1; c <= 10; c++) {
   // Wrong cycle jump (skipping ahead or going backward) must always be blocked.
   for (int from = 1; from <= 10; from++) {
    if (from != c) {
     check(!LoopPolicy.canAdvance(from, c, true, false, false, true, requiredBeats[from], requiredBeats[from], false, false, false),
      "out-of-order jump blocked: from=" + from + " current=" + c);
    }
   }
   // Healthy/ending/investigation gates.
   check(!LoopPolicy.canAdvance(c, c, false, false, false, true, requiredBeats[c], requiredBeats[c], false, false, false),
    "unhealthy state blocked at cycle " + c);
   check(!LoopPolicy.canAdvance(c, c, true, true, false, true, requiredBeats[c], requiredBeats[c], false, false, false),
    "ended run blocked at cycle " + c);
   check(!LoopPolicy.canAdvance(c, c, true, false, true, true, requiredBeats[c], requiredBeats[c], false, false, false),
    "unfinished investigation blocked at cycle " + c);

   if (c == 1) {
    check(!LoopPolicy.canAdvance(1, 1, true, false, false, false, 0, 0, false, false, false),
     "cycle 1 blocked before lake exit ready");
    check(LoopPolicy.canAdvance(1, 1, true, false, false, true, 0, 0, false, false, false),
     "cycle 1 advances when lake exit ready");
   } else if (c == 10) {
    check(!LoopPolicy.canAdvance(10, 10, true, false, false, true, requiredBeats[10], requiredBeats[10], false, false, false),
     "cycle 10 never advances to 11");
   } else {
    check(!LoopPolicy.canAdvance(c, c, true, false, false, true, Math.max(0, requiredBeats[c] - 1), requiredBeats[c], false, false, false),
     "incomplete beats blocked at cycle " + c);
    check(!LoopPolicy.canAdvance(c, c, true, false, false, true, requiredBeats[c], requiredBeats[c], true, false, false),
     "needsPower blocked at cycle " + c);
    check(!LoopPolicy.canAdvance(c, c, true, false, false, true, requiredBeats[c], requiredBeats[c], false, true, false),
     "needsModel blocked at cycle " + c);
    check(!LoopPolicy.canAdvance(c, c, true, false, false, true, requiredBeats[c], requiredBeats[c], false, false, true),
     "pending scene delay blocked at cycle " + c);
    check(LoopPolicy.canAdvance(c, c, true, false, false, true, requiredBeats[c], requiredBeats[c], false, false, false),
     "cycle " + c + " advances when all required tasks are complete");
   }
  }
  System.out.println("LoopPolicyTest OK");
 }
}
