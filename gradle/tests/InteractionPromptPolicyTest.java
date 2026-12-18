import dev.whiteout.power.InteractionPromptPolicy;
import dev.whiteout.power.InteractionPromptPolicy.Kind;

public final class InteractionPromptPolicyTest {
 private static void check(boolean ok, String msg){ if(!ok) throw new AssertionError(msg); }
 public static void main(String[] args){
  check(InteractionPromptPolicy.shouldShowPrompt(true, 9.0, 20.25, false, true), "visible prop in reach shows prompt");
  check(!InteractionPromptPolicy.shouldShowPrompt(false, 4.0, 20.25, false, true), "no prompt through walls");
  check(!InteractionPromptPolicy.shouldShowPrompt(true, 4.0, 20.25, true, true), "hidden anomaly stays hidden");
  check(!InteractionPromptPolicy.shouldShowPrompt(true, 25.0, 20.25, false, true), "out of reach hides prompt");
  check(!InteractionPromptPolicy.shouldShowPrompt(true, 4.0, 20.25, false, false), "non-interactable hides prompt");
  check(InteractionPromptPolicy.allowActivation(100L, 99L), "next tick activation allowed");
  check(!InteractionPromptPolicy.allowActivation(100L, 100L), "same tick double hand activation blocked");
  check(InteractionPromptPolicy.allowReread(Kind.NOTE) && InteractionPromptPolicy.allowReread(Kind.PHOTO), "notes and photos re-readable");
  check(!InteractionPromptPolicy.allowReread(Kind.CONTAINER) && !InteractionPromptPolicy.allowReread(Kind.SWITCH), "containers/switches not reread");
  for(Kind k : Kind.values()) check(!InteractionPromptPolicy.labelFor(k).isBlank(), "non-blank label for "+k);
  System.out.println("PASS InteractionPromptPolicyTest: line-of-sight, hidden anomalies, dual-hand dedupe, reread");
 }
}