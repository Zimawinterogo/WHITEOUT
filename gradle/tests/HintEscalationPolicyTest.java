import dev.whiteout.power.HintEscalationPolicy;

public final class HintEscalationPolicyTest {
 private static void assertTrue(boolean cond, String msg) {
  if (!cond) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  var st = new HintEscalationPolicy.State();

  // First call initializes cycle/step
  assertTrue(st.tick(2, 0, false, false, false, false) == 0, "Initial tick should be 0");

  // Paused / lobby / finale / dialogue must not advance idle count
  for (int i = 0; i < 200; i++) {
   assertTrue(st.tick(2, 0, true, false, false, false) == 0, "Paused tick must be 0");
   assertTrue(st.tick(2, 0, false, true, false, false) == 0, "Lobby tick must be 0");
   assertTrue(st.tick(2, 0, false, false, true, false) == 0, "Finale tick must be 0");
   assertTrue(st.tick(2, 0, false, false, false, true) == 0, "Dialogue tick must be 0");
  }
  assertTrue(st.idleCount() == 0, "Suppressed ticks must not accumulate");

  int tier1 = 0, tier2 = 0;
  for (int i = 0; i < HintEscalationPolicy.SECOND_HINT_CYCLES + 10; i++) {
   int t = st.tick(2, 0, false, false, false, false);
   if (t == 1) tier1++;
   if (t == 2) tier2++;
  }
  assertTrue(tier1 == 1, "Tier 1 must fire exactly once, got " + tier1);
  assertTrue(tier2 == 1, "Tier 2 must fire exactly once, got " + tier2);

  // Changing step resets idle timer
  assertTrue(st.tick(2, 1, false, false, false, false) == 0, "Step change resets");
  assertTrue(st.idleCount() == 0 && st.tierSent() == 0, "Counters reset on new step");

  // All cycles 2..10 return non-empty hints
  for (int c = 2; c <= 10; c++) {
   assertTrue(!HintEscalationPolicy.hintFor(c, 0, 1).isBlank(), "Missing tier 1 hint for C" + c);
   assertTrue(!HintEscalationPolicy.hintFor(c, 0, 2).isBlank(), "Missing tier 2 hint for C" + c);
  }

  System.out.println("PASS HintEscalationPolicyTest");
 }
}
