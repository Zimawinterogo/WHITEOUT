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
  var tracks=new TreeSet<String>();
  for(var z:zones)if(z.music>0){
   var winner=choose(zones,(z.x1+z.x2)/2,(z.y1+z.y2)/2,(z.z1+z.z2)/2);
   if(winner==null)continue;
   var active=playlist.select(winner);
   int initial=active.music;
   tracks.add(ZoneMusicContinuity.canonicalKey("music:"+initial));
   if(active!=winner){
    playlist.ended(active,true);check(active.music==initial);
    for(int n=1;n<=7;n++){
     playlist.ended(active,false);
     check(playlist.select(winner).music==1+(initial-1+n)%7);
    }
    check(winner.music==14);
   }
  }
  check(tracks.size()==7);
  System.out.println("PASS 16 slots, session switching, repeats, exits, priority. Map centers "+tracks);
 }
}
