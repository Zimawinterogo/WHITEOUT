import dev.whiteout.power.CorrespondencePolicy;

public final class CorrespondencePolicyTest {
 private static void assertTrue(boolean cond, String msg) {
  if (!cond) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  // All cycles 2..10 exist; cycle 1 does not
  assertTrue(!CorrespondencePolicy.hasNote(1), "Cycle 1 should not have a correspondence note");
  for (int c = 2; c <= 10; c++) {
   assertTrue(CorrespondencePolicy.hasNote(c), "Missing note for cycle " + c);
   var t = CorrespondencePolicy.template(c);
   assertTrue(t.title() != null && !t.title().isBlank(), "Empty title for cycle " + c);
   if (c < 10) {
    assertTrue(t.options().size() >= 2 && t.options().size() <= 4,
     "Cycle " + c + " must have 2..4 options, got " + t.options().size());
   }
  }

  // Opening and replying in cycle 2 affects cycle 3 body
  var state = new CorrespondencePolicy.State();
  var c2 = state.openNote(2).orElseThrow();
  assertTrue(!c2.answered(), "C2 should start unanswered");
  assertTrue(state.submitReply(2, "c2_who"), "C2 reply should succeed");
  assertTrue(state.isAnswered(2), "C2 should be marked answered");
  // Duplicate reply protection
  assertTrue(!state.submitReply(2, "c2_exit"), "Duplicate reply on C2 must be rejected");
  assertTrue(!state.submitReply(2, "nonexistent"), "Unknown option must be rejected");

  String c3Who = CorrespondencePolicy.resolveBody(3, state);
  assertTrue(c3Who.contains("проходной"), "C3 should react to c2_who, got: " + c3Who);

  // Silent branch
  var silent = new CorrespondencePolicy.State();
  assertTrue(silent.submitReply(2, CorrespondencePolicy.DECLINE_ID), "Decline reply should succeed");
  String c3Silent = CorrespondencePolicy.resolveBody(3, silent);
  assertTrue(c3Silent.contains("не ответил"), "C3 should acknowledge silence, got: " + c3Silent);

  // Trust clamping & C10 reactive message
  assertTrue(state.submitReply(3, "c3_same"), "C3 reply ok");
  assertTrue(state.submitReply(4, "c4_ilya"), "C4 reply ok");
  assertTrue(state.submitReply(5, "c5_date"), "C5 reply ok");
  assertTrue(state.submitReply(6, "c6_trust"), "C6 reply ok");
  assertTrue(state.submitReply(7, "c7_stay"), "C7 reply ok");
  assertTrue(state.trust() == 5, "Trust should clamp at +5, got " + state.trust());
  String c10High = CorrespondencePolicy.resolveBody(10, state);
  assertTrue(c10High.contains("открытой"), "C10 high trust message mismatch: " + c10High);

  // Serialization round-trip
  String saved = state.serialize();
  var restored = CorrespondencePolicy.State.deserialize(saved);
  assertTrue(restored.trust() == state.trust(), "Trust mismatch after restore");
  assertTrue(restored.answers().equals(state.answers()), "Answers mismatch after restore");
  assertTrue(restored.flags().equals(state.flags()), "Flags mismatch after restore");
  assertTrue(restored.history().size() == state.history().size(), "History size mismatch after restore");
  assertTrue(!restored.submitReply(2, "c2_time"), "Duplicate reply protection must persist after restore");

  assertTrue(restored.history().equals(state.history()), "Archive must preserve reactive text");
  var full=new CorrespondencePolicy.State();
  for(int c=2;c<=10;c++){
   var note=full.openNote(c).orElseThrow();
   if(c<10)assertTrue(full.submitReply(c,note.options().getFirst().id()),"Reply "+c);
  }
  var reload=CorrespondencePolicy.State.deserialize(full.serialize());
  assertTrue(reload.history().equals(full.history())&&reload.discovered().size()==9,"Nine physical notes and eight answers");
  // Full reset
  restored.reset();
  assertTrue(restored.trust() == 0, "Trust must reset to 0");
  assertTrue(restored.answers().isEmpty(), "Answers must clear on reset");
  assertTrue(restored.discovered().isEmpty(), "Discovered must clear on reset");
  assertTrue(restored.history().isEmpty(), "History must clear on reset");
  assertTrue(restored.submitReply(2, "c2_exit"), "After reset C2 must accept replies again");

  System.out.println("PASS CorrespondencePolicyTest");
 }
}
