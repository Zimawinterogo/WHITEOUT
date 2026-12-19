package dev.whiteout.power;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import static net.minecraft.server.command.CommandManager.*;

/**
 * Server runtime for Session 03 two-way note correspondence and side-quest tracking.
 *
 * <p>Never adds physical NPCs and never invents world coordinates. Per-cycle note positions are
 * loaded strictly from {@code <world>/whiteout-correspondence-anchors.properties} (keys
 * {@code cycle_2=X,Y,Z} .. {@code cycle_10=X,Y,Z}) or bound by Codex via {@code /whiteout note bind}.
 */
public final class CorrespondenceRuntime {
 private static final Gson JSON = new GsonBuilder().create();
 private static final String NOTE_STATE_FILE = "whiteout-correspondence.properties";
 private static final String NOTE_ANCHORS_FILE = "whiteout-correspondence-anchors.properties";
 private static final String SIDE_QUEST_FILE = "whiteout-side-quests.properties";

 public static final int PKT_OPEN_NOTE = 19;
 public static final int PKT_NOTE_HISTORY = 20;
 public static final int PKT_SIDE_TRACKED = 21;

 private static final Map<MinecraftServer, CorrespondencePolicy.State> NOTE_STATES = new WeakHashMap<>();
 private static final Map<MinecraftServer, SideQuestPolicy.State> SIDE_STATES = new WeakHashMap<>();
 private static final Map<MinecraftServer, Map<Integer, BlockPos>> ANCHORS = new WeakHashMap<>();
 private static final Map<MinecraftServer, Long> LAST_REPLY_TICK = new WeakHashMap<>();

 private CorrespondenceRuntime() {}

 private static Path worldFile(MinecraftServer server, String name) {
  return server.getSavePath(WorldSavePath.ROOT).resolve(name);
 }

 public static CorrespondencePolicy.State noteState(MinecraftServer server) {
  if (server == null) return new CorrespondencePolicy.State();
  return NOTE_STATES.computeIfAbsent(server, CorrespondenceRuntime::loadNotes);
 }

 public static SideQuestPolicy.State sideState(MinecraftServer server) {
  if (server == null) return new SideQuestPolicy.State();
  return SIDE_STATES.computeIfAbsent(server, CorrespondenceRuntime::loadSideQuests);
 }

 public static Map<Integer, BlockPos> anchors(MinecraftServer server) {
  if (server == null) return Map.of();
  return ANCHORS.getOrDefault(server, Map.of());
 }

 public static boolean noteRecentlyAnswered(MinecraftServer server, long nowTick) {
  Long last = LAST_REPLY_TICK.get(server);
  return last != null && nowTick >= last && (nowTick - last) <= 3600L; // 3 minutes window
 }

 private static CorrespondencePolicy.State loadNotes(MinecraftServer server) {
  try {
   Path p = worldFile(server, NOTE_STATE_FILE);
   if (Files.isRegularFile(p)) return CorrespondencePolicy.State.deserialize(Files.readString(p));
  } catch (Exception ex) {
   System.err.println("[Whiteout Correspondence] Failed to load notes: " + ex);
  }
  return new CorrespondencePolicy.State();
 }

 private static SideQuestPolicy.State loadSideQuests(MinecraftServer server) {
  try {
   Path p = worldFile(server, SIDE_QUEST_FILE);
   if (Files.isRegularFile(p)) return SideQuestPolicy.State.deserialize(Files.readString(p));
  } catch (Exception ex) {
   System.err.println("[Whiteout SideQuests] Failed to load state: " + ex);
  }
  return new SideQuestPolicy.State();
 }

 private static void saveNotes(MinecraftServer server) {
  if (server == null) return;
  CorrespondencePolicy.State s = NOTE_STATES.get(server);
  if (s == null) return;
  try {
   GridFileIO.writeAtomic(worldFile(server, NOTE_STATE_FILE), s.serialize());
  } catch (Exception ex) {
   System.err.println("[Whiteout Correspondence] Failed to save notes: " + ex);
  }
 }

 private static void saveSideQuests(MinecraftServer server) {
  if (server == null) return;
  SideQuestPolicy.State s = SIDE_STATES.get(server);
  if (s == null) return;
  try {
   GridFileIO.writeAtomic(worldFile(server, SIDE_QUEST_FILE), s.serialize());
  } catch (Exception ex) {
   System.err.println("[Whiteout SideQuests] Failed to save state: " + ex);
  }
 }

