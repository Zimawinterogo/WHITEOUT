import dev.whiteout.power.Investigation;
import java.util.HashSet;

public class InvestigationTest {
 public static void main(String[] args){
  var done=new HashSet<String>();
  int count=0;
  for(int c=1;c<=10;c++){
   var tasks=Investigation.chain(c);
   if(tasks.isEmpty())throw new AssertionError(c);
   for(int i=0;i<tasks.size();i++){
    if(Investigation.pending(c,done)!=i)throw new AssertionError("Skipped "+c+"/"+i);
    var task=tasks.get(i);
    if(task.goal().isBlank()||task.result().isBlank())throw new AssertionError("Missing text");
    if(!done.add(Investigation.flag(c,i)))throw new AssertionError("Duplicate key");
    count++;
   }
   if(Investigation.pending(c,new HashSet<>(done))!=tasks.size())throw new AssertionError("Reload");
   done.remove(Investigation.flag(c,0));
   if(Investigation.pending(c,done)!=0)throw new AssertionError("Out of order");
  }
  if(count!=22)throw new AssertionError(count);
  System.out.println("PASS InvestigationTest: 10 chains, 22 requirements");
 }
}
