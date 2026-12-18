import dev.whiteout.power.SaveIntegrityPolicy;

public final class SaveIntegrityPolicyTest {
 private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 public static void main(String[] args){
  check(SaveIntegrityPolicy.validate(1,0,0,0,"","", "").valid(),"fresh save");
  check(SaveIntegrityPolicy.validate(5,1,42,0,"uuid-a","", "").valid(),"solo mid-run");
  check(SaveIntegrityPolicy.validate(10,1,120,0,"uuid-a","", "S1").valid(),"solo S1 finished");
  check(SaveIntegrityPolicy.validate(10,1,120,10,"uuid-a","uuid-b","D2").valid(),"duo D2 closing");
  check(!SaveIntegrityPolicy.validate(0,0,0,0,"","", "").valid(),"cycle 0 rejected");
  check(!SaveIntegrityPolicy.validate(11,0,0,0,"","", "").valid(),"cycle 11 rejected");
  check(!SaveIntegrityPolicy.validate(3,-1,0,0,"uuid-a","", "").valid(),"negative step rejected");
  check(!SaveIntegrityPolicy.validate(3,0,-5,0,"uuid-a","", "").valid(),"negative clock rejected");
  check(!SaveIntegrityPolicy.validate(10,1,0,-1,"uuid-a","", "S1").valid(),"negative closingTicks rejected");
  check(!SaveIntegrityPolicy.validate(10,1,0,0,"uuid-a","", "X9").valid(),"unknown ending rejected");
  check(!SaveIntegrityPolicy.validate(2,0,0,0,"","uuid-b","").valid(),"partner without host rejected");
  check(!SaveIntegrityPolicy.validate(10,1,0,0,"uuid-a","","D1").valid(),"DUO ending missing B rejected");
  check(!SaveIntegrityPolicy.validate(10,1,0,0,"uuid-a","uuid-b","S2").valid(),"SOLO ending with B rejected");
  check(SaveIntegrityPolicy.sanitizeString(null).isEmpty(),"null string migrated");
  check(SaveIntegrityPolicy.sanitizeNonNegative(-4)==0,"negative int clamped");
  System.out.println("PASS SaveIntegrityPolicyTest: cycle, counters, endings, SOLO/DUO consistency, migration helpers");
 }
}