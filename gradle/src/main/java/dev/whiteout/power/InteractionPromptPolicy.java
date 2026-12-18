package dev.whiteout.power;

/**
 * Contextual interaction prompt & dual-hand deduplication rules.
 * Prompts never appear through walls and never expose hidden anomalies.
 */
public final class InteractionPromptPolicy {
 public enum Kind { NOTE, PHOTO, SWITCH, DOOR, CONTAINER, STORY_PROP }

 private InteractionPromptPolicy(){}

 public static boolean shouldShowPrompt(
   boolean hasLineOfSight,
   double distanceSq,
   double maxReachSq,
   boolean hiddenAnomaly,
   boolean interactable){
  return interactable && !hiddenAnomaly && hasLineOfSight && distanceSq >= 0.0 && distanceSq <= maxReachSq;
 }

 /** Prevents duplicate activation from MAIN_HAND + OFF_HAND or rapid double clicks on the same tick. */
 public static boolean allowActivation(long currentTick, long lastActivationTick){
  return currentTick > lastActivationTick;
 }

 /** Notes and photos remain re-readable without re-triggering rewards or duplicate history. */
 public static boolean allowReread(Kind kind){
  return kind == Kind.NOTE || kind == Kind.PHOTO;
 }

 /** Short, non-intrusive Russian prompt label matching Frosted UI V2 minimalism. */
 public static String labelFor(Kind kind){
  return switch(kind){
   case NOTE -> "Прочитать";
   case PHOTO -> "Осмотреть";
   case SWITCH -> "Переключить";
   case DOOR -> "Открыть";
   case CONTAINER -> "Обыскать";
   case STORY_PROP -> "Взаимодействовать";
  };
 }
}