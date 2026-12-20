package dev.whiteout.power;

/** Куда вернуть игрока, которому нельзя пройти через переход. */
public final class LoopPolicy {
 private LoopPolicy(){}
 // Behind the road sensor, including both flanks and the strip below the perimeter.
 // C10 has mandatory interactions in the booth itself.
 public static boolean beyondPostSensor(int cycle,int x,int z){
  if(cycle<1||cycle>=10)return false;
  int localX=x-(cycle-1)%3*384,localZ=z-(cycle-1)/3*384;
  return localX>=8310&&localX<=8328&&localZ>=8428&&localZ<=8448;
 }
 // Signed horizontal overflow from the playable square inside the concrete perimeter.
 public static double overflow(int cycle,double x,double z){
  return overflow(cycle,x,z,false);
 }
 public static double overflow(int cycle,double x,double z,boolean relocated){
  double dx=x-(8320+(cycle-1)%3*384), dz=z-(8320+(cycle-1)/3*384);
  return Math.max(Math.abs(dx)-125,Math.max(-dz-125,dz-(relocated||cycle==10||Math.abs(dx)>22?125:106)));
 }
 // Начала участков 1-10. Резервная точка C10 до перехода. Финальная сцена использует отдельный 10/road.
 private static final double[][] POINTS={
  {8310.5,72.1,8315.25},{8704.5,72,8220.5},{9088.5,72,8220.5},
  {8320.5,72,8604.5},{8704.5,72,8604.5},{9088.5,72,8604.5},
  {8320.5,72,8988.5},{8704.5,72,8988.5},{9088.5,72,8988.5},
  {8320.5,72,9372.5}
 };
 public static double[] point(int cycle){return POINTS[cycle-1].clone();}
 /** The authored 3-column, 5-row grid; zero means outside the surveyed plots. */
 public static int plotAt(double x,double z){
  if(!Double.isFinite(x)||!Double.isFinite(z)||x<8128||x>=9280||z<8128||z>=10048)return 0;
  int col=(int)Math.floor((x-8128)/384),row=(int)Math.floor((z-8128)/384);
  return 1+col+3*row;
 }
 public static boolean bypassRoute(boolean spectator,boolean creative,boolean soloMember){
  return spectator||creative&&!soloMember;
 }
 public static int assignedPlot(int cycle,boolean arrived){
  return arrived&&cycle<10?cycle+1:cycle;
 }
 public static boolean partyArrived(java.util.Set<String> arrivals,String a,String b){
  return !a.isEmpty()&&arrivals.contains(a)&&(b.isEmpty()||arrivals.contains(b));
 }
 public static boolean arrived(int from,double x,double z){
  return from>=1&&from<10&&plotAt(x,z)==from+1;
 }
 public static boolean needsLocationRecovery(int savedCycle,double x,double z){
  int actual=plotAt(x,z);return savedCycle>=1&&savedCycle<=10&&actual!=0&&actual!=savedCycle;
 }
 /** Single authoritative gate check shared by both route blocking and route commit. */
 public static boolean canAdvance(int from,int currentCycle,boolean healthy,boolean endingCommitted,
   boolean investigationUnfinished,boolean lakeCanExit,int step,int requiredBeats,
   boolean needsPower,boolean needsModel,boolean hasPendingSceneDelay){
  if(!healthy||endingCommitted||from<1||from>=10||from!=currentCycle||investigationUnfinished)return false;
  if(from==1)return lakeCanExit;
  return step>=requiredBeats&&!needsPower&&!needsModel&&!hasPendingSceneDelay;
 }

 /** arrived: игрок уже перешёл дальше и ждёт напарника (DUO), поэтому остаётся на новом участке. */
 /** Посторонний (не участник забега) остаётся на своём участке и не попадает к участникам. */
 public static int target(int from,int cycle,boolean arrived,boolean member){
  if(!member)return from;
  return arrived&&from==cycle+1?from:cycle;
 }
}
