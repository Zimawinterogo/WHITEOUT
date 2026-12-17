package dev.whiteout.power;

/** SOLO finale decisions and pacing, independent of Minecraft. One story tick = five server ticks. */
public final class SoloFinalePolicy {
 private SoloFinalePolicy(){}
 public static boolean recoverVote(int cycle,int step,int beatCount,String ending,String vote){
  return cycle==10&&step>=beatCount&&"".equals(ending)&&("first".equals(vote)||"second".equals(vote));
 }
 public static int s1CurtainAt(int tick,boolean reachedRoadMarker){
  // Give the walk another 30 story ticks (7.5 seconds at 20 TPS).
  return tick>=174||(tick>=115&&reachedRoadMarker)?tick+42:0;
 }
}
