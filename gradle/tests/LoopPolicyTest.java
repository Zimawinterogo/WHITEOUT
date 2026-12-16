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
  target(3,3,false,true,3);
  target(4,3,true,true,4);
  target(4,3,false,true,3);
  target(2,5,false,true,5);
  target(7,3,true,true,3);
  target(10,10,false,true,10);
  target(1,5,false,false,1);
  target(6,2,true,false,6);
  // Сверка точек возврата с картой. Запуск из папки gradle; проверяются координаты, не блоки.
  Path world=Path.of("../saves/world");
  String sites=Files.readString(world.resolve("whiteout-signal-sites.json"));
  var road=Pattern.compile("\"10\"\\s*:\\s*\\{[^}]*?\"road\"\\s*:\\s*\\[\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*,\\s*(-?\\d+)").matcher(sites);
  check(road.find(),"нет 10/road");
  double[] spare=LoopPolicy.point(10);
  check(spare[0]==Integer.parseInt(road.group(1))+.5&&spare[1]==Integer.parseInt(road.group(2))
   &&spare[2]==Integer.parseInt(road.group(3))+.5,"резервная точка 10 разошлась с 10/road");
  String routes=Files.readString(world.resolve("whiteout-forest-loop.json"));
  for(int c=1;c<=10;c++){
   var m=Pattern.compile("\\{[^{}]*\""+String.format("plot_%02d_next",c)+"\"[^{}]*\\}").matcher(routes);
   check(m.find(),"нет перехода "+c);
   check(LoopPolicy.point(c)[2]<number(m.group(),"z1"),"точка возврата "+c+" не перед зоной перехода");
  }
  System.out.println("LoopPolicyTest OK");
 }
}
