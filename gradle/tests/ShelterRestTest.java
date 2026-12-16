import dev.whiteout.power.ShelterRest;
public class ShelterRestTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  var r=new ShelterRest();
  for(int i=0;i<12;i++)check(!r.sample(true,true,true,8));
  check(!r.sample(true,true,false,8)&&r.progress()==0);
  for(int i=0;i<20;i++)check(!r.sample(true,true,true,7));
  for(int i=0;i<12;i++)check(!r.sample(true,true,true,8));
  check(r.sample(true,true,true,8));
  for(int i=0;i<180;i++)check(!r.sample(true,true,true,20));
  check(r.remaining()==120);
  for(int i=0;i<120;i++)check(!r.sample(false,true,true,20));
  check(r.remaining()==0);
  for(int i=0;i<15;i++)check(!r.sample(true,true,true,20));
  check(!r.sample(true,false,true,20));
  check(!r.sample(true,true,true,20)&&r.progress()==1);
  check(ShelterRest.exposure(1,true)==.5f&&ShelterRest.exposure(-1,true)==-1&&ShelterRest.exposure(1,false)==1);
  System.out.println("PASS ShelterRest");
 }
}