 private static void loadAnchors(MinecraftServer server) {
  Map<Integer, BlockPos> map = new LinkedHashMap<>();
  Path p = worldFile(server, NOTE_ANCHORS_FILE);
  if (Files.isRegularFile(p)) {
   try {
    for (String raw : Files.readString(p).split("\\r?\\n")) {
     String line = raw.trim();
     if (line.isEmpty() || line.startsWith("#")) continue;
     int eq = line.indexOf('=');
     if (eq <= 0) continue;
     String k = line.substring(0, eq).trim().toLowerCase(Locale.ROOT);
     if (!k.startsWith("cycle_")) continue;
     int cycle = Integer.parseInt(k.substring(6));
     if (!CorrespondencePolicy.hasNote(cycle)) continue;
     String[] parts = line.substring(eq + 1).trim().split(",");
     if (parts.length != 3) continue;
     BlockPos pos = new BlockPos(
      Integer.parseInt(parts[0].trim()),
      Integer.parseInt(parts[1].trim()),
      Integer.parseInt(parts[2].trim())
     );
     map.put(cycle, pos);
    }
   } catch (Exception ex) {
    System.err.println("[Whiteout Correspondence] Failed to load anchors: " + ex);
   }
  }
  ANCHORS.put(server, map);
 }

 private static void saveAnchors(MinecraftServer server) {
  Map<Integer, BlockPos> map = ANCHORS.get(server);
  if (map == null) return;
  StringBuilder sb = new StringBuilder("# WHITEOUT Session 03 correspondence note anchors (cycle_N=X,Y,Z)\n");
  for (var e : map.entrySet()) {
   BlockPos p = e.getValue();
   sb.append("cycle_").append(e.getKey()).append('=')
     .append(p.getX()).append(',').append(p.getY()).append(',').append(p.getZ()).append('\n');
  }
  try {
   GridFileIO.writeAtomic(worldFile(server, NOTE_ANCHORS_FILE), sb.toString());
  } catch (Exception ex) {
   System.err.println("[Whiteout Correspondence] Failed to save anchors: " + ex);
  }
 }

 private static final int MAX_STORY_PAYLOAD = 4096;
 private static final Map<MinecraftServer, Set<Integer>> NOTIFIED_NOTES = new WeakHashMap<>();

 /**
  * Notifies the player ONLY when physically near a configured correspondence note anchor.
  * Never auto-delivers undiscovered notes; players must find them in the world.
  */
 public static void tickDiscovery(MinecraftServer server, ServerPlayerEntity player, int cycle) {
  if (server == null || player == null || !CorrespondencePolicy.hasNote(cycle)) return;
  if (SignalStory.inLobby(server) || SignalStory.inFinale(server) || StoryPause.active(server)) return;
  BlockPos anchor = anchors(server).get(cycle);
  if (anchor == null || !player.getServerWorld().getBlockState(anchor).isOf(PowerDevices.FOLDED_NOTE)) return;
  Set<Integer> notified = NOTIFIED_NOTES.computeIfAbsent(server, k -> new HashSet<>());
  if (notified.contains(cycle) || noteState(server).isDiscovered(cycle)) return;
  if (anchor.isWithinDistance(player.getBlockPos(), 8)) {
   notified.add(cycle);

   player.sendMessage(Text.literal("[ЗАПИСКА] Рядом листок с красной печатью. ПКМ — прочитать, N — архив."), false);
   player.getServerWorld().playSound(null, anchor, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 0.5f, 0.9f);
   syncSideQuests(player, cycle, Set.of());
  }
 }

 /**
  * Opens only ALREADY DISCOVERED notes or the correspondence history (bound to key [N]).
  * Never grants or reveals undiscovered notes.
  */
 public static boolean openArchive(ServerPlayerEntity p) {
  if (p == null || p.getServer() == null) return false;
  MinecraftServer server = p.getServer();
  if (!SignalStory.soloReady(server)||!SignalStory.storyActive(p)||SignalStory.inFinale(server)||SignalStory.inLobby(server)||StoryPause.active(server)) return false;
  var st = noteState(server);
  if (st.discovered().isEmpty() && st.history().isEmpty()) {
   p.sendMessage(Text.literal("Ты ещё не находил записок."), true);
   return false;
  }
  // Prefer the latest discovered but not-yet-answered note
  int latestUnanswered = -1;
  for (int c : st.discovered()) {
   if (!st.isAnswered(c) && c > latestUnanswered) latestUnanswered = c;
  }
  if (latestUnanswered >= 2) {
   return openNote(p, latestUnanswered);
  }
  openHistory(p);
  return true;
 }

