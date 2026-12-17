import dev.whiteout.power.ReplayRecoveryPolicy;
import static dev.whiteout.power.ReplayRecoveryPolicy.StoreStep.*;
public final class ReplayRecoveryPolicyTest {
 private static void check(boolean value,String what){if(!value)throw new AssertionError(what);}
 public static void main(String[] args){
  check(ReplayRecoveryPolicy.storeStep(0,1)==APPLY,"first restart");
  check(ReplayRecoveryPolicy.storeStep(8,9)==APPLY,"intent committed before Store");
  check(ReplayRecoveryPolicy.storeStep(9,9)==ALREADY_APPLIED,"crash after Store");
  check(ReplayRecoveryPolicy.storeStep(10,9)==CONFLICT,"newer Store cannot be overwritten");
  check(ReplayRecoveryPolicy.storeStep(7,9)==CONFLICT,"unrelated stale Store");
  check(ReplayRecoveryPolicy.storeStep(0,0)==CONFLICT,"invalid intent");
  check(ReplayRecoveryPolicy.mayResume(true,true,true,true),"owner can recover");
  check(!ReplayRecoveryPolicy.mayResume(false,true,true,true),"wait for owner");
  check(!ReplayRecoveryPolicy.mayResume(true,false,true,true),"wait for isolated session");
  check(!ReplayRecoveryPolicy.mayResume(true,true,false,true),"wait for alive owner");
  check(!ReplayRecoveryPolicy.mayResume(true,true,true,false),"failed storage");
  check(ReplayRecoveryPolicy.mayRelease(true,true,true),"release after landing");
  check(!ReplayRecoveryPolicy.mayRelease(false,true,true),"world incomplete");
  check(!ReplayRecoveryPolicy.mayRelease(true,false,true),"not landed");
  check(!ReplayRecoveryPolicy.mayRelease(true,true,false),"obstructed lobby");
  System.out.println("ReplayRecoveryPolicyTest OK");
 }
}
