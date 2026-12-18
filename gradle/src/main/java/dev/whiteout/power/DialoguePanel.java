package dev.whiteout.power;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.whiteout.client.DialogueManager;
import dev.whiteout.client.DialogueScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.text.*;
import net.minecraft.util.Identifier;
import java.util.List;

/**
 * [EXPERIMENTAL] Frosted Glass V2 dialogue panel.
 * Minimalist cold slate-blue translucent nine-slice panel with integrated portrait and name.
 */
public final class DialoguePanel {
 private static final Identifier PANEL_TEX = PowerDevices.id("textures/gui/dialogue/frosted_panel.png");
 private static final Identifier PORTRAIT_FRAME_TEX = PowerDevices.id("textures/gui/dialogue/frosted_portrait_frame.png");

 private static final int PANEL_TEX_W = 192;
 private static final int PANEL_TEX_H = 96;
 private static final int SLICE = 24;
 private static final float TEXT_SCALE = 0.96f;
 private static final float LINE_STEP = 12.5f;
 private static final int PORTRAIT_COL_W = 62;
 private static final int MAX_WIDTH = 392;

 private DialoguePanel(){}
 private static long started, changed, last;
 private static String previous = "";
 private static boolean commandRegistered;

 static void reset(){ started = changed = last = 0; previous = ""; }

