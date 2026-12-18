package dev.whiteout.power;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.whiteout.Store;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Server-side Developer Toolkit commands under /whiteout debug.
 * Disabled by default in normal play; requires permission level 2 AND dev mode enabled
 * (via /whiteout debug enable or -Dwhiteout.dev=true). Never alters story balance.
 */
public final class DevToolkit {
 private static boolean registered;
 private static final List<DevToolkitPolicy.StoryEventDef> CATALOG = DevToolkitPolicy.defaultCatalog();

 private DevToolkit() {}

 private static boolean canToggle(ServerCommandSource s) {
  return s.hasPermissionLevel(2);
 }

 private static boolean allowed(ServerCommandSource s) {
  return s.hasPermissionLevel(2) && DevToolkitPolicy.isDevModeEnabled();
 }

 private static DevToolkitPolicy.StoryEventDef findEvent(String id) {
  for (var e : CATALOG) if (e.id().equalsIgnoreCase(id)) return e;
  return null;
 }

 private static void reply(ServerCommandSource s, String msg) {
  s.sendFeedback(() -> Text.literal(msg), false);
 }

 private static int activeCycle() {
  return Math.max(0, MomentView.cycle);
 }

 private static int executeDelegate(ServerCommandSource src, String cmd) {
  try {
   src.getServer().getCommandManager().executeWithPrefix(src, cmd);
   return 1;
  } catch (Exception ex) {
   DevToolkitPolicy.log(DevToolkitPolicy.Category.SYNC_ERROR, "Delegate failed: " + cmd + " -> " + ex.getMessage());
   src.sendError(Text.literal("Failed: " + cmd + " (" + ex.getMessage() + ")"));
   return 0;
  }
 }

