import dev.whiteout.power.NavigationHintPolicy;
import java.util.HashSet;
import java.util.Set;

public final class NavigationHintPolicyTest {
 private static void check(boolean ok, String msg){ if(!ok) throw new AssertionError(msg); }
 public static void main(String[] args){
  Set<String> shown = new HashSet<>();
  check(NavigationHintPolicy.nextHint(2, 0, 0, shown) == null, "no immediate hint");
  check(NavigationHintPolicy.nextHint(2, 0, 59, shown) == null, "no hint before 60s");
  var h1 = NavigationHintPolicy.nextHint(2, 0, 60, shown);
  check(h1 != null && h1.stage() == 1, "stage 1 observation at 60s");
  shown.add(h1.key());
  check(NavigationHintPolicy.nextHint(2, 0, 90, shown) == null, "no duplicate stage 1 hint");
  var h2 = NavigationHintPolicy.nextHint(2, 0, 120, shown);
  check(h2 != null && h2.stage() == 2 && !h2.text().equals(h1.text()), "stage 2 concrete direction at 120s");
  shown.add(h2.key());
  check(NavigationHintPolicy.nextHint(2, 0, 300, shown) == null, "no duplicate stage 2 hint");
  for(int c=1; c<=10; c++){
   var s1 = NavigationHintPolicy.nextHint(c, 0, 60, new HashSet<>());
   var s2 = NavigationHintPolicy.nextHint(c, 0, 120, new HashSet<>());
   check(s1 != null && s2 != null && !s1.text().equals(s2.text()), "cycle "+c+" has both gradual hints");
   String all = (s1.text()+" "+s2.text()).toLowerCase();
   check(!all.contains("котельн") && !all.contains("бочк") && !all.contains("предохранител"), "cycle "+c+" hint does not spoil optional cache");
  }
  check(NavigationHintPolicy.nextHint(0, 0, 200, new HashSet<>()) == null, "invalid cycle 0 ignored");
  check(NavigationHintPolicy.nextHint(11, 0, 200, new HashSet<>()) == null, "invalid cycle 11 ignored");
  System.out.println("PASS NavigationHintPolicyTest: gradual delay, dedupe, all 10 cycles, no optional spoilers");
 }
}