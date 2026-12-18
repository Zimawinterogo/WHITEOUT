package dev.whiteout.power;
import java.util.*;
public class MomentTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  var a=new HashSet<String>();var b=new HashSet<String>();
  for(int c=1;c<=10;c++){
   var points=new HashSet<String>();
   for(var m:Moment.values())if(m.active(c)){
    check(LoopPolicy.overflow(c,m.x(c)+.5,m.z(c)+.5)<0);
    check(points.add(m.x(c)+" "+m.y+" "+m.z(c)));
    for(var t:Investigation.chain(c))check(t.x()!=m.x||t.y()!=m.y||t.z()!=m.z);
   }
   check(Moment.position(a,c)==0&&Moment.collection(a,c).isEmpty());
   check(Investigation.pending(c,a)==0);
  }
  for(var player:List.of(a,b)){
   check(player.add("box.2")&&!player.add("box.2"));
   check(Moment.collection(player,2).isEmpty());
   check(player.add(Moment.collection(player,3))&&player.contains("parcel"));
   check(Moment.collection(new HashSet<>(player),5).isEmpty());
   check(Moment.collection(player,10).equals("returned"));
   player.add("returned");check(Moment.collection(player,10).isEmpty());
  }
  a.add("board.4");check(Moment.position(a,4)==1&&Moment.position(a,7)==2);
  a.add("board.7");a.add("board.8");check(Moment.position(a,9)==6&&Moment.position(b,9)==0);
  a.add("HALF");b.add("OTHER");check(!Moment.photo(a)&&!Moment.photo(b));
  a.add("OTHER");check(Moment.photo(a));
  a.add("CUP");check(!Moment.complete(a));a.add("BOOK");check(Moment.complete(a));
  a.clear();check(!Moment.photo(a)&&!Moment.complete(a)&&Moment.deposit(a)==0);
  // A save/reload between each interaction must not make a parcel renewable.
  for(int start=2;start<10;start++){
   Set<String> flags=Set.of("box."+start);
   int parcels=0,returns=0;
   for(int cycle=start;cycle<=10;cycle++){
    for(int click=0;click<3;click++){
     var key=Moment.collection(flags,cycle);
     if(key.isEmpty())continue;
     check(cycle>start);
     if(key.equals("returned")){check(cycle==10);returns++;}
     else {check(key.equals("parcel")&&cycle<10);parcels++;}
     flags=new HashSet<>(flags);check(flags.add(key));
    }
   }
   check(returns==1&&parcels==(start<9?1:0));
  }
  // Clearing all optional flags must not revoke a completed investigation.
  for(int c=1;c<=10;c++){
   var flags=new HashSet<String>();
   for(int i=0;i<Investigation.chain(c).size();i++)flags.add(Investigation.flag(c,i));
   check(Investigation.pending(c,flags)==Investigation.chain(c).size());
   flags.clear();
   for(var m:Moment.values())flags.add(m.name());
   check(Investigation.pending(c,flags)==0);
  }
  System.out.println("PASS MomentTest");
 }
}
