import dev.whiteout.power.SoloFinalePolicy;
public final class SoloFinalePolicyTest {
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args){
  for(String vote:new String[]{"first","second"}){
   check(SoloFinalePolicy.recoverVote(10,1,1,"",vote),"recover valid vote "+vote);
   check(!SoloFinalePolicy.recoverVote(9,1,1,"",vote),"no early cycle recovery");
   check(!SoloFinalePolicy.recoverVote(10,0,1,"",vote),"no incomplete beat recovery");
   check(!SoloFinalePolicy.recoverVote(10,1,1,"S1",vote),"never replay committed outcome");
  }
  for(String vote:new String[]{"","bad",null})check(!SoloFinalePolicy.recoverVote(10,1,1,"",vote),"reject invalid vote");
  check(SoloFinalePolicy.s1CurtainAt(114,true)==0,"earliest marker");
  check(SoloFinalePolicy.s1CurtainAt(115,true)==157,"marker pacing");
  check(SoloFinalePolicy.s1CurtainAt(173,false)==0,"walk timeout not yet");
  check(SoloFinalePolicy.s1CurtainAt(174,false)==216,"walk timeout");
  System.out.println("PASS SoloFinalePolicyTest: recovery guard and 7.5-second pacing");
 }
}
