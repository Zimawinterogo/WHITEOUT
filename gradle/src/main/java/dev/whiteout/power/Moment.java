package dev.whiteout.power;

import java.util.Set;

/** Base coordinates within the shared plot. Neither a quest log nor a progress gate. */
enum Moment {
 ROD(1,8409,71,8382), SUPPER(2,8316,72,8306),
 LOG(3,8387,72,8420), COAT(3,8356,72,8432),
 CAMP(4,8331,70,8270), EXTRA(5,8356,72,8432), PHONE(5,8335,73,8390),
 PAIR(6,8287,73,8346), TWIN(6,8293,73,8343), SIGNAL(6,8328,73,8395),
 PRINT(7,8316,72,8306), CUP(7,8305,72,8304), BOOK(7,8306,72,8302),
 GLASS(8,8329,74,8389), HEARTH(9,8293,73,8345), STILL(10,8331,70,8270),
 BOARD(0,8408,72,8383), BOX(0,8304,73,8311),
 HALF(3,8355,72,8435), OTHER(6,8415,72,8383);
 final int cycle,x,y,z;
 Moment(int c,int x,int y,int z){cycle=c;this.x=x;this.y=y;this.z=z;}
 boolean active(int c){return c>=1&&c<=10&&(cycle==c||this==BOARD&&c>=4||this==BOX&&c>=2);}
 int x(int c){return x+(c-1)%3*384;}
 int z(int c){return z+(c-1)/3*384;}
 static final String[] MOVES={"e2–e4","e7–e5","g1–f3","b8–c6","f1–b5","a7–a6"};
 static int position(Set<String> flags,int cycle){
  int turn=0;
  for(int n=4;n<=cycle&&turn<6;n++)
   if(flags.contains("board."+n))turn+=n==cycle?1:2;
  return turn;
 }
 static int deposit(Set<String> flags){
  for(int c=2;c<10;c++)if(flags.contains("box."+c))return c;
  return 0;
 }
 static String collection(Set<String> flags,int cycle){
  int start=deposit(flags);
  if(start==0||cycle<=start)return "";
  if(cycle==10)return flags.contains("returned")?"":"returned";
  return flags.contains("parcel")?"":"parcel";
 }
 static boolean complete(Set<String> flags){return flags.contains("CUP")&&flags.contains("BOOK");}
 static boolean photo(Set<String> flags){return flags.contains("HALF")&&flags.contains("OTHER");}
}
