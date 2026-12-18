package dev.whiteout.power;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

/**
 * Compact, toggleable client-side Debug HUD for WHITEOUT.
 * Disabled by default so normal gameplay is completely unaffected.
 */
public final class DevToolkitHud {
 private static boolean registered;
 private static boolean enabled;

 private DevToolkitHud() {}

 public static boolean isEnabled() { return enabled; }
 public static void setEnabled(boolean value) { enabled = value; }

 public static void register() {
  if (registered) return;
  registered = true;
  HudRenderCallback.EVENT.register(DevToolkitHud::render);
  ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
   dispatcher.register(ClientCommandManager.literal("whiteout-debug-hud")
    .then(ClientCommandManager.argument("state", StringArgumentType.word()).executes(c -> {
     String s = StringArgumentType.getString(c, "state").toLowerCase();
     if (s.equals("on") || s.equals("true") || s.equals("1")) {
      enabled = true;
      c.getSource().sendFeedback(Text.literal("[DEV HUD] ON"));
      return 1;
     }
     if (s.equals("off") || s.equals("false") || s.equals("0")) {
      enabled = false;
      c.getSource().sendFeedback(Text.literal("[DEV HUD] OFF"));
      return 1;
     }
     if (s.equals("toggle")) {
      enabled = !enabled;
      c.getSource().sendFeedback(Text.literal("[DEV HUD] " + (enabled ? "ON" : "OFF")));
      return 1;
     }
     c.getSource().sendError(Text.literal("Usage: /whiteout-debug-hud on|off|toggle"));
     return 0;
    }))));
 }

 private static void render(DrawContext ctx, RenderTickCounter counter) {
  if (!enabled) return;
  MinecraftClient mc = MinecraftClient.getInstance();
  if (mc.player == null || mc.world == null || mc.options.hudHidden) return;

  String nearest = "none";
  double bestDist = Double.MAX_VALUE;
  int cyc = Math.max(1, MomentView.cycle);
  for (var e : DevToolkitPolicy.defaultCatalog()) {
   double[] w = DevToolkitPolicy.worldCoords(e, cyc);
   double dx = mc.player.getX() - w[0];
   double dy = mc.player.getY() - w[1];
   double dz = mc.player.getZ() - w[2];
   double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
   if (d < bestDist) {
    bestDist = d;
    nearest = e.id() + String.format(" (%.1fm)", d);
   }
  }

  String[] lines = {
   "WHITEOUT DEV HUD",
   "Cycle: " + MomentView.cycle + " | Mode: " + DevToolkitPolicy.currentMode().toUpperCase(),
   String.format("Pos: %.1f, %.1f, %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()),
   "Nearest: " + nearest,
   "Last trigger: " + DevToolkitPolicy.lastTrigger(),
   "Blocked: " + DevToolkitPolicy.lastBlockReason(),
   "State: hung=" + MomentView.hung + " power=" + MomentView.power + " thaw=" + MomentView.thaw
  };

  int x = 8, y = 8, lh = 10, w = 220;
  int h = lines.length * lh + 8;
  ctx.fill(x - 4, y - 4, x + w, y + h, 0xA8111822);
  ctx.fill(x - 4, y - 4, x - 2, y + h, 0xCC7EA4C2);
  for (int i = 0; i < lines.length; i++) {
   int color = i == 0 ? 0xFFD2E2F0 : 0xFFE6ECF2;
   ctx.drawTextWithShadow(mc.textRenderer, lines[i], x, y + i * lh, color);
  }
 }
}