package dev.whiteout.power;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.whiteout.client.DialogueScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.text.*;
import net.minecraft.util.Identifier;
import java.util.List;

/**
 * [EXPERIMENTAL] Frosted Glass / Иней dialogue panel.
 * Original nine-slice frosted glass & rime textures with iced portrait frame.
 */
public final class DialoguePanel {
 private static final Identifier PANEL_TEX = PowerDevices.id("textures/gui/dialogue/frosted_panel.png");
 private static final Identifier PORTRAIT_FRAME_TEX = PowerDevices.id("textures/gui/dialogue/frosted_portrait_frame.png");
 private static final Identifier NAMEPLATE_TEX = PowerDevices.id("textures/gui/dialogue/frosted_nameplate.png");
 private static final Identifier PARTICLE_TEX = PowerDevices.id("textures/gui/dialogue/frost_particle.png");

 private static final int PANEL_TEX_W = 192;
 private static final int PANEL_TEX_H = 96;
 private static final int SLICE = 24;

 private DialoguePanel(){}
 private static long started, changed, last;
 private static String previous = "";
 static void reset(){ started = changed = last = 0; previous = ""; }

 private static float panelScale(){
  var window = MinecraftClient.getInstance().getWindow();
  float fit = Math.min(window.getScaledWidth() / 800f, window.getScaledHeight() / 360f);
  float floor = window.getScaleFactor() < 1.5 ? 0.90f : 0.68f;
  return Math.clamp(fit, floor, 1f);
 }

 public static int width(int available){
  return Math.min(340, (int)(available / panelScale()));
 }

 public static List<OrderedText> wrap(MutableText text, int w){
  return MinecraftClient.getInstance().textRenderer.wrapLines(
   text.styled(s -> s.withFont(PowerDevices.id("dialogue"))),
   Math.min(196, (int)((w - 118) / 1.12f))
  );
 }

 public static int height(List<?> rows){
  return (int)Math.ceil(panelScale() * Math.max(72, rows.size() * 14 + 22));
 }

 private static void rect(DrawContext c, int x, int y, int w, int h, int color){
  c.fill(x, y, x + w, y + h, color);
 }

 /** Draws a texture using nine-slice scaling so the frosted rime border never stretches. */
 private static void drawNineSlice(DrawContext c, Identifier tex, int x, int y, int w, int h, int texW, int texH, int s){
  int ds = Math.min(s, Math.min(w / 2, h / 2));
  int midW = w - ds * 2;
  int midH = h - ds * 2;
  int srcMidW = texW - s * 2;
  int srcMidH = texH - s * 2;

  // Corners
  c.drawTexture(tex, x, y, ds, ds, 0, 0, s, s, texW, texH);
  c.drawTexture(tex, x + w - ds, y, ds, ds, texW - s, 0, s, s, texW, texH);
  c.drawTexture(tex, x, y + h - ds, ds, ds, 0, texH - s, s, s, texW, texH);
  c.drawTexture(tex, x + w - ds, y + h - ds, ds, ds, texW - s, texH - s, s, s, texW, texH);

  // Edges
  if (midW > 0) {
   c.drawTexture(tex, x + ds, y, midW, ds, s, 0, srcMidW, s, texW, texH);
   c.drawTexture(tex, x + ds, y + h - ds, midW, ds, s, texH - s, srcMidW, s, texW, texH);
  }
  if (midH > 0) {
   c.drawTexture(tex, x, y + ds, ds, midH, 0, s, s, srcMidH, texW, texH);
   c.drawTexture(tex, x + w - ds, y + ds, ds, midH, texW - s, s, s, srcMidH, texW, texH);
  }

  // Center fill
  if (midW > 0 && midH > 0) {
   c.drawTexture(tex, x + ds, y + ds, midW, midH, s, s, srcMidW, srcMidH, texW, texH);
  }
 }

 /** Subtle ambient ice particles drifting slowly along the outer edges. */
 private static void drawFrostParticles(DrawContext c, int x, int y, int w, int h, long now, float baseAlpha){
  float t = (now % 12000L) / 1000f;
  for (int i = 0; i < 6; i++) {
   float phase = (t * (0.22f + i * 0.04f) + i * 0.37f) % 1f;
   float px = x + ((i * 53 + (int)(Math.sin(t * 0.6 + i) * 6)) % Math.max(1, w));
   float py = (i % 2 == 0) ? y - 3 - phase * 5 : y + h - 2 + phase * 4;
   float pa = (float)Math.sin(phase * Math.PI) * 0.42f * baseAlpha;
   if (pa < 0.03f) continue;
   c.setShaderColor(0.86f, 0.93f, 0.98f, pa);
   int sz = (i % 3 == 0) ? 4 : 3;
   c.drawTexture(PARTICLE_TEX, (int)px, (int)py, sz, sz, 0, 0, 8, 8, 8, 8);
  }
  c.setShaderColor(1f, 1f, 1f, baseAlpha);
 }

