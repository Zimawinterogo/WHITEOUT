import dev.whiteout.power.SoloReplayPolicy;
public class SoloReplayPolicyTest {
 static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 public static void main(String[] args){
  for(String id:new String[]{"S1","S2"})
   check(SoloReplayPolicy.allowed(id,0,true,false,true,true,true,true,false),"completed solo");
  check(!SoloReplayPolicy.allowed("",0,true,false,true,true,true,true,false),"unfinished");
  check(!SoloReplayPolicy.allowed("S1",4,true,false,true,true,true,true,false),"credits not finished");
  check(!SoloReplayPolicy.allowed("S1",0,false,false,true,true,true,true,false),"stranger");
  check(!SoloReplayPolicy.allowed("S1",0,true,true,true,true,true,true,false),"duo");
  check(!SoloReplayPolicy.allowed("S1",0,true,false,false,true,true,true,false),"not ready");
  check(!SoloReplayPolicy.allowed("S1",0,true,false,true,false,true,true,false),"multiple online");
  check(!SoloReplayPolicy.allowed("S1",0,true,false,true,true,false,true,false),"bad storage");
  check(!SoloReplayPolicy.allowed("S1",0,true,false,true,true,true,false,false),"wrong lobby owner");
  check(!SoloReplayPolicy.allowed("S1",0,true,false,true,true,true,true,true),"active shared scene");
  check(SoloReplayPolicy.validPosition(8300.5,73,8300.5,0,10),"valid target");
  check(!SoloReplayPolicy.validPosition(Double.NaN,73,8300,0,10),"nan");
  check(!SoloReplayPolicy.validPosition(30000000,73,8300,0,10),"border");
  check(!SoloReplayPolicy.validPosition(8300,73,8300,0,91),"pitch");
  check(SoloReplayPolicy.shouldClearStoryItem(true,"Компас Ильи",false),"story compass cleared");
  check(SoloReplayPolicy.shouldClearStoryItem(false,"",true),"optional supply cleared");
  check(SoloReplayPolicy.shouldClearStoryItem(false,"Запасной сухпаёк",true),"named optional supply cleared");
  check(!SoloReplayPolicy.shouldClearStoryItem(true,"Compass",false),"normal compass preserved");
  check(!SoloReplayPolicy.shouldClearStoryItem(true,"",false),"unnamed compass preserved");
  check(!SoloReplayPolicy.shouldClearStoryItem(false,"Хлеб",false),"normal item preserved");
  System.out.println("SoloReplayPolicyTest OK");
 }
}
