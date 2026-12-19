package dev.whiteout.power;
import dev.whiteout.Zone;

/** Fixed cues, with one play per visit. Explicit author assignments still win. */
public final class ShelterPlaylist {
 private Zone cue;
 private String previous="";
 public void cue(String value){
  if(previous.equals(value))return;
  previous=value;
  if(value.isEmpty()){cue=null;return;}
  var fields=value.split("/",3);
  cue=new Zone();cue.music=Integer.parseInt(fields[0]);cue.name=fields[2];
  cue.id="solo/"+value;cue.priority=40;cue.enabled=true;cue.repeat=false;
  cue.volume=cue.music==0?0:.38f;
  cue.delay=Integer.parseInt(fields[1]);
 }
 public Zone select(Zone zone){
  if(cue==null)return zone;
  if(zone!=null&&!(zone.music==14&&zone.priority==40&&zone.shelter&&zone.repeat))return zone;
  return cue;
 }
 public static String score(int c,int x,int z,boolean closing){
  if(closing)return "0/0/Титры";
  if(c==0)return "1/18/Лобби";
  if(c==10&&z>=8428)return "0/0/Последний пост";
  if(c==10)return "6/5/Последняя дорога";
  if(x>=8300&&x<=8326&&z>=8296&&z<=8321)return c==7?"7/2/Дом":"1/5/Дом";
  if(x>=8400&&x<=8419&&z>=8378&&z<=8396)return c==6?"6/3/Дом рыбака":"4/5/Дом рыбака";
  if(x>=8229&&x<=8258&&z>=8232&&z<=8260)return c==7?"7/1/Чистый сигнал":"0/0/Радиовышка";
  if(x>=8370&&x<=8400&&z>=8230&&z<=8268)return c>=8?"2/4/Метеостанция":"4/6/Метеостанция";
  if(x>=8229&&x<=8243&&z>=8384&&z<=8408)return c==7?"1/4/Диспетчерская":"0/0/Диспетчерская";
  if(x>=8220&&x<=8275&&z>=8360&&z<=8415)return c<3?"0/0/Заготовка":"5/5/Заготовка";
  if(x>=8351&&x<=8364&&z>=8415)return "0/0/Генераторная";
  if(x>=8280&&x<=8299&&z>=8334&&z<=8351)return c==7?"7/4/Лесничество":"1/5/Лесничество";
  if(x>=8374&&x<=8400&&z>=8400)return c<3?"0/0/Лесопилка":"5/4/Лесопилка";
  if(x>=8385&&z>=8340)return "4/6/Озеро";
  if(c==7)return "7/7/Оттепель";
  if(c==5||c==8)return "0/0/Преследование";
  if(c==6||c==9)return "2/7/Ночной лес";
  if(z<8250)return c<=2?"4/10/Снежная долина":"3/7/Снежная долина";
  if(Math.abs(x-8320)<=5)return c<3?"0/0/Дорога":"3/6/Дорога";
  return AudioHorrorDirectorPolicy.musicSlotForCycle(c)+"/12/Лес";
 }
}
