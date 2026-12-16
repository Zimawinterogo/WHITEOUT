import dev.whiteout.power.LoopPolicy;

public class LoopPolicyTest {
 static void check(int got,int want){if(got!=want)throw new AssertionError(got+" != "+want);}
 public static void main(String[] args){
  check(LoopPolicy.target(3,3,false),3);
  check(LoopPolicy.target(4,3,true),4);
  check(LoopPolicy.target(4,3,false),3);
  check(LoopPolicy.target(2,5,false),5);
  check(LoopPolicy.target(7,3,true),3);
  check(LoopPolicy.target(10,10,false),10);
  System.out.println("LoopPolicyTest OK");
 }
}
