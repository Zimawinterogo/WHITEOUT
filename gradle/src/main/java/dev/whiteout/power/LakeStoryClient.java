package dev.whiteout.power;

import java.util.HashSet;
import java.util.Set;
import dev.whiteout.client.DialogueManager;
import dev.whiteout.client.DialogueScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Non-modal, frame-interpolated goal cards. Dialogue ownership is chapter-local. */
public final class LakeStoryClient {
 private static final String LEGACY_SCRIPT="lake_scene_line";
 private static final Set<String> seenDialogues=new HashSet<>();
 /** Clear only the current lake chapter, never unrelated Whiteout dialogues. */
 private static void clearLakeDialogues(){
  seenDialogues.clear();
  StoryDialogueHud.clearScript(LEGACY_SCRIPT);
  for(var line:LakeDialogueLines.entries())StoryDialogueHud.clearScript(line.id());
 }
 private static String current="",pending="";
 private static int ticks,exitTick=-1;
 private static float lastDelta;
 private LakeStoryClient(){}
 private static final java.util.List<Runnable> resetListeners=new java.util.ArrayList<>();
 /** Client-only hooks for add-ons with visuals not represented by main story packets. */
 public static void onReset(Runnable listener){resetListeners.add(java.util.Objects.requireNonNull(listener));}
 private static void notifyReset(){
  for(var listener:java.util.List.copyOf(resetListeners))try{listener.run();}
   catch(RuntimeException ex){System.err.println("[Whiteout] Story reset listener: "+ex);}
 }
 private static void clear(){current="";pending="";ticks=0;exitTick=-1;lastDelta=0;}
 private static void start(String goal){current=goal;pending="";ticks=0;exitTick=-1;lastDelta=0;}
 public static void register(){
  ClientPlayNetworking.registerGlobalReceiver(LakeStoryPackets.Story.ID,(message,context)->context.client().execute(()->receive(message)));
  ClientPlayNetworking.registerGlobalReceiver(LakeStoryPackets.HistoryPage.ID,(page,context)->context.client().execute(()->{
   if(context.client().player!=null&&context.client().world!=null)
    context.client().setScreen(new NarrativeHistoryScreen(page));
  }));
  var historyKey=net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
   new net.minecraft.client.option.KeyBinding("key.whiteout.story_history",net.minecraft.client.util.InputUtil.Type.KEYSYM,
    org.lwjgl.glfw.GLFW.GLFW_KEY_J,"category.whiteout"));
  var noteKey=net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
   new net.minecraft.client.option.KeyBinding("key.whiteout.correspondence_note",net.minecraft.client.util.InputUtil.Type.KEYSYM,
    org.lwjgl.glfw.GLFW.GLFW_KEY_N,"category.whiteout"));
  ClientTickEvents.END_CLIENT_TICK.register(mc->{
   while(historyKey.wasPressed())if(mc.player!=null&&mc.world!=null&&mc.currentScreen==null&&mc.getNetworkHandler()!=null)
    mc.getNetworkHandler().sendChatCommand("whiteout signal history");
   while(noteKey.wasPressed())if(mc.player!=null&&mc.world!=null&&mc.currentScreen==null&&mc.getNetworkHandler()!=null)
    mc.getNetworkHandler().sendChatCommand("whiteout note archive");
  });
  ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{paused=false;clear();LastLight.resetSignals();StoryDialogueHud.clear();LastLight.receive("");TrailCompass.update("");TrailCompass.updateSide("");clearLakeDialogues();notifyReset();});
  ClientTickEvents.END_CLIENT_TICK.register(mc->{
   if(mc.player==null||mc.world==null){clear();return;}
   if(mc.isPaused()||current.isEmpty())return;
   ticks++;
   if(LakeStoryPolicy.finished(ticks/20.0)||(exitTick>=0&&ticks-exitTick>=5)){
    if(pending.isEmpty())clear();else start(pending);
   }
  });
  LastLight.register();
  HudRenderCallback.EVENT.register((ctx,counter)->{
   MinecraftClient mc=MinecraftClient.getInstance();
   if(mc.player==null||mc.world==null||mc.options.hudHidden)return;
   int fade=entranceUntil-mc.player.age;
   if(fade>0&&fade<=22)ctx.fill(0,0,ctx.getScaledWindowWidth(),ctx.getScaledWindowHeight(),(fade*11)<<24);
   if(current.isEmpty()){TrailCompass.draw(ctx,mc);return;}
   if(!mc.isPaused())lastDelta=counter.getTickDelta(false);
   if(mc.currentScreen==null)drawGoal(ctx,mc,(ticks+lastDelta)/20.0);
  });
 }
 static boolean paused;
 private static int entranceUntil;
 private static void receive(LakeStoryPackets.Story packet){
  if(packet.kind()==LakeStoryPackets.PAUSE){
   paused=Boolean.parseBoolean(packet.text());
   if(paused){clear();LastLight.resetSignals();SignalDirector.stop();TrailCompass.update("");StoryDialogueHud.clear();clearLakeDialogues();LastLight.receive("");}
   return;
  }
  if(packet.kind()==17){
   var player=MinecraftClient.getInstance().player;
   if(player!=null&&MusicProbe.lobby&&!packet.text().isEmpty()&&!packet.text().endsWith("/Лобби"))entranceUntil=player.age+22;
   MusicProbe.cue(packet.text());return;
  }
  if(paused)return;
  if(packet.kind()==CorrespondenceRuntime.PKT_OPEN_NOTE){CorrespondenceScreen.openNote(MinecraftClient.getInstance(),packet.text());return;}
  if(packet.kind()==CorrespondenceRuntime.PKT_NOTE_HISTORY){CorrespondenceScreen.openHistory(MinecraftClient.getInstance(),packet.text());return;}
  if(packet.kind()==CorrespondenceRuntime.PKT_SIDE_TRACKED){TrailCompass.updateSide(packet.text());return;}
  if(packet.kind()==18){LastLight.fright(packet.text());return;}
  if(packet.kind()==14){MomentView.receive(packet.text());return;}
  if(packet.kind()==15){var p=MinecraftClient.getInstance().player;if(p!=null)MomentView.until=p.age+100;return;}
  if(packet.kind()==13){LastLight.trailCycle=Integer.parseInt(packet.text());return;}
  if(packet.kind()==12){clear();LastLight.resetSignals();SignalDirector.stop();TrailCompass.update("");TrailCompass.updateSide("");StoryDialogueHud.clear();clearLakeDialogues();return;} if(packet.kind()==11){LastLight.showSleeve();return;} if(packet.kind()==10){MinecraftClient.getInstance().setScreen(new FoldedNote(packet.text()));return;} if(packet.kind()==9){SignalDirector.play(packet.text());return;} if(packet.kind()==8){clear();SignalDirector.stop();LastLight.resetSignals();StoryDialogueHud.clear();LastLight.receive("");TrailCompass.update("");TrailCompass.updateSide("");StoryDialogueHud.clear();MinecraftClient.getInstance().setScreen(new EndTitle(packet.text()));return;} if(packet.kind()==7){LastLight.receive(packet.text());return;} if(packet.kind()==6){TrailCompass.update(packet.text());return;}
  MinecraftClient mc=MinecraftClient.getInstance();
  if(packet.kind()==4 && mc.player!=null){
   String[] parts=packet.text().split("\n",2);
   if(parts.length==2){
    boolean self=parts[0].equals("Я");
    var line=new DialogueManager.Line(parts[0],parts[1],self?"Я":"",0xFFE1E8F3,self?"player":"npc","",java.util.List.of(),null);
    var script=new DialogueManager.Script("whiteout_signal",java.util.List.of(),java.util.List.of(),java.util.List.of(line));
    StoryDialogueHud.route(mc,new DialogueScreen(script,null,140));
   }
   return;
  }
  if(packet.kind()==5){SignalCard.open(mc,packet.text());return;}
  if(packet.kind()==LakeStoryPackets.RESET){
   // Deduplication belongs to one run, not to the client's entire connection.
   seenDialogues.clear();notifyReset();
   dev.whiteout.client.SurvivalState.meter.cold=0;
   clear();SignalDirector.stop();LastLight.resetSignals();StoryDialogueHud.clear();LastLight.receive("");TrailCompass.update("");TrailCompass.updateSide("");StoryDialogueHud.clear();
   if(mc.currentScreen instanceof EndTitle||mc.currentScreen instanceof SignalCard||mc.currentScreen instanceof FoldedNote||mc.currentScreen instanceof NarrativeHistoryScreen||mc.currentScreen instanceof CorrespondenceScreen)mc.setScreen(null);
   return;
  }
  if(packet.kind()==LakeStoryPackets.CLEAR){clear();return;}
  if(packet.kind()==LakeStoryPackets.OBJECTIVE){
   String goal=packet.text();
   if(LakeStoryPolicy.description(goal).isEmpty()||goal.equals(current)||goal.equals(pending))return;
   if(current.isEmpty())start(goal);else{pending=goal;if(exitTick<0)exitTick=ticks;}
   return;
  }
  if(packet.kind()!=LakeStoryPackets.DIALOGUE||mc.player==null)return;
  // Stable ID, resolved through the original editable Whiteout registry.
  String id=packet.text();
  if(!LakeDialogueLines.isLakeId(id)||!seenDialogues.add(id))return;
  DialogueManager.Script script=DialogueManager.findById(id);
  if(script==null||script.lines().isEmpty())script=DialogueCatalog.builtinLake(id);
  if(script!=null)StoryDialogueHud.route(mc,new DialogueScreen(script,null,140));
 }
 private static int color(int rgb,double opacity){return ((int)(Math.max(0,Math.min(1,opacity))*255)<<24)|(rgb&0xffffff);}
 private static void drawGoal(DrawContext context,MinecraftClient mc,double seconds){
  double interrupted=exitTick<0?1:1-LakeStoryPolicy.ease((ticks+lastDelta-exitTick)/5.0);
  double alpha=LakeStoryPolicy.opacity(seconds)*interrupted;
  if(alpha<.01)return;
  int screenWidth=mc.getWindow().getScaledWidth();
  int width=Math.min(285,Math.max(80,screenWidth-26));
  var title=mc.textRenderer.wrapLines(Text.literal(current),width-24);
  var description=mc.textRenderer.wrapLines(Text.literal(LakeStoryPolicy.description(current)),width-24);
  int height=22+(title.size()+description.size())*11;
  float x=(float)(screenWidth-width-13+(width+13)*(1-alpha));
  context.getMatrices().push();context.getMatrices().translate(x,24,0);
  context.fill(0,0,width,height,color(0x101c24,alpha*.78));
  context.fill(0,0,2,height,color(0x8ebdd1,alpha));
  int y=9;
  for(var line:title){context.drawTextWithShadow(mc.textRenderer,line,12,y,color(0xecf4f8,alpha));y+=11;}
  y+=5;
  double descAlpha=LakeStoryPolicy.descriptionOpacity(seconds)*interrupted;
  if(descAlpha>=.01)for(var line:description){context.drawTextWithShadow(mc.textRenderer,line,12,y,color(0xb6cbd6,descAlpha));y+=11;}
  context.getMatrices().pop();
 }
}
