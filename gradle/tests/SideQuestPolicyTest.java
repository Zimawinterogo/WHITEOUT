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

  // Standalone multi-step mini-story side quests
  flags.add("prop.map");
  state.sync(2, flags);
  assertTrue(state.status("sq_lost_dispatch") == SideQuestPolicy.Status.ACTIVE, "prop.map discovers sq_lost_dispatch");
  flags.add("prop.board");
  state.sync(2, flags);
  assertTrue(state.status("sq_lost_dispatch") == SideQuestPolicy.Status.ACTIVE, "board alone must not complete");
  flags.add("prop.phone");
  state.sync(2, flags);
  assertTrue(state.status("sq_lost_dispatch") == SideQuestPolicy.Status.COMPLETED, "board+phone completes sq_lost_dispatch");

  flags.add("prop.transformer");
  state.sync(3, flags);
  assertTrue(state.status("sq_frozen_signal") == SideQuestPolicy.Status.ACTIVE, "prop.transformer discovers sq_frozen_signal");
  flags.add("prop.radio");
  flags.add("prop.weather");
  state.sync(3, flags);
  assertTrue(state.status("sq_frozen_signal") == SideQuestPolicy.Status.COMPLETED, "radio+weather completes sq_frozen_signal");

  flags.add("prop.mug");
  state.sync(4, flags);
  assertTrue(state.status("sq_cold_tea") == SideQuestPolicy.Status.COMPLETED, "mug+map+board completes sq_cold_tea");

  // propFlags persistence round-trip
  state.addPropFlag("prop.map");
  state.addPropFlag("prop.radio");
  var restoredWithProps = SideQuestPolicy.State.deserialize(state.serialize());
  assertTrue(restoredWithProps.propFlags().contains("prop.map"), "prop.map persisted");
  assertTrue(restoredWithProps.propFlags().contains("prop.radio"), "prop.radio persisted");

  // Reset
  restoredWithProps.reset();
  assertTrue(restoredWithProps.activeQuests().isEmpty() && restoredWithProps.completedQuests().isEmpty(), "Reset clears all quests");
  assertTrue(restoredWithProps.trackedId().isEmpty(), "Reset clears tracked quest");
  assertTrue(restoredWithProps.propFlags().isEmpty(), "Reset clears propFlags");

  var missing=new SideQuestPolicy.State();
  missing.sync(2,java.util.Set.of("prop.board","prop.phone","prop.radio","prop.weather"));
  assertTrue(missing.completedQuests().isEmpty(),"No conclusions without map and transformer");
  missing.sync(2,java.util.Set.of("prop.board","prop.map"));
  assertTrue(missing.status("sq_cold_tea")==SideQuestPolicy.Status.UNDISCOVERED,"No tea without mug");
  System.out.println("PASS SideQuestPolicyTest");
 }
}
