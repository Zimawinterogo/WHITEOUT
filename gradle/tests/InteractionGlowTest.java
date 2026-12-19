import dev.whiteout.power.InteractionGlow;
class InteractionGlowTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  var timer=new InteractionGlow();
  for(int i=0;i<300;i++)check(!timer.sample("panel",1,900.01));
  for(int i=0;i<=60;i++)check(!timer.sample("panel",1,900));
  for(int i=0;i<200;i++)check(!timer.sample("panel",1,901));
  for(int i=0;i<60;i++)check(!timer.sample("panel",1,16));
  check(timer.sample("panel",1,900));
  check(!timer.sample("panel",1,901));
  check(timer.sample("panel",1,1));
  check(!timer.sample("power",1,1));
  for(int i=0;i<119;i++)check(!timer.sample("power",1,1));
  check(timer.sample("power",1,1));
  check(!timer.sample("power",2,1));
  System.out.println("PASS interaction glow: 30 blocks, 600 ticks, pause, resume, objective and block changes");
 }
}
