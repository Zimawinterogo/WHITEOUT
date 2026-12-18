import dev.whiteout.power.AtmosphereSoundPolicy;

public final class AtmosphereSoundPolicyTest {
 private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 public static void main(String[] args){
  check(AtmosphereSoundPolicy.smoothStorm(0f,1f)>0f&&AtmosphereSoundPolicy.smoothStorm(0f,1f)<.1f,"smooth storm ramp");
  check(AtmosphereSoundPolicy.smoothStorm(Float.NaN,Float.POSITIVE_INFINITY)==0f,"non-finite storm clamped");
  check(AtmosphereSoundPolicy.creakVolume(1f,10)<AtmosphereSoundPolicy.creakVolume(1f,2),"distance falloff");
  check(AtmosphereSoundPolicy.radioVolume(1f)>AtmosphereSoundPolicy.radioVolume(0f),"radio static rises with storm");
  check(Math.abs(AtmosphereSoundPolicy.indoorWindFactor(1f,true)-.38f)<1e-4f,"indoor wind muffled");
  check(Math.abs(AtmosphereSoundPolicy.indoorWindFactor(0.8f,false)-0.8f)<1e-4f,"outdoor wind unchanged");
  check(AtmosphereSoundPolicy.indoorWindFactor(Float.NaN,true)==0f,"indoor wind NaN clamped");
  check(Math.abs(AtmosphereSoundPolicy.transitionFactor(0f,1f,.1f)-.1f)<1e-4f,"zone crossfade step");
  check(AtmosphereSoundPolicy.transitionFactor(.95f,1f,.1f)==1f,"zone crossfade no overshoot");
  check(AtmosphereSoundPolicy.transitionFactor(.2f,0f,.5f)==0f,"zone fade out no undershoot");
  check(AtmosphereSoundPolicy.canTriggerEventSound(-1,0,20),"first trigger allowed");
  check(!AtmosphereSoundPolicy.canTriggerEventSound(100,115,20),"cooldown blocks overlap");
  check(AtmosphereSoundPolicy.canTriggerEventSound(100,120,20),"trigger allowed after cooldown");
  check(AtmosphereSoundPolicy.canTriggerEventSound(500,0,20),"world reset allows trigger");
  System.out.println("PASS AtmosphereSoundPolicyTest: storm, falloff, radio, indoor muffling, crossfade, cooldown");
 }
}