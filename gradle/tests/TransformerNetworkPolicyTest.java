import dev.whiteout.power.TransformerNetworkPolicy;

public final class TransformerNetworkPolicyTest {
 private static void check(boolean ok, String msg) {
  if (!ok) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  check(TransformerNetworkPolicy.allAnomalies().size() == 10, "Expected 10 transformer anomalies");
  // Mode resolution
  check(TransformerNetworkPolicy.resolveMode(false, false, false) == TransformerNetworkPolicy.Mode.DEENERGIZED, "Unpowered must be DEENERGIZED");
  check(TransformerNetworkPolicy.resolveMode(true, false, false) == TransformerNetworkPolicy.Mode.ENERGIZED, "Powered must be ENERGIZED");
  check(TransformerNetworkPolicy.resolveMode(true, true, false) == TransformerNetworkPolicy.Mode.FAULTY, "Fault must override energized");
  check(TransformerNetworkPolicy.resolveMode(false, false, true) == TransformerNetworkPolicy.Mode.FAULTY, "Anomaly fault must set FAULTY");

  // Indicators
  check(TransformerNetworkPolicy.Mode.DEENERGIZED.luminance == 0, "Deenergized luminance must be 0");
  check(TransformerNetworkPolicy.Mode.ENERGIZED.luminance == 3, "Energized luminance must be 3");
  check(TransformerNetworkPolicy.Mode.FAULTY.luminance == 5, "Faulty luminance must be 5");

  // Spatial hum attenuation
  check(TransformerNetworkPolicy.humVolume(TransformerNetworkPolicy.Mode.DEENERGIZED, 0, false, 1f) == 0f, "No hum when off");
  float near = TransformerNetworkPolicy.humVolume(TransformerNetworkPolicy.Mode.ENERGIZED, 1, false, 1f);
  float far = TransformerNetworkPolicy.humVolume(TransformerNetworkPolicy.Mode.ENERGIZED, 12, false, 1f);
  float out = TransformerNetworkPolicy.humVolume(TransformerNetworkPolicy.Mode.ENERGIZED, 20, false, 1f);
  check(near > far && far > 0f && out == 0f, "Hum must attenuate with distance and reach 0 at MAX_HUM_DISTANCE");

  // Anomalies, pause, anti-repeat, persistence, reset
  TransformerNetworkPolicy.State s = new TransformerNetworkPolicy.State();
  check(s.tryTriggerAnomaly(3, true, 100).isEmpty(), "Pause must block anomaly");
  check(s.tryTriggerAnomaly(3, false, 100).isPresent(), "Cycle 3 anomaly should trigger");
  check(s.mode() == TransformerNetworkPolicy.Mode.FAULTY, "Mode must switch to FAULTY");
  check(s.tryTriggerAnomaly(3, false, 500).isEmpty(), "Anomaly must not repeat");

  TransformerNetworkPolicy.State restored = TransformerNetworkPolicy.State.deserialize(s.serialize());
  check(restored.triggeredAnomalies().contains("tr_03_sawmill_dip"), "Persistence lost anomaly id");
  check(restored.tryTriggerAnomaly(3, false, 900).isEmpty(), "Restored state must prevent repeat");

  // After anomaly duration expires, circuit returns to normal powered mode
  restored.update(true, false, false, 200);
  check(restored.mode() == TransformerNetworkPolicy.Mode.ENERGIZED, "After anomaly expiry, should return to ENERGIZED");

  restored.reset();
  check(restored.mode() == TransformerNetworkPolicy.Mode.DEENERGIZED, "Reset must restore DEENERGIZED");
  check(restored.triggeredAnomalies().isEmpty(), "Reset must clear triggered anomalies");

  System.out.println("PASS TransformerNetworkPolicyTest: modes, indicators, hum, anomalies, pause, persistence, reset");
 }
}
