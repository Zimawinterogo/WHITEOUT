package dev.whiteout.power;

/**
 * PRELIMINARY analytical survival balance checks grounded in ShelterRest & SupplyCache.
 * All numeric consumption estimates remain preliminary until full in-game playtesting.
 */
public final class SurvivalBalancePolicy {
 public static final String STATUS = "PRELIMINARY";
 public static final int REST_SAMPLES_REQUIRED = 13; // ShelterRest: 13 * 0.5s = 6.5s
 public static final int WARMTH_SAMPLES_GRANTED = 120; // ShelterRest: 120 * 0.5s = 60s
 public static final int REST_MIN_FOOD = 8;
 public static final int OPTIONAL_FOOD_CACHES = 6; // cycles 2,4,5,8,9,10

 private SurvivalBalancePolicy(){}

 public record CycleEstimate(int cycle, boolean hasFoodCache, boolean duoNeedsRest, int shelterWarmthSeconds){}

 /** Preliminary check: can the player complete mandatory route with zero optional caches? */
 public static boolean mandatoryRouteCompletableWithoutExtras(int startingFood, boolean hasShelterAccess){
  return startingFood >= REST_MIN_FOOD && hasShelterAccess;
 }

 /** Prevents infinite supply farming: each barrel reward is strictly one-time per cycle. */
 public static boolean canClaimSupplyBarrel(boolean alreadyClaimedEvent){
  return !alreadyClaimedEvent;
 }

 /** Ensures DUO supply access is flagged when only a single food cache exists for the cycle. */
 public static CycleEstimate estimateCycle(int cycle, boolean duo){
  boolean hasFood = cycle==2 || cycle==4 || cycle==5 || cycle==8 || cycle==9 || cycle==10;
  boolean duoNeedsRest = duo && (!hasFood || cycle>=5);
  return new CycleEstimate(cycle, hasFood, duoNeedsRest, WARMTH_SAMPLES_GRANTED / 2);
 }

 /** Matches ShelterRest.exposure: warm shelter buff halves positive exposure rate. */
 public static float effectiveExposure(float baseRate, boolean warm){
  return ShelterRest.exposure(baseRate, warm);
 }
}