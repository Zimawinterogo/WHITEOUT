import dev.whiteout.power.SideQuestPolicy;
import java.util.HashSet;
import java.util.Set;

public final class SideQuestPolicyTest {
 private static void assertTrue(boolean cond, String msg) {
  if (!cond) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  var state = new SideQuestPolicy.State();
  Set<String> flags = new HashSet<>();

  // Discovery of fisherman key
  flags.add("ROD");
  var t1 = state.sync(1, flags);
  assertTrue(t1.size() == 1 && t1.getFirst().questId().equals("sq_fisherman_key")
   && t1.getFirst().to() == SideQuestPolicy.Status.ACTIVE, "Should discover sq_fisherman_key");
  assertTrue("sq_fisherman_key".equals(state.trackedId()), "First discovered quest should auto-track");

  // Composite completion test (CUP+BOOK)
  flags.add("PRINT");
  state.sync(7, flags);
  assertTrue(state.status("sq_porch_evening") == SideQuestPolicy.Status.ACTIVE, "Should discover porch evening");
  flags.add("CUP");
  state.sync(7, flags);
  assertTrue(state.status("sq_porch_evening") == SideQuestPolicy.Status.ACTIVE, "Single CUP must not complete");
  flags.add("BOOK");
  state.sync(7, flags);
  assertTrue(state.status("sq_porch_evening") == SideQuestPolicy.Status.COMPLETED, "CUP+BOOK must complete");

  // Completing tracked quest clears tracking
  assertTrue(state.track("sq_fisherman_key"), "Should track active quest");
  flags.add("CAMP");
  state.sync(4, flags);
  assertTrue(state.status("sq_fisherman_key") == SideQuestPolicy.Status.COMPLETED, "CAMP must complete fisherman key");
  assertTrue(state.trackedId().isEmpty(), "Completing tracked quest should clear trackedId");

  // Correspondence quest
  flags.add("note.c2");
  state.sync(2, flags);
  assertTrue(state.status("sq_correspondence") == SideQuestPolicy.Status.ACTIVE, "note.c2 discovers correspondence");
  assertTrue(state.track("sq_correspondence"), "Track correspondence");

  // Serialize / deserialize
  var restored = SideQuestPolicy.State.deserialize(state.serialize());
  assertTrue(restored.status("sq_fisherman_key") == SideQuestPolicy.Status.COMPLETED, "Completed status persisted");
  assertTrue(restored.status("sq_correspondence") == SideQuestPolicy.Status.ACTIVE, "Active status persisted");
  assertTrue("sq_correspondence".equals(restored.trackedId()), "Tracked ID persisted");

  // New interactive side quests: radio calibration & weather anomalies
  flags.add("radio.inspected");
  state.sync(2, flags);
  assertTrue(state.status("sq_radio_calibration") == SideQuestPolicy.Status.ACTIVE, "radio.inspected discovers quest");
  flags.add("radio.multi");
  state.sync(4, flags);
  assertTrue(state.status("sq_radio_calibration") == SideQuestPolicy.Status.COMPLETED, "radio.multi completes quest");

  flags.add("weather.inspected");
  state.sync(3, flags);
  assertTrue(state.status("sq_weather_anomalies") == SideQuestPolicy.Status.ACTIVE, "weather.inspected discovers quest");
  flags.add("weather.multi");
  state.sync(5, flags);
  assertTrue(state.status("sq_weather_anomalies") == SideQuestPolicy.Status.COMPLETED, "weather.multi completes quest");

  // Reset
  restored.reset();
  assertTrue(restored.activeQuests().isEmpty() && restored.completedQuests().isEmpty(), "Reset clears all quests");
  assertTrue(restored.trackedId().isEmpty(), "Reset clears tracked quest");

  System.out.println("PASS SideQuestPolicyTest");
 }
}
