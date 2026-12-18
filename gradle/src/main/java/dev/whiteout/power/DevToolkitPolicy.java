package dev.whiteout.power;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Pure-Java policy, confirmation state, structured logger, and read-only validator
 * for the WHITEOUT Developer Toolkit. Zero Minecraft dependencies for offline testing.
 */
public final class DevToolkitPolicy {
 public static final int MIN_CYCLE = 1, MAX_CYCLE = 10;
 public static final int MAX_LOG_ENTRIES = 256;
 public static final long RESET_TTL_MILLIS = 30_000L;

 public enum Category {
  CYCLE_CHANGE,
  TRIGGER_FIRED,
  FLAG_CHANGED,
  OBJECTIVE_DONE,
  TRANSITION_BLOCKED,
  SYNC_ERROR,
  STORY_RESET,
  RESOURCE_ERROR,
  COMMAND
 }

 public record LogEntry(long timestampMs, Category category, String message) {
  public String format() {
   return "[" + Instant.ofEpochMilli(timestampMs) + "] [" + category.name() + "] " + message;
  }
 }

 public record StoryEventDef(
  String id,
  int minCycle,
  int maxCycle,
  double x, double y, double z,
  String dimension,
  String description,
  List<String> dependencies,
  List<String> delayedCoords
 ) {}

 public record ValidationIssue(String severity, String eventId, String coords, String message) {
  public String format() {
   return "[" + severity + "] " + eventId + " @ " + coords + " — " + message;
  }
 }

 private static final Pattern SECRET_PATTERN = Pattern.compile(
  "(?i)(token|password|secret|auth|bearer|session|uuid|ip|cookie)[=:\\s]+[^\\s,;]+"
 );
 private static final Pattern DIM_PATTERN = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");

 private static volatile boolean devModeEnabled = Boolean.getBoolean("whiteout.dev");
 private static volatile String lastTrigger = "none";
 private static volatile String lastBlockReason = "none";
 private static volatile String currentMode = "solo";
 private static final Deque<LogEntry> LOG = new ArrayDeque<>();
 private static final Map<UUID, PendingReset> PENDING_RESETS = new ConcurrentHashMap<>();

 private record PendingReset(String code, long expiresAtMs) {}

 private DevToolkitPolicy() {}

 public static boolean isDevModeEnabled() { return devModeEnabled; }
 public static void setDevModeEnabled(boolean enabled) {
  devModeEnabled = enabled;
  log(Category.COMMAND, "devMode=" + enabled);
 }

 public static boolean allowed(boolean enabled, int permissionLevel) {
  return enabled && permissionLevel >= 2;
 }

 public static boolean allowed(int permissionLevel) {
  return allowed(devModeEnabled, permissionLevel);
 }

 public static int parseCycle(String raw) {
  if (raw == null) throw new IllegalArgumentException("Cycle is required (1-10)");
  int v;
  try { v = Integer.parseInt(raw.trim()); }
  catch (NumberFormatException e) { throw new IllegalArgumentException("Invalid cycle: " + raw); }
  if (v < MIN_CYCLE || v > MAX_CYCLE) throw new IllegalArgumentException("Cycle out of range (1-10): " + v);
  return v;
 }

 public static String parseMode(String raw) {
  if (raw == null) throw new IllegalArgumentException("Mode is required (solo|duo)");
  String m = raw.trim().toLowerCase(Locale.ROOT);
  if (!m.equals("solo") && !m.equals("duo")) throw new IllegalArgumentException("Invalid mode (expected solo|duo): " + raw);
  return m;
 }

 public static String currentMode() { return currentMode; }
 public static void setCurrentMode(String mode) {
  currentMode = parseMode(mode);
  log(Category.CYCLE_CHANGE, "mode=" + currentMode);
 }

 public static String lastTrigger() { return lastTrigger; }
 public static void recordTrigger(String id) {
  lastTrigger = sanitize(id);
  log(Category.TRIGGER_FIRED, "trigger=" + lastTrigger);
 }

 public static String lastBlockReason() { return lastBlockReason; }
 public static void recordBlockReason(String reason) {
  lastBlockReason = sanitize(reason);
  log(Category.TRANSITION_BLOCKED, "blocked=" + lastBlockReason);
 }

 public static String sanitize(String raw) {
  if (raw == null) return "";
  String scrubbed = SECRET_PATTERN.matcher(raw).replaceAll("$1=[REDACTED]");
  return scrubbed.length() > 300 ? scrubbed.substring(0, 300) : scrubbed;
 }