 public static void register() {
  if (registered) return;
  registered = true;
  CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
   dispatcher.register(literal("whiteout").then(literal("debug")
    .then(literal("enable").requires(DevToolkit::canToggle).executes(c -> {
     DevToolkitPolicy.setDevModeEnabled(true);
     reply(c.getSource(), "[WHITEOUT DEV] Developer toolkit ENABLED.");
     return 1;
    }))
    .then(literal("disable").requires(DevToolkit::canToggle).executes(c -> {
     DevToolkitPolicy.setDevModeEnabled(false);
     reply(c.getSource(), "[WHITEOUT DEV] Developer toolkit DISABLED.");
     return 1;
    }))
    .then(literal("status").requires(DevToolkit::allowed).executes(c -> {
     var data = Store.get(c.getSource().getServer()).data;
     reply(c.getSource(), "[DEV] mode=" + DevToolkitPolicy.currentMode()
      + " cycle=" + activeCycle()
      + " eventsDone=" + data.completedEvents.size()
      + " zones=" + data.zones.size()
      + " lastTrigger=" + DevToolkitPolicy.lastTrigger()
      + " blocked=" + DevToolkitPolicy.lastBlockReason());
     return 1;
    }))
    .then(literal("cycle").requires(DevToolkit::allowed)
     .then(argument("num", IntegerArgumentType.integer(1, 10)).executes(c -> {
      int n = IntegerArgumentType.getInteger(c, "num");
      DevToolkitPolicy.log(DevToolkitPolicy.Category.CYCLE_CHANGE, "request cycle=" + n);
      reply(c.getSource(), "[DEV] Transition requested -> cycle " + n + " (delegating to story state)");
      return executeDelegate(c.getSource(), "whiteout signal cycle " + n);
     })))
    .then(literal("mode").requires(DevToolkit::allowed)
     .then(argument("mode", StringArgumentType.word()).executes(c -> {
      try {
       String m = DevToolkitPolicy.parseMode(StringArgumentType.getString(c, "mode"));
       DevToolkitPolicy.setCurrentMode(m);
       reply(c.getSource(), "[DEV] Mode set to " + m.toUpperCase(Locale.ROOT));
       return 1;
      } catch (IllegalArgumentException ex) {
       c.getSource().sendError(Text.literal(ex.getMessage()));
       return 0;
      }
     })))
    .then(literal("objectives").requires(DevToolkit::allowed).executes(c -> {
     var data = Store.get(c.getSource().getServer()).data;
     reply(c.getSource(), "[DEV] Completed events: " + data.completedEvents.size()
      + " | Story vars: " + data.storyVariables.size());
     return 1;
    }))
    .then(literal("flags").requires(DevToolkit::allowed).executes(c -> {
     var vars = Store.get(c.getSource().getServer()).data.storyVariables;
     if (vars.isEmpty()) { reply(c.getSource(), "[DEV] No story flags set."); return 1; }
     StringBuilder sb = new StringBuilder("[DEV] Flags (" + vars.size() + "): ");
     int shown = 0;
     for (var entry : vars.entrySet()) {
      if (shown++ >= 24) { sb.append("..."); break; }
      sb.append(entry.getKey()).append('=').append(entry.getValue()).append(' ');
     }
     reply(c.getSource(), sb.toString().trim());
     return 1;
    }))
    .then(literal("reset").requires(DevToolkit::allowed)
     .executes(c -> {
      ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
      String code = DevToolkitPolicy.requestReset(p.getUuid(), System.currentTimeMillis());
      reply(c.getSource(), "[DEV] Confirm story reset within 30s: /whiteout debug reset confirm " + code);
      return 1;
     })
     .then(literal("confirm").then(argument("code", StringArgumentType.word()).executes(c -> {
      ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
      String code = StringArgumentType.getString(c, "code");
      if (!DevToolkitPolicy.confirmReset(p.getUuid(), code, System.currentTimeMillis())) {
       c.getSource().sendError(Text.literal("[DEV] Reset code invalid or expired."));
       return 0;
      }
      reply(c.getSource(), "[DEV] Reset confirmed. Invoking LakeStoryClient reset & logging.");
      return executeDelegate(c.getSource(), "whiteout signal reset");
     }))))
    .then(literal("event").requires(DevToolkit::allowed)
     .then(literal("list").executes(c -> {
      StringBuilder sb = new StringBuilder("[DEV] Events (" + CATALOG.size() + "): ");
      for (var e : CATALOG) sb.append(e.id()).append(" (c").append(e.minCycle()).append(e.maxCycle() > e.minCycle() ? "-" + e.maxCycle() : "").append("), ");
      reply(c.getSource(), sb.toString());
      return 1;
     }))
     .then(literal("info").then(argument("id", StringArgumentType.word()).executes(c -> {
      var e = findEvent(StringArgumentType.getString(c, "id"));
      if (e == null) { c.getSource().sendError(Text.literal("[DEV] Unknown event id")); return 0; }
      double[] w = DevToolkitPolicy.worldCoords(e, Math.max(1, activeCycle()));
      reply(c.getSource(), String.format(Locale.ROOT,
       "[DEV] %s | cycles %d-%d | base (%.1f, %.1f, %.1f) | current (%.1f, %.1f, %.1f) | %s | delayed=%s",
       e.id(), e.minCycle(), e.maxCycle(), e.x(), e.y(), e.z(), w[0], w[1], w[2], e.description(), e.delayedCoords()));
      return 1;
     })))
     .then(literal("tp").then(argument("id", StringArgumentType.word()).executes(c -> {
      var e = findEvent(StringArgumentType.getString(c, "id"));
      if (e == null) { c.getSource().sendError(Text.literal("[DEV] Unknown event id")); return 0; }
      ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
      double[] w = DevToolkitPolicy.worldCoords(e, Math.max(e.minCycle(), activeCycle()));
      p.teleport(p.getServerWorld(), w[0] + 1.5, w[1] + 0.5, w[2] + 1.5, p.getYaw(), p.getPitch());
      reply(c.getSource(), String.format(Locale.ROOT, "[DEV] Teleported near %s (%.1f, %.1f, %.1f)", e.id(), w[0], w[1], w[2]));
      return 1;
     })))
     .then(literal("trigger").then(argument("id", StringArgumentType.word()).executes(c -> {
      var e = findEvent(StringArgumentType.getString(c, "id"));
      if (e == null) { c.getSource().sendError(Text.literal("[DEV] Unknown event id")); return 0; }
      DevToolkitPolicy.recordTrigger(e.id());
      reply(c.getSource(), "[DEV] Logged trigger: " + e.id());
      return 1;
     })))
     .then(literal("reset").then(argument("id", StringArgumentType.word()).executes(c -> {
      var e = findEvent(StringArgumentType.getString(c, "id"));
      if (e == null) { c.getSource().sendError(Text.literal("[DEV] Unknown event id")); return 0; }
      var data = Store.get(c.getSource().getServer()).data;
      boolean removed = data.completedEvents.remove(e.id());
      DevToolkitPolicy.log(DevToolkitPolicy.Category.FLAG_CHANGED, "event reset " + e.id() + " removed=" + removed);
      reply(c.getSource(), "[DEV] Reset event " + e.id() + " (was completed=" + removed + ")");
      return 1;
     })))
     .then(literal("dependencies").then(argument("id", StringArgumentType.word()).executes(c -> {
      var e = findEvent(StringArgumentType.getString(c, "id"));
      if (e == null) { c.getSource().sendError(Text.literal("[DEV] Unknown event id")); return 0; }
      reply(c.getSource(), "[DEV] " + e.id() + " deps=" + e.dependencies() + " delayed=" + e.delayedCoords());
      return 1;
     }))))
    .then(literal("env").requires(DevToolkit::allowed)
     .then(literal("hunger").then(argument("level", IntegerArgumentType.integer(0, 20)).executes(c -> {
      ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
      int lvl = IntegerArgumentType.getInteger(c, "level");
      p.getHungerManager().setFoodLevel(lvl);
      reply(c.getSource(), "[DEV] Food level set to " + lvl);
      return 1;
     })))
     .then(literal("weather").then(argument("type", StringArgumentType.word()).executes(c -> {
      String type = StringArgumentType.getString(c, "type").toLowerCase(Locale.ROOT);
      return switch (type) {
       case "clear", "rain", "thunder" -> executeDelegate(c.getSource(), "weather " + type);
       default -> { c.getSource().sendError(Text.literal("Expected clear|rain|thunder")); yield 0; }
      };
     })))
     .then(literal("sound").then(argument("id", StringArgumentType.word()).executes(c -> {
      String id = StringArgumentType.getString(c, "id");
      return executeDelegate(c.getSource(), "playsound whiteout:" + id + " master @s");
     })))
     .then(literal("diagnostics").executes(c -> executeDelegate(c.getSource(), "whiteout power diagnostics"))))
    .then(literal("validate").requires(DevToolkit::allowed).executes(c -> {
     var issues = DevToolkitPolicy.validateEvents(CATALOG);
     var world = c.getSource().getWorld();
     int unloaded = 0;
     for (var e : CATALOG) {
      double[] w = DevToolkitPolicy.worldCoords(e, Math.max(1, activeCycle()));
      if (!world.isChunkLoaded(BlockPos.ofFloored(w[0], w[1], w[2]))) unloaded++;
     }
     reply(c.getSource(), "[DEV] Validator: " + issues.size() + " structural issues, " + unloaded + "/" + CATALOG.size() + " event chunks currently unloaded.");
     for (int i = 0; i < Math.min(8, issues.size()); i++) reply(c.getSource(), issues.get(i).format());
     return 1;
    }))
    .then(literal("export").requires(DevToolkit::allowed).executes(c -> {
     var issues = DevToolkitPolicy.validateEvents(CATALOG);
     String report = DevToolkitPolicy.exportReport(activeCycle(), "see /whiteout debug objectives", issues);
     try {
      Path dir = c.getSource().getServer().getRunDirectory().resolve("config").resolve("whiteout");
      Files.createDirectories(dir);
      String name = "dev_diagnostics_" + Instant.now().toString().replace(':', '-') + ".txt";
      Path out = dir.resolve(name);
      Files.writeString(out, report, StandardCharsets.UTF_8);
      reply(c.getSource(), "[DEV] Exported diagnostic report to config/whiteout/" + name);
      return 1;
     } catch (IOException ex) {
      DevToolkitPolicy.log(DevToolkitPolicy.Category.RESOURCE_ERROR, "export failed: " + ex.getMessage());
      c.getSource().sendError(Text.literal("[DEV] Export failed: " + ex.getMessage()));
      return 0;
     }
    })))));
 }
}