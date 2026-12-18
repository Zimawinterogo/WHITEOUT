package dev.whiteout.power;

import com.google.gson.*;
import net.minecraft.client.sound.*;
import dev.whiteout.power.mixin.BookPageAccess;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

/** Opt-in, packaged recordings, driven by the same queue as the subtitles. */
final class StoryVoice {
 private static final Path FILE=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("whiteout-voice.enabled");
 private static boolean enabled=Files.exists(FILE);
 private static SoundInstance voice;
 private static JsonObject index;
 private static String page="";
 private static boolean reading;
 static String label(){return enabled?"Голос: вкл":"Голос: выкл";}
 static void toggle(){
  try{
   if(enabled){Files.deleteIfExists(FILE);stop();}
   else Files.writeString(FILE,"enabled");
   enabled=!enabled;
  }catch(IOException e){System.err.println("[Whiteout] Voice preference: "+e);}
 }
 static void stop(){
  if(voice!=null)MinecraftClient.getInstance().getSoundManager().stop(voice);
  voice=null;reading=false;
 }
 static void readPage(MinecraftClient mc){
  String text="";
  if(mc.currentScreen instanceof BookPageAccess book)text=book.whiteout$contents().getPage(book.whiteout$page()).getString();
  if(mc.currentScreen instanceof NarrativeHistoryScreen history)text=history.pageText();
  if(!text.equals(page)){
   if(reading)stop();
   page=text;
   if(!text.isEmpty()&&!StoryDialogueHud.busy())reading=play(mc,text)>0;
  }
 }
 static int play(MinecraftClient client,String text){
  stop();
  if(!enabled||client.options.getSoundVolume(SoundCategory.MASTER)<=0||client.options.getSoundVolume(SoundCategory.VOICE)<=0)return 0;
  var resources=client.getResourceManager();
  try{
   if(index==null){
    var file=resources.getResource(PowerDevices.id("voice_index.json"));
    if(file.isEmpty())return 0;
    try(var reader=file.get().getReader()){index=JsonParser.parseReader(reader).getAsJsonObject();}
   }
   if(!index.has(text))return 0;
   var row=index.getAsJsonObject(text);
   String id=row.get("id").getAsString();
   if(resources.getResource(PowerDevices.id("sounds/story/"+id+".ogg")).isEmpty())return 0;
   int ticks=row.get("ticks").getAsInt();
   voice=new PositionedSoundInstance(PowerDevices.id("story."+id),SoundCategory.VOICE,1,1,
    net.minecraft.util.math.random.Random.create(),false,0,SoundInstance.AttenuationType.NONE,0,0,0,true);
   client.getSoundManager().play(voice);
   return ticks;
  }catch(IOException|RuntimeException e){return 0;}
 }
}
