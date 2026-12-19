import dev.whiteout.power.DeadFrequencyPolicy;
import java.util.HashSet;
import java.util.Set;

public final class DeadFrequencyPolicyTest {
 private static void check(boolean ok, String msg) {
  if (!ok) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  // All 10 cycles defined with unique IDs
  check(DeadFrequencyPolicy.allEvents().size() == 10, "Expected 10 radio tower events");
  Set<String> ids = new HashSet<>();
  for (int c = 1; c <= 10; c++) {
   var e = DeadFrequencyPolicy.eventForCycle(c);
   check(e != null, "Missing event for cycle " + c);
   check(ids.add(e.id()), "Duplicate event id: " + e.id());
  }

  DeadFrequencyPolicy.State state = new DeadFrequencyPolicy.State();
  // Story pause blocks trigger
  check(state.tryTrigger(1, false, true, 100).isEmpty(), "Pause must block trigger");
  // Cycle 1 triggers without power
  var e1 = state.tryTrigger(1, false, false, 100);
  check(e1.isPresent() && e1.get().id().equals("df_01_carrier"), "Cycle 1 should trigger");
  check(state.currentMode() == DeadFrequencyPolicy.ReceiverMode.INTERFERENCE, "Mode should update to INTERFERENCE");
  // Duplicate repeat blocked
  check(state.tryTrigger(1, true, false, 500).isEmpty(), "Event must not repeat");
  // Power requirement enforced
  check(state.tryTrigger(2, false, false, 500).isEmpty(), "Cycle 2 requires power");
  // Cooldown enforced
  check(state.tryTrigger(2, true, false, 110).isEmpty(), "Cooldown must block early trigger");
  // Cycle 2 succeeds after cooldown with power
  check(state.tryTrigger(2, true, false, 200).isPresent(), "Cycle 2 should trigger when powered after cooldown");

  // Save/restore round-trip
  String saved = state.serialize();
  DeadFrequencyPolicy.State loaded = DeadFrequencyPolicy.State.deserialize(saved);
  check(loaded.isTriggered("df_01_carrier"), "Loaded state lost df_01_carrier");
  check(loaded.isTriggered("df_02_echo_click"), "Loaded state lost df_02_echo_click");
  check(loaded.tryTrigger(1, true, false, 9999).isEmpty(), "Loaded state must still prevent repeat");
  check(loaded.currentMode() == DeadFrequencyPolicy.ReceiverMode.ON, "Loaded mode mismatch");

  // Reset clears everything
  loaded.reset();
  check(loaded.triggered().isEmpty(), "Reset must clear triggered events");
  check(loaded.currentMode() == DeadFrequencyPolicy.ReceiverMode.OFF, "Reset must restore OFF mode");
  check(loaded.tryTrigger(1, false, false, 10).isPresent(), "After reset, cycle 1 can trigger again");

  System.out.println("PASS DeadFrequencyPolicyTest: 10 events, pause, power, cooldown, anti-repeat, persistence, reset");
 }
}
