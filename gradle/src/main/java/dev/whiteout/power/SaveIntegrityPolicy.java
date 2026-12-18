package dev.whiteout.power;

/** Non-destructive validation and migration rules for signal progress saves. */
public final class SaveIntegrityPolicy {
 private SaveIntegrityPolicy(){}
 public record Check(boolean valid,String diagnostic){}
 public static boolean validEnding(String ending){
  return ending==null||ending.isEmpty()||"S1".equals(ending)||"S2".equals(ending)
   ||"D1".equals(ending)||"D2".equals(ending)||"D3".equals(ending);
 }
 public static int sanitizeNonNegative(int value){return Math.max(0,value);}
 public static String sanitizeString(String value){return value==null?"":value;}
 /** Returns a diagnostic message instead of throwing away or resetting the save. */
 public static Check validate(int cycle,int step,int clock,int closingTicks,
   String a,String b,String ending){
  if(cycle<1||cycle>10)return new Check(false,"Invalid cycle: "+cycle+" (expected 1..10)");
  if(step<0)return new Check(false,"Negative step: "+step);
  if(clock<0)return new Check(false,"Negative clock: "+clock);
  if(closingTicks<0)return new Check(false,"Negative closingTicks: "+closingTicks);
  if(!validEnding(ending))return new Check(false,"Unknown ending id: "+ending);
  boolean hasB=b!=null&&!b.isEmpty();
  boolean hasA=a!=null&&!a.isEmpty();
  if(hasB&&!hasA)return new Check(false,"DUO save has partner B without host A");
  if(ending!=null&&ending.startsWith("D")&&!hasB)
   return new Check(false,"DUO ending "+ending+" missing partner B");
  if(ending!=null&&ending.startsWith("S")&&hasB)
   return new Check(false,"SOLO ending "+ending+" unexpectedly has partner B");
  return new Check(true,"OK");
 }
}