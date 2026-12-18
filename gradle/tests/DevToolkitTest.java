import dev.whiteout.power.DevToolkitPolicy;
import java.util.*;

public final class DevToolkitTest {
 private static void check(boolean cond, String msg) {
  if (!cond) throw new AssertionError("FAIL: " + msg);
 }
 public static void main(String[] args) {
  DevToolkitPolicy.clearLog();
  // Permissions: disabled by default, requires op >= 2
  DevToolkitPolicy.setDevModeEnabled(false);
  check(!DevToolkitPolicy.allowed(0), "non-op denied when disabled");
  check(!DevToolkitPolicy.allowed(2), "op denied when dev mode disabled");
  DevToolkitPolicy.setDevModeEnabled(true);
  check(!DevToolkitPolicy.allowed(1), "level 1 denied when enabled");
  check(DevToolkitPolicy.allowed(2), "op level 2 allowed when enabled");

  // Cycle parsing
  for (int i = 1; i <= 10; i++) check(DevToolkitPolicy.parseCycle(String.valueOf(i)) == i, "cycle " + i);
  for (String bad : new String[]{"0", "11", "-1", "abc", "", null}) {
   boolean threw = false;
   try { DevToolkitPolicy.parseCycle(bad); } catch (IllegalArgumentException e) { threw = true; }
   check(threw, "bad cycle rejected: " + bad);
  }

  // Mode parsing
  check("solo".equals(DevToolkitPolicy.parseMode("SOLO")), "solo normalized");
  check("duo".equals(DevToolkitPolicy.parseMode(" duo ")), "duo trimmed");
  boolean badMode = false;
  try { DevToolkitPolicy.parseMode("trio"); } catch (IllegalArgumentException e) { badMode = true; }
  check(badMode, "invalid mode rejected");

  // Safe reset confirmation flow
  UUID actor = UUID.randomUUID();
  long t0 = 1_000_000L;
  String code = DevToolkitPolicy.requestReset(actor, t0);
  check(!DevToolkitPolicy.confirmReset(actor, "WRONG", t0 + 100), "wrong code rejected");
  check(!DevToolkitPolicy.confirmReset(actor, code, t0 + DevToolkitPolicy.RESET_TTL_MILLIS + 1), "expired code rejected");
  String code2 = DevToolkitPolicy.requestReset(actor, t0);
  check(DevToolkitPolicy.confirmReset(actor, code2, t0 + 100), "valid code accepted");
  check(!DevToolkitPolicy.confirmReset(actor, code2, t0 + 200), "code is single-use");

  // Privacy scrubbing & ring buffer report
  DevToolkitPolicy.log(DevToolkitPolicy.Category.FLAG_CHANGED, "token=superSecret123 auth=abc");
  String report = DevToolkitPolicy.exportReport(3, "obj", List.of());
  check(!report.contains("superSecret123"), "secret token scrubbed");
  check(report.contains("[REDACTED]"), "redacted placeholder present");

  // Validator: default catalog clean, bad entries caught
  var defaultIssues = DevToolkitPolicy.validateEvents(DevToolkitPolicy.defaultCatalog());
  check(defaultIssues.isEmpty(), "default catalog valid, got: " + defaultIssues);
  var bad = List.of(
   new DevToolkitPolicy.StoryEventDef("dup", 1, 2, 0, 70, 0, "minecraft:overworld", "a", List.of("missing_dep"), List.of()),
   new DevToolkitPolicy.StoryEventDef("dup", 5, 2, 0, 999, 0, "BAD DIM", "b", List.of(), List.of())
  );
  var badIssues = DevToolkitPolicy.validateEvents(bad);
  check(badIssues.size() >= 4, "validator catches dup, range, y-bounds, dim, missing dep");

  // Phone stays fixed across cycles; others shift by plot offset
  var phone = DevToolkitPolicy.defaultCatalog().stream().filter(e -> e.id().equals("phone")).findFirst().orElseThrow();
  double[] pc = DevToolkitPolicy.worldCoords(phone, 5);
  check(pc[0] == 8719.5 && pc[2] == 8774.5, "phone fixed world coords");

  DevToolkitPolicy.setDevModeEnabled(false);
  System.out.println("PASS DevToolkitTest: permissions, parsing, reset TTL, scrubbing, validator, coords");
 }
}