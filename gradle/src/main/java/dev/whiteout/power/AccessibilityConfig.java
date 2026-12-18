package dev.whiteout.power;

/**
 * Persistent client accessibility settings aligned with Frosted UI V2 palette.
 * Does not affect story progression, triggers, or server state.
 */
public final class AccessibilityConfig {
 public static final int PANEL_BG = 0xcd101b21;
 public static final int PANEL_BORDER_TOP = 0x998ea4a6;
 public static final int PANEL_BORDER_BOTTOM = 0x448ea4a6;
 public static final int TEXT_PRIMARY = 0xffeef4f6;
 public static final int TEXT_SECONDARY = 0xff9cb6bc;

 public int cameraShakePercent = 100;        // 0..100
 public int visualStaticPercent = 100;       // 0..100
 public int dialogueTextScalePercent = 100;  // 80..150
 public int dialogueTextSpeedPercent = 100;  // 50..200
 public int atmosphereVolumePercent = 100;   // 0..100
 public boolean uiDecorativeParticles = true;

 public void normalize(){
  cameraShakePercent = clamp(cameraShakePercent, 0, 100);
  visualStaticPercent = clamp(visualStaticPercent, 0, 100);
  dialogueTextScalePercent = clamp(dialogueTextScalePercent, 80, 150);
  dialogueTextSpeedPercent = clamp(dialogueTextSpeedPercent, 50, 200);
  atmosphereVolumePercent = clamp(atmosphereVolumePercent, 0, 100);
 }

 public float cameraShakeFactor(){ return clamp(cameraShakePercent, 0, 100) / 100.0f; }
 public float visualStaticFactor(){ return clamp(visualStaticPercent, 0, 100) / 100.0f; }
 public float dialogueTextScaleFactor(){ return clamp(dialogueTextScalePercent, 80, 150) / 100.0f; }
 public float dialogueTextSpeedFactor(){ return clamp(dialogueTextSpeedPercent, 50, 200) / 100.0f; }
 public float atmosphereVolumeFactor(){ return clamp(atmosphereVolumePercent, 0, 100) / 100.0f; }

 private static int clamp(int v, int min, int max){ return Math.max(min, Math.min(max, v)); }

 /** Compact key=value serialization (zero external dependency, safe across launches). */
 public String serialize(){
  normalize();
  return "cameraShakePercent=" + cameraShakePercent + "\n"
   + "visualStaticPercent=" + visualStaticPercent + "\n"
   + "dialogueTextScalePercent=" + dialogueTextScalePercent + "\n"
   + "dialogueTextSpeedPercent=" + dialogueTextSpeedPercent + "\n"
   + "atmosphereVolumePercent=" + atmosphereVolumePercent + "\n"
   + "uiDecorativeParticles=" + uiDecorativeParticles + "\n";
 }

 public static AccessibilityConfig deserialize(String raw){
  AccessibilityConfig cfg = new AccessibilityConfig();
  if(raw == null || raw.isBlank()) return cfg;
  for(String line : raw.split("\\R")){
   int eq = line.indexOf('=');
   if(eq <= 0) continue;
   String k = line.substring(0, eq).trim();
   String v = line.substring(eq + 1).trim();
   try {
    switch(k){
     case "cameraShakePercent" -> cfg.cameraShakePercent = Integer.parseInt(v);
     case "visualStaticPercent" -> cfg.visualStaticPercent = Integer.parseInt(v);
     case "dialogueTextScalePercent" -> cfg.dialogueTextScalePercent = Integer.parseInt(v);
     case "dialogueTextSpeedPercent" -> cfg.dialogueTextSpeedPercent = Integer.parseInt(v);
     case "atmosphereVolumePercent" -> cfg.atmosphereVolumePercent = Integer.parseInt(v);
     case "uiDecorativeParticles" -> cfg.uiDecorativeParticles = Boolean.parseBoolean(v);
    }
   } catch (NumberFormatException ignored) {}
  }
  cfg.normalize();
  return cfg;
 }
}