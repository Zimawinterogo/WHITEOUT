package dev.whiteout.power;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import java.util.Locale;
import dev.whiteout.client.DialogueScreen;
import dev.whiteout.client.DialogueManager;
import java.util.HashMap;
import java.util.UUID;


/** Auto portraits drawn into original Whiteout DialogueScreen bubble avatar tiles. */
public final class StoryPortraits {
 private StoryPortraits(){}
 private record Key(String name, UUID id, UUID direct, boolean single) {}
 private record Result(Entity entity,long expires) {}
 private static final HashMap<Key,Result> cache=new HashMap<>();
 private static Object lastWorld;
 public static void clearWorld(){cache.clear();lastWorld=null;DialoguePanel.reset();}
 public static void tick(MinecraftClient mc){
  if(lastWorld!=mc.world){clearWorld();lastWorld=mc.world;}
 }
 static boolean drawPortrait(DrawContext ctx,String speaker,String avatar,Entity directNpc,DialogueScreen screen,int faceX,int faceY,int faceSize){
  var mc=MinecraftClient.getInstance();
  if(mc.world==null||mc.player==null||!dev.whiteout.power.lobby.PersonalScreen.prefs().portraits())return false;
  try{
   var script=StoryDialogueHud.portraitScript(screen);
   if(isPlayer(speaker,avatar,mc)||fromPlayer(script,speaker,avatar)){
    PlayerSkinDrawer.draw(ctx,mc.player.getSkinTextures(),faceX,faceY,faceSize);
    return true;
   }
   Entity npc=resolve(mc,directNpc,speaker,avatar,script);
   if(npc instanceof AbstractClientPlayerEntity player){
    PlayerSkinDrawer.draw(ctx,player.getSkinTextures(),faceX,faceY,faceSize);
    return true;
   }
   if(npc instanceof LivingEntity living){
    ctx.enableScissor(faceX,faceY,faceX+faceSize,faceY+faceSize);
    try{
     // InventoryScreen aims at the supplied mouse point. Keep the head facing
     // forward and bring its eyes to the centre of the cropped tile.
     float eyeOffset=(living.getStandingEyeHeight()-living.getHeight()*.5f)/living.getScale();
     InventoryScreen.drawEntity(ctx,faceX,faceY,faceX+faceSize,faceY+faceSize,
      Math.round(faceSize*1.33f),eyeOffset,faceX+faceSize/2f,faceY+faceSize/2f,living);
    }finally{ctx.disableScissor();}
    return true;
   }
  }catch(Exception | LinkageError failure){
   // The fallback initial still works when an optional NPC renderer fails.
  }
  return false;
 }
 private static String norm(String s){return s==null?"":s.strip().toLowerCase(Locale.ROOT);}
 private static boolean isPlayer(String name,String avatar,MinecraftClient mc){
  String n=norm(name),a=norm(avatar);
  return n.equals("я")||n.equals("me")||n.equals("player")||n.equals("игрок")||
   n.equals(norm(mc.player.getName().getString()))||a.equals("player")||a.equals("self")||a.equals("я");
 }
 private static boolean fromPlayer(DialogueManager.Script script,String name,String avatar){
  if(script==null)return false;
  boolean found=false;
  for(var line:script.lines())if(norm(line.speaker()).equals(norm(name))&&norm(line.avatar()).equals(norm(avatar))){
   if(!"player".equalsIgnoreCase(line.source()))return false;
   found=true;
  }
  return found;
 }
 private static UUID parse(String s){
  String value=norm(s);
  try{return UUID.fromString(value.startsWith("uuid:")?value.substring(5):value);}
  catch(IllegalArgumentException ignored){return null;}
 }
 private static Entity resolve(MinecraftClient mc,Entity direct,String name,String avatar,DialogueManager.Script script){
  tick(mc);
  String label=norm(name);
  UUID id=parse(avatar);
  if(id==null&&norm(avatar).startsWith("uuid:"))return null;
  if(id!=null&&id.equals(mc.player.getUuid()))return mc.player;
  if(!(direct instanceof LivingEntity)||!direct.isAlive()||direct.getWorld()!=mc.world)direct=null;
  boolean single=true;
  if(script!=null)for(var line:script.lines()){
   if(!"player".equalsIgnoreCase(line.source())&&!isPlayer(line.speaker(),line.avatar(),mc)
      &&!norm(line.speaker()).equals(label)){single=false;break;}
  }
  if(id==null&&single&&script!=null&&script.npcUuids()!=null&&script.npcUuids().size()==1)
   id=parse(script.npcUuids().getFirst());
  if(direct!=null&&(id!=null?id.equals(direct.getUuid()):label.equals(norm(direct.getName().getString()))))return direct;
  var key=new Key(label,id,direct==null?null:direct.getUuid(),single);
  long now=mc.world.getTime();
  var old=cache.get(key);
  if(old!=null&&now<old.expires&&(old.entity==null||old.entity.isAlive()&&!old.entity.isRemoved()))return old.entity;
  Entity match=null;
  boolean multiple=false;
  for(var e:mc.world.getOtherEntities(mc.player,new Box(mc.player.getBlockPos()).expand(48),e->e instanceof LivingEntity&&e.isAlive())){
   if(id!=null){if(id.equals(e.getUuid())){match=e;break;}continue;}
   if(label.isEmpty()||!(e.hasCustomName()||e instanceof AbstractClientPlayerEntity)||!label.equals(norm(e.getName().getString())))continue;
   if(match!=null){multiple=true;match=null;break;}
   match=e;
  }
  if(match==null&&!multiple&&single&&id==null)match=direct;
  if(cache.size()>=128)cache.clear();
  cache.put(key,new Result(match,now+10));
  return match;
 }
}