package dev.whiteout.power;

import java.util.*;

/**
 * Pure-Java Audio & Horror Director policy for Session 02.
 *
 * <p>Works alongside existing {@link AtmosphereSoundPolicy}, {@link ShelterPlaylist}, and
 * {@link MusicProbe} — does NOT create a competing music playback engine.
 *
 * <p>Enforces:
 * - soundtrack distribution using only the 7 existing real recordings (slots 1..7)
 * - per-cycle horror intensity curve (1..10)
 * - global cooldown, per-event cooldown, repeat suppression, and sound priorities
 * - strict suppression in lobby, safe rooms/shelters, finale/credits, and StoryPause
 */
public final class AudioHorrorDirectorPolicy {
 public enum Priority {
  LOW(1),
  MEDIUM(2),
  HIGH(3),
  CRITICAL(4);

  public final int rank;

  Priority(int rank) {
   this.rank = rank;
  }
 }

 public record AmbientHorrorEvent(
  String id,
  String soundId,
  Priority priority,
  float minIntensity,
  int minCycle,
  int eventCooldownTicks
 ) {}

 public record Context(
  int cycle,
  boolean paused,
  boolean inLobby,
  boolean inSafeRoom,
  boolean inFinale,
  long nowTick,
  int activePriorityRank
 ) {}

 public static final int GLOBAL_COOLDOWN_TICKS = 240; // 12 seconds at 20 TPS

 /** Real verified sound events already declared in assets/whiteout/sounds.json. */
 private static final List<AmbientHorrorEvent> RANDOM_EVENTS = List.of(
  new AmbientHorrorEvent("ah_house_creak", "old_house_creak", Priority.LOW, 0.15f, 1, 600),
  new AmbientHorrorEvent("ah_window_rattle", "old_window_rattle", Priority.LOW, 0.15f, 1, 600),
  new AmbientHorrorEvent("ah_ice_crack", "door_ice_crack", Priority.MEDIUM, 0.35f, 2, 800),
  new AmbientHorrorEvent("ah_radio_static", "radio_wind_static", Priority.MEDIUM, 0.40f, 3, 700),
  new AmbientHorrorEvent("ah_fuse_snap", "fuse_click", Priority.HIGH, 0.55f, 4, 900),
  new AmbientHorrorEvent("ah_door_slam", "old_door_slam", Priority.HIGH, 0.70f, 6, 1200),
  new AmbientHorrorEvent("ah_gen_fault", "generator_fail", Priority.CRITICAL, 0.85f, 8, 1400)
 );

 /**
  * Maps story cycles 1..10 to the 7 existing real compositions (slots 1..7 in MusicCatalog).
  * No new/unlicensed music files are required.
  */
 private static final int[] CYCLE_MUSIC_SLOT = {
  0, // unused index 0
  4, // C1: Nightmargin — Distant Water
  1, // C2: OMORI — Lost Library
  2, // C3: OMORI — Numbers
  6, // C4: Until Then OST — Broken Promises
  5, // C5: Nightmargin — Geothermal
  1, // C6: OMORI — Lost Library
  4, // C7: Nightmargin — Distant Water
  2, // C8: OMORI — Numbers
  3, // C9: Sea Power — Instrument of Surrender
  7  // C10: Kyle Patrick Naval — The World Hasn't Ended Yet
 };

 /** Per-cycle baseline horror intensity (0.0 .. 1.0). C8 is intentionally unpredictable (see effectiveIntensity). */
 private static final float[] CYCLE_INTENSITY = {
  0.0f, // unused index 0
  0.15f, // C1
  0.28f, // C2
  0.40f, // C3
  0.52f, // C4
  0.65f, // C5
  0.72f, // C6
  0.58f, // C7 (calm before chase)
  0.68f, // C8 (unpredictable baseline — swings between quiet dread and sharp bursts)
  0.85f, // C9
  0.70f  // C10
 };

 private AudioHorrorDirectorPolicy() {}

 public static List<AmbientHorrorEvent> allEvents() {
  return RANDOM_EVENTS;
 }

 public static int musicSlotForCycle(int cycle) {
  if (cycle < 1 || cycle > 10) return 0;
  return CYCLE_MUSIC_SLOT[cycle];
 }

 public static float horrorIntensityForCycle(int cycle) {
  if (cycle < 1 || cycle > 10) return 0.0f;
  return CYCLE_INTENSITY[cycle];
 }

 /**
  * Returns runtime horror intensity for {@code cycle} at {@code nowTick}.
  * Cycle 8 is deliberately unpredictable: swings between quiet windows and sharp bursts
  * instead of staying pinned at maximum intensity.
  */
 public static float effectiveIntensity(int cycle, long nowTick) {
  float base = horrorIntensityForCycle(cycle);
  if (cycle != 8) return base;
  long window = Math.floorDiv(Math.max(0L, nowTick), 160L); // 8-second windows
  long h = (window * 0x9E3779B97F4A7C15L);
  h ^= (h >>> 30);
  h *= 0xBF58476D1CE4E5B9L;
  h ^= (h >>> 27);
  float jitter = ((h >>> 40) & 0xFFFF) / 65535.0f; // 0..1
  // Range ~0.35 (unexpected hush) .. ~0.95 (sharp burst), average below C9 steady peak.
  return Math.max(0.35f, Math.min(0.95f, 0.35f + jitter * 0.60f));
 }

 public static boolean isScarySuppressed(Context ctx) {
  return ctx == null || ctx.paused() || ctx.inLobby() || ctx.inSafeRoom() || ctx.inFinale()
   || ctx.cycle() < 1 || ctx.cycle() > 10;
 }

 public static final class State {
  private long lastGlobalTick = -1L;
  private String lastEventId = "";
  private final Map<String, Long> lastEventTick = new HashMap<>();

  public long lastGlobalTick() { return lastGlobalTick; }
  public String lastEventId() { return lastEventId; }

  public Optional<AmbientHorrorEvent> selectEvent(Context ctx, double roll01) {
   if (isScarySuppressed(ctx)) return Optional.empty();
   if (!AtmosphereSoundPolicy.canTriggerEventSound(lastGlobalTick, ctx.nowTick(), GLOBAL_COOLDOWN_TICKS)) {
    return Optional.empty();
   }
   float intensity = effectiveIntensity(ctx.cycle(), ctx.nowTick());
   List<AmbientHorrorEvent> eligible = new ArrayList<>();
   for (AmbientHorrorEvent e : RANDOM_EVENTS) {
    if (ctx.cycle() < e.minCycle()) continue;
    if (intensity < e.minIntensity()) continue;
    if (e.priority().rank < ctx.activePriorityRank()) continue;
    if (e.id().equals(lastEventId)) continue; // suppress back-to-back repeat
    Long prev = lastEventTick.get(e.id());
    if (prev != null && !AtmosphereSoundPolicy.canTriggerEventSound(prev, ctx.nowTick(), e.eventCooldownTicks())) {
     continue;
    }
    eligible.add(e);
   }
   if (eligible.isEmpty()) return Optional.empty();
   double clamped = Double.isFinite(roll01) ? Math.max(0.0, Math.min(0.999999, roll01)) : 0.0;
   AmbientHorrorEvent chosen = eligible.get((int) (clamped * eligible.size()));
   lastGlobalTick = Math.max(0L, ctx.nowTick());
   lastEventId = chosen.id();
   lastEventTick.put(chosen.id(), lastGlobalTick);
   return Optional.of(chosen);
  }

  public void reset() {
   lastGlobalTick = -1L;
   lastEventId = "";
   lastEventTick.clear();
  }
 }
}