 /** Client-only debug command for previewing short, long, and NPC dialogue layouts safely. */
 static void registerDebugCommand(){
  if (commandRegistered) return;
  commandRegistered = true;
  ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
   dispatcher.register(ClientCommandManager.literal("whiteout-ui-test")
    .then(ClientCommandManager.literal("short").executes(ctx -> {
     showTestDialogue(ctx.getSource().getClient(), "Я",
      "Опять всё замело. Надо к рыбаку заглянуть, пока мост ещё видно.",
      "player");
     return 1;
    }))
    .then(ClientCommandManager.literal("long").executes(ctx -> {
     showTestDialogue(ctx.getSource().getClient(), "Я",
      "Свет у старого причала мигает уже третий час. Если дизель не заведётся до темноты, нам придётся идти по льду вдоль берега без фонаря — а трещины там сегодня едва заметны под свежим снегом.",
      "player");
     return 1;
    }))
    .then(ClientCommandManager.literal("npc").executes(ctx -> {
     showTestDialogue(ctx.getSource().getClient(), "Старый рыбак",
      "Мост ещё держит, но не задерживайся на том берегу.",
      "");
     return 1;
    }))
    .then(ClientCommandManager.literal("clear").executes(ctx -> {
     StoryDialogueHud.clear();
     return 1;
    }))
   )
  );
 }

 private static void showTestDialogue(MinecraftClient mc, String speaker, String text, String avatar){
  if (mc == null || mc.player == null) return;
  StoryDialogueHud.clear();
  var line = new DialogueManager.Line(speaker, text, speaker, 0xFFE1E8EE, avatar, "", List.of(), null);
  var script = new DialogueManager.Script("whiteout_ui_test_preview", List.of(), List.of(), List.of(line));
  mc.execute(() -> StoryDialogueHud.route(mc, new DialogueScreen(script, null, 200)));
 }

 private static float panelScale(){
  var window = MinecraftClient.getInstance().getWindow();
  float fit = Math.min(window.getScaledWidth() / 820f, window.getScaledHeight() / 360f);
  float floor = window.getScaleFactor() < 1.5 ? 0.90f : 0.70f;
  return Math.clamp(fit, floor, 1f);
 }

 public static int width(int available){
  int margin = 24;
  int maxFit = Math.max(220, (int)((available - margin) / panelScale()));
  return Math.min(MAX_WIDTH, maxFit);
 }

 public static List<OrderedText> wrap(MutableText text, int w){
  int textAreaW = Math.max(120, w - PORTRAIT_COL_W - 34);
  return MinecraftClient.getInstance().textRenderer.wrapLines(
   text.styled(s -> s.withFont(PowerDevices.id("dialogue"))),
   Math.min(286, (int)(textAreaW / TEXT_SCALE))
  );
 }

 public static int height(List<?> rows){
  int logicalH = Math.max(66, Math.round(rows.size() * LINE_STEP) + 24);
  return (int)Math.ceil(panelScale() * logicalH);
 }

 private static void rect(DrawContext c, int x, int y, int w, int h, int color){
  c.fill(x, y, x + w, y + h, color);
 }

 /** Draws a texture using nine-slice scaling so the thin cold rim never stretches. */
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

  // Smooth restrained fade-in over 220 ms (no pulsing or decorative particles)
  float a = newest ? Math.min(1f, (now - started) / 220f) : 1f;
  a = a * a * (3 - 2 * a);
  if (a < 0.01f) return;

  float zoom = panelScale();
  int h = Math.max(66, Math.round(lines.size() * LINE_STEP) + 24);
  int occupied = height(lines);
  if (StoryDialogueHud.isDisplay(screen)) {
   int bottomGap = Math.max(76, Math.round(c.getScaledWindowHeight() * 0.17f));
   y = Math.max(1, c.getScaledWindowHeight() - occupied - bottomGap);
  }

  int screenPad = Math.max(Math.round(22 * zoom), Math.round(c.getScaledWindowWidth() * 0.05f));
  int cy = y + occupied / 2;
  int panelX = screenPad;
  int panelY = cy - h / 2;
  int panelW = w;
  int panelH = h;
  int colX = panelX + panelW - PORTRAIT_COL_W;
  int portraitCenterX = colX + PORTRAIT_COL_W / 2;
  int portraitSize = 38;
  int portraitCenterY = panelY + 10 + portraitSize / 2;

  var font = MinecraftClient.getInstance().textRenderer;
  var m = c.getMatrices();
  m.push();
  try {
   RenderSystem.enableBlend();
   RenderSystem.defaultBlendFunc();
   c.draw();
   c.setShaderColor(1f, 1f, 1f, a);
   if (a < 1f) {
    m.translate(0, (1f - a) * 3f, 0);
   }
   m.translate(panelX, cy, 0);
   m.scale(zoom, zoom, 1f);
   m.translate(-panelX, -cy, 0);

   // Unified dark slate-blue translucent glass panel
   drawNineSlice(c, PANEL_TEX, panelX, panelY, panelW, panelH, PANEL_TEX_W, PANEL_TEX_H, SLICE);

   // Restrained left vertical accent line
   int textBlockH = Math.max(12, Math.round(lines.size() * LINE_STEP));
   int accentY = cy - textBlockH / 2 + 1;
   int accentAlpha = Math.round(88 * a);
   rect(c, panelX + 12, accentY, 1, Math.max(8, textBlockH - 2), (accentAlpha << 24) | 0x9BB4C8);

   // Subtle hairline divider between text area and portrait/name column
   int divAlpha = Math.round(40 * a);
   rect(c, colX, panelY + 10, 1, panelH - 20, (divAlpha << 24) | 0x9BB4C8);

   // Dialogue text in soft cool off-white
   int textX = panelX + 20;
   float ty = cy - (lines.size() * LINE_STEP) * 0.5f + 1.5f;
   m.push();
   m.translate(textX, ty, 0);
   m.scale(TEXT_SCALE, TEXT_SCALE, 1f);
   int textColor = ((int)(238 * a) << 24) | 0xE1E8EE;
   float scaledStep = LINE_STEP / TEXT_SCALE;
   for (var row : lines) {
    c.drawText(font, row, 0, 0, textColor, true);
    m.translate(0, scaledStep, 0);
   }
   m.pop();

   // Integrated portrait area (clean dark backing + thin frame)
   int frameX = portraitCenterX - portraitSize / 2;
   int frameY = portraitCenterY - portraitSize / 2;
   rect(c, frameX + 2, frameY + 2, portraitSize - 4, portraitSize - 4, ((int)(235 * a) << 24) | 0x0F161E);
   c.draw();

   // Render entity/player portrait in absolute GUI coordinates
   int absSide = Math.round((portraitSize - 6) * zoom);
   int absCenterX = panelX + Math.round((portraitCenterX - panelX) * zoom);
   int absCenterY = cy + Math.round((portraitCenterY - cy) * zoom);
   m.push();
   m.translate(panelX, cy, 0);
   m.scale(1f / zoom, 1f / zoom, 1f);
   m.translate(-panelX, -cy, 0);
   boolean shown;
   try {
    shown = StoryPortraits.drawPortrait(c, name, avatar, direct, screen,
     absCenterX - absSide / 2, absCenterY - absSide / 2, absSide);
   } finally {
    m.pop();
   }

   if (!shown) {
    rect(c, frameX + 2, frameY + 2, portraitSize - 4, portraitSize - 4, ((int)(230 * a) << 24) | 0x0B1016);
    m.push();
    m.translate(portraitCenterX, portraitCenterY, 0);
    m.scale(1.6f, 1.6f, 1f);
    c.drawCenteredTextWithShadow(font, "?", 0, -4, ((int)(210 * a) << 24) | 0xC8D8E4);
    m.pop();
   }

   // Thin dark slate portrait border with subtle cold steel accent
   RenderSystem.enableBlend();
   RenderSystem.defaultBlendFunc();
   c.setShaderColor(1f, 1f, 1f, a);
   c.drawTexture(PORTRAIT_FRAME_TEX, frameX, frameY, portraitSize, portraitSize, 0, 0, 96, 96, 96, 96);

   // Character name integrated directly underneath the portrait inside the main panel
   if (!name.isEmpty()) {
    var caption = Text.literal(name).styled(s -> s.withFont(PowerDevices.id("field")));
    float nameScale = Math.min(0.76f, (PORTRAIT_COL_W - 10f) / Math.max(1, font.getWidth(caption)));
    if (nameScale < 0.56f) {
     caption = Text.literal(font.trimToWidth(caption, 76).getString() + "…").setStyle(caption.getStyle());
     nameScale = 0.56f;
    }
    int nameY = frameY + portraitSize + 4;
    m.push();
    m.translate(portraitCenterX, nameY, 1);
    m.scale(nameScale, nameScale, 1f);
    int nameColor = ((int)(225 * a) << 24) | 0xBFD0DC;
    c.drawText(font, caption, -font.getWidth(caption) / 2, 0, nameColor, false);
    m.pop();
   }
  } finally {
   m.pop();
   c.draw();
   c.setShaderColor(1f, 1f, 1f, 1f);
   RenderSystem.disableBlend();
  }
 }
}