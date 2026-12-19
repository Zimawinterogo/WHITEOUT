package dev.whiteout.power;

/** Sampled once per five active server ticks. Count only intervals spent in range. */
public final class InteractionGlow {
 private String objective="";
 private long block;
 private int ticks;
 private boolean inside;
 public boolean sample(String key,long position,double distanceSquared){
  if(!key.equals(objective)||position!=block){
   objective=key;block=position;ticks=0;inside=false;
  }
  boolean near=distanceSquared<=30*30;
  if(inside&&near)ticks=Math.min(600,ticks+5);
  inside=near;
  return near&&ticks==600;
 }
}