 public static void recordPropFlag(ServerPlayerEntity player, int cycle, String flag) {
  if (player == null || player.getServer() == null || flag == null || flag.isBlank()) return;
  MinecraftServer server = player.getServer();
  SideQuestPolicy.State ss = sideState(server);
  if (cycle>=2 && cycle<=9 && ss.addPropFlag(flag)) {
   saveSideQuests(server);
   syncSideQuests(player, cycle, ss.propFlags());
  }
 }

 public static void recordWeatherCycle(ServerPlayerEntity player, int cycle) {
  recordPropFlag(player, cycle, "prop.weather");
 }

 public static void onServerStarted(MinecraftServer server) {
  if (server == null) return;
  loadAnchors(server);
  noteState(server);
  sideState(server);
 }

 public static void reset(MinecraftServer server) {
  if (server == null) return;
  noteState(server).reset();
  saveNotes(server);
  sideState(server).reset();
  saveSideQuests(server);
  LAST_REPLY_TICK.remove(server);
  NOTIFIED_NOTES.remove(server);
  for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
   sendTrackedSideQuest(p);
  }
 }

 public static void unload(MinecraftServer server) {
  if (server == null) return;
  saveNotes(server);
  saveSideQuests(server);
  NOTE_STATES.remove(server);
  SIDE_STATES.remove(server);
  ANCHORS.remove(server);
  LAST_REPLY_TICK.remove(server);
  NOTIFIED_NOTES.remove(server);
 }

 private static void sendPacket(ServerPlayerEntity p, int kind, String payload) {
  if (p == null || payload == null || !ServerPlayNetworking.canSend(p, LakeStoryPackets.Story.ID)) return;
  if (payload.length() > MAX_STORY_PAYLOAD) {
   System.err.println("[Whiteout Correspondence] Dropping oversized packet kind=" + kind + " len=" + payload.length());
   return;
  }
  ServerPlayNetworking.send(p, new LakeStoryPackets.Story(kind, payload));
 }

 public static void sendTrackedSideQuest(ServerPlayerEntity p) {
  if (p == null || p.getServer() == null) return;
  var tracked = sideState(p.getServer()).trackedDef();
  int c=SignalStory.activeCycle(p.getServer());
  if(tracked.isPresent()&&tracked.get().maxCycle()<c)tracked=sideState(p.getServer()).activeQuests().stream().filter(d->c>=d.minCycle()&&c<=d.maxCycle()).findFirst();
  if (tracked.isEmpty()) sendPacket(p, PKT_SIDE_TRACKED, "");
  else sendPacket(p, PKT_SIDE_TRACKED, tracked.get().title() + "\n" + tracked.get().objectiveHint());
 }

 public static void syncSideQuests(ServerPlayerEntity p, int cycle, Set<String> playerFlags) {
  if (p == null || p.getServer() == null) return;
  MinecraftServer server = p.getServer();
  if (SignalStory.inLobby(server) || SignalStory.inFinale(server)) return;
  Set<String> merged = new LinkedHashSet<>();
  if (playerFlags != null) merged.addAll(playerFlags);
  merged.addAll(sideState(server).propFlags());
  for (int c : noteState(server).answers().keySet()) merged.add("note.c" + c);
  for (int c : noteState(server).discovered()) merged.add("note.c" + c);

  var transitions = sideState(server).sync(cycle, merged);
  if (transitions.isEmpty()) return;
  saveSideQuests(server);
  for (var t : transitions) {
   if (t.to() == SideQuestPolicy.Status.ACTIVE) {
    p.sendMessage(Text.literal("[ПОБОЧНОЕ] Обнаружено: " + t.title()), false);
    p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.BLOCKS, 0.35f, 1.15f);
   } else if (t.to() == SideQuestPolicy.Status.COMPLETED) {
    p.sendMessage(Text.literal("[ПОБОЧНОЕ] Завершено: " + t.title()), false);
    String payoff = StoryLoreArcs.questPayoff(t.questId());
    if (!payoff.isEmpty()) p.sendMessage(Text.literal("«" + payoff + "»"), false);
    p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 0.45f, 1.25f);
   }
  }
  sendTrackedSideQuest(p);
 }

 public static boolean openNote(ServerPlayerEntity p, int cycle) {
  if (p == null || p.getServer() == null) return false;
  MinecraftServer server = p.getServer();
  if (!SignalStory.soloReady(server)||!SignalStory.storyActive(p)||SignalStory.inFinale(server)||SignalStory.inLobby(server)||StoryPause.active(server)) return false;
  var opt = noteState(server).openNote(cycle);
  if (opt.isEmpty()) return false;
  var view = opt.get();
  saveNotes(server);
  syncSideQuests(p, cycle, Set.of());

  Map<String, Object> payload = new LinkedHashMap<>();
  payload.put("cycle", view.cycle());
  payload.put("title", view.title());
  payload.put("body", view.body());
  payload.put("answered", view.answered());
  payload.put("historyCount", noteState(server).history().size());
  List<Map<String, String>> opts = new ArrayList<>();
  for (var o : view.options()) {
   opts.add(Map.of("id", o.id(), "label", o.label()));
  }
  payload.put("options", opts);
  sendPacket(p, PKT_OPEN_NOTE, JSON.toJson(payload));
  p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.7f, 0.95f);
  return true;
 }

 public static boolean submitReply(ServerPlayerEntity p, int cycle, String optionId) {
  if (p == null || p.getServer() == null) return false;
  MinecraftServer server = p.getServer();
  if (!SignalStory.soloReady(server)||!SignalStory.storyActive(p)||SignalStory.inFinale(server)||SignalStory.inLobby(server)||StoryPause.active(server)) return false;
  if (!noteState(server).isDiscovered(cycle)) {
   p.sendMessage(Text.literal("Ты ещё не находил эту записку."), true);
   return false;
  }
  boolean ok = noteState(server).submitReply(cycle, optionId);
  if (!ok) return false;
  LAST_REPLY_TICK.put(server, server.getOverworld().getTime());
  saveNotes(server);
  syncSideQuests(p, cycle, Set.of());
  if (CorrespondencePolicy.DECLINE_ID.equals(optionId)) {
   p.sendMessage(Text.literal("Ты оставил записку без ответа."), true);
  } else {
   if(cycle==8||cycle==5)HorrorEventExecutor.paperEcho(server,p);
   p.sendMessage(Text.literal("Ответ оставлен. Перечитать переписку можно на N."), true);
   p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ITEM_BOOK_PUT, SoundCategory.PLAYERS, 0.7f, 0.9f);
  }
  return true;
 }

 public static void openHistory(ServerPlayerEntity p) {
  if (p == null || p.getServer() == null) return;
  MinecraftServer server = p.getServer();
  if (!SignalStory.soloReady(server)||!SignalStory.storyActive(p)||SignalStory.inFinale(server)||SignalStory.inLobby(server)) return;
  var list = noteState(server).history();
  List<Map<String, Object>> rows = new ArrayList<>();
  for (var e : list) {
   rows.add(Map.of(
    "cycle", e.cycle(),
    "title", e.noteTitle(),
    "body", e.noteBody(),
    "reply", e.replyLabel()
   ));
  }
  sendPacket(p, PKT_NOTE_HISTORY, JSON.toJson(rows));
 }

 public static boolean tryUseAnchor(ServerPlayerEntity p, BlockPos pos) {
  if (p == null || pos == null || p.getServer() == null) return false;
  MinecraftServer server = p.getServer();
  if (!SignalStory.soloReady(server)||!SignalStory.storyActive(p)||SignalStory.inFinale(server)||SignalStory.inLobby(server)||StoryPause.active(server)) return false;
  int cycle = SignalStory.activeCycle(server);
  if (cycle < CorrespondencePolicy.FIRST_CYCLE || cycle > CorrespondencePolicy.LAST_CYCLE) return false;
  BlockPos anchor = anchors(server).get(cycle);
  if (anchor != null && (anchor.equals(pos)||anchor.down().equals(pos)) && p.canInteractWithBlockAt(anchor,0)
      && p.getServerWorld().getBlockState(anchor).isOf(PowerDevices.FOLDED_NOTE)) {
   return openNote(p, cycle);
  }
  return false;
 }

 /** Handles non-mandatory interactions with Session 02 props when their anchors are configured. */
 public static boolean tryUseSession02Prop(ServerPlayerEntity p, BlockPos pos) {
  if (p == null || pos == null || p.getServer() == null) return false;
  MinecraftServer server = p.getServer();
  if (SignalStory.inLobby(server) || StoryPause.active(server) || SignalStory.inFinale(server)) return false;
  int cycle = SignalStory.activeCycle(server);
  if (cycle < 1 || cycle > 10) return false;
  boolean powered = GridManager.networkPowered(server, cycle == 1 ? "main" : String.format(Locale.ROOT, "plot_%02d_home", cycle));
  boolean fault = cycle == 6 || cycle == 9;

  if (pos.equals(Session02Lifecycle.station(server))) {
   p.sendMessage(Text.literal("Метеосводка записана. Время на ленте совпадает с вызовом на вышке."),false);
   recordWeatherCycle(p,cycle);
   return true;
  }
  BlockPos radio = DeadFrequencyRuntime.anchor(server);
  if (radio != null && radio.equals(pos)) {
   var text = PropInteractionCatalog.radio(cycle, powered);
   p.sendMessage(Text.literal(text.actionBar()), true);
   if (!text.thought().isEmpty()) p.sendMessage(Text.literal("«" + text.thought() + "»"), false);
   recordPropFlag(p, cycle, "prop.radio");
   return true;
  }
  BlockPos transformer = TransformerNetworkRuntime.anchor(server);
  if (transformer != null && transformer.equals(pos)) {
   var text = PropInteractionCatalog.transformer(cycle, powered, fault);
   p.sendMessage(Text.literal(text.actionBar()), true);
   if (!text.thought().isEmpty()) p.sendMessage(Text.literal("«" + text.thought() + "»"), false);
   recordPropFlag(p, cycle, "prop.transformer");
   return true;
  }
  var office = DispatchOfficeRuntime.anchors(server);
  if (office != null && cycle!=10 && !p.getServerWorld().getBlockState(pos).isAir()) {
   var ds = DispatchOfficeRuntime.state(server);
   if (office.phone() != null && office.phone().equals(pos)) {
    var text = PropInteractionCatalog.phone(cycle, ds.phone());
    p.sendMessage(Text.literal(text.actionBar()), true);
    if (!text.thought().isEmpty()) p.sendMessage(Text.literal("«" + text.thought() + "»"), false);
    recordPropFlag(p, cycle, "prop.phone");
    return true;
   }
   if (office.map() != null && office.map().equals(pos)) {
    var text = PropInteractionCatalog.map(cycle, ds.mapRoute());
    p.sendMessage(Text.literal(text.actionBar()), true);
    if (!text.thought().isEmpty()) p.sendMessage(Text.literal("«" + text.thought() + "»"), false);
    recordPropFlag(p, cycle, "prop.map");
    return true;
   }
   if (office.board() != null && office.board().equals(pos)) {
    var text = PropInteractionCatalog.board(cycle, ds.boardShift());
    p.sendMessage(Text.literal(text.actionBar()), true);
    if (!text.thought().isEmpty()) p.sendMessage(Text.literal("«" + text.thought() + "»"), false);
    recordPropFlag(p, cycle, "prop.board");
    return true;
   }
   if (cycle==2 && office.mug() != null && office.mug().equals(pos)) {
    var text = PropInteractionCatalog.mug(cycle, ds.mugSteaming());
    p.sendMessage(Text.literal(text.actionBar()), true);
    if (!text.thought().isEmpty()) p.sendMessage(Text.literal("«" + text.thought() + "»"), false);
    recordPropFlag(p, cycle, "prop.mug");
    return true;
   }
  }
  return false;
 }

 public static void register() {
  UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
   if (hand != Hand.MAIN_HAND || !(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;
   if (world != sp.getServer().getOverworld() || !SignalStory.soloReady(sp.getServer()) || !SignalStory.storyActive(sp)
       || sp.isSpectator() || SignalStory.inFinale(sp.getServer()) || !sp.canInteractWithBlockAt(hit.getBlockPos(),0)) return ActionResult.PASS;
   if (StoryPause.active(sp.getServer()) || SignalStory.inLobby(sp.getServer())) return ActionResult.PASS;
   BlockPos pos = hit.getBlockPos();
   if (tryUseAnchor(sp, pos)) return ActionResult.SUCCESS;
   if (tryUseSession02Prop(sp, pos)) return ActionResult.SUCCESS;
   return ActionResult.PASS;
  });

  CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) -> {
   dispatcher.register(literal("whiteout")
    .then(literal("note")
     .then(literal("archive").executes(ctx -> {
      var p = ctx.getSource().getPlayerOrThrow();
      return openArchive(p) ? 1 : 0;
     }))
     .then(literal("open").executes(ctx -> {
      var p = ctx.getSource().getPlayerOrThrow();
      int cycle = SignalStory.activeCycle(p.getServer());
      if (!ctx.getSource().hasPermissionLevel(2) && !noteState(p.getServer()).isDiscovered(cycle)) {
       p.sendMessage(Text.literal("Ты ещё не находил эту записку."), true);
       return 0;
      }
      return openNote(p, cycle) ? 1 : 0;
     }).then(argument("cycle", IntegerArgumentType.integer(2, 10)).executes(ctx -> {
      var p = ctx.getSource().getPlayerOrThrow();
      int cycle = IntegerArgumentType.getInteger(ctx, "cycle");
      if (!ctx.getSource().hasPermissionLevel(2) && !noteState(p.getServer()).isDiscovered(cycle)) {
       p.sendMessage(Text.literal("Ты ещё не находил эту записку."), true);
       return 0;
      }
      return openNote(p, cycle) ? 1 : 0;
     })))
     .then(literal("reply")
      .then(argument("cycle", IntegerArgumentType.integer(2, 10))
       .then(argument("option", StringArgumentType.word()).executes(ctx -> {
        var p = ctx.getSource().getPlayerOrThrow();
        return submitReply(p, IntegerArgumentType.getInteger(ctx, "cycle"), StringArgumentType.getString(ctx, "option")) ? 1 : 0;
       }))))
     .then(literal("history").executes(ctx -> {
      openHistory(ctx.getSource().getPlayerOrThrow());
      return 1;
     }))
     .then(literal("status").executes(ctx -> {
      var p = ctx.getSource().getPlayerOrThrow();
      var s = noteState(p.getServer());
      ctx.getSource().sendFeedback(() -> Text.literal(
       "Переписка: доверие=" + s.trust() + ", найдено=" + s.discovered().size() + ", ответов=" + s.answers().size()
      ), false);
      return 1;
     }))
     .then(literal("bind").requires(src -> src.hasPermissionLevel(2))
      .then(argument("cycle", IntegerArgumentType.integer(2, 10))
       .then(argument("x", IntegerArgumentType.integer())
        .then(argument("y", IntegerArgumentType.integer())
         .then(argument("z", IntegerArgumentType.integer()).executes(ctx -> {
          var s = ctx.getSource().getServer();
          int c = IntegerArgumentType.getInteger(ctx, "cycle");
          BlockPos pos = new BlockPos(
           IntegerArgumentType.getInteger(ctx, "x"),
           IntegerArgumentType.getInteger(ctx, "y"),
           IntegerArgumentType.getInteger(ctx, "z")
          );
          ANCHORS.computeIfAbsent(s, k -> new LinkedHashMap<>()).put(c, pos);
          saveAnchors(s);
          ctx.getSource().sendFeedback(() -> Text.literal("Якорь записки цикла " + c + " привязан: " + pos.toShortString()), true);
          return 1;
         })))))))
    .then(literal("side")
     .then(literal("list").executes(ctx -> {
      var p = ctx.getSource().getPlayerOrThrow();
      var st = sideState(p.getServer());
      var active = st.activeQuests();
      if (active.isEmpty()) {
       p.sendMessage(Text.literal("[ПОБОЧНОЕ] Активных заданий пока нет."), false);
      } else {
       for (var q : active) {
        String mark = q.id().equals(st.trackedId()) ? "★ " : "· ";
        p.sendMessage(Text.literal("[ПОБОЧНОЕ] " + mark + q.title() + " — " + q.objectiveHint()), false);
       }
      }
      return 1;
     }))
     .then(literal("track").then(argument("id", StringArgumentType.word()).executes(ctx -> {
      var p = ctx.getSource().getPlayerOrThrow();
      String id = StringArgumentType.getString(ctx, "id");
      if (!sideState(p.getServer()).track(id)) return 0;
      saveSideQuests(p.getServer());
      sendTrackedSideQuest(p);
      return 1;
     })))
     .then(literal("clear").executes(ctx -> {
      var p = ctx.getSource().getPlayerOrThrow();
      sideState(p.getServer()).track("");
      saveSideQuests(p.getServer());
      sendTrackedSideQuest(p);
      return 1;
     }))));
  });
 }
}
