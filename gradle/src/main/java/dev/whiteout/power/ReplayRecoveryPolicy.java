package dev.whiteout.power;

/** Restart checkpoints: the durable Store epoch is authoritative after a process restart. */
public final class ReplayRecoveryPolicy {
 private ReplayRecoveryPolicy(){}
 public enum StoreStep { APPLY, ALREADY_APPLIED, CONFLICT }
 public static StoreStep storeStep(long actual,long expected){
  if(expected<=0||actual<0)return StoreStep.CONFLICT;
  if(actual==expected)return StoreStep.ALREADY_APPLIED;
  if(actual==expected-1)return StoreStep.APPLY;
  return StoreStep.CONFLICT;
 }
 public static boolean mayResume(boolean ownerOnline,boolean singleOnline,boolean alive,boolean healthy){
  return ownerOnline&&singleOnline&&alive&&healthy;
 }
 public static boolean mayRelease(boolean worldReady,boolean landed,boolean targetSafe){
  return worldReady&&landed&&targetSafe;
 }
}
