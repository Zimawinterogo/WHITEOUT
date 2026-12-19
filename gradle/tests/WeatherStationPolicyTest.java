import dev.whiteout.power.WeatherStationPolicy;
import java.util.List;

public final class WeatherStationPolicyTest {
 private static void check(boolean ok, String msg) {
  if (!ok) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  List<WeatherStationPolicy.AnomalySpec> defaults = WeatherStationPolicy.defaultSpecs();
  check(defaults.size() == 10, "Expected 10 preliminary weather anomalies");
  check("PRELIMINARY".equals(WeatherStationPolicy.SCENARIO_STATUS), "Scenario must be marked PRELIMINARY");

  // Override editing without rewriting policy
  String custom = "# editable override\n4|ws_04_custom|SILENT_CALM|-2.0|12|1005|false|old_house_creak|custom test\n";
  List<WeatherStationPolicy.AnomalySpec> merged = WeatherStationPolicy.parseOverrides(custom);
  check(merged.size() == 10, "Merged override list must preserve 10 cycles");
  var c4 = WeatherStationPolicy.specForCycle(merged, 4);
  check(c4 != null && "ws_04_custom".equals(c4.id()) && c4.windPercent() == 12, "Override for cycle 4 not applied");

  WeatherStationPolicy.State s = new WeatherStationPolicy.State();
  check(s.tryTrigger(merged, 4, true).isEmpty(), "Pause must block weather anomaly");
  check(s.tryTrigger(merged, 4, false).isPresent(), "Cycle 4 anomaly should fire");
  check(s.tryTrigger(merged, 4, false).isEmpty(), "Weather anomaly must not repeat");

  WeatherStationPolicy.State loaded = WeatherStationPolicy.State.deserialize(s.serialize());
  check(loaded.triggered().contains("ws_04_custom"), "Loaded state lost triggered id");
  check(loaded.lastWindPercent() == 12, "Loaded wind mismatch");
  check(loaded.tryTrigger(merged, 4, false).isEmpty(), "Loaded state must keep anti-repeat");

  loaded.reset();
  check(loaded.triggered().isEmpty() && loaded.lastCycle() == 0, "Reset must clear weather state");
  System.out.println("PASS WeatherStationPolicyTest: 10 preliminary anomalies, overrides, pause, persistence, reset");
 }
}
