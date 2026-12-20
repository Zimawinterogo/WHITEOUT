import dev.whiteout.forest.ForestRoute;
import net.minecraft.class_243;
import com.google.gson.*;
import java.nio.file.*;
class RoadQA04 {
 public static void main(String[] args) throws Exception {
  var json=JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();
  int count=0;
  for(var v:json.getAsJsonArray("routes")){
   var r=new Gson().fromJson(v,ForestRoute.class);
   if(!r.id.matches("plot_[0-9]+_next"))continue;
   int n=Integer.parseInt(r.id.substring(5,7))-1;
   if(n>=10)continue;
   int x=8320+384*(n%3),z=8426+384*(n/3);
   for(int i=-3;i<=3;i++){
    boolean ok=false;
    for(int j=0;j<30;j++){
     double d=z-1+j*.15;
     var a=new class_243(x+i+.5,71,d);
     var b=new class_243(x+i+.5,71,d+.15);
     if(r.crosses(b,a))throw new AssertionError("reverse");
     if(r.crosses(a,b)){
      if(ok || d>=z+2)throw new AssertionError("late");
      ok=true;count++;
     }
    }
    if(!ok)throw new AssertionError(r.id+" "+i);
   }
  }
  if(count!=70)throw new AssertionError(count);
  System.out.println("PASS 70 lanes across 10 sensors, no reverse trigger");
 }
}