 public static synchronized void log(Category category, String message) {
  logAt(System.currentTimeMillis(), category, message);
 }

 static synchronized void logAt(long nowMs, Category category, String message) {
  if (LOG.size() >= MAX_LOG_ENTRIES) LOG.pollFirst();
  LOG.addLast(new LogEntry(nowMs, category, sanitize(message)));
 }

 public static synchronized List<LogEntry> snapshotLog() {
  return List.copyOf(LOG);
 }

 public static synchronized void clearLog() {
  LOG.clear();
  lastTrigger = "none";
  lastBlockReason = "none";
 }

 public static String requestReset(UUID actor, long nowMs) {
  if (actor == null) throw new IllegalArgumentException("Actor UUID required");
  String code = Integer.toHexString((int)((nowMs ^ actor.getLeastSignificantBits()) & 0xFFFFF)).toUpperCase(Locale.ROOT);
  if (code.length() < 4) code = "0000".substring(code.length()) + code;
  PENDING_RESETS.put(actor, new PendingReset(code, nowMs + RESET_TTL_MILLIS));
  return code;
 }

 public static boolean confirmReset(UUID actor, String code, long nowMs) {
  if (actor == null || code == null) return false;
  PendingReset p = PENDING_RESETS.get(actor);
  if (p == null) return false;
  if (nowMs > p.expiresAtMs) {
   PENDING_RESETS.remove(actor);
   return false;
  }
  if (!p.code.equalsIgnoreCase(code.trim())) return false;
  PENDING_RESETS.remove(actor);
  logAt(nowMs, Category.STORY_RESET, "confirmed reset by authorized actor");
  return true;
 }

 public static String exportReport(int cycle, String activeObjective, Collection<ValidationIssue> issues) {
  StringBuilder sb = new StringBuilder();
  sb.append("WHITEOUT DEVELOPER DIAGNOSTIC REPORT\n");
  sb.append("Generated: ").append(Instant.now()).append('\n');
  sb.append("DevMode: ").append(devModeEnabled).append('\n');
  sb.append("Cycle: ").append(cycle).append('\n');
  sb.append("Mode: ").append(currentMode).append('\n');
  sb.append("ActiveObjective: ").append(sanitize(activeObjective)).append('\n');
  sb.append("LastTrigger: ").append(lastTrigger).append('\n');
  sb.append("LastBlockReason: ").append(lastBlockReason).append('\n');
  sb.append("\n--- EVENTS LOG (").append(snapshotLog().size()).append(") ---\n");
  for (LogEntry e : snapshotLog()) sb.append(e.format()).append('\n');
  sb.append("\n--- VALIDATION ISSUES (").append(issues == null ? 0 : issues.size()).append(") ---\n");
  if (issues != null) {
   for (ValidationIssue i : issues) sb.append(i.format()).append('\n');
  }
  return sb.toString();
 }

 /** Read-only structural validator for story event definitions. */
 public static List<ValidationIssue> validateEvents(List<StoryEventDef> defs) {
  List<ValidationIssue> issues = new ArrayList<>();
  Set<String> seen = new HashSet<>();
  Set<String> allIds = new HashSet<>();
  if (defs == null || defs.isEmpty()) {
   issues.add(new ValidationIssue("WARN", "<catalog>", "n/a", "Event catalog is empty"));
   return issues;
  }
  for (StoryEventDef d : defs) {
   if (d.id() != null) allIds.add(d.id());
  }
  for (StoryEventDef d : defs) {
   String coords = String.format(Locale.ROOT, "%.2f, %.2f, %.2f", d.x(), d.y(), d.z());
   if (d.id() == null || d.id().isBlank()) {
    issues.add(new ValidationIssue("ERROR", "<empty>", coords, "Event ID is empty"));
    continue;
   }
   if (!seen.add(d.id())) {
    issues.add(new ValidationIssue("ERROR", d.id(), coords, "Duplicate event ID"));
   }
   if (d.minCycle() < MIN_CYCLE || d.maxCycle() > MAX_CYCLE || d.minCycle() > d.maxCycle()) {
    issues.add(new ValidationIssue("ERROR", d.id(), coords, "Invalid cycle range: " + d.minCycle() + ".." + d.maxCycle()));
   }
   if (!Double.isFinite(d.x()) || !Double.isFinite(d.y()) || !Double.isFinite(d.z())
    || Math.abs(d.x()) > 30_000_000 || Math.abs(d.z()) > 30_000_000 || d.y() < -64 || d.y() > 320) {
    issues.add(new ValidationIssue("ERROR", d.id(), coords, "Coordinates out of safe overworld bounds"));
   }
   if (d.dimension() == null || !DIM_PATTERN.matcher(d.dimension()).matches()) {
    issues.add(new ValidationIssue("ERROR", d.id(), coords, "Invalid dimension ID: " + d.dimension()));
   }
   if (d.dependencies() != null) {
    for (String dep : d.dependencies()) {
     if (!allIds.contains(dep)) {
      issues.add(new ValidationIssue("WARN", d.id(), coords, "Missing dependency reference: " + dep));
     }
    }
   }
  }
  return issues;
 }

