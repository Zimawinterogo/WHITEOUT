import dev.whiteout.power.AccessibilityConfig;

public final class AccessibilityConfigTest {
 private static void check(boolean ok, String msg){ if(!ok) throw new AssertionError(msg); }
 public static void main(String[] args){
  var def = new AccessibilityConfig();
  check(def.cameraShakePercent == 100 && def.uiDecorativeParticles, "defaults");
  def.cameraShakePercent = -10;
  def.visualStaticPercent = 250;
  def.dialogueTextScalePercent = 40;
  def.dialogueTextSpeedPercent = 500;
  def.atmosphereVolumePercent = -5;
  def.uiDecorativeParticles = false;
  def.normalize();
  check(def.cameraShakePercent == 0 && def.visualStaticPercent == 100, "shake/static clamped");
  check(def.dialogueTextScalePercent == 80 && def.dialogueTextSpeedPercent == 200, "scale/speed clamped");
  check(def.atmosphereVolumePercent == 0 && !def.uiDecorativeParticles, "volume clamped & particles false");
  var restored = AccessibilityConfig.deserialize(def.serialize());
  check(restored.cameraShakePercent == 0 && restored.visualStaticPercent == 100, "roundtrip shake/static");
  check(restored.dialogueTextScalePercent == 80 && restored.dialogueTextSpeedPercent == 200, "roundtrip scale/speed");
  check(restored.atmosphereVolumePercent == 0 && !restored.uiDecorativeParticles, "roundtrip volume/particles");
  var bad = AccessibilityConfig.deserialize("cameraShakePercent=abc\nuiDecorativeParticles=true\n");
  check(bad.cameraShakePercent == 100 && bad.uiDecorativeParticles, "malformed value falls back safely");
  System.out.println("PASS AccessibilityConfigTest: defaults, clamping, serialization roundtrip, malformed input");
 }
}