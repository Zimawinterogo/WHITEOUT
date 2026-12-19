package dev.whiteout.power;

import dev.whiteout.client.director.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import java.util.*;

/** The director library is authoritative once a shot has been edited. */
final class SignalDirector {
 private static final Map<String,DirectorScene> defaults=new LinkedHashMap<>();
 private static boolean installed;
 private static DirectorScene.CameraKey key(int tick,double x,double y,double z,float yaw,float pitch,float fov){
  var k=new DirectorScene.CameraKey(tick,new Vec3d(x,y,z),yaw,pitch,fov);
  k.ease=DirectorScene.Ease.SMOOTH;
  return k;
 }
 private static void shot(String label,DirectorScene.CameraKey a,DirectorScene.CameraKey b){
  var s=new DirectorScene();
  s.id="wo_signal18_"+label;s.lockPlayer=true;s.skippable=true;s.hideHud=false;s.durationTicks=b.tick+1;
  s.camera=new ArrayList<>(List.of(a,b));s.events=new ArrayList<>();
  defaults.put(label,s.normalize());
 }
 static void install(){
  if(installed)return;
  installed=true;
  shot("04_log",key(0,8289.8,74.56,8726.6,54,28,66),key(36,8289.35,74.38,8726.7,47,29,54));
  shot("06_beam",key(0,9178.55,81,8762.3,0,5,54),key(68,9178.5,80.6,8764.6,0,2,43));
  shot("09_tape",key(0,9099.6,74.6,9161.15,-21,2,66),key(43,9100.86,74.72,9161.64,9,-5,61));
  for(int side=0;side<2;side++){
   double x=side==0?8318.1:8322.9;
   shot("10_gate_"+side,key(0,x,74.56,9564,0,9,68),key(58,x,74.53,9565.23,0,3,60));
   shot("10_locked_"+side,key(0,x,74.65,9564,0,5,68),key(164,x,74.82,9565.34,side==0?-12:12,4,57));
   shot("10_alone_"+side,key(0,x,74.6,9564,0,6,66),key(100,x,74.6,9564.65,side==0?-57:57,2,62));
  }
  shot("s2_threshold",key(0,8313.5,74.5,9565,0,20,65),key(90,8313.5,74,9566.04,0,25,53));
  shot("s2_window",key(0,8310.46,73.59,8315.72,0,9,60),key(167,8310.49,73.72,8316.61,0,5,47));
  shot("d2_waiting",key(0,8251.2,74.58,9656.83,-64,9,68),key(168,8254.3,74.49,9658.28,-63,6,51));
  shot("dawn",key(0,8251,74.52,9656.52,-63,9,63),key(63,8253.2,74.64,9657.68,-64,8,72));
  shot("s1_prints",key(0,0,74.55,0,-90,28,64),key(72,0,74.42,0,-90,15,55));
  shot("d1_prints",key(0,0,75.32,0,-90,43,70),key(93,0,74.96,0,-90,23,64));
  for(var s:defaults.values())if(DirectorLibrary.get(s.id)==null)DirectorLibrary.save(s);
 }
 static void play(String label){
  install();
  var original=defaults.get(label);
  if(original==null||DirectorPlayer.playing()||MinecraftClient.getInstance().currentScreen!=null)return;
  var found=DirectorLibrary.get(original.id);
  var scene=dev.whiteout.Store.GSON.fromJson(dev.whiteout.Store.GSON.toJson(found==null?original:found),DirectorScene.class);
  if(MusicProbe.sessionTwo&&(label.startsWith("10_")||label.equals("s2_threshold")))
   for(var k:scene.camera)if(k.z>=9563&&k.z<9568)k.z+=27;
  if(label.endsWith("_prints")){
   var p=MinecraftClient.getInstance().player;
   if(p==null||p.getZ()<9600)return;
   double x=p.getX()+.45;
   for(var k:scene.camera){
    k.x+=x;k.z+=LastLight.path(x);
    k.yaw+=(float)Math.toDegrees(Math.atan(LastLight.slope(x)));
   }
  }
  DirectorPlayer.play(scene);
 }
 static void stop(){
  if(DirectorPlayer.playing()&&defaults.values().stream().anyMatch(s->s.id.equals(DirectorPlayer.scene().id)))
   DirectorPlayer.stop(false);
 }
}
