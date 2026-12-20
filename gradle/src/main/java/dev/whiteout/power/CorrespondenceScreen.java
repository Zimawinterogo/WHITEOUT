package dev.whiteout.power;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Dedicated paper-note reading and reply screen for Session 03 correspondence.
 * Reuses the existing {@link SharpScreen} and {@link FieldMaterials.Surface#PAPER} aesthetic.
 */
final class CorrespondenceScreen extends SharpScreen {
 private static final Gson JSON = new Gson();

 private record OptionData(String id, String label) {}
 private record HistoryItem(int cycle, String title, String body, String reply) {}

 private final int cycle;
 private final String body;
 private final boolean answered;
 private final int historyCount;
 private final List<OptionData> options;
 private final List<HistoryItem> historyRows;
 private final boolean historyMode;
 private int page=-1;

 private CorrespondenceScreen(int cycle, String title, String body, boolean answered, int historyCount,
                              List<OptionData> options, List<HistoryItem> historyRows, boolean historyMode) {
  super(Text.literal(title));
  this.cycle = cycle;
  this.body = body;
  this.answered = answered;
  this.historyCount = historyCount;
  this.options = options;
  this.historyRows = historyRows;
  this.historyMode = historyMode;
 }

 static void openNote(MinecraftClient mc, String json) {
  try {
   Map<String, Object> raw = JSON.fromJson(json, new TypeToken<Map<String, Object>>() {}.getType());
   if (raw == null) return;
   int cycle = ((Number) raw.getOrDefault("cycle", 0)).intValue();
   String title = String.valueOf(raw.getOrDefault("title", "Записка"));
   String body = String.valueOf(raw.getOrDefault("body", ""));
   boolean answered = Boolean.TRUE.equals(raw.get("answered"));
   int historyCount = ((Number) raw.getOrDefault("historyCount", 0)).intValue();
   List<OptionData> opts = new ArrayList<>();
   Object listObj = raw.get("options");
   if (listObj instanceof List<?> list) {
    for (Object item : list) {
     if (item instanceof Map<?, ?> m) {
      opts.add(new OptionData(String.valueOf(m.get("id")), String.valueOf(m.get("label"))));
     }
    }
   }
   mc.setScreen(new CorrespondenceScreen(cycle, title, body, answered, historyCount, opts, List.of(), false));
  } catch (Exception ex) {
   System.err.println("[Whiteout Correspondence] Bad note payload: " + ex);
  }
 }

 static void openHistory(MinecraftClient mc, String json) {
  try {
   List<Map<String, Object>> raw = JSON.fromJson(json, new TypeToken<List<Map<String, Object>>>() {}.getType());
   List<HistoryItem> rows = new ArrayList<>();
   if (raw != null) {
    for (var m : raw) {
     int cycle = ((Number) m.getOrDefault("cycle", 0)).intValue();
     String title = String.valueOf(m.getOrDefault("title", ""));
     String body = String.valueOf(m.getOrDefault("body", ""));
     String reply = String.valueOf(m.getOrDefault("reply", ""));
     rows.add(new HistoryItem(cycle, title, body, reply));
    }
   }
   mc.setScreen(new CorrespondenceScreen(0, "История переписки", "", true, rows.size(), List.of(), rows, true));
  } catch (Exception ex) {
   System.err.println("[Whiteout Correspondence] Bad history payload: " + ex);
  }
 }

 @Override
 protected void init() {
  int w = Math.min(width - 28, 330);
  int left = (width - w) / 2;
  int bottom = (height + Math.min(height - 24, 240)) / 2 - 30;
  if (historyMode) {
   if(page<0)page=Math.max(0,historyRows.size()-1);
   if(historyRows.size()>1){
    addDrawableChild(ButtonWidget.builder(Text.literal("‹"), b->page=Math.max(0,page-1)).dimensions(left,bottom,40,20).build());
    addDrawableChild(ButtonWidget.builder(Text.literal("›"), b->page=Math.min(historyRows.size()-1,page+1)).dimensions(left+w-40,bottom,40,20).build());
   }
   addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), b -> close())
    .dimensions(left+44, bottom, w-88, 20).build());
   return;
  }
  int btnCount = (!answered && !options.isEmpty()) ? options.size() + (historyCount > 0 ? 1 : 0) : 1;
  int neededBottom = btnCount * 22 + 12;
  int top = Math.min(height / 2 + 12, Math.max(20, height - neededBottom));
  if (!answered && !options.isEmpty()) {
   for (int i = 0; i < options.size(); i++) {
    OptionData opt = options.get(i);
    addDrawableChild(ButtonWidget.builder(Text.literal(opt.label()), b -> {
     if (client != null && client.getNetworkHandler() != null) {
      client.getNetworkHandler().sendChatCommand("whiteout note reply " + cycle + " " + opt.id());
     }
     close();
    }).dimensions(left, top + i * 22, w, 20).build());
   }
   if (historyCount > 0) {
    addDrawableChild(ButtonWidget.builder(Text.literal("История (" + historyCount + ")"), b -> {
     if (client != null && client.getNetworkHandler() != null) {
      client.getNetworkHandler().sendChatCommand("whiteout note history");
     }
    }).dimensions(left, top + options.size() * 22 + 4, 120, 18).build());
   }
  } else {
   if (historyCount > 0) {
    addDrawableChild(ButtonWidget.builder(Text.literal("История (" + historyCount + ")"), b -> {
     if (client != null && client.getNetworkHandler() != null) {
      client.getNetworkHandler().sendChatCommand("whiteout note history");
     }
    }).dimensions(left, top, 120, 20).build());
   }
   addDrawableChild(ButtonWidget.builder(Text.literal("Сложить записку"), b -> close())
    .dimensions(left + (historyCount > 0 ? 128 : 0), top, w - (historyCount > 0 ? 128 : 0), 20).build());
  }
 }

 @Override
 public boolean shouldPause() { return false; }

 @Override
 public void render(DrawContext d, int mx, int my, float delta) {
  int w = Math.min(width - 28, 330);
  int x = (width - w) / 2;
  if (historyMode) {
   int h = Math.min(height - 24, 240);
   int y = Math.max(12, (height - h) / 2);
   FieldMaterials.panel(d, FieldMaterials.Surface.PAPER, x - 8, y, w + 16, h);
   d.drawText(textRenderer, title, x + 4, y + 10, 0xff1d3138, false);
   d.fill(x + 4, y + 23, x + w - 4, y + 24, 0x8053362f);
   int line = y + 32;
   if (historyRows.isEmpty()) {
    d.drawText(textRenderer, "Переписка пока пуста.", x + 4, line, 0xff5a5043, false);
   } else {
    var row=historyRows.get(page);
    d.drawText(textRenderer,"Цикл "+row.cycle()+" · "+row.title(),x+4,line,0xff583e2c,false);
    d.drawText(textRenderer,(page+1)+"/"+historyRows.size(),x+w-34,y+10,0xff583e2c,false);
    d.drawTextWrapped(textRenderer,Text.literal(row.body()+(row.reply().isBlank()?"":"\n\nОтвет — "+row.reply())),x+4,line+17,w-12,0xff2b2620);
   }
   super.render(d, mx, my, delta);
   return;
  }

  int extraRows = answered || options.isEmpty() ? 24 : options.size() * 22 + (historyCount > 0 ? 24 : 4);
  int y = Math.max(16, height / 2 - 96);
  FieldMaterials.panel(d, FieldMaterials.Surface.PAPER, x - 8, y, w + 16, 114 + extraRows);
  String tag = "Цикл " + cycle + (answered ? " · ответ оставлен" : "");
  d.drawText(textRenderer,textRenderer.trimToWidth(title.getString(),w-textRenderer.getWidth(tag)-15),x+4,y+12,0xff1d3138,false);
  d.drawText(textRenderer, tag, x + w - textRenderer.getWidth(tag) - 4, y + 12, 0xff3d494c, false);
  d.fill(x + 4, y + 25, x + w - 4, y + 26, 0x8053362f);
  d.drawTextWrapped(textRenderer, Text.literal(body), x + 4, y + 34, w - 8, 0xff1a272c);
  super.render(d, mx, my, delta);
 }
}
