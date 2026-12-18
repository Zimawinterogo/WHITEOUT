package dev.whiteout.power;

/** Only the sole, finished SOLO participant may reset an authored run. */
public final class SoloReplayPolicy {
 private SoloReplayPolicy(){}
 public static boolean allowed(String ending,int closingTicks,boolean owner,boolean duo,
   boolean ready,boolean singleOnline,boolean healthy,boolean lobbyOwner,boolean sharedScene){
  return ("S1".equals(ending)||"S2".equals(ending))&&closingTicks==0&&owner&&!duo
   &&ready&&singleOnline&&healthy&&lobbyOwner&&!sharedScene;
 }
 public static boolean validPosition(double x,double y,double z,float yaw,float pitch){
  return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z)
   &&Math.abs(x)<29999984&&Math.abs(z)<29999984&&y>=-2048&&y<=2048
   &&Float.isFinite(yaw)&&Float.isFinite(pitch)&&Math.abs(pitch)<=90;
 }
 /** Only story-issued items may be removed during replay reset; normal items are preserved. */
 public static boolean shouldClearStoryItem(boolean isCompass,String customName,boolean optionalSupplyTag){
  return optionalSupplyTag||(isCompass&&"Компас Ильи".equals(customName));
 }
}
