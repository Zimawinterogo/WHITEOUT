package dev.whiteout.power;

import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/** Lightweight procedural 3D meshes for WHITEOUT story props (zero per-frame allocations). */
final class MomentPropModels {
 private static final Identifier PHONE_TEX = Identifier.of("whiteout", "textures/prop/old_telephone.png");
 private static final Identifier CHESS_TEX = Identifier.of("whiteout", "textures/prop/chessboard.png");
 private static final Identifier ATLAS_TEX = Identifier.of("whiteout", "textures/prop/story_props_atlas.png");

 private static final RenderLayer PHONE_LAYER = RenderLayer.getEntityCutout(PHONE_TEX);
 private static final RenderLayer CHESS_LAYER = RenderLayer.getEntityCutout(CHESS_TEX);
 private static final RenderLayer ATLAS_LAYER = RenderLayer.getEntityCutout(ATLAS_TEX);

 // Matches SignalCard.java initial board and Moment.MOVES: e2-e4, e7-e5, g1-f3, b8-c6, f1-b5, a7-a6
 private static final String INITIAL_BOARD = "rnbqkbnrpppppppp" + "................................" + "PPPPPPPPRNBQKBNR";
 private static final int[] MOVE_FROM = {52, 12, 62, 1, 61, 8};
 private static final int[] MOVE_TO   = {36, 28, 45, 18, 25, 16};
 private static final char[] BOARD_BUF = new char[64];

 private MomentPropModels() {}

 private static void quad(VertexConsumer vc, MatrixStack.Entry e,
  float x0, float y0, float z0, float u0, float v0,
  float x1, float y1, float z1, float u1, float v1,
  float x2, float y2, float z2, float u2, float v2,
  float x3, float y3, float z3, float u3, float v3,
  float nx, float ny, float nz, int light, float r, float g, float b) {
  Matrix4f m = e.getPositionMatrix();
  vc.vertex(m, x0, y0, z0).color(r, g, b, 1f).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
  vc.vertex(m, x1, y1, z1).color(r, g, b, 1f).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
  vc.vertex(m, x2, y2, z2).color(r, g, b, 1f).texture(u2, v2).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
  vc.vertex(m, x3, y3, z3).color(r, g, b, 1f).texture(u3, v3).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
 }

 private static void box(VertexConsumer vc, MatrixStack.Entry e,
  float x0, float y0, float z0, float x1, float y1, float z1,
  float u0, float v0, float u1, float v1, int light, float r, float g, float b) {
  // Top (+Y)
  quad(vc, e, x0, y1, z0, u0, v0, x0, y1, z1, u0, v1, x1, y1, z1, u1, v1, x1, y1, z0, u1, v0, 0, 1, 0, light, r, g, b);
  // Bottom (-Y)
  quad(vc, e, x0, y0, z1, u0, v1, x0, y0, z0, u0, v0, x1, y0, z0, u1, v0, x1, y0, z1, u1, v1, 0, -1, 0, light, r * .72f, g * .72f, b * .72f);
  // South (+Z)
  quad(vc, e, x0, y0, z1, u0, v1, x1, y0, z1, u1, v1, x1, y1, z1, u1, v0, x0, y1, z1, u0, v0, 0, 0, 1, light, r * .88f, g * .88f, b * .88f);
  // North (-Z)
  quad(vc, e, x1, y0, z0, u0, v1, x0, y0, z0, u1, v1, x0, y1, z0, u1, v0, x1, y1, z0, u0, v0, 0, 0, -1, light, r * .84f, g * .84f, b * .84f);
  // East (+X)
  quad(vc, e, x1, y0, z1, u0, v1, x1, y0, z0, u1, v1, x1, y1, z0, u1, v0, x1, y1, z1, u0, v0, 1, 0, 0, light, r * .8f, g * .8f, b * .8f);
  // West (-X)
  quad(vc, e, x0, y0, z0, u0, v1, x0, y0, z1, u1, v1, x0, y1, z1, u1, v0, x0, y1, z0, u0, v0, -1, 0, 0, light, r * .8f, g * .8f, b * .8f);
 }

 // Helper for 4x4 atlas tiles (128x128 -> 32x32 each)
 private static void atlasBox(VertexConsumer vc, MatrixStack.Entry e,
  float x0, float y0, float z0, float x1, float y1, float z1,
  int tx, int ty, int light, float r, float g, float b) {
  float u0 = tx * 0.25f, v0 = ty * 0.25f, u1 = u0 + 0.25f, v1 = v0 + 0.25f;
  box(vc, e, x0, y0, z0, x1, y1, z1, u0, v0, u1, v1, light, r, g, b);
 }

