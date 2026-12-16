package dev.whiteout.power;

/** Куда вернуть игрока, которому нельзя пройти через переход. */
public final class LoopPolicy {
 private LoopPolicy(){}
 /** arrived: игрок уже перешёл дальше и ждёт напарника (DUO), поэтому остаётся на новом участке. */
 public static int target(int from,int cycle,boolean arrived){
  return arrived&&from==cycle+1?from:cycle;
 }
}