 /** Base story event catalog mirroring MomentView coordinates (with plot offset formula). */
 public static List<StoryEventDef> defaultCatalog() {
  return List.of(
   new StoryEventDef("rod", 1, 1, 8409.5, 72.05, 8382.5, "minecraft:overworld", "Fishing rod on pier", List.of(), List.of()),
   new StoryEventDef("exchange_box", 2, 10, 8304.5, 73.38, 8310.83, "minecraft:overworld", "Exchange crate across cycles 2-10", List.of(), List.of()),
   new StoryEventDef("supper_cups", 2, 2, 8316.17, 73.08, 8306.12, "minecraft:overworld", "Two enamel mugs and lantern", List.of(), List.of("8316.6, 73.68, 8306.7")),
   new StoryEventDef("field_log", 3, 3, 8387.4, 73.28, 8420.96, "minecraft:overworld", "Field journal", List.of(), List.of()),
   new StoryEventDef("worker_coat", 3, 3, 8356.5, 73.38, 8432.5, "minecraft:overworld", "Forestry jacket", List.of(), List.of("8355.6, 72.47, 8435.5")),
   new StoryEventDef("chessboard", 4, 10, 8408.5, 73.02, 8382.7, "minecraft:overworld", "Chess game progressing across cycles", List.of(), List.of()),
   new StoryEventDef("camp", 4, 4, 8331.5, 71.34, 8270.5, "minecraft:overworld", "Campfire, bed and bread", List.of(), List.of("8330.4, 71.34, 8270.5", "8330.9, 71.36, 8271.1")),
   new StoryEventDef("phone", 5, 5, 8719.5, 74.0, 8774.5, "minecraft:overworld", "Old wired desk phone (fixed world coords)", List.of(), List.of("8333.5, 74.26, 8395.6")),
   new StoryEventDef("hard_hat", 5, 5, 8333.5, 74.26, 8395.6, "minecraft:overworld", "Hard hat when power && !hung", List.of("phone"), List.of()),
   new StoryEventDef("signal_hook", 6, 6, 8328.5, 74.26, 8395.5, "minecraft:overworld", "Signal hook key and lanterns", List.of(), List.of("8327.15, 74.36, 8392.5", "8327.15, 74.36, 8393.5", "8327.15, 74.36, 8394.5")),
   new StoryEventDef("boot_pair_a", 6, 6, 8287.5, 74.16, 8345.97, "minecraft:overworld", "First pair of boots", List.of(), List.of()),
   new StoryEventDef("boot_pair_b", 6, 6, 8292.93, 73.36, 8343.5, "minecraft:overworld", "Second pair of boots", List.of(), List.of()),
   new StoryEventDef("cup_or_book_a", 7, 7, 8305.5, 72.92, 8304.5, "minecraft:overworld", "Cycle 7 cup/book swap slot A", List.of(), List.of("8306.5, 72.92, 8302.5")),
   new StoryEventDef("glass_shard", 8, 8, 8329.16, 74.18, 8388.9, "minecraft:overworld", "Glass shard anomaly", List.of(), List.of()),
   new StoryEventDef("hearth_lantern", 9, 9, 8290.5, 75.45, 8339.7, "minecraft:overworld", "Hearth lantern and bowl", List.of(), List.of("8293.5, 74.25, 8345.5")),
   new StoryEventDef("still_candle", 10, 10, 8331.5, 71.45, 8270.5, "minecraft:overworld", "Cycle 10 thaw/candle finale", List.of(), List.of())
  );
 }

 public static double[] worldCoords(StoryEventDef def, int cycle) {
  if ("phone".equals(def.id())) return new double[]{def.x(), def.y(), def.z()};
  int c = Math.max(MIN_CYCLE, Math.min(MAX_CYCLE, cycle));
  return new double[]{def.x() + ((c - 1) % 3) * 384.0, def.y(), def.z() + ((c - 1) / 3) * 384.0};
 }
}