 /** Vintage rotary desk telephone with separate handset (preserves hung offset) and coiled cord. */
 static void phone(MatrixStack m, VertexConsumerProvider consumers, int light, boolean hung) {
  VertexConsumer vc = consumers.getBuffer(PHONE_LAYER);
  MatrixStack.Entry e = m.peek();
  // Base body (dark olive-charcoal Bakelite quadrant 0..0.5, 0..0.5)
  box(vc, e, -.30f, 0f, -.22f, .30f, .12f, .24f, 0f, 0f, .5f, .5f, light, 1f, 1f, 1f);
  // Raised rear cradle housing
  box(vc, e, -.26f, .12f, -.19f, .26f, .23f, .06f, 0f, 0f, .5f, .5f, light, 1f, 1f, 1f);
  // Sloped front dial deck
  box(vc, e, -.24f, .11f, .04f, .24f, .16f, .22f, 0f, 0f, .5f, .5f, light, .96f, .96f, .96f);
  // Yellowed rotary dial (top-right quadrant 0.5..1, 0..0.5)
  box(vc, e, -.11f, .16f, .055f, .11f, .188f, .21f, .5f, 0f, 1f, .5f, light, 1f, 1f, 1f);
  // Brass cradle prongs (bottom-right quadrant 0.5..1, 0.5..1)
  box(vc, e, -.19f, .23f, -.10f, -.13f, .29f, -.03f, .5f, .5f, 1f, 1f, light, 1f, 1f, 1f);
  box(vc, e,  .13f, .23f, -.10f,  .19f, .29f, -.03f, .5f, .5f, 1f, 1f, light, 1f, 1f, 1f);
  // Coiled cord segments from left body side toward handset (bottom-left quadrant 0..0.5, 0.5..1)
  float hx = hung ? .33f : 0f;
  float hy = hung ? .22f : .31f;
  float hz = hung ? -.06f : -.065f;
  for (int i = 0; i < 6; i++) {
   float t = i / 5f;
   float cx = -.28f * (1f - t) + (hx - .22f) * t + (float)Math.sin(i * 1.9f) * .02f;
   float cy = .05f * (1f - t) + (hy - .04f) * t - (float)Math.sin(t * Math.PI) * .06f;
   float cz = .02f * (1f - t) + hz * t;
   box(vc, e, cx - .022f, cy - .022f, cz - .022f, cx + .022f, cy + .022f, cz + .022f, 0f, .5f, .5f, 1f, light, 1f, 1f, 1f);
  }
  // Separate handset (receiver + bar + speaker)
  m.push();
  m.translate(hx, hy, hz);
  if (hung) m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-18f));
  MatrixStack.Entry he = m.peek();
  box(vc, he, -.26f, -.015f, -.045f, .26f, .05f, .045f, 0f, .5f, .5f, 1f, light, 1f, 1f, 1f);
  box(vc, he, -.31f, -.075f, -.075f, -.17f, .03f, .075f, 0f, 0f, .5f, .5f, light, 1f, 1f, 1f);
  box(vc, he,  .17f, -.075f, -.075f,  .31f, .03f, .075f, 0f, 0f, .5f, .5f, light, 1f, 1f, 1f);
  m.pop();
 }

 /** Full 8x8 wooden chessboard with recognizable 3D pieces driven by MomentView.turn (0..6). */
 static void chessboard(MatrixStack m, VertexConsumerProvider consumers, int light, int turn) {
  VertexConsumer vc = consumers.getBuffer(CHESS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Outer walnut frame (top-right quadrant)
  box(vc, e, -.36f, 0f, -.36f, .36f, .045f, .36f, .5f, 0f, 1f, .5f, light, 1f, 1f, 1f);
  // Top 8x8 playing surface (top-left quadrant)
  quad(vc, e,
   -.30f, .048f, -.30f, 0f, 0f,
   -.30f, .048f,  .30f, 0f, .5f,
    .30f, .048f,  .30f, .5f, .5f,
    .30f, .048f, -.30f, .5f, 0f,
   0f, 1f, 0f, light, 1f, 1f, 1f);

  // Build board state for current turn
  for (int i = 0; i < 64; i++) BOARD_BUF[i] = INITIAL_BOARD.charAt(i);
  int steps = Math.max(0, Math.min(turn, MOVE_FROM.length));
  for (int s = 0; s < steps; s++) {
   BOARD_BUF[MOVE_TO[s]] = BOARD_BUF[MOVE_FROM[s]];
   BOARD_BUF[MOVE_FROM[s]] = '.';
  }

  float cell = 0.60f / 8f;
  for (int i = 0; i < 64; i++) {
   char p = BOARD_BUF[i];
   if (p == '.') continue;
   int file = i & 7, rank = i >> 3;
   float px = -.30f + (file + .5f) * cell;
   float pz = -.30f + (rank + .5f) * cell;
   boolean white = Character.isUpperCase(p);
   float u0 = white ? 0f : .5f, v0 = .5f, u1 = white ? .5f : 1f, v1 = 1f;
   char kind = Character.toLowerCase(p);
   // Base pedestal
   box(vc, e, px - .026f, .048f, pz - .026f, px + .026f, .064f, pz + .026f, u0, v0, u1, v1, light, 1f, 1f, 1f);
   switch (kind) {
    case 'p' -> {
     box(vc, e, px - .015f, .064f, pz - .015f, px + .015f, .102f, pz + .015f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     box(vc, e, px - .018f, .102f, pz - .018f, px + .018f, .128f, pz + .018f, u0, v0, u1, v1, light, 1f, 1f, 1f);
    }
    case 'r' -> {
     box(vc, e, px - .019f, .064f, pz - .019f, px + .019f, .135f, pz + .019f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     box(vc, e, px - .024f, .135f, pz - .024f, px + .024f, .156f, pz + .024f, u0, v0, u1, v1, light, 1f, 1f, 1f);
    }
    case 'n' -> {
     box(vc, e, px - .018f, .064f, pz - .018f, px + .018f, .125f, pz + .018f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     float dir = white ? -1f : 1f;
     box(vc, e, px - .015f, .118f, pz - .015f + dir * .016f, px + .015f, .158f, pz + .015f + dir * .016f, u0, v0, u1, v1, light, 1f, 1f, 1f);
    }
    case 'b' -> {
     box(vc, e, px - .016f, .064f, pz - .016f, px + .016f, .142f, pz + .016f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     box(vc, e, px - .020f, .142f, pz - .020f, px + .020f, .168f, pz + .020f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     box(vc, e, px - .008f, .168f, pz - .008f, px + .008f, .184f, pz + .008f, u0, v0, u1, v1, light, 1f, 1f, 1f);
    }
    case 'q' -> {
     box(vc, e, px - .018f, .064f, pz - .018f, px + .018f, .162f, pz + .018f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     box(vc, e, px - .024f, .162f, pz - .024f, px + .024f, .185f, pz + .024f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     box(vc, e, px - .010f, .185f, pz - .010f, px + .010f, .206f, pz + .010f, u0, v0, u1, v1, light, 1f, 1f, 1f);
    }
    case 'k' -> {
     box(vc, e, px - .020f, .064f, pz - .020f, px + .020f, .178f, pz + .020f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     box(vc, e, px - .025f, .178f, pz - .025f, px + .025f, .198f, pz + .025f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     // Cross finial
     box(vc, e, px - .006f, .198f, pz - .006f, px + .006f, .232f, pz + .006f, u0, v0, u1, v1, light, 1f, 1f, 1f);
     box(vc, e, px - .018f, .212f, pz - .005f, px + .018f, .222f, pz + .005f, u0, v0, u1, v1, light, 1f, 1f, 1f);
    }
   }
  }
 }

 static void exchangeBox(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Crate wood (0,0) + brass clasp (2,2)
  atlasBox(vc, e, -.22f, 0f, -.17f, .22f, .21f, .17f, 0, 0, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.23f, .21f, -.18f, .23f, .27f, .18f, 0, 0, light, .92f, .92f, .92f);
  atlasBox(vc, e, -.035f, .17f, .17f, .035f, .23f, .195f, 2, 2, light, 1f, 1f, 1f);
 }

 static void mug(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Enamel cream mug (2,0) + dark iron rim (1,0)
  atlasBox(vc, e, -.075f, 0f, -.075f, .075f, .16f, .075f, 2, 0, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.08f, .155f, -.08f, .08f, .172f, .08f, 1, 0, light, .9f, .9f, .9f);
  atlasBox(vc, e, .075f, .04f, -.016f, .12f, .13f, .016f, 2, 0, light, .95f, .95f, .95f);
 }

 static void fieldJournal(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Leather cover (3,0) + cream pages (0,1) + brass clasp (2,2)
  atlasBox(vc, e, -.19f, 0f, -.14f, .19f, .018f, .14f, 3, 0, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.17f, .018f, -.125f, .175f, .052f, .125f, 0, 1, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.19f, .052f, -.14f, .19f, .068f, .14f, 3, 0, light, .94f, .94f, .94f);
  atlasBox(vc, e, .17f, .022f, -.025f, .198f, .05f, .025f, 2, 2, light, 1f, 1f, 1f);
 }

 static void workerJacket(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Folded olive-slate jacket (1,1) + dark wool collar (3,2)
  atlasBox(vc, e, -.26f, 0f, -.22f, .26f, .09f, .22f, 1, 1, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.22f, .09f, -.18f, .22f, .14f, .15f, 1, 1, light, .93f, .93f, .93f);
  atlasBox(vc, e, -.11f, .14f, -.18f, .11f, .18f, -.08f, 3, 2, light, 1f, 1f, 1f);
 }

 static void hardHat(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Ochre-amber hard hat (2,1)
  atlasBox(vc, e, -.21f, 0f, -.24f, .21f, .035f, .24f, 2, 1, light, .96f, .96f, .96f);
  atlasBox(vc, e, -.17f, .035f, -.18f, .17f, .18f, .18f, 2, 1, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.045f, .18f, -.16f, .045f, .215f, .16f, 2, 1, light, 1.04f, 1.04f, 1.04f);
 }

 static void bootPair(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Two weathered dark leather boots (3,1)
  for (int i = 0; i < 2; i++) {
   float ox = i == 0 ? -.13f : .13f;
   float rz = i == 0 ? -8f : 11f;
   m.push();
   m.translate(ox, 0f, 0f);
   m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rz));
   MatrixStack.Entry be = m.peek();
   atlasBox(vc, be, -.075f, 0f, -.12f, .075f, .085f, .14f, 3, 1, light, 1f, 1f, 1f);
   atlasBox(vc, be, -.068f, .085f, -.115f, .068f, .26f, .035f, 3, 1, light, .94f, .94f, .94f);
   m.pop();
  }
 }

 static void hookKey(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Dark iron ring & shaft (1,0) + brass bow (2,2)
  atlasBox(vc, e, -.12f, .01f, -.018f, .12f, .045f, .018f, 1, 0, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.18f, .005f, -.055f, -.11f, .05f, .055f, 2, 2, light, 1f, 1f, 1f);
  atlasBox(vc, e, .08f, .01f, .018f, .115f, .045f, .085f, 1, 0, light, .95f, .95f, .95f);
 }

 static void fishingRod(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  m.push();
  m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-24f));
  MatrixStack.Entry re = m.peek();
  // Cork/wood handle (1,2), reel (1,0), long slender rod
  atlasBox(vc, re, -.026f, 0f, -.026f, .026f, .34f, .026f, 1, 2, light, 1f, 1f, 1f);
  atlasBox(vc, re, -.055f, .21f, -.045f, -.01f, .29f, .045f, 1, 0, light, 1f, 1f, 1f);
  atlasBox(vc, re, -.016f, .34f, -.016f, .016f, .92f, .016f, 1, 2, light, .92f, .92f, .92f);
  atlasBox(vc, re, -.01f, .92f, -.01f, .01f, 1.38f, .01f, 1, 2, light, .86f, .86f, .86f);
  m.pop();
 }

 static void lantern(MatrixStack m, VertexConsumerProvider consumers, int light) {
  VertexConsumer vc = consumers.getBuffer(ATLAS_LAYER);
  MatrixStack.Entry e = m.peek();
  // Iron base/cap (1,0) + warm glass (0,2)
  atlasBox(vc, e, -.11f, 0f, -.11f, .11f, .05f, .11f, 1, 0, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.085f, .05f, -.085f, .085f, .25f, .085f, 0, 2, LightmapTextureManager.MAX_LIGHT_COORDINATE, 1f, .96f, .86f);
  atlasBox(vc, e, -.12f, .25f, -.12f, .12f, .30f, .12f, 1, 0, light, 1f, 1f, 1f);
  atlasBox(vc, e, -.05f, .30f, -.05f, .05f, .35f, .05f, 1, 0, light, 1f, 1f, 1f);
 }
}
