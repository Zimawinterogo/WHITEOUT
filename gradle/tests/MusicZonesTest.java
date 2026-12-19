import dev.whiteout.*;
import dev.whiteout.power.ShelterPlaylist;
import dev.whiteout.power.ZoneMusicContinuity;
import java.util.*;
import java.nio.file.*;
import com.google.gson.*;

class MusicZonesTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static Zone zone(String id,int priority,int music){
  Zone z=new Zone();z.name=z.id=id;z.enabled=z.cuboid=true;
  z.dimension="minecraft:overworld";z.priority=priority;z.music=music;
  z.x1=z.y1=z.z1=-10;z.x2=z.y2=z.z2=10;return z;
 }
 static Zone choose(List<Zone> zones,double x,double y,double z){
  return ZoneSelection.chooseMatching(zones,a->a.music>0,x,y,z,"minecraft:overworld");
 }
 public static void main(String[] args)throws Exception{
  var s=new MusicSession();
  var shelter=zone("shelter",1,14);shelter.shelter=true;
  var inner=zone("inner",40,1);
  for(int i=1;i<=16;i++){
   inner.music=i;
   var winner=choose(List.of(shelter,inner),0,0,0);
   check(winner==inner);
   check(s.select(ZoneMusicContinuity.canonicalKey("music:"+winner.music)));
   check(s.ready(0,true,false)&&!s.ready(0,false,false)&&!s.ready(0,true,true));
   s.ended(true,false);s.tick();s.tick();check(s.ready(0,true,false));
   s.ended(false,false);s.tick();s.tick();check(!s.ready(0,true,false));
  }
  check(!s.select("music:2"));
  check(choose(List.of(inner),20,20,20)==null);
  check(s.select("")&&!s.ready(0,true,false));
  var zones=Arrays.asList(new Gson().fromJson(JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject().get("zones"),Zone[].class));
  var playlist=new ShelterPlaylist();
  check(playlist.select(inner)==inner);
  for(int x:new int[]{7837,7810}){
   var lobby=choose(zones,x+.5,66.0625,8284.5);
   check(lobby!=null&&lobby.music==1&&lobby.delay==0&&lobby.volume>0&&!lobby.repeat);
   check(playlist.select(lobby)==lobby);
   playlist.cue(ShelterPlaylist.score(0,x,8284,false));
   check(playlist.select(lobby)==lobby);
   playlist.cue("");
  }
  var tracks=new TreeSet<String>();
  for(var z:zones)if(z.music>0&&!z.name.equalsIgnoreCase("лобби")&&!z.name.equalsIgnoreCase("домлобби")){
   var winner=choose(zones,(z.x1+z.x2)/2,(z.y1+z.y2)/2,(z.z1+z.z2)/2);
   if(winner==null)continue;
   int c=1+(int)((z.x1-8192)/384)+3*(int)((z.z1-8192)/384);
   if(c<1||c>10)continue;
   int x=(int)z.x1-(c-1)%3*384,zz=(int)z.z1-(c-1)/3*384;
   playlist.cue(ShelterPlaylist.score(c,x,zz,false));
   var active=playlist.select(winner);
   check(!active.repeat&&winner.music==14);
  }
  for(int c=1;c<=10;c++){
   for(int[] xy:new int[][]{{8310,8305},{8320,8350},{8390,8420},{8410,8385},{8391,8247},{8238,8245}}){
    String value=ShelterPlaylist.score(c,xy[0],xy[1],false);
    playlist.cue(value);
    var a=playlist.select(null);check(a.music>=0&&a.music<=7&&!a.repeat);
    if(a.music!=0)tracks.add("music:"+a.music);
    check(playlist.select(inner)==inner);
   }
  }
  check(ShelterPlaylist.score(10,8320,8441,false).startsWith("0/"));
  check(ShelterPlaylist.score(5,8320,8300,true).startsWith("0/"));
  check(ShelterPlaylist.score(0,7837,8284,false).startsWith("1/"));
  check(tracks.size()==7);
  System.out.println("PASS 16 slots, sessions, score, priority, lobbies and silence "+tracks);
 }
}
