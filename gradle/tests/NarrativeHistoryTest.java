import dev.whiteout.power.NarrativeHistory;
import java.util.ArrayList;
public class NarrativeHistoryTest {
 static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 public static void main(String[] args){
  var entries=new ArrayList<NarrativeHistory.Entry>();
  check(NarrativeHistory.append(entries,1,"dialogue","Я","Термос"),"first");
  check(!NarrativeHistory.append(entries,1,"dialogue","Я","Термос"),"duplicate");
  check(NarrativeHistory.append(entries,2,"dialogue","Я","Термос"),"deliberate repetition in new cycle");
  check(NarrativeHistory.append(entries,2,"note","Записка","Термос"),"different entry kind");
  check(!NarrativeHistory.append(entries,11,"dialogue","Я","Future"),"invalid cycle");
  check(!NarrativeHistory.append(entries,2,"dialogue","Я",""),"blank");
  check(!NarrativeHistory.append(entries,2,"dialogue","Я","x".repeat(513)),"oversized");
  check(entries.size()==3&&entries.getFirst().cycle()==1&&entries.getLast().kind().equals("note"),"chronology");
  for(int i=0;i<300;i++)NarrativeHistory.append(entries,3,"dialogue","Я","line "+i);
  check(entries.size()==NarrativeHistory.LIMIT&&entries.getLast().text().equals("line 299"),"bounded");
  check(NarrativeHistory.index(-2,4)==0&&NarrativeHistory.index(6,4)==3&&NarrativeHistory.index(3,0)==0,"page clamping");
  System.out.println("NarrativeHistoryTest OK");
 }
}
