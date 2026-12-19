package dev.whiteout.power;

import dev.whiteout.MusicCatalog;
import dev.whiteout.Zone;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import static com.mojang.brigadier.arguments.IntegerArgumentType.*;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.*;

public final class MusicProbe {
 private static ShelterPlaylist playlist=new ShelterPlaylist();
 private static Zone area,selected;
 private static SoundInstance sound;
 private static int generation,elapsed;
 private static boolean heard;
 private MusicProbe(){}
 public static void register(){
  ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{sessionTwo=lobby=false;playlist=new ShelterPlaylist();area=selected=null;sound=null;generation=elapsed=0;heard=false;preview=null;});
  ClientCommandRegistrationCallback.EVENT.register((d,r)->d.register(literal("whiteout-music")
   .then(literal("status").executes(c->{c.getSource().sendFeedback(Text.literal(status()));return 1;}))
   .then(literal("auto").executes(c->{preview=null;c.getSource().sendFeedback(Text.literal("Музыка зон включена"));return 1;}))
   .then(literal("play").then(argument("slot",integer(1,16)).executes(c->{
    int slot=getInteger(c,"slot");
    preview=new Zone();preview.id="preview-"+(++generation);preview.music=slot;
    preview.volume=1;preview.delay=0;preview.repeat=true;
    c.getSource().sendFeedback(Text.literal("Тест "+slot+" | "+MusicCatalog.name(slot)+" | /whiteout-music auto"));
    return 1;
   })))));
 }
 private static Zone preview;
 public static Zone choose(Zone winner){
  area=winner;
  Zone next=preview==null?playlist.select(winner):preview;
  if(next!=selected){elapsed=0;heard=false;}
  selected=next;
  return next;
 }
 public static boolean sessionTwo,lobby;
 static void cue(String value){
  sessionTwo=!value.isEmpty();lobby=value.endsWith("/Лобби");playlist.cue(value);
 }
 public static String sessionKey(String key){
  String canonical=ZoneMusicContinuity.canonicalKey(key);
  return preview==null?canonical:preview.id+"/"+canonical;
 }
 public static void observe(Object current){
  sound=(SoundInstance)current;
  if(selected!=null&&elapsed<Integer.MAX_VALUE)elapsed++;
  if(playing())heard=true;
 }
 private static boolean playing(){return sound!=null&&MinecraftClient.getInstance().getSoundManager().isPlaying(sound);}
 private static String reason(){
  var mc=MinecraftClient.getInstance();
  if(selected==null)return playing()?"выход из зоны, затухание":"нет музыкальной зоны";
  if(mc.options.getSoundVolume(SoundCategory.MASTER)<=0)return "общая громкость 0";
  if(mc.options.getSoundVolume(SoundCategory.MUSIC)<=0)return "громкость музыки 0";
  if(selected.music==0)return "сюжетная тишина";
  if(selected.volume<=0)return "громкость зоны 0";
  var id=Identifier.of("whiteout","zone_score_"+selected.music);
  if(mc.getSoundManager().get(id)==null)return "отсутствует событие "+id;
  if(playing())return "играет "+sound.getId();
  if(!heard&&elapsed<selected.delay*20)return "задержка зоны";
  if(heard&&!selected.repeat&&sound==null)return "завершено, повтор отключён";
  return elapsed<selected.delay*20+40?"запуск":"движок не подтвердил воспроизведение, проверь latest.log";
 }
 private static String status(){
  return "Зона "+(area==null?(selected==null?"—":selected.name):area.name+" ["+area.priority+"] слот "+area.music)
   +(preview==null?"":" | тест "+preview.music)
   +(selected==null?"":" | трек "+selected.music+" "+MusicCatalog.name(selected.music)+" | повтор "+selected.repeat)
   +" | "+reason();
 }
}
