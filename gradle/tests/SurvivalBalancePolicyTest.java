import dev.whiteout.power.SurvivalBalancePolicy;

public final class SurvivalBalancePolicyTest {
 private static void check(boolean ok, String msg){ if(!ok) throw new AssertionError(msg); }
 public static void main(String[] args){
  check("PRELIMINARY".equals(SurvivalBalancePolicy.STATUS), "estimates marked preliminary");
  check(SurvivalBalancePolicy.mandatoryRouteCompletableWithoutExtras(10, true), "mandatory route completable with shelter");
  check(!SurvivalBalancePolicy.mandatoryRouteCompletableWithoutExtras(6, true), "below min food blocks shelter rest");
  check(!SurvivalBalancePolicy.mandatoryRouteCompletableWithoutExtras(12, false), "no shelter blocks safe completion");
  check(SurvivalBalancePolicy.canClaimSupplyBarrel(false), "first barrel claim allowed");
  check(!SurvivalBalancePolicy.canClaimSupplyBarrel(true), "repeat barrel claim blocked");
  var c3Duo = SurvivalBalancePolicy.estimateCycle(3, true);
  check(!c3Duo.hasFoodCache() && c3Duo.duoNeedsRest(), "cycle 3 DUO flags shelter rest need");
  var c2Solo = SurvivalBalancePolicy.estimateCycle(2, false);
  check(c2Solo.hasFoodCache() && !c2Solo.duoNeedsRest() && c2Solo.shelterWarmthSeconds()==60, "cycle 2 SOLO estimate");
  check(Math.abs(SurvivalBalancePolicy.effectiveExposure(2.0f, true) - 1.0f) < 1e-6f, "warm buff halves positive exposure");
  check(Math.abs(SurvivalBalancePolicy.effectiveExposure(-1.0f, true) + 1.0f) < 1e-6f, "warm buff preserves cooling");
  System.out.println("PASS SurvivalBalancePolicyTest: preliminary balance, shelter rest, one-time supply, DUO warning");
 }
}