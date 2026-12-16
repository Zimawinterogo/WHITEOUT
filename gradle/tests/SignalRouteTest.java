import dev.whiteout.power.SignalScript;
import java.util.*;

public class SignalRouteTest {
 public static void main(String[] args){
  for(int cycle=2;cycle<=10;cycle++){
   var beats=SignalScript.beats(cycle);
   if(beats.isEmpty())throw new AssertionError(cycle);
   for(var b:beats)if(b.point().isBlank()||b.text().isBlank()||b.goal().isBlank())throw new AssertionError(b);
  }
  if(!SignalScript.beats(11).isEmpty())throw new AssertionError("reserved");
  Set<String> clues=new HashSet<>();
  for(var row:SignalScript.CLUES)clues.add(row[0]);
  if(!clues.equals(Set.of("04_A","04_B","06_A","06_B","07_B","09_A","09_B","10_A","10_B")))throw new AssertionError(clues);
  String[] expected={"D3","D2","D2","D1"};
  for(int mask=0;mask<4;mask++)
   if(!SignalScript.ending(true,Integer.bitCount(mask)).equals(expected[mask]))throw new AssertionError(mask);
  if(!SignalScript.ending(false,1).equals("S1")||!SignalScript.ending(false,0).equals("S2"))throw new AssertionError("solo");
  System.out.println("PASS: 9 post-lake routes, 9 private clues, 2 solo and 4 duo combinations");
 }
}
