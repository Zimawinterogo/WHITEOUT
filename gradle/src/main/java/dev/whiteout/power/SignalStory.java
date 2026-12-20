package dev.whiteout.power;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.whiteout.Store;
import dev.whiteout.power.lobby.LobbyState;
import dev.whiteout.power.lobby.Party;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.*;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.WorldSavePath;
import java.nio.file.*;
import java.util.*;
import static net.minecraft.server.command.CommandManager.*;

/** One server-owned story in the authored forest. Only files with a site manifest opt in. */
public final class SignalStory {
 private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
 private static final Map<MinecraftServer,SignalStory> RUNS=new WeakHashMap<>();
 private static final Set<UUID> BROKEN_NOTIFIED=new HashSet<>();
 private final MinecraftServer server;
 private final Path folder;
 private final Map<String,Map<String,int[]>> sites;
 private State state;
 private boolean failed,historyDirty;
 private final Map<UUID,Offer> offers=new HashMap<>();
 private final Set<ServerPlayerEntity> endTitles=Collections.newSetFromMap(new WeakHashMap<>());
 private final Set<ServerPlayerEntity> locationWarned=Collections.newSetFromMap(new WeakHashMap<>());
 private record Offer(String nonce,Map<String,String> choices){}
 private static final class Personal {
  Set<String> seen=new HashSet<>(),clues=new LinkedHashSet<>(),shared=new HashSet<>();
  String vote="";
  int rhythm;
  List<NarrativeHistory.Entry> history=new ArrayList<>();
 }
 private static final class State {
  int cycle=1,step,clock,chaseTicks,failures;
  String a="",b="",ending="";
  boolean intro;
  UUID actor;
  Map<String,String> recordings=new LinkedHashMap<>();
  int closingTicks,curtainAt;
  double revealX;
  Set<String> arrivals=new HashSet<>(),events=new HashSet<>();
  Map<String,Personal> people=new HashMap<>();
  Map<String,Integer> delayed=new HashMap<>();
 }
 private Personal personal(ServerPlayerEntity p){return state.people.computeIfAbsent(p.getUuidAsString(),unused->new Personal());}
 private SignalStory(MinecraftServer s)throws Exception{
  server=s;folder=s.getSavePath(WorldSavePath.ROOT);
  sites=JSON.fromJson(Files.readString(folder.resolve("whiteout-signal-sites.json")),new TypeToken<Map<String,Map<String,int[]>>>(){}.getType());
  Path progress=folder.resolve("whiteout-signal-progress.json");
  state=Files.exists(progress)?JSON.fromJson(Files.readString(progress),State.class):new State();
  if(state==null)throw new IllegalArgumentException("Invalid signal save: empty JSON");
  state.a=SaveIntegrityPolicy.sanitizeString(state.a);
  state.b=SaveIntegrityPolicy.sanitizeString(state.b);
  state.ending=SaveIntegrityPolicy.sanitizeString(state.ending);
  if(state.recordings==null)state.recordings=new LinkedHashMap<>();
  if(state.arrivals==null)state.arrivals=new HashSet<>();
  if(state.events==null)state.events=new HashSet<>();
  runId=state.events.stream().filter(k->k.startsWith("run.")).findFirst().orElse("");
  if(state.people==null)state.people=new HashMap<>();
  if(state.delayed==null)state.delayed=new HashMap<>();
  var check=SaveIntegrityPolicy.validate(state.cycle,state.step,state.clock,state.closingTicks,state.a,state.b,state.ending);
  if(!check.valid())throw new IllegalArgumentException("Invalid signal save (file preserved): "+check.diagnostic());
  point(1,"start");point(1,"exit");
  for(int c=2;c<=10;c++){
   for(var beat:SignalScript.beats(c))point(c,beat.point());
   point(c,"arrival");
   if(c<10)point(c,"exit");
  }
 }
 private void save(){if(failed)return;try{GridFileIO.writeAtomic(folder.resolve("whiteout-signal-progress.json"),JSON.toJson(state));historyDirty=false;}
  catch(Exception e){failed=true;System.err.println("[Whiteout] Signal save paused: "+e);}}
 private BlockPos point(int cycle,String key){
  var section=sites==null?null:sites.get(Integer.toString(cycle));
  int[] v=section==null?null:section.get(key);
  if(v==null||v.length!=3)throw new IllegalArgumentException("Missing site "+cycle+"/"+key);
  var at=new BlockPos(v[0],v[1],v[2]);
  return cycle==2&&key.equals("gate")&&at.equals(new BlockPos(8709,72,8312))?at.down():at;
 }
 static boolean finished(ServerPlayerEntity p){
  var run=RUNS.get(p.getServer());
  return run!=null&&run.member(p)&&!run.state.ending.isEmpty();
 }
 static boolean soloReady(MinecraftServer s){
  var r=RUNS.get(s);return r!=null&&!r.duo()&&r.sessionTwo()&&r.ready();
 }
 static int activeCycle(MinecraftServer s){
  if(s==null)return 0;
  var run=RUNS.get(s);
  return run!=null&&!run.failed?run.state.cycle:0;
 }
 static boolean inFinale(MinecraftServer s){
  if(s==null)return false;
  var run=RUNS.get(s);
  return run!=null&&(!run.state.ending.isEmpty()||run.state.closingTicks>0);
 }
 static boolean inLobby(MinecraftServer s){
  if(s==null)return false;
  var store=Store.get(s);
  var lobby=LobbyState.get(store);
  return lobby!=null&&!lobby.started();
 }
 static boolean storyActive(ServerPlayerEntity p){
  if(StoryPause.active(p.getServer()))return false;
  if(LakeStory.recoveryPending(p.getServer()))return false;
  var store=Store.get(p.getServer());if(store.error!=null)return false;
  var lobby=LobbyState.get(store);
  return (lobby==null||lobby.started())&&Party.active(p);
 }
 static boolean canReplay(ServerPlayerEntity p){
  var run=RUNS.get(p.getServer());if(run==null||DuoTestMode.active(p)!=null)return false;
  var store=Store.get(p.getServer());if(store.error!=null)return false;
  var lobby=LobbyState.get(store);
  boolean lobbyOwner=lobby==null||lobby.started()&&lobby.second()==null&&p.getUuid().equals(lobby.first());
  return SoloReplayPolicy.allowed(run.state.ending,run.state.closingTicks,run.member(p),run.duo(),
   run.ready()&&p.isAlive()&&!p.isSpectator()&&p.getServerWorld()==p.getServer().getOverworld(),
   p.getServer().getPlayerManager().getPlayerList().size()==1,
   !run.failed&&store.error==null,lobbyOwner,SharedScene.current(store)!=null);
 }
 private boolean member(ServerPlayerEntity p){String id=p.getUuidAsString();return id.equals(state.a)||id.equals(state.b);}
 private boolean duo(){return !state.b.isEmpty();}
 private void assign(ServerPlayerEntity p){
  if(!state.a.isEmpty())return;
  var lobby=LobbyState.get(Store.get(server));
  if(lobby!=null&&lobby.started()&&lobby.first()!=null){
   state.a=lobby.first().toString();if(lobby.second()!=null)state.b=lobby.second().toString();
  }else state.a=p.getUuidAsString();
  save();
 }
 private List<ServerPlayerEntity> players(){return server.getOverworld().getPlayers().stream().filter(this::member).filter(p->p.isAlive()&&!p.isSpectator()).toList();}
 private boolean ready(){return !failed&&players().size()==(duo()?2:1)&&players().stream().allMatch(SignalStory::storyActive);}
 private boolean roleB(ServerPlayerEntity p){return p.getUuidAsString().equals(state.b);}
 private static boolean near(ServerPlayerEntity p,BlockPos pos,int radius){return p.getPos().squaredDistanceTo(pos.toCenterPos())<=radius*radius;}
 private static void packet(ServerPlayerEntity p,int type,String data){ServerPlayNetworking.send(p,new LakeStoryPackets.Story(type,data));}
 private List<NarrativeHistory.Entry> historyEntries(ServerPlayerEntity p){
  var data=personal(p);if(data.history==null)data.history=new ArrayList<>();
  return data.history;
 }
 private void remember(ServerPlayerEntity p,String kind,String who,String text){
  if(failed||!member(p))return;
  if(NarrativeHistory.append(historyEntries(p),state.cycle,kind,who,text))historyDirty=true;
 }
 static boolean keyNote(ServerPlayerEntity p){
  var run=RUNS.get(p.getServer());
  if(run==null||run.state.cycle!=1||!run.member(p))return false;
  String text="Ключ от генераторной. Резервный генератор — на площадке лесопилки.";
  packet(p,10,text);
  if(run.personal(p).seen.add("lake.key.note"))run.remember(p,"note","Записка под крышкой",text);
  return true;
 }
 static void rememberLake(ServerPlayerEntity p,String id){
  var run=RUNS.get(p.getServer());
  if(run!=null&&run.state.cycle==1)run.remember(p,"dialogue","Я",LakeDialogueLines.defaultText(id));
 }
 private void history(ServerPlayerEntity p,int requested){
  if(!member(p)||!ready()||state.closingTicks!=0||!ServerPlayNetworking.canSend(p,LakeStoryPackets.HistoryPage.ID))return;
  var list=historyEntries(p);int n=list.size(),i=NarrativeHistory.index(requested,n);
  var e=n==0?null:list.get(i);
  if(e==null)ServerPlayNetworking.send(p,new LakeStoryPackets.HistoryPage(0,0,0,"","",""));
  else ServerPlayNetworking.send(p,new LakeStoryPackets.HistoryPage(i,n,e.cycle(),e.kind(),e.speaker(),e.text()));
 }
 private void line(ServerPlayerEntity p,String who,String text){
  quietUntil=server.getTicks()+180;
  packet(p,4,who+"\n"+text);remember(p,"dialogue",who,text);
 }
 private void say(String who,String text){for(var p:players())line(p,who,text);}
 private void playback(String id,String who){
  String recording=state.recordings.get(id);
  if(recording!=null)repeat(id,who,recording.substring(recording.indexOf('\n')+1));
 }
 private void later(String key,int ticks){state.delayed.putIfAbsent(key,ticks);}
 private void reply(){
  if(!duo()||state.recordings.containsKey("reply"))return;
  for(var p:players())if(roleB(p)&&near(p,point(4,"entry"),9)){
   original("reply",p.getName().getString(),near(p,point(4,"entry"),2)?"Я здесь. Дверь придержу.":"Я здесь.");save();
  }
 }
 private void original(String id,String who,String text){state.recordings.put(id,who+"\n"+text);for(var p:players()){line(p,who,text);personal(p).seen.add(id);}}
 private void repeat(String source,String who,String text){if(players().stream().allMatch(p->personal(p).seen.contains(source)))say(who,text);}
 private void sound(BlockPos at,SoundEvent sound,float pitch){server.getOverworld().playSound(null,at,sound,SoundCategory.BLOCKS,1f,pitch);}
 private void show(ServerPlayerEntity p,String title,String body,String... pairs){
  String nonce=UUID.randomUUID().toString().substring(0,8);
  Map<String,String> allowed=new LinkedHashMap<>();var data=new ArrayList<String>(List.of(title,body,nonce));
  for(int i=0;i<pairs.length;i+=2){String index=Integer.toString(i/2);allowed.put(index,pairs[i]);data.add(pairs[i+1]);}
  offers.put(p.getUuid(),new Offer(nonce,allowed));packet(p,5,JSON.toJson(data));
 }
 private String evidence(ServerPlayerEntity p,String id){
  if(id.equals("09_A")){
   String speaker=players().stream().filter(o->o!=p).map(o->o.getName().getString()).findFirst().orElse("Напарник");
   return (personal(p).seen.contains("reply")?"За дверью прозвучало «Я здесь». ":"")+"Дисплей: "+speaker+" — станция. "+speaker+" — за дверью.";
  }
  if(!id.equals("06_A"))return SignalScript.clue(id);
  var seen=personal(p).seen;
  return (seen.contains("postVoice")?"Со стороны поста донеслось «Я здесь». ":"")+
    (seen.contains("postFigure")?"У тропы стояла фигура в одежде напарника.":"");
 }
 private void glimpse(ServerPlayerEntity p){
  if(!member(p)||!ready()||state.cycle!=6||state.step<1||!near(p,point(6,"entry"),40))return;
  personal(p).seen.add("postFigure");
  if(duo()&&!roleB(p)&&state.step>=2)clue(p,"06_A");
  save();
 }
 private void clue(ServerPlayerEntity p,String id){
  if(!duo()||!personal(p).vote.isEmpty()||!personal(p).clues.add(id))return;
  save();card(p,id);
 }
 private void card(ServerPlayerEntity p,String id){
  var partner=players().stream().filter(other->other!=p).findFirst();
  String name=partner.map(other->other.getName().getString()).orElse(roleB(p)?"A":"B");
  show(p,"Личная находка",evidence(p,id)+"\nВы можете сообщить об этом игроку "+name+" или оставить при себе.",
    "share/"+id,"Сообщить","close","Не сообщать");
 }
 private void journal(ServerPlayerEntity p){
  if(!duo()){history(p,0);return;}
  var data=new ArrayList<String>();
  for(String id:personal(p).clues)if(!personal(p).shared.contains(id)){data.add("card/"+id);data.add(id+" · осмотреть");}
  String notes=personal(p).seen.contains("sole")?"Левый сапог. Две полосы от скобы, как на следе под окном.\n":"";
  var cache=supply();
  String reserve="reserve."+state.cycle;
  if(cache!=null&&personal(p).seen.contains(reserve)&&!state.events.contains(reserve))notes+=cache.hint()+"\n";
  show(p,"Личный журнал",notes+(data.isEmpty()?"Все доступные находки просмотрены.":"Выбери находку для раскрытия."),data.toArray(String[]::new));
 }
 private void select(ServerPlayerEntity p,String nonce,String index){
  if(!member(p)||!ready()||!state.ending.isEmpty())return;
  Offer offer=offers.get(p.getUuid());if(offer==null||!offer.nonce.equals(nonce))return;
  String op=offer.choices.get(index);if(op==null)return;offers.remove(p.getUuid());
  var data=personal(p);if(!data.vote.isEmpty())return;
  if(op.startsWith("side/")){sideChoice(p,op);return;}
  if(op.startsWith("tape/")){
   if(state.cycle!=9||state.step!=1||state.delayed.containsKey("signal2")||
      !p.canInteractWithBlockAt(point(9,"panel"),0))return;
   if(op.equals("tape/off"))completeBeat(SignalScript.beats(9).get(1));
   else if(op.equals("tape/replay")){
    for(int i=0;i<3;i++){
     setSwitch(point(9,"panel").add(i-1,1,1),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
     state.delayed.put("signal"+i,1+i*12);
    }
    save();
   }
   return;
  }
  if(op.startsWith("share/")){
   String id=op.substring(6);if(data.clues.contains(id)&&data.shared.add(id)){
    for(var other:players())if(other!=p)line(other,p.getName().getString(),evidence(p,id));save();}
  }else if(op.startsWith("card/")){String id=op.substring(5);if(data.clues.contains(id))card(p,id);}
  else if(op.startsWith("knock/")&&state.cycle==10&&!duo()){
   if(data.rhythm!=0||!near(p,knockDoor(),6))return;
   data.rhythm=Integer.parseInt(op.substring(6));
   sound(knockDoor(),SoundEvents.BLOCK_WOOD_HIT,1);
   state.delayed.put("knock",data.rhythm*2+5);save();
  }else if(op.startsWith("choose/")&&state.cycle==10){
   if(!state.ending.isEmpty()||state.closingTicks!=0||!data.vote.isEmpty())return;
   boolean first=op.endsWith("first");
   show(p,"Подтвердить решение",duo()?(first?"Фиксатор удержит створку напарника. Твоя зависит от его решения.":"Фиксатор направит привод на твою створку. Соседняя может остаться закрытой."):(first?"Выйти на дорогу?":"Дождаться человека за дверью?"),first?"commit/first":"commit/second","Подтвердить","close","Вернуться");
  }else if(op.startsWith("commit/")&&state.cycle==10&&near(p,point(10,"entry"),18)){
   if(!state.ending.isEmpty()||state.closingTicks!=0||!data.vote.isEmpty())return;
   String vote=op.substring(7);
   if(!DuoReliabilityPolicy.validVote(vote))return;
   data.vote=vote;
   // In SOLO the decision and ending are one save, never two independent writes.
   if(!duo())finish();
   else{
    save();
    if(!failed&&players().size()==2&&players().stream().allMatch(other->DuoReliabilityPolicy.validVote(personal(other).vote)))finish();
   }
  }
 }
 private void finale(ServerPlayerEntity p){
  if(!state.ending.isEmpty()||state.closingTicks!=0||!personal(p).vote.isEmpty())return;
  show(p,"Последняя дверь",duo()?"Общий привод. Один фиксатор на человека. Два одновременных запроса собственного прохода блокируют общий привод.":"Один фиксатор на две двери. Чтобы впустить отставшего, придётся остаться внутри и придержать дверь.",
   "choose/first",duo()?"Удержать выход для напарника":"Выйти самому и отпустить вторую дверь",
   "choose/second",duo()?"Забрать проход себе и закрыть за собой":"Открыть боковую дверь и дождаться человека");
 }
 private BlockPos knockDoor(){
  return point(10,sites.get("10").containsKey("knock")?"knock":"right");
 }
 private void setSwitch(BlockPos position,Block expected,net.minecraft.state.property.BooleanProperty property,boolean enabled){
  var world=server.getOverworld();
  var block=world.getBlockState(position);
  if(block.isOf(expected))world.setBlockState(position,block.with(property,enabled),Block.NOTIFY_ALL);
 }
 private void gate(String side,boolean open){
  for(int offset=-1;offset<=1;offset++){
   setSwitch(point(10,side).add(offset,-1,4),Blocks.SPRUCE_FENCE_GATE,FenceGateBlock.OPEN,open);
  }
 }
 private void finish(){
  var group=players();
  var aData=state.people.get(state.a);
  var bData=duo()?state.people.get(state.b):null;
  String voteA=aData==null?"":aData.vote;
  String voteB=bData==null?"":bData.vote;
  if(!DuoReliabilityPolicy.canFinish(duo(),state.ending,state.closingTicks,group.size(),voteA,voteB))return;
  long trust=group.stream().filter(p->personal(p).vote.equals("first")).count();
  state.ending=SignalScript.ending(duo(),(int)trust);
  state.closingTicks=1;state.curtainAt=0;state.revealX=0;state.delayed.clear();offers.clear();
  if(!duo()){save();if(failed)return;}
  for(var p:group){packet(p,6,"");packet(p,12,"");}
  sound(point(10,"left"),SoundEvents.BLOCK_LEVER_CLICK,.78f);
  if(duo())sound(point(10,"right"),SoundEvents.BLOCK_LEVER_CLICK,.95f);
  if(state.ending.equals("S2"))setSwitch(knockDoor(),Blocks.IRON_DOOR,DoorBlock.OPEN,true);
  for(var p:group){
   boolean exits=state.ending.equals("S1")||state.ending.equals("D1")||
       state.ending.equals("D2")&&personal(p).vote.equals("second");
   gate(roleB(p)?"right":"left",exits);
  }
  if(duo())save();
 }
 private boolean road(ServerPlayerEntity p){
  return state.ending.equals("S1")||state.ending.equals("D1")||
     state.ending.equals("D2")&&personal(p).vote.equals("second");
 }
 private void stage(ServerPlayerEntity p,int t){
  var world=server.getOverworld();
  boolean right=roleB(p);
  if(t==2){
   if(expanded()){
    var a=state.ending.equals("S2")?knockDoor().north(2):point(10,right?"right":"left").south().down();
    p.teleport(world,a.getX()+.5,a.getY(),a.getZ()+.5,0,7);
   }else if(state.ending.equals("S2"))p.teleport(world,8299.5,73,9482.5,0,15);
   else p.teleport(world,right?8308.9:8304.1,73,9481.5,0,4);
  }
  if(t==20&&road(p)){
   if(Files.isRegularFile(folder.resolve("whiteout-dawn-v1")))
    p.teleport(world,8250.5,73,9656.25+(state.ending.equals("D1")?(right?.75:-.75):0),-65,13);
   else teleport(p,point(10,"road"));
  }
  if(t==28&&state.ending.equals("S2")){
   setSwitch(knockDoor(),Blocks.IRON_DOOR,DoorBlock.OPEN,false);
   sound(knockDoor(),SoundEvents.BLOCK_IRON_DOOR_CLOSE,.8f);
   p.teleport(world,8310.5,72.1,8315.25,0,7);
  }
 }
 private void direct(ServerPlayerEntity p,int t){
  String id=state.ending,side=roleB(p)?"1":"0";
  if(t==3)packet(p,9,id.equals("S2")?"s2_threshold":id.equals("D3")?"10_locked_"+side:"10_gate_"+side);
  if(t==26&&road(p)&&p.getZ()>9600)packet(p,9,id.equals("D2")?"d2_waiting":"dawn");
  if(t==32&&id.equals("S2"))packet(p,9,"s2_window");
  if(t==32&&id.equals("D2")&&!road(p))packet(p,9,"10_alone_"+side);
  if(state.curtainAt>0&&t==state.curtainAt-32&&(id.equals("S1")||id.equals("D1")))
   packet(p,9,id.equals("S1")?"s1_prints":"d1_prints");
 }
 private void frame(ServerPlayerEntity p,int t){
  String self=p.getUuidAsString();
  String other=duo()?(roleB(p)?state.a:state.b):self;
  packet(p,7,String.join("|",state.ending,""+t,""+state.curtainAt,""+road(p),self,other,""+roleB(p),""+state.revealX));
 }
 private void yardSound(BlockPos at){
  sound(at,state.events.contains("yard.gate")?SoundEvents.BLOCK_FENCE_GATE_OPEN:
    SoundEvents.BLOCK_SNOW_STEP,.85f);
 }
 private void endTitle(ServerPlayerEntity p){
  if(endTitles.add(p))packet(p,8,canReplay(p)?(SoloLobbyReturn.configured(p)?"lobby":"replay"):"");
 }
 private void closing(){
  if(state.closingTicks==0){
   for(var p:players())if(DuoReliabilityPolicy.shouldSendEndTitleOnReconnect(state.ending,state.closingTicks,member(p),ready()))endTitle(p);
   return;
  }
  if(!ready())return;
  int t=++state.closingTicks;
  String id=state.ending;
  var group=players();
  // A crash after committing the ending but before applying blocks is recoverable.
  if(!duo()&&t==2){
   gate("left",id.equals("S1"));
   setSwitch(knockDoor(),Blocks.IRON_DOOR,DoorBlock.OPEN,id.equals("S2"));
  }
  for(var p:group)stage(p,t);
  if(t==5&&id.equals("S1"))say("Я","Я отпустил вторую тягу. За дверью всё ещё стучат. Теперь уже с той стороны.");
  if(t==24&&id.equals("S1"))say("Я","Рассвет. Впервые дорога не вернула меня домой. Только следы идут впереди.");
  if(t==24&&id.equals("S2"))say("Я","Я держал дверь, пока шаги не стихли. А потом снова услышал свой голос из дома.");
  if(t==9&&id.equals("S1"))sound(knockDoor(),SoundEvents.BLOCK_WOOD_HIT,.8f);
  if(id.equals("S2")){
   if(t==7)for(var p:group)if(personal(p).seen.contains("thermos"))line(p,"Я","Я же его с собой забрал.");
   if(t==12||t==17)sound(knockDoor(),SoundEvents.BLOCK_MUD_STEP,.68f);
   if(t==49)for(var p:group)if(personal(p).seen.contains("worker"))line(p,"Я","Илья, я у проходной. Открой.");
   if(t==79)sound(point(1,"start"),SoundEvents.BLOCK_LEVER_CLICK,.8f);
  }
  if(id.equals("D3")){
   if(t==32)yardSound(point(10,"road"));
   if(t==44)yardSound(point(10,"entry"));
  }
  if(id.equals("D2")&&t==35)for(var p:group)
   if(!road(p)&&personal(p).seen.contains(roleB(p)?"call":"reply"))
    line(p,"Из коридора",roleB(p)?"Я у тебя.":"Я здесь.");
  if(state.curtainAt==0){
   state.curtainAt=switch(id){
    case "S1"->SoloFinalePolicy.s1CurtainAt(t,group.getFirst().getX()>=8370&&group.getFirst().getZ()>9600);
    case "S2"->76;
    case "D1"->t>=96||t>=56&&group.stream().anyMatch(p->p.getZ()>9600&&p.getX()>8320)?t+36:0;
    case "D2"->76;
    default->54;
   };
  }
  if(state.curtainAt!=0&&state.revealX==0){
   state.revealX=group.stream().mapToDouble(ServerPlayerEntity::getX).min().orElse(8250)+2;
   save();
  }
  if(t%2==0||state.curtainAt==t+42||state.curtainAt==t+36)for(var p:group)frame(p,t);
  for(var p:group)direct(p,t);
  if(id.equals("S1")&&state.curtainAt>0&&t==state.curtainAt-28&&state.events.add("s1.finalThought")){
   say("Я","Оно вышло со мной?");
   save();
  }
  if(id.equals("S1")&&state.curtainAt>0&&t>state.curtainAt-33&&t<state.curtainAt-3&&t%3==0){
   var p=group.getFirst();
   server.getOverworld().playSound(null,p.getBlockPos().east(4),SoundEvents.BLOCK_SNOW_STEP,SoundCategory.BLOCKS,.45f,.82f);
  }
  if(t==20||t==28)checkpoint=true;
  if(t==28||t%20==0)save();
  if(state.curtainAt>0&&t>=state.curtainAt+32){
   if(!duo()){
    state.closingTicks=0;save();if(failed)return;
    for(var p:group)endTitle(p);
   }else{
    for(var p:group)packet(p,8,"");
    state.closingTicks=0;save();
   }
   checkpoint=true;
  }
 }
 private void teleport(ServerPlayerEntity p,BlockPos pos){p.teleport(server.getOverworld(),pos.getX()+.5,pos.getY(),pos.getZ()+.5,p.getYaw(),p.getPitch());}
 private void completeBeat(SignalScript.Beat beat){
  int c=state.cycle,k=state.step++;
  if(c==4&&k==2){original("call","Я",beat.text());reply();later("radio",12);later("splice",25);}
  else if(!duo()&&k==0&&(c==5||c==8))sound(point(c,beat.point()),SoundEvents.BLOCK_SNOW_STEP,1);
  else if(c!=2||k!=1)say(beat.speaker(),beat.text());
  
  if(c==2&&k==1){later("yard",5);later("millStart",15);}
  if(c==3&&k==1){sound(point(3,"call"),SoundEvents.BLOCK_LEVER_CLICK,.8f);repeat("thermos","Из цеха",LakeDialogueLines.entries().stream().filter(l->l.id().equals(LakeDialogueLines.THERMOS)).findFirst().orElseThrow().text());original("worker","Громкоговоритель","Илья, я у проходной. Открой.");}
  if(c==4&&k==1)for(var p:players())if(near(p,point(4,"clue"),5))packet(p,9,"04_log");
  if(c==4&&k==1)say("Журнал Ильи","23:05. Увёл смену по старой линии. Отметил столбы белым. Один отстал. Вернусь за ним. Запас снаряжения в бочке у входа.");
  if(c==4&&k==2&&duo())for(var p:players())if(!roleB(p))clue(p,"04_A");
  if((c==5||c==8)&&k==0){seenTicks=spawnRetries=0;spawnActor(beat.point());}
  if(c==5&&k==1||c==8&&k==1)removeActor();
  if(c==6&&k==0){sound(point(c,"light"),SoundEvents.BLOCK_LEVER_CLICK,1);later("beam",12);}
  if(c==7&&k==0)say("На стене","Два рычага, два гнезда. Пока держишь рычаг, открыта соседняя створка. Рядом можно проверить вызов.");
  if(c==8&&k==1){
   state.delayed.remove("run");state.delayed.remove("secondCall");
   var door=point(8,"entry");
   var block=server.getOverworld().getBlockState(door);
   if(block.getBlock() instanceof DoorBlock){
    setSwitch(door,block.getBlock(),DoorBlock.OPEN,false);
    sound(door,SoundEvents.BLOCK_WOODEN_DOOR_CLOSE,1);
   }
  }
  if(c==8&&k==0&&duo()){later("secondCall",17);later("run",26);}
  if(c==9&&k==0){
   for(var p:players())if(near(p,point(9,"entry"),7))packet(p,9,"09_tape");
   for(int index=0;index<3;index++)state.delayed.put("signal"+index,1+index*12);
  }
  if(c==9&&k==1){
   for(int index=0;index<3;index++){
    state.delayed.remove("signal"+index);
    setSwitch(point(9,"panel").add(index-1,1,1),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
   }
  }
  if(c==6&&k==1){
   if(!duo()&&personal(players().getFirst()).seen.contains("thermos"))say("Я","Термос-то я ему сегодня так и не отдал.");
   later("windowCall",6);
  }
  if(c==6&&k==2){sound(point(c,"window"),SoundEvents.BLOCK_GLASS_BREAK,1);repeat("thermos","Телевизор","Обещал же…");repeat("worker","Телевизор","Открой.");later("handle",11);}
  if(c==8&&k==0)repeat("worker","Из леса","Илья, я у проходной. Открой.");
  if(c==9&&k==1){if(duo())for(var p:players())if(roleB(p))line(p,"Индикатор","Передача отключена.");sound(point(9,"panel"),SoundEvents.BLOCK_IRON_DOOR_CLOSE,.6f);later("recorder",12);}
  if(c==9&&k==2)say("Под дверью","На стекле оттаял след ладони. Под ним борозда от левой ноги. На полу лежит фиксатор.");
  if(c==9&&k==2&&duo())for(var p:players())if(!roleB(p)){if(personal(p).seen.contains("reply"))line(p,"За дверью","Я здесь.");clue(p,"09_A");}
  if(c==10&&k==0){
   if(duo()){for(var p:players())if(!roleB(p)&&personal(p).seen.contains("reply"))line(p,"Из-за двери","Я здесь.");}
   else{
    if(personal(players().getFirst()).seen.contains("sole"))say("Я","Если это ты… я всё-таки пришёл.");
    if(state.events.contains("model.call")){sound(knockDoor(),SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),.8f);later("doorBell",2);}
    else say("Боковая дверь","Рычажок по ту сторону стекла качнулся.");
    say("Я","Ты меня слышишь?");
   }
  }
  if(!duo()&&sessionTwo()){
   var lore=StoryLoreArcs.afterStep(c,state.step);
   if(lore!=null&&state.events.add(lore.id()))say(lore.speaker(),lore.text());
  }
  save();
 }
 private void spawnActor(String key){
  removeActor();BlockPos base=point(state.cycle,key).south(18);
  if(state.cycle==8){
   var player=players().getFirst();
   var back=player.getRotationVec(1).multiply(-1,0,-1).normalize();
   if(back.lengthSquared()<.1)back=net.minecraft.util.math.Vec3d.fromPolar(0,player.getYaw()).multiply(-1);
   base=BlockPos.ofFloored(player.getPos().add(back.multiply(21)));
  }
  var actor=new ArmorStandEntity(server.getOverworld(),base.getX()+.5,base.getY(),base.getZ()+.5);
  actor.setNoGravity(true);actor.setInvulnerable(true);actor.setSilent(true);
  actor.equipStack(EquipmentSlot.HEAD,new ItemStack(Items.WITHER_SKELETON_SKULL));
  actor.equipStack(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
  actor.equipStack(EquipmentSlot.LEGS,new ItemStack(Items.NETHERITE_LEGGINGS));
  actor.equipStack(EquipmentSlot.FEET,new ItemStack(Items.NETHERITE_BOOTS));
  actor.addCommandTag("whiteout_signal_echo");
  var group=players();
  if(!group.isEmpty()){
   var target=group.getFirst();
   float yaw=(float)(Math.toDegrees(Math.atan2(target.getZ()-actor.getZ(),target.getX()-actor.getX()))-90.0);
   actor.setYaw(yaw);
  }
  var world=server.getOverworld();
  if(!duo()&&!group.isEmpty()){
   var viewer=group.getFirst();
   // In a whiteout a stationary figure beyond the fog can pass vanilla canSee().
   // The moving C8 pursuer still needs the original approach distance.
   int[] distances=state.cycle==5?new int[]{6,5,7,4}:new int[]{13,11,15,9,7};
   for(int angle:new int[]{0,10,-10,20,-20,28,-28})for(int distance:distances){
    var forward=net.minecraft.util.math.Vec3d.fromPolar(0,viewer.getYaw()+angle);
    var at=BlockPos.ofFloored(viewer.getPos().add(forward.multiply(distance)));
    for(int dy:new int[]{0,1,-1,2,-2,3,-3}){
     var floor=at.up(dy).down();
     var shape=world.getBlockState(floor).getCollisionShape(world,floor);
     if(shape.isEmpty()||!world.getFluidState(floor).isEmpty())continue;
     actor.setPosition(floor.getX()+.5,floor.getY()+shape.getMax(net.minecraft.util.math.Direction.Axis.Y),floor.getZ()+.5);
     if(!world.isSpaceEmpty(actor,actor.getBoundingBox())||!viewer.canSee(actor))continue;
     if(state.cycle==5&&!visibleTorso(viewer,actor))continue;
     actor.setYaw(viewer.getYaw()+angle+180);
     actor.addCommandTag("whiteout_in_view");
     if(world.spawnEntity(actor))state.actor=actor.getUuid();
     return;
    }
   }
   return;
  }
  if(group.stream().anyMatch(p->p.squaredDistanceTo(actor)<36))return;
  for(int dy:new int[]{0,1,-1,2,-2}){
   var candidate=base.up(dy);
   actor.setPosition(candidate.getX()+.5,candidate.getY(),candidate.getZ()+.5);
   if(world.isSpaceEmpty(actor,actor.getBoundingBox())&&
      !world.getBlockState(candidate.down()).getCollisionShape(world,candidate.down()).isEmpty()){
    if(world.spawnEntity(actor))state.actor=actor.getUuid();
    return;
   }
  }
 }
 private void removeActor(){
  if(state.actor!=null){var e=server.getOverworld().getEntity(state.actor);if(e!=null)e.discard();state.actor=null;}
 }
 private void stepActor(net.minecraft.entity.Entity actor,net.minecraft.util.math.Vec3d delta){
  var world=server.getOverworld();
  for(double angle:new double[]{0,.65,-.65,1.25,-1.25}){
   var horizontal=delta.multiply(1,0,1).rotateY((float)angle);
   var box=actor.getBoundingBox().offset(horizontal);
   // Follow snow layers, stairs and single steps without cutting through solid walls.
   for(double rise:new double[]{0,.5,1}){
    var raised=box.offset(0,rise,0);
    if(!world.isSpaceEmpty(actor,raised))continue;
    var sweep=raised.stretch(0,-rise-1.05,0);
    double down=net.minecraft.util.shape.VoxelShapes.calculateMaxOffset(
      net.minecraft.util.math.Direction.Axis.Y,raised,world.getBlockCollisions(actor,sweep),-rise-1.05);
    if(rise+down< -1.001)continue;
    actor.setPosition(actor.getPos().add(horizontal).add(0,rise+down,0));return;
   }
  }
 }
 private boolean visibleTorso(ServerPlayerEntity viewer,net.minecraft.entity.Entity actor){
  var eye=viewer.getEyePos();
  var chest=actor.getPos().add(0,1.25,0);
  if(eye.squaredDistanceTo(chest)>64)return false;
  var ray=new net.minecraft.world.RaycastContext(eye,chest,
    net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,viewer);
  return viewer.getServerWorld().raycast(ray).getType()==net.minecraft.util.hit.HitResult.Type.MISS;
 }
 private int seenTicks,spawnRetries;
 private void revealThreat(){
  int c=state.cycle;
  if(duo()||state.step!=1||(c!=5&&c!=8)||state.events.contains("seen.echo."+c))return;
  if(state.actor==null){
   seenTicks=0;
   if(state.clock%2==0&&spawnRetries++<12)spawnActor(c==5?"track":"chase");
   return;
  }
  var e=server.getOverworld().getEntity(state.actor);
  if(e==null||players().isEmpty())return;
  var viewer=players().getFirst();
  var dir=e.getPos().add(0,1.25,0).subtract(viewer.getEyePos()).normalize();
  if(viewer.getRotationVec(1).dotProduct(dir)<.89||!viewer.canSee(e)||!visibleTorso(viewer,e)){seenTicks=0;return;}
  if(++seenTicks<3)return;
  seenTicks=spawnRetries=0;
  state.events.add("seen.echo."+c);
  say("Я",c==5?"На тропе кто-то стоит. Он смотрит прямо на меня. Надо добраться до света на посту.":"Он снова здесь! К станции, пока он не догнал!");
  if(c==8)later("secondCall",17);
  save();
 }
 private void moveActor(){
  if(state.actor==null)return;var entity=server.getOverworld().getEntity(state.actor);if(entity==null)return;
  var group=players();if(group.isEmpty())return;
  var p=group.stream().min(Comparator.comparingDouble(entity::squaredDistanceTo)).orElseThrow();
  var dir=p.getPos().subtract(entity.getPos());double distance=dir.length();
  if(distance>0.05){
   float yaw=(float)(Math.toDegrees(Math.atan2(dir.z,dir.x))-90.0);
   entity.setYaw(yaw);
  }
  if(state.cycle==8){
   if(++state.chaseTicks<9)return;
   if(distance<2.2&&state.failures<2){
    teleport(p,point(8,"chase"));state.failures++;state.chaseTicks=0;
    // The old fixed respawn was inside the stairs on the authored trail.
    spawnActor("chase");save();
   }else if(distance>2){
    double speed=state.failures<2?0.27:0.21;
    stepActor(entity,dir.normalize().multiply(speed));
   }
  }else if(state.cycle==5&&distance>6.0&&p.getVelocity().horizontalLengthSquared()>.0001){
   stepActor(entity,dir.normalize().multiply(0.18));
  }
 }
 private void delayed(){
  var iterator=state.delayed.entrySet().iterator();
  while(iterator.hasNext()){
   var event=iterator.next();int ticks=event.getValue()-1;event.setValue(ticks);
   if(event.getKey().equals("knock")&&ticks>0){
    int rhythm=personal(players().getFirst()).rhythm;
    if(ticks>=rhythm+6||ticks>=3&&ticks<rhythm+3)sound(knockDoor(),SoundEvents.BLOCK_WOOD_HIT,1);
    if(ticks==1)server.getOverworld().playSound(null,knockDoor(),SoundEvents.BLOCK_WOOD_HIT,SoundCategory.BLOCKS,.25f,1f);
   }
   if(ticks>0)continue;
   switch(event.getKey()){
    case "tower.step"->soft(local(8238,73,8245),SoundEvents.BLOCK_WOOD_STEP,.28f,.92f);
    case "tower.door"->boothDoor(true);
    case "tower.future"->soft(local(8236,72,8247),SoundEvents.BLOCK_IRON_DOOR_CLOSE,.3f,.7f);
    case "office.ring"->soft(local(8238,74,8389),SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),.42f,1.6f);
    case "weather.gust"->squall(local(8391,72,8247));
    case "side.tone"->{if(state.cycle==5)sound(anchor(Moment.PHONE),SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),.7f);}
    case "side.disconnect"->{if(state.cycle==5){
     state.events.add("side.hung");sideLamp(8328,8392,false);
     for(int x:WINDOWS)sideLamp(x,8396,true);
     checkpoint=true;
    }}
    case "yard"->{
     if(!state.events.contains("yard.gate"))state.events.add("yard.walk");
     yardSound(point(2,"house"));say("Я",state.events.contains("yard.gate")?"Стой… Калитка скрипнула ещё раз. Внутри дома.":"Я остановился. А в доме кто-то ещё идёт.");
    }
    case "probe"->sound(point(4,"model"),SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),1);
    case "millStart"->{sound(point(2,"gate"),SoundEvents.BLOCK_PISTON_EXTEND,.55f);say("Я","Лесопилка заработала. Может, там знают, где рыбак. Пойду по дороге за штабелем.");}
    case "radio"->{playback("call","Динамик");setSwitch(point(4,"model").south(),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,true);}
    case "splice"->{
     setSwitch(point(4,"model").south(),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
     repeat("call","Динамик","Я у тебя.");repeat("worker","Динамик","Открой.");
    }
    case "beam"->{
     for(var p:players())if(near(p,point(6,"light"),6)){packet(p,9,"06_beam");packet(p,11,"sleeve");}
     var light=point(6,"light");
     var lever=server.getOverworld().getBlockState(light);
     if(lever.isOf(Blocks.LEVER))setSwitch(light.south(),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,lever.get(LeverBlock.POWERED));
     sound(light,SoundEvents.BLOCK_LEVER_CLICK,.7f);
    }
    case "windowCall"->{
     if(!duo()){
      if(personal(players().getFirst()).seen.contains("postFigure"))say("Я","Куртка была точь-в-точь моя…");
      else say("За окном","Полоса света снова скользит по забору.");
     }
     else for(var p:players())if(!roleB(p)){
      if(personal(p).seen.contains("reply")){line(p,"Со стороны поста","Я здесь.");personal(p).seen.add("postVoice");}
      if(personal(p).seen.contains("postVoice")||personal(p).seen.contains("postFigure"))clue(p,"06_A");
     }
    }
    case "handle"->sound(point(6,"window").west().south(3),SoundEvents.BLOCK_WOODEN_DOOR_CLOSE,.65f);
    case "secondCall"->playback("worker","Совсем рядом");
    case "run"->say("Я",duo()?"Да беги ты, беги!":"Давай, ноги, давайте…");
    case "recorder"->{
     if(!duo())repeat("worker","Со стороны боковой двери","Открой.");
     else for(var p:players())if(roleB(p)&&near(p,point(9,"clue"),5))clue(p,"09_B");
    }
    case "doorBell"->sound(knockDoor(),SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),1.2f);
    case "modelBell"->sound(point(7,"model"),SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),1.2f);
    case "releaseModel"->{
     setSwitch(point(7,"model").west().up(),Blocks.SPRUCE_FENCE_GATE,FenceGateBlock.OPEN,false);
     if(needsModel()&&state.events.remove("model.first"))say("Я","Не успел. Попробую ещё раз с центрального.");
    }
    case "signal0","signal1","signal2"->{
     int index=Integer.parseInt(event.getKey().substring(6));
     playback(new String[]{"thermos","worker","call"}[index],new String[]{"Дом · запись","Цех · запись","Пост · запись"}[index]);
     setSwitch(point(9,"panel").add(index-1,1,1),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,true);
    }
    case "model"->{
     if(sites.get("7").containsKey("replica")){
      var model=server.getOverworld().getBlockState(point(7,"model"));
      if(model.isOf(Blocks.LEVER))setSwitch(point(7,"replica"),Blocks.LEVER,LeverBlock.POWERED,model.get(LeverBlock.POWERED));
     }
     for(var p:players())if(roleB(p))clue(p,"07_B");
    }
    case "glass"->{for(var p:players())if(roleB(p))clue(p,"10_B");}
    case "knock"->{for(var p:players()){
     line(p,"Из-за двери","Потише. Я тебя и так слышу.");
     if(state.events.remove("exit.pending")&&near(p,point(10,"left"),6))finale(p);
    }}
   }
   iterator.remove();save();
  }
 }
 private boolean trail(){return sites.get("3").containsKey("breaker");}
 private boolean needsModel(){return trail()&&state.cycle==7&&state.step==2&&!state.events.contains("model.tested");}
 private boolean needsPower(){return trail()&&state.cycle==3&&state.step==1&&!state.events.contains("mill.feed");}
 private int lastPull=-20;
 private int pulls;
 private boolean trailUse(ServerPlayerEntity p,BlockPos pos){
  if(!trail()||!member(p)||!ready()||!state.ending.isEmpty()||!p.canInteractWithBlockAt(pos,0))return false;
  var block=server.getOverworld().getBlockState(pos);
  if(state.cycle==2&&state.step<2&&block.getBlock() instanceof FenceBlock&&pos.isWithinDistance(point(2,"gate"),6)&&Math.abs(pos.getZ()-point(2,"gate").getZ())>=2){
   var beats=SignalScript.beats(2);
   if(state.step==0)completeBeat(beats.get(0));
   state.events.add("yard.walk");completeBeat(beats.get(1));return true;
  }
  if(state.cycle==2&&state.step<2&&pos.equals(point(2,"gate"))&&block.getBlock() instanceof FenceGateBlock){
   if(duo()&&state.clock-lastPull<2)return true;
   lastPull=state.clock;
   sound(pos,SoundEvents.BLOCK_WOODEN_DOOR_CLOSE,.6f);
   if(duo()&&++pulls<3){p.sendMessage(Text.literal("Примёрзла. Потяни ещё раз ("+pulls+"/3)"),true);return true;}
   setSwitch(pos,block.getBlock(),FenceGateBlock.OPEN,true);
   state.events.add("yard.gate");
   var beats=SignalScript.beats(2);
   if(state.step==0)completeBeat(beats.get(0));
   completeBeat(beats.get(1));return true;
  }
  if(state.cycle==3&&pos.equals(point(3,"breaker"))){
   if(state.step>=2)return true;
   if(state.step==0)completeBeat(SignalScript.beats(3).get(0));
   if(state.events.add("mill.feed")){
    setSwitch(pos,Blocks.LEVER,LeverBlock.POWERED,true);
    sound(pos,SoundEvents.BLOCK_LEVER_CLICK,1);
    say("Я","Загорелась. Теперь можно вызвать смену.");save();
   }
   return true;
  }
  if(state.cycle==3&&pos.equals(point(3,"call"))&&!state.events.contains("mill.feed")){
   if(state.step==0)completeBeat(SignalScript.beats(3).get(0));
   p.sendMessage(Text.literal("Нет питания. Автомат снаружи у входа."),true);return true;
  }
  if(needsModel()){
   if(pos.equals(point(7,"model"))){
    state.events.add("model.first");
    state.delayed.put("releaseModel",32);save();
    p.sendMessage(Text.literal("Щёлкнуло. Восемь секунд на соседний рычаг."),true);
   }else if(pos.equals(point(7,"replica"))){
    if(!state.events.contains("model.first")||state.delayed.getOrDefault("releaseModel",0)<=0){p.sendMessage(Text.literal("Сначала рычаг в центре."),true);return true;}
    state.events.add("model.tested");sound(pos,SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),.8f);
    say("Я","Ага. С моей стороны открывается чужая калитка.");save();
   }
  }
  return false;
 }
 private final Set<String> notified=new HashSet<>();
 private boolean checkpoint;
 private final Set<UUID> openedSupplies=new HashSet<>();
 private void syncCheckpoint(){
  if(historyDirty&&!failed)save();
  if(!checkpoint||failed)return;
  checkpoint=false;
  server.saveAll(false,true,false);
 }
 private void compass(ServerPlayerEntity p,BlockPos pos){
  int n=state.cycle;
  if(n<4||n>9||state.events.contains("compass.found"))return;
  boolean desk=(n==4||n==7)&&sites.get(""+n).containsKey("supply")&&pos.equals(point(n,"supply"));
  if(!desk&&(supply()==null||!pos.equals(supply().note())))return;
  if(!(server.getOverworld().getBlockEntity(pos) instanceof net.minecraft.block.entity.BarrelBlockEntity b)||b.getLootTable()!=null)return;
  if(state.events.contains("compass.placed."+n))return;
  for(int i=13;i<b.size();i++)if(b.getStack(i).isEmpty()){
   var stack=StoryCompass.create();
   stack.set(net.minecraft.component.DataComponentTypes.CUSTOM_NAME,Text.literal("Компас Ильи"));
   b.setStack(i,stack);b.markDirty();state.events.add("compass.placed."+n);save();break;
  }
 }
 private final Map<ServerPlayerEntity,Integer> visibility=new WeakHashMap<>();
 private int observedCycle;
 private void syncCycle(){
  if(observedCycle!=state.cycle){
   if(observedCycle!=0){state.delayed.clear();offers.clear();state.arrivals.clear();}
   clearSideBlocks(observedCycle);sideViews.clear();
   observedCycle=state.cycle;visibility.clear();glows.clear();
  }
  for(var p:players()){
   int trail=!state.ending.isEmpty()?0:state.cycle==1&&LakeStory.trailVisible(p)?1:state.cycle==2&&state.step>=1?2:0;
   if(!visibility.containsKey(p))packet(p,12,"");
   if(!Objects.equals(visibility.put(p,trail),trail))packet(p,13,Integer.toString(trail));
  }
 }
 private boolean recoverSoloLocation(){
  if(!state.intro||!ready())return true;
  for(var p:players()){
   int plot=LoopPolicy.assignedPlot(state.cycle,state.arrivals.contains(p.getUuidAsString()));
   if(!recoverMember(p,plot))return false;
  }
  return true;
 }
 private boolean recoverMember(ServerPlayerEntity p,int plot){
  boolean moved=sites.get(""+plot).containsKey("exit")&&sessionTwo();
  if(moved&&!duo()&&!p.isSpectator()&&sites.get("1").get("exit")[2]==8426
     &&LoopPolicy.beyondPostSensor(plot,p.getBlockX(),p.getBlockZ())){
   // Re-enter through ForestLoop, so bypassing the sensor cannot commit a cycle.
   var exit=point(plot,"exit");
   loopBack(p,exit.getX()+.5,exit.getY(),exit.getZ()-4.5);
   return false;
  }
  double over=LoopPolicy.overflow(plot,p.getX(),p.getZ(),moved);
  if(over<=0||!expanded()&&LoopPolicy.plotAt(p.getX(),p.getZ())==plot)return true;
  if(expanded()&&over<=3){
   var center=new BlockPos(8320+(plot-1)%3*384,72,8320+(plot-1)/3*384);
   var v=new net.minecraft.util.math.Vec3d(center.getX()-p.getX(),0,center.getZ()-p.getZ()).normalize();
   var step=v.multiply((over+1.5)*1.5);
   if(p.getWorld().isSpaceEmpty(p,p.getBoundingBox().offset(step))){
    p.teleport(server.getOverworld(),p.getX()+step.x,p.getY(),p.getZ()+step.z,p.getYaw(),p.getPitch());
    p.setVelocity(v.multiply(.34));p.velocityModified=true;p.fallDistance=0;
    return true;
   }
  }
  // Only a committed forest route changes the plot. Recover stale saves and off-road crossings.
  var world=server.getOverworld();var at=point(plot,plot==1?"start":"arrival");
  world.getChunk(at.getX()>>4,at.getZ()>>4);
  // Forest arrival markers are one block above the packed trail.
  if(plot>1&&world.isAir(at)&&world.isAir(at.down()))at=at.down();
  var floor=world.getBlockState(at).getCollisionShape(world,at);
  double x=at.getX()+.5,y=at.getY()+(floor.isEmpty()?0:floor.getMax(net.minecraft.util.math.Direction.Axis.Y)),z=at.getZ()+.5;
  if(y>=at.getY()+1||world.getBlockState(at.down()).getCollisionShape(world,at.down()).isEmpty()
    ||!world.getFluidState(at).isEmpty()||!world.isSpaceEmpty(p,p.getBoundingBox().offset(x-p.getX(),y-p.getY(),z-p.getZ()))){
   if(locationWarned.add(p))p.sendMessage(Text.literal("[Whiteout] Позиция не совпадает с сохранённым циклом. Точка восстановления занята."),false);
   return false;
  }
  p.teleport(world,x,y,z,p.getYaw(),p.getPitch());p.fallDistance=0;
  if(LoopPolicy.plotAt(p.getX(),p.getZ())!=plot)return false;
  checkpoint=true;
  return true;
 }
 private boolean expanded(){return sites.get("1").containsKey("investigation");}
 private BlockPos local(int x,int y,int z){
  int n=state.cycle-1;
  return new BlockPos(x+n%3*384,y,z+n/3*384);
 }
 private Investigation.Task pending(){
  if(!expanded())return null;
  int c=state.cycle;
  if(c==1){
   if(!ready()||!LakeStory.canExitLake(players().getFirst()))return null;
  }else if(state.step<SignalScript.beats(c).size()||needsModel()||state.delayed.containsKey("splice")||state.delayed.containsKey("handle"))return null;
  var chain=Investigation.chain(c);
  int index=Investigation.pending(c,state.events);
  return index==chain.size()?null:chain.get(index);
 }
 private boolean unfinished(){
  return expanded()&&Investigation.pending(state.cycle,state.events)<Investigation.chain(state.cycle).size();
 }
 private int hintCycle=-1,hintStep=-1,hintSince;
 private void guide(ServerPlayerEntity p,BlockPos pos,boolean use){
  int c=state.cycle,k=state.step;
  if(c!=hintCycle||k!=hintStep){
   hintCycle=c;hintStep=k;hintSince=state.clock;
  }
  if(use&&near(p,pos,6)&&p.raycast(5,1,false) instanceof net.minecraft.util.hit.BlockHitResult hit
     &&hit.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK&&hit.getBlockPos().equals(pos)){
   double reach=p.getBlockInteractionRange();
   if(InteractionPromptPolicy.shouldShowPrompt(true,p.getEyePos().squaredDistanceTo(hit.getPos()),reach*reach,false,true)){
    var block=server.getOverworld().getBlockState(pos);
    var kind=block.isOf(Blocks.LEVER)?InteractionPromptPolicy.Kind.SWITCH:
     block.isOf(Blocks.LECTERN)?InteractionPromptPolicy.Kind.NOTE:
     block.isOf(Blocks.BARREL)?InteractionPromptPolicy.Kind.CONTAINER:InteractionPromptPolicy.Kind.STORY_PROP;
    p.sendMessage(Text.literal("ПКМ · "+InteractionPromptPolicy.labelFor(kind)),true);
    return;
   }
  }
  if(k>=SignalScript.beats(c).size()||needsPower()||needsModel()||!state.delayed.isEmpty()||duo()&&c==6&&k==1&&!roleB(p))return;
  var seen=personal(p).seen;
  var hint=NavigationHintPolicy.nextHint(c,k,(state.clock-hintSince)/4,seen);
  if(hint!=null&&seen.add(hint.key())){line(p,hint.speaker(),hint.text());save();}
 }
 private final Map<ServerPlayerEntity,InteractionGlow> glows=new WeakHashMap<>();
 private void glow(ServerPlayerEntity p,BlockPos pos,String goal,boolean use){
  if(duo()||!use||p.isSpectator()||!p.isAlive()||p.getServerWorld()!=server.getOverworld()){
   glows.remove(p);return;
  }
  String key=state.cycle+"/"+state.step+"/"+goal;
  if(!glows.computeIfAbsent(p,ignored->new InteractionGlow()).sample(key,pos.asLong(),p.squaredDistanceTo(pos.toCenterPos())))return;
  var world=p.getServerWorld();
  var shape=world.getBlockState(pos).getOutlineShape(world,pos);
  if(shape.isEmpty())return;
  var bounds=shape.getBoundingBox().offset(pos);
  var center=bounds.getCenter();
  var eye=p.getEyePos();
  var face=bounds.expand(.055).raycast(eye,center).orElse(center);
  world.spawnParticles(p,net.minecraft.particle.ParticleTypes.END_ROD,false,
    face.x,face.y,face.z,2,.07,.07,.07,.002);
 }
 private void navigate(ServerPlayerEntity p,BlockPos pos,String goal,boolean search){
  if(state.arrivals.contains(p.getUuidAsString())){
   packet(p,6,"0\n0\n?Дождаться напарника");return;
  }
  var task=pending();
  if(task!=null){
   pos=local(task.x(),task.y(),task.z());
   goal=task.goal();search=!pos.equals(local(8402,72,8392));
  }
  if(!duo()&&sessionTwo()&&task==null&&state.cycle<10&&pos.equals(point(state.cycle,"exit"))){
   int x=p.getBlockX()-(state.cycle-1)%3*384,z=p.getBlockZ()-(state.cycle-1)/3*384;
   if(state.cycle==1&&x>8398&&z<8395){
    pos=local(8395,72,8380);goal="От крыльца иди по следам к фонарю у забора";
   }else if(state.cycle==1&&x>8389&&z<8395){
    pos=local(8394,72,8397);goal="У фонаря сверни вдоль забора. За ним следы ведут к лесопилке";
   }else if(state.cycle==1&&x>8326&&z<8408){
    pos=local(Math.max(8320,x-14),72,x>8346?8398:8400);goal="Держись следов между фонарями до поворота на гравийную дорогу";
   }else if(z<8401&&Math.abs(x-8320)>10){
    pos=local(8320,point(1,"exit").getY(),8405);goal="Выйди к фонарям у начала гравийной дороги";
   }else goal="По гравию вдоль фонарей к посту";
   search=false;
  }
  boolean gate=trail()&&state.cycle==2&&state.step==1;
  boolean use=task!=null||(state.cycle==1?LakeStory.interactionTarget(p):gate||search||
     state.cycle==10&&state.step>=SignalScript.beats(10).size());
  glow(p,pos,goal,use);
  if(state.cycle==1?server.getTicks()%4!=0:state.clock%4!=0)return;
  if(state.cycle>1)guide(p,pos,search||task!=null||trail()&&state.cycle==2&&state.step==1);
  // Within a search area the client gets neither the target coordinates nor the distance.
  if(search&&near(p,pos,24))packet(p,6,"0\n0\n?"+goal);
  else if(search)packet(p,6,((pos.getX()>>4)*16+8)+"\n"+((pos.getZ()>>4)*16+8)+"\n"+goal);
  else packet(p,6,pos.getX()+"\n"+pos.getZ()+"\n"+goal);
 }
 private boolean investigationHit(ServerPlayerEntity p,BlockPos pos,BlockPos target){
  if(pos.equals(target))return true;
  if(!p.canInteractWithBlockAt(target,0))return false;
  var world=p.getServerWorld();
  if(target.equals(local(8402,72,8392))&&pos.equals(target.up())&&world.getBlockState(target).isOf(PowerDevices.PANEL))return true;
  var block=world.getBlockState(target).getBlock();
  return block instanceof DoorBlock&&world.getBlockState(pos).isOf(block)&&(pos.equals(target.up())||pos.equals(target.down()));
 }
 private boolean usePending(ServerPlayerEntity p,BlockPos pos){
  if(!expanded()||!member(p)||!ready()||!state.ending.isEmpty()||!p.canInteractWithBlockAt(pos,0))return false;
  int c=state.cycle;
  var task=pending();
  if(task!=null&&investigationHit(p,pos,local(task.x(),task.y(),task.z()))){
   int index=Investigation.pending(c,state.events);
   state.events.add(Investigation.flag(c,index));
   sound(pos,c==3?SoundEvents.BLOCK_NOTE_BLOCK_BELL.value():SoundEvents.BLOCK_LEVER_CLICK,.72f+index*.13f);
   say("Я",task.result());
   if(c==3&&index==0)repeat("worker","Из цеха","Илья, я у проходной. Открой.");
   if(c==8&&index==2){
    for(int i=-1;i<=1;i++)setSwitch(pos.add(i,1,1),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,true);
   }
   if(c==9&&index==0)state.events.add("pin.found");
   if(c==10&&index==0)sound(pos,SoundEvents.BLOCK_IRON_DOOR_CLOSE,.7f);
   save();return true;
  }
  return false;
 }
 private boolean investigate(ServerPlayerEntity p,BlockPos pos){
  if(!expanded()||!member(p)||!ready()||!state.ending.isEmpty()||!p.canInteractWithBlockAt(pos,0))return false;
  int c=state.cycle;
  if(c==10&&unfinished()&&(pos.equals(knockDoor())||pos.equals(knockDoor().up())||pos.equals(point(10,"left"))||pos.equals(point(10,"right")))){
   p.sendMessage(Text.literal("Тяга свободно болтается. Куда вставить фиксатор?"),true);return true;
  }
  return sideUse(p,pos);
 }
 private BlockPos anchor(Moment m){return local(m.x,m.y,m.z);}
 private String runId="";
 private ItemStack reward(Item item){
  var stack=new ItemStack(item);
  var nbt=new net.minecraft.nbt.NbtCompound();
  nbt.putBoolean("whiteout_optional_supply",true);
  if(!runId.isEmpty())nbt.putString("whiteout_run",runId);
  stack.set(net.minecraft.component.DataComponentTypes.CUSTOM_DATA,net.minecraft.component.type.NbtComponent.of(nbt));
  return stack;
 }
 private static boolean optionalSupply(ItemStack stack){
  var data=stack.get(net.minecraft.component.DataComponentTypes.CUSTOM_DATA);
  return data!=null&&data.copyNbt().getBoolean("whiteout_optional_supply");
 }
 private void giveExtra(ServerPlayerEntity p,Item item,String title){
  var stack=reward(item);
  if(!title.isEmpty())stack.set(net.minecraft.component.DataComponentTypes.CUSTOM_NAME,Text.literal(title));
  if(!p.getInventory().insertStack(stack))p.dropItem(stack,false);
  checkpoint=true;
 }
 private void memory(ServerPlayerEntity p,String text){line(p,"Я",text);save();}
 private void board(ServerPlayerEntity p,boolean move){
  int c=state.cycle;
  var f=personal(p).seen;
  int k=Moment.position(f,c);
  if(move&&k%2==0&&k<6&&f.add("board."+c)){sound(anchor(Moment.BOARD),SoundEvents.BLOCK_WOOD_PLACE,.78f);k++;save();}
  String caption=k==0?"Белые начинают.":k%2==1?"Мой ход записан.":"Чёрные ответили. "+Moment.MOVES[k-1];
  if(k<6&&k%2==0)show(p,"Партия · "+k,caption,"side/board/"+c,Moment.MOVES[k],"close","Оставить");
  else show(p,"Партия · "+k,caption,"close","Уйти");
 }
 private void sideChoice(ServerPlayerEntity p,String op){
  if(!op.equals("side/board/"+state.cycle)||!expanded()||!Moment.BOARD.active(state.cycle)
     ||p.isSpectator()||!p.canInteractWithBlockAt(anchor(Moment.BOARD),0))return;
  board(p,true);
 }
 private void sideLamp(int x,int z,boolean on){
  var at=local(x,75,z);
  var world=server.getOverworld();
  var block=world.getBlockState(at);
  if(block.isOf(Blocks.REDSTONE_LAMP)&&block.get(RedstoneLampBlock.LIT)!=on)
   world.setBlockState(at,block.with(RedstoneLampBlock.LIT,on),Block.NOTIFY_LISTENERS);
 }
 private static final int[] WINDOWS={8328,8329,8331};
 private void reserve(boolean open){
  for(int z=8421;z<=8422;z++)for(int y=73;y<=74;y++)
   setSwitch(local(8359,y,z),Blocks.IRON_DOOR,DoorBlock.OPEN,open);
 }
 private boolean sideUse(ServerPlayerEntity p,BlockPos pos){
  if(p.isSneaking()||p.isSpectator()||!personal(p).vote.isEmpty())return false;
  for(var m:Moment.values()){
   if(!m.active(state.cycle)||!pos.equals(anchor(m)))continue;
   var f=personal(p).seen;
   if(m==Moment.BOARD){board(p,false);return true;}
   if(m==Moment.BOX)return false;
   if(m==Moment.STILL||m==Moment.CAMP)return false;
   if(m==Moment.OTHER&&Moment.photo(f)){photo(p);return true;}
   if(m==Moment.COAT&&!f.contains("LOG")){
    p.sendMessage(Text.literal("На куртке номер смены."),true);return true;
   }
   if((m==Moment.CUP||m==Moment.BOOK)&&!f.contains("PRINT"))return false;
   if(m==Moment.GLASS&&f.contains("GLASS")){
    packet(p,15,"reflection");return true;
   }
   if(m==Moment.PHONE){
    if(state.events.contains("side.hung")||state.delayed.containsKey("side.disconnect")){sound(pos,SoundEvents.BLOCK_WOODEN_PRESSURE_PLATE_CLICK_OFF,.55f);p.sendMessage(net.minecraft.text.Text.literal("В линии только тихие короткие гудки."),true);return true;}
    f.remove("PHONE");
   }
   if(m==Moment.PRINT&&f.contains("PRINT")){roomPhoto(p);return true;}
   if(!f.add(m.name())){
    // Reinspect the prop without triggering its underlying furnace, rewards or dialogue.
    String label=switch(m){
     case SUPPER -> "На столе два мокрых кольца.";
     case LOG -> "В сменном журнале моя фамилия. Напротив — печь в кирпичном цехе.";
     case COAT -> "В кармане тот самый надорванный билет.";
     case EXTRA -> "Свет уже включён.";
     case PAIR,TWIN -> f.contains("PAIR")&&f.contains("TWIN")?"Обе пары мои.":"Мои перчатки.";
     case SIGNAL -> "Резерв открыт.";
     case CUP,BOOK -> Moment.complete(f)?"Всё как на снимке.":"На своём месте.";
     case HEARTH -> "Здесь можно отогреться.";
     default -> "";
    };
    if(label.isEmpty())return false;
    p.sendMessage(Text.literal(label),true);return true;
   }
   switch(m){
    case ROD -> {
     sound(pos,SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE,1);
     save();if(!failed)giveExtra(p,Items.TRIPWIRE_HOOK,"Ключ от рыбацкого ящика");
     memory(p,"На леске ключ. Рыбак всегда его так прятал.");
    }
    case SUPPER -> memory(p,duo()&&roleB(p)?"На столе ещё не высохли следы от чашек.":"Два мокрых кольца от чашек. Кто-то сидел здесь, пока я ходил к рыбаку.");
    case LOG -> memory(p,"В сменном журнале моя фамилия. Напротив — печь в кирпичном цехе.");
    case COAT -> memory(p,"Моя куртка. В кармане тот самый надорванный билет.");
    case EXTRA -> {
     state.events.add("side.power");sideLamp(8328,8392,true);
     sound(pos,SoundEvents.BLOCK_LEVER_CLICK,.8f);
     memory(p,"Щёлкнуло за лесом. В окне станции загорелся свет.");
    }
    case PHONE -> {
     sound(pos,SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),.7f);
     later("side.tone",2);later("side.disconnect",6);save();
    }
    case PAIR,TWIN -> memory(p,f.contains("PAIR")&&f.contains("TWIN")?
     "Обе пары мои. А под второй лежит снимок дома. На обороте завтрашнее число.":"Мои перчатки. Только на соседней полке такие же.");
    case SIGNAL -> {
     state.events.add("side.release");reserve(true);
     for(int x:WINDOWS)sideLamp(x,8396,true);
     memory(p,"На щитке погасла надпись «Резерв заперт». Это у кирпичного цеха.");
    }
    case PRINT -> {save();roomPhoto(p);}
    case CUP,BOOK -> {
     sound(pos,SoundEvents.BLOCK_WOOD_PLACE,.7f);
     if(Moment.complete(f))memory(p,duo()&&roleB(p)?"Тогда дождь шёл. Мы до темноты слушали, как стучит по крыше.":"В тот вечер было сухо. Мы вынесли стулья на крыльцо и сидели до темноты.");
     else save();
    }
    case GLASS -> {sound(pos,SoundEvents.BLOCK_GLASS_PLACE,.62f);packet(p,15,"reflection");memory(p,"За стеклом всё на месте. Только нас там больше.");}
    case HEARTH -> memory(p,state.events.contains("side.power")?"На лампе та же метка, что на выключателе в цехе. Здесь ещё тепло.":"Здесь можно отогреться. Дверь почти не продувает.");
    case HALF,OTHER -> {
     memory(p,Moment.photo(f)?"Края сошлись. Где это снято? Я там никогда не был.":"Половина снимка. Край оборван совсем недавно.");
     if(Moment.photo(f))photo(p);
    }
    default -> throw new IllegalStateException(m.name());
   }
   return true;
  }
  return false;
 }
 private void photo(ServerPlayerEntity p){
  show(p,duo()&&roleB(p)?"Снимок · запад":"Снимок · восток","На обороте карандашом выведено: «До ледостава».","close","Убрать");
 }
 private void roomPhoto(ServerPlayerEntity p){
  show(p,"Вечер на крыльце","Подпись на снимке: «Чашка на западном стуле. Книга на северном».","close","Отложить");
 }
 private final Map<ServerPlayerEntity,String> sideViews=new WeakHashMap<>();
 private void sideTick(){
  int c=state.cycle,t=(int)(server.getOverworld().getTime()%100);
  boolean rang=false;
  for(var p:players()){
   var f=personal(p).seen;
   if(c==4&&near(p,anchor(Moment.CAMP),4)&&f.add("CAMP")){
    save();if(!failed)giveExtra(p,Items.BREAD,"");
    memory(p,f.contains("ROD")?"Подошёл ключ с удочки. Под хлебом — мой билет со вчерашней смены.":"В жестянке хлеб. На дне — мой билет со вчерашней смены.");
   }
   if(c==5&&near(p,anchor(Moment.PHONE),23)){
    if(state.events.contains("side.hung")){for(int x:WINDOWS)sideLamp(x,8396,true);}
    else if(state.events.contains("side.power"))sideLamp(8328,8392,true);
   }
   if(c==5&&!rang&&near(p,anchor(Moment.PHONE),19)&&!state.events.contains("side.hung")&&!state.delayed.containsKey("side.disconnect")&&t<5){
    rang=true;var phone=anchor(Moment.PHONE);
    server.getOverworld().playSound(null,phone,SoundEvents.BLOCK_BELL_USE,SoundCategory.BLOCKS,1.2f,1.8f);
   }
   if(c==6&&near(p,anchor(Moment.SIGNAL),39)&&!state.events.contains("side.release")){
    for(int i=0;i<3;i++)sideLamp(WINDOWS[i],8396,(t-15*i+100)%100<35);
   }
   if(c==6&&state.events.contains("side.release")&&near(p,local(8359,73,8421),10)
     &&!server.getOverworld().getBlockState(local(8359,73,8421)).getOrEmpty(DoorBlock.OPEN).orElse(true))reserve(true);
   if(c==6&&state.events.contains("side.release")&&near(p,local(8357,73,8422),2)&&f.add("inside.reserve"))
    memory(p,"Кто-то отметил на стене три окна. Под каждым — время моего прихода.");
   if(c==9&&near(p,anchor(Moment.HEARTH),28)){
    if(state.events.contains("side.power"))setSwitch(local(8290,74,8347),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,true);
    if(t%20<5)sound(anchor(Moment.HEARTH),SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE,.8f);
   }
   if(c==10){
    if(near(p,anchor(Moment.STILL),4)&&!f.contains("thaw")&&f.add("STILL"))save();
    if(f.contains("STILL")&&!near(p,anchor(Moment.STILL),10)&&f.add("thaw")){
     sound(anchor(Moment.STILL),SoundEvents.BLOCK_WOOD_BREAK,.6f);
     memory(p,"Ветер вернулся. А на снегу теперь стоит чей-то чемодан.");
    }
   }
   if(duo()&&c==2&&near(p,anchor(Moment.SUPPER),3)&&players().stream().anyMatch(q->q!=p&&near(q,anchor(Moment.BOX),3))&&f.add("wall"))
    memory(p,"За стеной кто-то повторяет каждый твой шаг.");
   if(duo()&&c==4&&near(p,local(8293,73,8343),3)&&f.add("personal.note"))
    memory(p,roleB(p)?"На полях мой почерк: «Спроси его про лодку».":"Моим почерком: «Я лодку не отвязывал».");
   int mask=0;
   for(var m:Moment.values())if(f.contains(m.name()))mask|=1<<m.ordinal();
   if(!duo()&&sessionTwo())CorrespondenceRuntime.syncSideQuests(p,c,f);
   String view=c+" "+mask+" "+Moment.position(f,c)+" "+(duo()&&roleB(p))+" "+state.events.contains("side.power")+" "+f.contains("thaw")+" "+state.events.contains("side.hung");
   if(!view.equals(sideViews.put(p,view)))packet(p,14,view);
  }
 }
 private void clearSideBlocks(int c){
  if(!expanded())return;
  if(c==6||c==5&&(state.events.contains("side.hung")||state.events.contains("side.power"))){
   int dx=(c-1)%3*384;
   for(int x:WINDOWS)setSwitch(new BlockPos(x+dx,75,8780),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
   if(c==5)setSwitch(new BlockPos(8712,75,8776),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
   if(c==6&&state.events.contains("side.release"))for(int z=8805;z<=8806;z++)for(int y=73;y<=74;y++)
    setSwitch(new BlockPos(9127,y,z),Blocks.IRON_DOOR,DoorBlock.OPEN,false);
  }
  if(c==9&&state.events.contains("side.power"))setSwitch(new BlockPos(9058,74,9115),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
 }
 private int quietUntil,nextScare,lastScare=-1;
 private HintEscalationPolicy.State hintState=new HintEscalationPolicy.State();
 private static final int[] TENSION={0,0,1,2,2,3,4,0,3,4,0};
 private static final String[] READINGS={"","−12 °C. Ветер северный, 3 м/с.","−12 °C. Ветер северный, 3 м/с. Лента не сдвинулась.",
  "+18 °C. На стекле прибора иней.","Порывы до 23 м/с. Флюгер неподвижен.",
  "Метель зарегистрирована. Время наблюдения ещё не наступило.","Датчик А −31 °C. Датчик Б +6 °C.",
  "−8 °C. Давление стабильное.","Архив первого замера. −12 °C. Ветер северный, 3 м/с.",
  "Через четыре секунды — шквал.","— — —   Нет внешнего сигнала."};
 private void soft(BlockPos pos,SoundEvent sound,float volume,float pitch){
  server.getOverworld().playSound(null,pos,sound,SoundCategory.BLOCKS,volume,pitch);
 }
 private void squall(BlockPos pos){
  var w=server.getOverworld();
  soft(pos,SoundEvents.ITEM_ELYTRA_FLYING,.32f,.55f);
  w.spawnParticles(net.minecraft.particle.ParticleTypes.SNOWFLAKE,pos.getX(),pos.getY()+2,pos.getZ(),110,4,2,4,.19);
 }
 private void boothDoor(boolean open){
  var p=local(8236,72,8247);var w=server.getOverworld();
  var b=w.getBlockState(p);
  if(b.getBlock() instanceof DoorBlock door&&b.isOf(Blocks.ACACIA_DOOR))door.setOpen(null,w,b,p,open);
 }
 private void optionalLocations(){
  if(duo()||!sessionTwo()||!ready())return;
  var w=server.getOverworld();int c=state.cycle;
  var p=players().getFirst();
  var radio=local(8238,73,8245);var desk=local(8238,74,8389);var meteo=local(8391,72,8247);
  if(near(p,radio,24)){
   boolean live=GridManager.networkPowered(server,c==1?"main":String.format(java.util.Locale.ROOT,"plot_%02d_home",c));
   boolean fault=c==6||c==9;
   var tr=w.getBlockState(radio.down());
   if(tr.getBlock() instanceof ElectricalTransformerBlock){
    var mode=fault?ElectricalTransformerBlock.TransformerState.FAULTY:live?ElectricalTransformerBlock.TransformerState.ENERGIZED:ElectricalTransformerBlock.TransformerState.DEENERGIZED;
    if(tr.get(ElectricalTransformerBlock.STATE)!=mode)w.setBlockState(radio.down(),tr.with(ElectricalTransformerBlock.STATE,mode),Block.NOTIFY_LISTENERS);
    if((live||fault)&&server.getTicks()%80==0)soft(radio.down(),SoundEvents.BLOCK_BEACON_AMBIENT,.12f,fault?.6f:.85f);
   }
   var r=w.getBlockState(radio);
   if(r.getBlock() instanceof RadioReceiverBlock){
    var mode=switch(c){
     case 1,10->RadioReceiverBlock.RadioState.OFF;
     case 2,3,6,9->RadioReceiverBlock.RadioState.INTERFERENCE;
     case 7,8->RadioReceiverBlock.RadioState.SIGNAL;
     default->live?RadioReceiverBlock.RadioState.ON:RadioReceiverBlock.RadioState.INTERFERENCE;
    };
    if(r.get(RadioReceiverBlock.STATE)!=mode)w.setBlockState(radio,r.with(RadioReceiverBlock.STATE,mode),Block.NOTIFY_LISTENERS);
    if(c>1&&near(p,radio,6)&&state.events.add("tower."+c)){
     switch(c){
      case 2->{if(!live)soft(radio,SoundEvents.BLOCK_FIRE_EXTINGUISH,.14f,1.7f);}
      case 3->soft(radio,SoundEvents.ENTITY_VILLAGER_AMBIENT,.16f,.55f);
      case 4->p.sendMessage(Text.literal("Приём 04:17 · 31 февраля · канал 2"),true);
      case 5->{soft(radio,SoundEvents.BLOCK_WOOD_STEP,.35f,.8f);later("tower.step",3);}
      case 6->{boothDoor(false);soft(radio,SoundEvents.BLOCK_WOODEN_DOOR_OPEN,.24f,.76f);later("tower.door",12);}
      case 7->soft(radio,SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(),.18f,1.1f);
      case 8->soft(radio,SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(),.19f,.65f);
      case 9->{soft(radio,SoundEvents.BLOCK_IRON_DOOR_CLOSE,.26f,.7f);later("tower.future",16);}
     }
     save();return;
    }
   }
  }
  if(near(p,desk,6)&&state.events.add("office."+c)){
   if(c==4)soft(desk.add(-2,0,8),SoundEvents.BLOCK_WOOD_STEP,.48f,.86f);
   if(c==5){soft(desk,SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),.42f,1.6f);later("office.ring",3);}
   save();return;
  }
  if(near(p,meteo,5)&&state.events.add("weather."+c)){
   p.sendMessage(Text.literal(READINGS[c]),true);
   if(c==9)later("weather.gust",16);
   save();
  }
 }
 private void scare(){
  if(quietUntil==0){quietUntil=server.getTicks()+1200;return;}
  if(duo()||!sessionTwo()||!ready()||!state.delayed.isEmpty()||state.actor!=null||state.chaseTicks>0)return;
  int c=state.cycle;int level=TENSION[c];
  if(c==8)level=1+server.getOverworld().getRandom().nextInt(4);
  if(level==0||server.getTicks()<quietUntil||server.getTicks()<nextScare)return;
  var p=players().getFirst();var w=server.getOverworld();
  if(WorldAtmosphere.shelter(w,p.getBlockPos())!=null||p.currentScreenHandler!=p.playerScreenHandler)return;
  int intensity=Math.clamp(Integer.getInteger("whiteout.horrorIntensity",100),0,100);
  if(intensity==0)return;
  nextScare=server.getTicks()+(c==8?540+w.random.nextInt(900):1200+(4-level)*300+w.random.nextInt(900));
  if(w.random.nextInt(100)>=intensity)return;
  int type=w.random.nextInt(level<2?2:level<3?4:7);
  if(type==lastScare)return;
  lastScare=type;
  if(Session02Lifecycle.ambient(server,p,c,server.getTicks()<quietUntil))return;
  var at=p.getBlockPos().offset(p.getHorizontalFacing().getOpposite(),5);
  if(type==4||type==5){packet(p,18,Integer.toString(type));return;}
  var effect=switch(type){
   case 0->SoundEvents.BLOCK_WOOD_STEP;
   case 1->SoundEvents.BLOCK_BAMBOO_BREAK;
   case 2->SoundEvents.BLOCK_WOOD_HIT;
   case 3->SoundEvents.BLOCK_FIRE_EXTINGUISH;
   default->SoundEvents.BLOCK_CHAIN_HIT;
  };
  soft(at,effect,.23f,.65f+w.random.nextFloat()*.25f);
 }
 private boolean sessionTwo(){int z=sites.get("1").get("exit")[2];return z==8444||z==8428||z==8426;}
 private void tick(){
  if(failed||LakeStory.recoveryPending(server))return;
  cleanupLoaded();syncCycle();
  if(!duo()&&ready()&&sessionTwo()){
   int c=state.cycle;
   for(var p:players())LobbyBounds.music(p,ShelterPlaylist.score(c,p.getBlockX()-(c-1)%3*384,p.getBlockZ()-(c-1)/3*384,!state.ending.isEmpty()));
  }
  if(!state.ending.isEmpty()){closing();return;}
  if(!recoverSoloLocation())return;
  if(ready()&&expanded()){
   sideTick();
   optionalLocations();
   var clue=pending();
   if(clue!=null){
    BlockPos at=local(clue.x(),clue.y(),clue.z());
    for(var viewer:players()){
     if(!near(viewer,at,5))continue;
     var block=server.getOverworld().getBlockState(at);
     if(at.equals(local(8402,72,8392)))break;
     if(!block.isOf(Blocks.CHISELED_COPPER)&&!block.isOf(Blocks.CHISELED_STONE_BRICKS)
       &&!block.isOf(Blocks.GLASS))break;
     if(viewer.raycast(4.5,1,false) instanceof net.minecraft.util.hit.BlockHitResult hit
        &&hit.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK&&hit.getBlockPos().equals(at)
        &&usePending(viewer,at))break;
    }
   }
  }
  if(state.cycle==1){
   if(!state.intro)for(var p:server.getOverworld().getPlayers())if(storyActive(p)&&!p.isSpectator()&&near(p,point(1,"start"),4)){
    assign(p);if(!member(p))continue;state.intro=true;syncCycle();giveCompass(p);state.events.add("compass.found");say("Я","Я вернулся на старый участок на одну смену. Обещал рыбаку занести термос. Он на комоде между окнами.");save();break;}
   if(ready())for(var p:players()){
    if(server.getTicks()%4==0)giveCompass(p);
    BlockPos pos=LakeStory.destination(p,point(1,"exit"));
    String goal=LakeStory.objective(p);
    if(pos==null||goal.isBlank()){glows.remove(p);if(server.getTicks()%4==0)packet(p,6,"");continue;}
    navigate(p,pos,goal,goal.contains("ключ")||goal.contains("топливо")||goal.contains("термос"));
   }
   return;
  }
  if(!ready())return;
  // Recover saves from older builds that stored a vote before storing its ending.
  if(!duo()&&state.cycle==10&&SoloFinalePolicy.recoverVote(state.cycle,state.step,
      SignalScript.beats(10).size(),state.ending,personal(players().getFirst()).vote)){
   finish();return;
  }
  for(var p:players()){
   if(p.currentScreenHandler==p.playerScreenHandler&&openedSupplies.remove(p.getUuid()))checkpoint=true;
   if(state.cycle>=1&&!state.events.contains("compass.found")){
    for(int i=0;i<p.getInventory().size();i++){
     var stack=p.getInventory().getStack(i);
     if(StoryCompass.is(stack)){
      state.events.add("compass.found");save();checkpoint=true;
      say("Я","Стрелка крутится… Стой. Кажется, она ведёт дальше.");break;
     }
    }
   }
  }
  state.clock++;delayed();moveActor();revealThreat();ambient();scare();
  if(!duo()&&sessionTwo()){
   if(state.clock==4)for(var viewer:players())CorrespondenceRuntime.sendTrackedSideQuest(viewer);
   var opening=StoryLoreArcs.opening(state.cycle);
   if(opening!=null&&state.clock>=8&&state.events.add(opening.id())){
    say(opening.speaker(),opening.text());save();
   }
   int tier=hintState.tick(state.cycle,state.step,StoryPause.active(server),inLobby(server),inFinale(server),server.getTicks()<quietUntil);
   if(tier>0&&pending()==null&&!needsPower()&&!needsModel()&&state.step<SignalScript.beats(state.cycle).size()){
    String hint=HintEscalationPolicy.hintFor(state.cycle,state.step,tier);
    if(!hint.isEmpty())for(var p:players())p.sendMessage(Text.literal("Подсказка: "+hint),true);
   }
  }
  var beats=SignalScript.beats(state.cycle);
  if(state.step<beats.size()){
   var beat=beats.get(state.step);var target=point(state.cycle,beat.point());
   boolean together=(state.cycle==5||state.cycle==8)&&beat.point().equals("entry")||state.cycle==10;
   int radius=switch(beat.point()){case "window","side"->2;case "cabin","gate"->3;default->5;};
   boolean entered=together?players().stream().allMatch(p->near(p,target,8)):players().stream().anyMatch(p->near(p,target,radius));
   if(state.cycle==9&&beat.point().equals("side")){
    // The track lies east of the double door. The old radius reached through both leaves.
    entered=players().stream().anyMatch(p->near(p,target,2)&&p.getX()>=target.getX()
      &&p.getY()>=target.getY()-.5&&p.getY()<target.getY()+1.5);
   }
   if((state.cycle==8||state.cycle==9)&&beat.point().equals("entry")){
    entered=players().stream().allMatch(p->p.getZ()>=target.getZ()+1.3&&p.getZ()<target.getZ()+8
      &&Math.abs(p.getX()-target.getX()-.5)<5&&p.getY()>=target.getY()&&p.getY()<target.getY()+3);
   }
   if(trail()&&state.cycle==2&&state.step==1&&state.clock%5==0){if(duo())glint(point(2,"gate").up());for(var q:players())if(near(q,point(2,"gate"),5)&&personal(q).seen.add("gate.hint"))q.sendMessage(Text.literal("ПКМ · Открой калитку во дворе"),true);}
   if(state.cycle==2&&state.step==0&&players().stream().anyMatch(p->near(p,point(2,"gate"),10)))entered=true;
   if(trail()&&state.cycle==2&&state.step==1)entered=false;
   
   if(state.cycle==6&&duo()&&beat.point().equals("cabin"))entered=players().stream().anyMatch(p->roleB(p)&&near(p,target,5));
   if(needsPower()&&players().stream().anyMatch(p->near(p,point(3,"breaker"),6))&&!server.getOverworld().getBlockState(point(3,"breaker")).isOf(Blocks.LEVER)){
    state.events.add("mill.feed");save();
   }
   if(state.cycle==10&&expanded())entered=players().stream().allMatch(p->near(p,target,4));
   if(!beat.use()&&entered){completeBeat(beat);return;}

  }
  if(needsModel()&&players().stream().anyMatch(p->near(p,point(7,"model"),6))&&
     (!server.getOverworld().getBlockState(point(7,"model")).isOf(Blocks.LEVER)||!server.getOverworld().getBlockState(point(7,"replica")).isOf(Blocks.LEVER))){
   state.events.add("model.tested");save();
  }
  if(state.cycle>=1&&state.events.contains("compass.found"))for(var p:players()){
   if(state.clock%4==0)giveCompass(p);
   String key=state.step<beats.size()?beats.get(state.step).point():state.cycle==10?(roleB(p)?"right":"left"):"exit";
   boolean knock=state.cycle==10&&!duo()&&key.equals("left")&&personal(p).rhythm==0;
   BlockPos pos=knock?knockDoor():point(state.cycle,key);
   String goal=state.step<beats.size()?beats.get(state.step).goal():state.cycle==10?"Проверить привод калитки":"Иди по дороге к следующему посту (конец участка)";
   if(trail()&&state.cycle==2&&state.step==1)goal="Открой калитку во дворе";
   if(needsPower()){pos=point(3,"breaker");goal="Включи автомат снаружи у входа в цех";}
   if(needsModel()){
    boolean second=state.events.contains("model.first")&&state.delayed.getOrDefault("releaseModel",0)>0;
    pos=point(7,second?"replica":"model");goal=second?"Рычаг у стены · "+((state.delayed.getOrDefault("releaseModel",32)+3)/4)+" с":"Разобраться с приводом";
   }
   if(state.cycle==4&&state.step==2)goal=!state.events.contains("radio.probe")?"Переключи рычаг рации и дождись ответного тона":
    state.delayed.containsKey("probe")?"Слушай, когда вернётся тон":"Сигнал вернулся. Переключи рычаг ещё раз";
   if(state.cycle==6&&state.step==1&&near(p,point(6,"light"),5)&&!personal(p).seen.contains("beam.window")){
    pos=point(6,"window");goal="Подойди к окну дома рыбака";
   }
   if(knock)goal="Узнать, кто за дверью";
   if(expanded()&&state.cycle==10&&!duo()&&!knock&&state.step>0)goal="Решить, кому открыть дверь";
   if(!personal(p).vote.isEmpty()){glows.remove(p);if(state.clock%4==0)p.sendMessage(Text.literal("Решение принято. Ждём напарника."),true);continue;}
   if(state.cycle==6&&duo()&&state.step==1&&!roleB(p))goal="Осмотреть дом и дождаться напарника";
   if(state.cycle==9&&state.delayed.containsKey("signal2"))goal="Прослушать три записи";
   navigate(p,pos,goal,needsModel()||needsPower()||state.step<beats.size()&&beats.get(state.step).use());
  }
 }
 private void glint(BlockPos pos){
  server.getOverworld().spawnParticles(net.minecraft.particle.ParticleTypes.END_ROD,
   pos.getX()+.5,pos.getY()+.6,pos.getZ()+.5,2,.09,.09,.09,0);
 }
 private boolean sight(ServerPlayerEntity p,BlockPos pos){
  return p.getRotationVec(1).dotProduct(pos.toCenterPos().subtract(p.getEyePos()).normalize())>.965;
 }
 private final SupplyCache[] supplies=new SupplyCache[11];
 private SupplyCache supply(){
  int n=state.cycle;
  if(expanded())return null;
  if(n<2||n>10||!trail())return null;
  if(supplies[n]==null)supplies[n]=SupplyCache.at(n);
  return supplies[n];
 }
 private void search(ServerPlayerEntity player,BlockPos pos){
  var cache=supply();
  if(cache==null||player.isSneaking()||player.isSpectator())return;
  String key="reserve."+state.cycle;
  var world=server.getOverworld();
  if(pos.equals(cache.note())&&world.getBlockState(pos).isOf(Blocks.BARREL)){
   // Always allow re-reading the story note from the barrel; record history only once.
   packet(player,10,cache.hint());
   if(personal(player).seen.add(key)){
    remember(player,"note","Записка",cache.hint());
    save();
   }
  }else if(pos.equals(cache.barrel())){
   if(state.events.contains(key))return;
   var box=cache.container(world);
   if(box==null)return;
   boolean empty=box.getLootTable()==null&&box.isEmpty();
   state.events.add(key);
   save();
   if(empty&&!failed){
    box.setStack(13,new ItemStack(cache.item()));
    box.markDirty();
   }
  }
 }
 private void fieldHints(){
  int c=state.cycle;
  if(state.clock%2!=0)return;
  var cache=supply();
  if(cache!=null&&state.clock%8==0&&!state.events.contains("reserve."+c)){
   for(var p:players()){
    int range=personal(p).seen.contains("reserve."+c)?12:5;
    if(near(p,cache.barrel(),range)&&sight(p,cache.barrel())&&cache.container(server.getOverworld())!=null){
     glint(cache.boiler()?cache.barrel().north():cache.barrel().east());break;
    }
   }
  }
  if(duo()&&c==3&&state.step==1&&trail()&&!needsPower())glint(point(3,"call"));
  if(c==5&&state.step==0){
   for(int i:new int[]{1,4,7}){
    String key="stripe"+i;
    if(!sites.get("5").containsKey(key))continue;
    var post=point(5,key);
    for(var p:players())if(near(p,post,17)){
     glint(post.up(2));
     if(near(p,post,6)&&personal(p).seen.add(key)){
      sound(post,SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),.65f+i*.08f);
      save();
     }
     break;
    }
   }
  }
  if(c==6&&state.step==1&&!state.delayed.containsKey("beam")){
   var tower=point(6,"light");var window=point(6,"window").up(2);
   for(var p:players())if(near(p,tower,5)&&sight(p,window)){
    glint(window);
    inspect(p,"beam.window","Прожектор","В луче видна рама. За стеклом на секунду мелькнул рукав.");
   }
  }
  if(c==8&&state.step==1&&state.clock%4==0){
   var door=point(8,"entry");
   if(players().stream().anyMatch(p->near(p,door,24))){
    glint(door.up(2));
    sound(door,SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),1.25f);
   }
  }
 }
 private void ambient(){
  fieldHints();
  int c=state.cycle;
  if(c==4&&state.step==3)reply();
  if(c==2&&players().stream().anyMatch(p->near(p,point(2,"house"),17))&&state.events.add("yard.return")){
   say("Я","Погоди… Я же шёл прямо. Как я опять оказался у своего дома?");save();
  }
  if(c==8&&state.step==0&&state.clock%2==0){
   var at=point(8,"chase").up(2);
   if(players().stream().anyMatch(p->near(p,at,38)))
    server.getOverworld().spawnParticles(net.minecraft.particle.ParticleTypes.FLAME,at.getX()+.5,at.getY(),at.getZ()+.5,10,.12,.28,.12,.01);
  }
  if(c==5&&state.step==1&&state.actor==null&&duo()&&state.events.add("extra.step")){
   say("Я","Блядь. Только не оборачивайся.");save();
  }
  if(c==3&&state.step==1&&state.clock%7==0)sound(point(3,"mill"),SoundEvents.BLOCK_PISTON_CONTRACT,.6f);
  if(c==6&&state.step>=2&&state.clock%12==0&&players().stream().anyMatch(p->near(p,point(6,"window"),4))&&state.events.add("tea")){
   say("Стол","На столе одна чашка. Рядом с сахарницей лежит вторая ложка.");save();
  }
  if(c==8&&state.step==1&&players().stream().anyMatch(p->Math.abs(p.getX()-point(8,"chase").getX())>16&&near(p,point(8,"chase"),37))&&state.events.add("detour")){
   repeat("worker","За деревьями","Я у проходной.");save();
  }
  if(c==10&&duo()&&state.step==1){
   for(var p:players())if(!roleB(p)&&personal(p).vote.isEmpty()&&!personal(p).clues.contains("10_A")&&near(p,point(10,"clue"),6)){
    for(var other:players())if(roleB(other)&&near(other,point(10,"clue"),6)&&p.getRotationVec(1).dotProduct(other.getEyePos().subtract(p.getEyePos()).normalize())>.9)question(p);
   }
  }
 }
 private void question(ServerPlayerEntity p){
  if(roleB(p)||!duo()||!personal(p).vote.isEmpty()||personal(p).clues.contains("10_A"))return;
  line(p,"Из-за двери","А кого ты тогда видишь?");clue(p,"10_A");
 }
 private void inspect(ServerPlayerEntity p,String key,String speaker,String text){
  if(personal(p).seen.add(key)){line(p,speaker,text);save();}
 }
 private void use(ServerPlayerEntity p,BlockPos pos){
  if(!member(p)||state.cycle<2||!ready()||!state.ending.isEmpty()||!p.canInteractWithBlockAt(pos,0))return;
  int c=state.cycle;var beats=SignalScript.beats(c);
  if(!personal(p).vote.isEmpty())return;
  if(server.getOverworld().getBlockEntity(pos) instanceof net.minecraft.block.entity.BarrelBlockEntity){
   openedSupplies.add(p.getUuid());compass(p,pos);
  }
  search(p,pos);
  if(c==2&&pos.isWithinDistance(point(2,"gate"),8)&&server.getOverworld().getBlockState(pos).getBlock() instanceof FenceGateBlock
      &&!state.events.contains("yard.walk")&&state.events.add("yard.gate")){
   state.delayed.put("yard",5);save();
  }
  if(c==3&&pos.isWithinDistance(point(3,"call"),4)&&server.getOverworld().getBlockState(pos).isOf(Blocks.GLASS))
   inspect(p,"studs","Я","Я его минут десять назад своими руками завёл. А тут одни шпильки.");
  if(c==4&&(pos.equals(point(4,"model").down())||pos.equals(point(4,"clue").south(2))))
   inspect(p,"spare","Я","Илья всегда запасное держал. Даже если сам без ничего оставался.");
  if(c==6&&state.step>=2){
   if(pos.equals(point(6,"window").east().south(4)))inspect(p,"mittens","Я","Это он мне зимой зашивал. Я их у него и оставил.");
   if(pos.equals(point(6,"window").west().south(3))||pos.equals(point(6,"window").west().south(3).up()))
    inspect(p,"sole","Личный журнал","Левый сапог. На подошве две полосы от скобы. Такие же на снегу.");
  }
  if(c==8&&duo()&&pos.equals(point(8,"panel"))){
   setSwitch(pos.add(-4,1,-3),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,true);
   inspect(p,"lamp","Станция","Включён свет у входа.");
  }
  if(c==10&&state.step==1&&duo()&&(pos.equals(knockDoor())||pos.equals(knockDoor().up())||pos.equals(point(10,"clue"))))question(p);
  if(c==9&&state.step==1&&pos.equals(point(9,"panel"))&&state.delayed.containsKey("signal2")){
   p.sendMessage(Text.literal("Идёт воспроизведение. Дождись третьей лампы."),true);return;
  }
  if(c==4&&state.step==2&&pos.equals(point(4,"model"))){
   if(state.events.add("radio.probe")){
    sound(pos,SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),1);
    later("probe",12);save();
   }
   if(state.delayed.containsKey("probe")){
    p.sendMessage(Text.literal("Контрольный тон. Жди возврата сигнала…"),true);return;
   }
  }
  if(c==9&&state.step==1&&pos.equals(point(9,"panel"))){
   show(p,"Передатчик","Три записи на ленте. После отключения лента остановится.",
    "tape/off","Отключить передачу","tape/replay","Прослушать снова");return;
  }
  if(state.step<beats.size()){var beat=beats.get(state.step);if(beat.use()&&point(c,beat.point()).equals(pos)){
   completeBeat(beat);if(c!=4||!roleB(p)||!pos.equals(point(4,"clue")))return;
  }}
  if(c==7&&pos.equals(point(7,"model"))){
   setSwitch(pos.west().up(),Blocks.SPRUCE_FENCE_GATE,FenceGateBlock.OPEN,true);
   state.delayed.put("releaseModel",32);
   if(duo()&&roleB(p))state.delayed.put("model",12);
   if(!duo()){state.events.add("model.call");sound(pos,SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),.8f);later("modelBell",2);}
   save();
   return;
  }
  if(duo()&&roleB(p)){
   if(c==9&&(state.step<2||state.delayed.containsKey("recorder")))return;
   String key=switch(c){case 4,6,9,10->"clue";default->"";};
   if(!key.isEmpty()&&point(c,key).equals(pos)){
    if(c==10){if(!personal(p).clues.contains("10_B")){state.delayed.putIfAbsent("glass",12);save();}}
    else clue(p,String.format("%02d_B",c));
   }
  }
  if(c==10&&state.step==beats.size()&&(pos.equals(point(10,"left"))||pos.equals(point(10,"right"))||
      !duo()&&(pos.equals(knockDoor())||pos.equals(knockDoor().up())))){
   if(!duo()&&personal(p).rhythm==0&&sites.get("10").containsKey("knock")&&!pos.equals(knockDoor())&&!pos.equals(knockDoor().up()))return;
   if(duo()&&!pos.equals(point(10,roleB(p)?"right":"left")))return;
   if(!duo()&&personal(p).rhythm==0)show(p,"Боковая дверь","Ты меня слышишь?","knock/2","Постучать дважды","knock/3","Постучать трижды");
   else if(!state.delayed.containsKey("knock"))finale(p);
   else if(pos.equals(point(10,"left"))||pos.equals(point(10,"right"))){
    state.events.add("exit.pending");save();
    p.sendMessage(Text.literal("Прислушаться к ответу…"),true);
   }
  }
 }
 public static void thermos(ServerPlayerEntity p){var run=RUNS.get(p.getServer());if(run!=null){run.assign(p);run.state.recordings.put("thermos",p.getName().getString()+"\n"+LakeDialogueLines.entries().stream().filter(l->l.id().equals(LakeDialogueLines.THERMOS)).findFirst().orElseThrow().text());for(var other:run.players())run.personal(other).seen.add("thermos");run.save();}}
 static boolean finishLake(ServerPlayerEntity p){
  var run=RUNS.get(p.getServer());
  if(run==null||run.state.cycle!=1)return false;
  run.cross(p,1);
  return !run.failed&&run.state.cycle==2;
 }
 private static boolean bypassRoute(ServerPlayerEntity p){
  var run=RUNS.get(p.getServer());
  return LoopPolicy.bypassRoute(p.isSpectator(),p.isCreative(),run!=null&&run.member(p)&&run.state.intro);
 }
 public static void crossRoute(ServerPlayerEntity p,String id){
  if(StoryPause.active(p.getServer()))return;
  var run=RUNS.get(p.getServer());if(run==null||LakeStory.recoveryPending(p.getServer())||!id.matches("plot_[0-9]{2}_next"))return;
  int n=Integer.parseInt(id.substring(5,7));
  if(bypassRoute(p)||p.getServerWorld()!=p.getServer().getOverworld()||
    !run.member(p)||!run.ready()||run.state.cycle!=n||!LoopPolicy.arrived(n,p.getX(),p.getZ()))return;
  try{
   if(!run.canAdvance(p,n))return;
   if(n==1)LakeStory.crossedForestExit(p);
   else run.cross(p,n);
  }catch(RuntimeException ex){run.failed=true;System.err.println("[Whiteout] Route progress paused: "+ex);}
 }
 private boolean canAdvance(ServerPlayerEntity p,int from){
  boolean lakeOk=from!=1||LakeStory.canExitLake(p);
  boolean delayedGate=state.delayed.containsKey("splice")||state.delayed.containsKey("handle");
  return LoopPolicy.canAdvance(from,state.cycle,!failed,
   !state.ending.isEmpty(),unfinished(),lakeOk,state.step,
   SignalScript.beats(from).size(),needsPower(),needsModel(),delayedGate);
 }
 private void cross(ServerPlayerEntity p,int from){
  if(!member(p)||!canAdvance(p,from))return;
  state.arrivals.add(p.getUuidAsString());
  checkpoint=true;
  if(LoopPolicy.partyArrived(state.arrivals,state.a,state.b)){
   state.delayed.clear();state.cycle++;state.step=0;state.clock=0;state.arrivals.clear();
   syncCycle();
   if(state.cycle==2){
    say("Я","Снова этот поворот… Впереди вроде мой двор.");
   }
   if(state.cycle==3){
    sound(point(3,"arrival"),SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),.52f);
    say("Из динамика","Илья… ты на проходной? Приём.");
    say("Я","Чей это голос? Доносится со стороны лесопилки.");
   }
  }
  save();
 }
 public static boolean stopRoute(ServerPlayerEntity p,String id){
  if(StoryPause.active(p.getServer()))return true;
  if(!id.matches("plot_[0-9]{2}_next")||bypassRoute(p))return false;
  int from=Integer.parseInt(id.substring(5,7));if(from>10||from<1)return RUNS.get(p.getServer())!=null&&!RUNS.get(p.getServer()).duo();
  if(LakeStory.recoveryPending(p.getServer()))return true;
  var run=RUNS.get(p.getServer());
  if(run==null){
   // Без настроек истории прогресс проверить нечем, поэтому переход закрыт.
   loopBack(p,from);
   if(BROKEN_NOTIFIED.add(p.getUuid()))p.sendMessage(Text.literal("[Whiteout] Настройки истории не загружены, переход закрыт. Проверьте whiteout-signal-sites.json и журнал сервера."),false);
   return true;
  }
  boolean blocked=!run.member(p)||!run.ready()||!run.canAdvance(p,from);
  if(blocked){
   // Отменить телепорт мало: без возврата игрок проходит зону насквозь.
   boolean member=run.member(p);
   if(member&&(run.failed||!run.state.ending.isEmpty()))return true;
   int target=LoopPolicy.target(from,run.state.cycle,run.state.arrivals.contains(p.getUuidAsString()),member);
   if(!run.duo()&&member&&from==target&&from<10){
    // Turn around on the approach instead of sending the player home.
    var exit=run.point(from,"exit");
    if(exit.getZ()-(from-1)/3*384==8444)loopBack(p,exit.getX()-1.5,exit.getY(),exit.getZ()-11.5);
    else loopBack(p,exit.getX()+.5,exit.getY(),exit.getZ()-4.5);
   }else if(target==10){int z=run.sites.get("1").get("exit")[2];var road=run.point(10,z==8428||z==8426?"entry":"road");loopBack(p,road.getX()+.5,road.getY(),road.getZ()+.5);}
   else loopBack(p,target);
   if(member&&from==run.state.cycle&&from<10){
    if(run.notified.add(p.getUuidAsString()+"/"+from+"/"+run.state.step)){
     String reminder=switch(from){
      case 1->"Я ещё не разобрался, куда пропал рыбак.";
      case 2->"Надо закончить осмотр. На дороге ещё слышны шаги.";
      case 3->"Я так и не выяснил, откуда этот голос.";
      case 4->"Надо дождаться ответа по рации.";
      case 5->"До поста я так и не добрался.";
      case 6->"Что там было в окне? Надо проверить.";
      case 7->"Сначала разберусь с приводом калиток.";
      case 8->"Здесь меня догонят. Надо укрыться на станции.";
      default->"На станции ещё остались следы.";
     };
     var task=run.pending();run.line(p,"Я",task==null?reminder:task.goal());
    }
   }
  }
  return blocked;
 }
 private static void loopBack(ServerPlayerEntity p,int cycle){
  double[] pos=LoopPolicy.point(cycle);
  loopBack(p,pos[0],pos[1],pos[2]);
 }
 private static void loopBack(ServerPlayerEntity p,double x,double y,double z){
  p.teleport(p.getServer().getOverworld(),x,y,z,0f,7f);
  p.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
  p.fallDistance=0;
  p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.DARKNESS,15,0,false,false,false));
  p.playSoundToPlayer(net.minecraft.sound.SoundEvents.ENTITY_ENDERMAN_TELEPORT,net.minecraft.sound.SoundCategory.AMBIENT,0.35f,0.7f);
 }
 static boolean available(MinecraftServer s){var r=RUNS.get(s);return r!=null&&!r.failed;}
 static java.util.List<ServerPlayerEntity> participants(MinecraftServer s){
  var r=RUNS.get(s);
  return s.getPlayerManager().getPlayerList().stream().filter(p->r.member(p)||Party.active(p)&&!p.isSpectator()).toList();
 }
 private static void clearStoryItems(net.minecraft.inventory.Inventory inv){
  for(int i=0;i<inv.size();i++){
   var stack=inv.getStack(i);
   if(stack.isEmpty())continue;
   if((StoryCompass.is(stack)||optionalSupply(stack))){
    inv.removeStack(i);inv.markDirty();
   }
  }
 }
 private static void clearCompass(net.minecraft.inventory.Inventory inv){clearStoryItems(inv);}
 private void giveCompass(ServerPlayerEntity p){
  var inv=p.getInventory();
  if(!p.isAlive()||StoryCompass.reconcile(p))return;
  var stack=StoryCompass.create();
  stack.set(net.minecraft.component.DataComponentTypes.CUSTOM_NAME,Text.literal("Компас Ильи"));
  // The C1 tick retries automatically. Never spawn a compass every second at full capacity.
  if(!inv.insertStack(stack)){
   if(personal(p).seen.add("compass.full"))p.sendMessage(Text.literal("Освободи место для компаса"),true);
   return;
  }
  personal(p).seen.remove("compass.full");
  inv.markDirty();
 }
 static void resetProps(MinecraftServer s,java.util.List<ServerPlayerEntity> party){
  var r=RUNS.get(s);var w=s.getOverworld();
  for(var p:party){
   p.closeHandledScreen();clearStoryItems(p.getInventory());
  }
  // Remove only dropped story items in loaded overworld chunks; preserve all normal drops.
  for(var entity:new java.util.ArrayList<>(w.getEntitiesByType(EntityType.ITEM,e->{
   var stack=e.getStack();
   return !stack.isEmpty()&&(StoryCompass.is(stack)||optionalSupply(stack));
  }))){
   entity.discard();
  }
  // Restart happens far from earlier cycles; load only the authored reset targets.
  for(int n=2;n<=10;n++){
   var section=r.sites.get(""+n);
   for(var key:List.of("gate","breaker","model","replica","light","panel","left","right","knock")){
    if(section.containsKey(key)){var at=r.point(n,key);w.getChunk(at.getX()>>4,at.getZ()>>4);}
   }
  }
  var fallbackDoor=r.knockDoor();w.getChunk(fallbackDoor.getX()>>4,fallbackDoor.getZ()>>4);
  for(int n=4;n<=9;n++){
   var note=SupplyCache.at(n).note();
   var desk=r.sites.get(""+n).containsKey("supply")?r.point(n,"supply"):note;
   for(var pos:List.of(note,desk)){
    w.getChunk(pos.getX()>>4,pos.getZ()>>4);
    if(w.getBlockEntity(pos) instanceof net.minecraft.block.entity.BarrelBlockEntity barrel&&barrel.getLootTable()==null)clearCompass(barrel);
   }
  }
  r.setSwitch(r.point(3,"breaker").add(-4,1,-3),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
  r.setSwitch(r.point(4,"model").south(),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
  var light=r.point(6,"light");
  r.setSwitch(light,Blocks.LEVER,LeverBlock.POWERED,false);
  r.setSwitch(light.south(),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
  for(String key:List.of("model","replica"))r.setSwitch(r.point(7,key),Blocks.LEVER,LeverBlock.POWERED,false);
  r.setSwitch(r.point(7,"model").west().up(),Blocks.SPRUCE_FENCE_GATE,FenceGateBlock.OPEN,false);
  for(int i=-1;i<=1;i++)r.setSwitch(r.point(9,"panel").add(i,1,1),Blocks.REDSTONE_LAMP,RedstoneLampBlock.LIT,false);
  r.gate("left",false);r.gate("right",false);
  r.setSwitch(r.knockDoor(),Blocks.IRON_DOOR,DoorBlock.OPEN,false);
 }
 public static void reset(MinecraftServer s){
  var run=RUNS.get(s);
  if(run==null||run.failed)return;
  // Always close finale gates/door on reset, even when recovering from partial state.
  run.gate("left",false);
  run.gate("right",false);
  run.setSwitch(run.knockDoor(),Blocks.IRON_DOOR,DoorBlock.OPEN,false);
  run.removeActor();
  if(run.trail()){
   run.pulls=0;run.lastPull=-20;
   var gate=run.point(2,"gate");var block=s.getOverworld().getBlockState(gate);
   if(block.getBlock() instanceof FenceGateBlock)run.setSwitch(gate,block.getBlock(),FenceGateBlock.OPEN,false);
   run.setSwitch(run.point(3,"breaker"),Blocks.LEVER,LeverBlock.POWERED,false);
  }
  run.notified.clear();run.openedSupplies.clear();run.checkpoint=false;
  run.clearSideBlocks(run.state.cycle);run.sideViews.clear();
  run.visibility.clear();run.observedCycle=0;run.hintCycle=-1;
  run.hintState.reset();
  if(run.sessionTwo()){
   run.nextScare=run.lastScare=run.quietUntil=0;
   var door=new BlockPos(8236+768,72,8247+384);
   var w=s.getOverworld();w.getChunk(door);var block=w.getBlockState(door);
   if(block.isOf(Blocks.ACACIA_DOOR))((DoorBlock)block.getBlock()).setOpen(null,w,block,door,false);
  }
  run.glows.clear();run.hintState=new HintEscalationPolicy.State();run.state=new State();
  run.runId="run."+UUID.randomUUID();
  run.state.events.add(run.runId);
  run.offers.clear();run.endTitles.clear();run.locationWarned.clear();
  run.save();
 }
 public static String sites(ServerWorld w,int cycle){
  var run=RUNS.get(w.getServer());if(run==null)return "Карта истории не установлена.";
  var map=run.sites.get(Integer.toString(cycle));if(map==null)return "Свободный участок.";
  var rows=new ArrayList<String>();map.forEach((key,pos)->rows.add(key+"  "+run.point(cycle,key).toShortString()));return String.join("\n",rows);
 }
 // Recheck after entity loading finishes. The actor UUID is assigned after spawnEntity returns.
 private final Set<UUID> pendingCleanup=new HashSet<>();
 private void loaded(net.minecraft.entity.Entity e){
  if(e instanceof ArmorStandEntity&&(e.getCommandTags().contains("whiteout_signal_echo")||e.getCommandTags().contains("whiteout_horror_silhouette"))
     ||e instanceof net.minecraft.entity.ItemEntity item&&optionalSupply(item.getStack()))
   pendingCleanup.add(e.getUuid());
 }
 private void cleanupLoaded(){
  if(pendingCleanup.isEmpty())return;
  for(var id:pendingCleanup){
   var e=server.getOverworld().getEntity(id);
   if(e instanceof ArmorStandEntity&&e.getCommandTags().contains("whiteout_horror_silhouette")&&!HorrorEventExecutor.active(server,id))e.discard();
   if(e instanceof ArmorStandEntity&&e.getCommandTags().contains("whiteout_signal_echo")&&!id.equals(state.actor))e.discard();
   if(e instanceof net.minecraft.entity.ItemEntity item&&optionalSupply(item.getStack())){
    var data=item.getStack().get(net.minecraft.component.DataComponentTypes.CUSTOM_DATA);
    if(!runId.equals(data.copyNbt().getString("whiteout_run")))item.discard();
   }
  }
  pendingCleanup.clear();
 }
 static void refreshViews(MinecraftServer s){
  var r=RUNS.get(s);
  if(r!=null){r.visibility.clear();r.sideViews.clear();r.endTitles.clear();}
 }
 static void register(){
  // C2 shares the desk with a letter, C3 reuses the mill breaker.
  // Only a hit on the current mandatory target takes precedence.
  UseBlockCallback.EVENT.register((p,w,hand,hit)->{
   if(hand!=Hand.MAIN_HAND||!(p instanceof ServerPlayerEntity sp)||sp.isSpectator()
      ||w!=sp.getServer().getOverworld()||StoryPause.active(sp.getServer()))return ActionResult.PASS;
   var run=RUNS.get(sp.getServer());
   return run!=null&&!run.failed&&run.usePending(sp,hit.getBlockPos())?ActionResult.SUCCESS:ActionResult.PASS;
  });
  CorrespondenceRuntime.register();
  ServerTickEvents.END_SERVER_TICK.register(HorrorEventExecutor::tick);
  net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e,w)->{
   var r=RUNS.get(w.getServer());
   if(r!=null&&w==w.getServer().getOverworld())r.loaded(e);
  });
  ServerLifecycleEvents.SERVER_STARTED.register(s->{
   BROKEN_NOTIFIED.clear();
   if(!Files.isRegularFile(s.getSavePath(WorldSavePath.ROOT).resolve("whiteout-signal-sites.json")))return;
   try{
    var r=new SignalStory(s);RUNS.put(s,r);
    for(var entity:s.getOverworld().iterateEntities())r.loaded(entity);
   }catch(Exception e){System.err.println("[Whiteout] Signal configuration: "+e);}
  });
  ServerLifecycleEvents.SERVER_STOPPING.register(s->{BROKEN_NOTIFIED.clear();var run=RUNS.remove(s);if(run!=null){if(!run.failed)run.save();run.offers.clear();run.endTitles.clear();run.locationWarned.clear();run.visibility.clear();run.sideViews.clear();run.notified.clear();run.openedSupplies.clear();}});
  ServerTickEvents.END_SERVER_TICK.register(s->{if(StoryPause.active(s))return;var run=RUNS.get(s);if(run!=null&&s.getTicks()%5==0&&!run.failed)try{run.tick();run.syncCheckpoint();}catch(RuntimeException ex){run.failed=true;System.err.println("[Whiteout] Signal story paused: "+ex);}});
  UseBlockCallback.EVENT.register((p,w,hand,hit)->{if(StoryPause.active(w.getServer()))return ActionResult.PASS;if(hand==Hand.MAIN_HAND&&p instanceof ServerPlayerEntity sp&&w==sp.getServer().getOverworld()){
   var run=RUNS.get(sp.getServer());
   if(run!=null){
    var pos=hit.getBlockPos();
    int cycle=run.state.cycle;
    boolean controlled=run.member(sp)&&(
     cycle==10&&(pos.equals(run.point(10,"left"))||pos.equals(run.point(10,"right"))||pos.equals(run.knockDoor())||pos.equals(run.knockDoor().up()))||
     cycle==4&&run.state.step==2&&pos.equals(run.point(4,"model"))||
     cycle==9&&pos.equals(run.point(9,"panel"))||
     (cycle==4||cycle==9)&&pos.equals(run.point(cycle,"clue"))||
     cycle==7&&pos.equals(run.point(7,"notice")));
    if(run.trailUse(sp,pos))return ActionResult.SUCCESS;
    if(run.member(sp)&&run.ready()&&cycle>=2&&cycle<=9&&run.state.ending.isEmpty()&&sp.canInteractWithBlockAt(pos,0)){
     var beats=SignalScript.beats(cycle);
     if(run.state.step<beats.size()){
      var beat=beats.get(run.state.step);
      if(beat.use()&&pos.equals(run.point(cycle,beat.point()))){
       run.use(sp,pos);return ActionResult.SUCCESS;
      }
     }
    }
    if(run.investigate(sp,pos))return ActionResult.SUCCESS;
    if(run.member(sp)&&run.ready()&&!sp.isSneaking()&&!sp.isSpectator()&&cycle>=2&&cycle<=9&&run.state.ending.isEmpty()){
     var cache=run.supply();
     if(cache!=null&&pos.equals(cache.note())&&w.getBlockState(pos).isOf(Blocks.BARREL)){
      run.search(sp,pos);return ActionResult.SUCCESS;
     }
    }
    run.use(sp,pos);
    if(controlled)return ActionResult.SUCCESS;
   }}return ActionResult.PASS;});
  CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("whiteout").then(literal("signal")
   .then(literal("glimpse").executes(ctx->{var p=ctx.getSource().getPlayerOrThrow();var run=RUNS.get(p.getServer());if(run!=null)run.glimpse(p);return 1;}))
   .then(literal("history").executes(ctx->{var p=ctx.getSource().getPlayerOrThrow();var run=RUNS.get(p.getServer());if(run!=null)run.history(p,0);return 1;})
    .then(argument("page",com.mojang.brigadier.arguments.IntegerArgumentType.integer(0)).executes(ctx->{var p=ctx.getSource().getPlayerOrThrow();var run=RUNS.get(p.getServer());if(run!=null)run.history(p,com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx,"page"));return 1;})))
   .then(literal("journal").executes(ctx->{var p=ctx.getSource().getPlayerOrThrow();var run=RUNS.get(p.getServer());if(run!=null&&run.member(p)&&run.ready())run.journal(p);return 1;}))
   .then(literal("answer").then(argument("nonce",StringArgumentType.word()).then(argument("option",StringArgumentType.word()).executes(ctx->{
    var p=ctx.getSource().getPlayerOrThrow();var run=RUNS.get(p.getServer());if(run!=null)run.select(p,StringArgumentType.getString(ctx,"nonce"),StringArgumentType.getString(ctx,"option"));return 1;
   })))))));
 }
}