 public static void draw(DialogueScreen screen, DrawContext c, Entity direct, String name, String avatar,
                         List<OrderedText> lines, int w, int center, int y, int distance){
  name = name == null ? "" : name;
  avatar = avatar == null ? "" : avatar;
  long now = System.nanoTime() / 1_000_000L;
  boolean newest = distance == 1;
  if (newest) {
   String key = name + "\n" + avatar;
   if (last == 0 || now - last > 450) { started = now; changed = 0; }
   else if (!key.equals(previous)) changed = now;
   last = now;
   previous = key;
  }

  // Smooth fade-in over 200 ms
  float a = newest ? Math.min(1f, (now - started) / 200f) : 1f;
  a = a * a * (3 - 2 * a);
  if (a < 0.01f) return;

  // Very subtle frost breath modulation (non-distracting)
  float frostBreath = 0.94f + 0.06f * (float)Math.sin(now / 1400.0);

  float zoom = panelScale();
  int h = Math.max(72, lines.size() * 14 + 22);
  int occupied = height(lines);
  if (StoryDialogueHud.isDisplay(screen)) {
   int bottomGap = Math.max(82, Math.round(c.getScaledWindowHeight() * 0.19f));
   y = Math.max(1, c.getScaledWindowHeight() - occupied - bottomGap);
  }

  int rule = Math.max(Math.round(24 * zoom), Math.round(c.getScaledWindowWidth() * 0.055f));
  int cy = y + occupied / 2;
  int cx = rule + Math.round((w - 78) * zoom);
  int x = cx - w + 58;
  y = cy - h / 2;

  var font = MinecraftClient.getInstance().textRenderer;
  var m = c.getMatrices();
  m.push();
  try {
   RenderSystem.enableBlend();
   RenderSystem.defaultBlendFunc();
   c.draw();
   c.setShaderColor(1f, 1f, 1f, a);
   if (a < 1f) {
    m.translate(0, (1f - a) * 4f, 0);
   }
   m.translate(cx, cy, 0);
   m.scale(zoom, zoom, 1f);
   m.translate(-cx, -cy, 0);

   // Main frosted glass panel (nine-slice, unstretched rime border)
   int panelX = x + 6;
   int panelY = y + 4;
   int panelW = w - 26;
   int panelH = h - 8;
   drawNineSlice(c, PANEL_TEX, panelX, panelY, panelW, panelH, PANEL_TEX_W, PANEL_TEX_H, SLICE);

   // Very subtle ice particles drifting near edges
   drawFrostParticles(c, panelX, panelY, panelW, panelH, now, a * frostBreath);

   // Thin vertical frost accent bar on the left of the text
   int accentX = x + 22;
   int textBlockH = Math.max(14, lines.size() * 14);
   int accentY = cy - textBlockH / 2 + 1;
   int accentAlpha = Math.round(185 * frostBreath * a);
   rect(c, accentX, accentY, 1, textBlockH - 2, (accentAlpha << 24) | 0xc8dce8);

   // Dialogue text in cool light off-white
   int ty = cy - (lines.size() * 14) / 2 + 2;
   m.push();
   m.translate(x + 31, ty, 0);
   m.scale(1.12f, 1.12f, 1f);
   int textColor = ((int)(255 * a) << 24) | 0xf0f5fa;
   for (var row : lines) {
    c.drawText(font, row, 0, 0, textColor, true);
    m.translate(0, 12.5f, 0);
   }
   m.pop();

   // Dedicated iced portrait frame on the right
   int frameSize = 68;
   int frameX = cx - frameSize / 2;
   int frameY = cy - frameSize / 2 - 4;
   rect(c, cx - 24, cy - 26, 48, 48, 0xff161f28);
   c.draw();

   // Entity/player portrait rendered in absolute GUI coordinates
   int side = Math.round(44 * zoom);
   m.push();
   m.translate(cx, cy, 0);
   m.scale(1f / zoom, 1f / zoom, 1f);
   m.translate(-cx, -cy, 0);
   boolean shown;
   try {
    shown = StoryPortraits.drawPortrait(c, name, avatar, direct, screen, cx - side / 2, cy - Math.round(24 * zoom), side);
   } finally {
    m.pop();
   }

   if (!shown) {
    rect(c, cx - 24, cy - 26, 48, 48, 0xff0d131a);
    m.push();
    m.translate(cx, cy - 2, 0);
    m.scale(2f, 2f, 1f);
    c.drawCenteredTextWithShadow(font, "?", 0, -4, 0xffdce8f2);
    m.pop();
   }

   // Overlay the frosted portrait frame & top snow cap around the portrait
   RenderSystem.enableBlend();
   RenderSystem.defaultBlendFunc();
   c.setShaderColor(1f, 1f, 1f, a);
   c.drawTexture(PORTRAIT_FRAME_TEX, frameX, frameY, frameSize, frameSize, 0, 0, 96, 96, 96, 96);

   // Frosted nameplate directly beneath the portrait frame
   int plateW = 58;
   int plateH = 16;
   int plateX = cx - plateW / 2;
   int plateY = cy + 23;
   c.drawTexture(NAMEPLATE_TEX, plateX, plateY, plateW, plateH, 0, 0, 96, 28, 96, 28);

   // Character name centered inside the nameplate
   var caption = Text.literal(name).styled(s -> s.withFont(PowerDevices.id("field")).withBold(true));
   float scale = Math.min(0.82f, 48f / Math.max(1, font.getWidth(caption)));
   if (scale < 0.58f) {
    caption = Text.literal(font.trimToWidth(caption, 66).getString() + "…").setStyle(caption.getStyle());
    scale = 0.58f;
   }
   m.push();
   m.translate(cx, plateY + 4.5f, 1);
   m.scale(scale, scale, 1f);
   c.drawText(font, caption, -font.getWidth(caption) / 2, 0, ((int)(255 * a) << 24) | 0xe4eef6, false);
   m.pop();
  } finally {
   m.pop();
   c.draw();
   c.setShaderColor(1f, 1f, 1f, 1f);
   RenderSystem.disableBlend();
  }
 }
}
