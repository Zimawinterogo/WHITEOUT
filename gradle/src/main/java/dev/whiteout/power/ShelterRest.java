package dev.whiteout.power;

/** One sample every half second. The first sample establishes the rest position. */
public final class ShelterRest {
 private int progress, warmth;
 private boolean armed=true;
 public int progress(){return progress;}
 public int remaining(){return warmth;}
 public boolean sample(boolean roof, boolean crouched, boolean still, int food){
  if(!crouched)armed=true;
  if(!roof&&warmth>0)warmth--;
  if(!roof||!crouched||!still||!armed||food<8||warmth>0){
   progress=0;
   return false;
  }
  if(++progress<13)return false;
  progress=0;
  warmth=120;
  armed=false;
  return true;
 }
 public static float exposure(float rate,boolean warm){
  return warm&&rate>0?rate*.5f:rate;
 }
}
