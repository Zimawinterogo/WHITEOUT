import dev.whiteout.power.DuoReliabilityPolicy;

public final class DuoReliabilityPolicyTest {
 private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 public static void main(String[] args){
  // Vote validation
  check(DuoReliabilityPolicy.validVote("first"),"first valid");
  check(DuoReliabilityPolicy.validVote("second"),"second valid");
  check(!DuoReliabilityPolicy.validVote(""),"empty invalid");
  check(!DuoReliabilityPolicy.validVote(null),"null invalid");
  check(!DuoReliabilityPolicy.validVote("third"),"unknown invalid");

  // Cycle advance barrier in SOLO vs DUO
  check(DuoReliabilityPolicy.canBothAdvance(false,true,false),"solo advances on player A");
  check(!DuoReliabilityPolicy.canBothAdvance(false,false,true),"solo blocked without player A");
  check(!DuoReliabilityPolicy.canBothAdvance(true,true,false),"duo blocked when B has not arrived");
  check(!DuoReliabilityPolicy.canBothAdvance(true,false,true),"duo blocked when A has not arrived");
  check(DuoReliabilityPolicy.canBothAdvance(true,true,true),"duo advances only when both arrived");

  // Double-finale and partial-DUO guards
  check(DuoReliabilityPolicy.canFinish(false,"",0,1,"first",""),"solo finish allowed");
  check(!DuoReliabilityPolicy.canFinish(false,"S1",0,1,"first",""),"solo double-finale blocked");
  check(!DuoReliabilityPolicy.canFinish(false,"",5,1,"first",""),"solo finish during credits blocked");
  check(!DuoReliabilityPolicy.canFinish(true,"",0,1,"first","second"),"duo blocked if partner disconnected");
  check(!DuoReliabilityPolicy.canFinish(true,"",0,2,"first",""),"duo blocked if partner has not voted");
  check(!DuoReliabilityPolicy.canFinish(true,"",0,2,"first","invalid"),"duo blocked on invalid vote");
  check(DuoReliabilityPolicy.canFinish(true,"",0,2,"first","second"),"duo finish allowed when both online and voted");
  check(!DuoReliabilityPolicy.canFinish(true,"D2",0,2,"first","second"),"duo double-finale blocked");

  // Reconnect EndTitle for both SOLO and DUO
  check(DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("S1",0,true,true),"solo reconnect gets EndTitle");
  check(DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("D1",0,true,true),"duo reconnect gets EndTitle");
  check(!DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("",0,true,true),"unfinished run does not show EndTitle");
  check(!DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("D1",10,true,true),"credits still running");
  check(!DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("D1",0,false,true),"non-member does not see EndTitle");
  check(!DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("D1",0,true,false),"not-ready player waits");
  System.out.println("PASS DuoReliabilityPolicyTest: votes, dual-arrival, double-finale guard, reconnect EndTitle");
 }
}