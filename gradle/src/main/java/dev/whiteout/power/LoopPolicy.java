package dev.whiteout.power;

/** Куда вернуть игрока, которому нельзя пройти через переход. */
public final class LoopPolicy {
 private LoopPolicy(){}
 // Начала участков 1-10. Десятая точка резервная: обычно берётся 10/road из настроек истории.
 private static final double[][] POINTS={
  {8310.5,72.1,8315.25},{8704.5,72,8220.5},{9088.5,72,8220.5},
  {8320.5,72,8604.5},{8704.5,72,8604.5},{9088.5,72,8604.5},
  {8320.5,72,8988.5},{8704.5,72,8988.5},{9088.5,72,8988.5},
  {8309.5,73,9491.5}
 };
 public static double[] point(int cycle){return POINTS[cycle-1].clone();}
 /** arrived: игрок уже перешёл дальше и ждёт напарника (DUO), поэтому остаётся на новом участке. */
 /** Посторонний (не участник забега) остаётся на своём участке и не попадает к участникам. */
 public static int target(int from,int cycle,boolean arrived,boolean member){
  if(!member)return from;
  return arrived&&from==cycle+1?from:cycle;
 }
}
