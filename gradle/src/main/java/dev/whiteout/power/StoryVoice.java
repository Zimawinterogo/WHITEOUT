package dev.whiteout.power;

import com.mojang.text2speech.Narrator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

/** Opt-in, local OS voice, driven by the same queue as the subtitles. */
final class StoryVoice {
 private static final Path FILE=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("whiteout-voice.enabled");
 private static boolean enabled=Files.exists(FILE);
 private static Narrator voice;
 static String label(){return enabled?"Голос: вкл":"Голос: выкл";}
 static void toggle(){
  try{
   if(enabled){Files.deleteIfExists(FILE);stop();}
   else Files.writeString(FILE,"enabled");
   enabled=!enabled;
  }catch(IOException e){System.err.println("[Whiteout] Voice preference: "+e);}
 }
 static void stop(){if(voice!=null)voice.clear();}
 static int play(MinecraftClient client,String text){
  if(!enabled||client.options.getSoundVolume(SoundCategory.MASTER)<=0||client.options.getSoundVolume(SoundCategory.VOICE)<=0)return 0;
  try{
   if(voice==null)voice=Narrator.getNarrator();
   if(!voice.active())return 0;
   voice.say(text,true);
   return 20+text.length()*2;
  }catch(RuntimeException|LinkageError e){enabled=false;return 0;}
 }
}
