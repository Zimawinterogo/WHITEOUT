import dev.whiteout.power.AudioHorrorDirectorPolicy;

public final class AudioHorrorDirectorPolicyTest {
 private static void check(boolean ok, String msg) {
  if (!ok) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  // All 10 cycles map strictly to existing 7 compositions (1..7)
  for (int c = 1; c <= 10; c++) {
   int slot = AudioHorrorDirectorPolicy.musicSlotForCycle(c);
   check(slot >= 1 && slot <= 7, "Music slot out of range for cycle " + c + ": " + slot);
   float intensity = AudioHorrorDirectorPolicy.horrorIntensityForCycle(c);
   check(intensity > 0f && intensity <= 1f, "Intensity out of range for cycle " + c);
  }
  check(AudioHorrorDirectorPolicy.horrorIntensityForCycle(8) < AudioHorrorDirectorPolicy.horrorIntensityForCycle(9),
   "Cycle 8 baseline should not be forced above C9");
  check(AudioHorrorDirectorPolicy.horrorIntensityForCycle(7) < AudioHorrorDirectorPolicy.horrorIntensityForCycle(6),
   "Cycle 7 should ease before C8");
  // C8 must be unpredictable across time windows (not pinned at constant max)
  float minC8 = 1f, maxC8 = 0f;
  for (int w = 0; w < 24; w++) {
   float v = AudioHorrorDirectorPolicy.effectiveIntensity(8, w * 160L);
   check(v >= 0.35f && v <= 0.95f, "C8 intensity out of bounds: " + v);
   if (v < minC8) minC8 = v;
   if (v > maxC8) maxC8 = v;
  }
  check((maxC8 - minC8) >= 0.25f, "Cycle 8 intensity must vary unpredictably across windows");

  AudioHorrorDirectorPolicy.State s = new AudioHorrorDirectorPolicy.State();
  // Safe-zone & state suppression
  check(s.selectEvent(new AudioHorrorDirectorPolicy.Context(8, true, false, false, false, 1000, 0), 0.5).isEmpty(), "Paused must suppress");
  check(s.selectEvent(new AudioHorrorDirectorPolicy.Context(8, false, true, false, false, 1000, 0), 0.5).isEmpty(), "Lobby must suppress");
  check(s.selectEvent(new AudioHorrorDirectorPolicy.Context(8, false, false, true, false, 1000, 0), 0.5).isEmpty(), "Safe room must suppress");
  check(s.selectEvent(new AudioHorrorDirectorPolicy.Context(8, false, false, false, true, 1000, 0), 0.5).isEmpty(), "Finale must suppress");

  // Trigger in cycle 1
  var first = s.selectEvent(new AudioHorrorDirectorPolicy.Context(1, false, false, false, false, 1000, 0), 0.0);
  check(first.isPresent(), "Cycle 1 atmospheric event should trigger");
  // Global cooldown blocks immediate second trigger
  check(s.selectEvent(new AudioHorrorDirectorPolicy.Context(1, false, false, false, false, 1050, 0), 0.9).isEmpty(), "Global cooldown must block");
  // Repeat suppression: second trigger after global cooldown must differ
  var second = s.selectEvent(new AudioHorrorDirectorPolicy.Context(1, false, false, false, false, 1400, 0), 0.0);
  check(second.isPresent() && !second.get().id().equals(first.get().id()), "Back-to-back repeat must be suppressed");

  // Priority filtering
  check(s.selectEvent(new AudioHorrorDirectorPolicy.Context(2, false, false, false, false, 2000, 4), 0.5).isEmpty(),
   "Active CRITICAL priority must suppress lower-priority random events");

  s.reset();
  check(s.lastGlobalTick() == -1L && s.lastEventId().isEmpty(), "Reset must clear director history");
  System.out.println("PASS AudioHorrorDirectorPolicyTest: 7-track map, intensity curve, safe-zone suppression, cooldowns, priorities, reset");
 }
}
