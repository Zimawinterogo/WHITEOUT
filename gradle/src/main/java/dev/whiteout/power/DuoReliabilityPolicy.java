package dev.whiteout.power;

/** Pure-Java DUO synchronization and double-finale guards. */
public final class DuoReliabilityPolicy {
 private DuoReliabilityPolicy(){}
 public static boolean validVote(String vote){
  return "first".equals(vote)||"second".equals(vote);
 }
 public static boolean canBothAdvance(boolean duo,boolean aArrived,boolean bArrived){
  return aArrived&&(!duo||bArrived);
 }
 public static boolean canFinish(boolean duo,String ending,int closingTicks,
   int onlineMembers,String voteA,String voteB){
  if(ending!=null&&!ending.isEmpty())return false;
  if(closingTicks!=0)return false;
  int required=duo?2:1;
  if(onlineMembers!=required)return false;
  if(!validVote(voteA))return false;
  return !duo||validVote(voteB);
 }
 public static boolean shouldSendEndTitleOnReconnect(String ending,int closingTicks,
   boolean member,boolean ready){
  return member&&ready&&closingTicks==0&&ending!=null&&!ending.isEmpty();
 }
}