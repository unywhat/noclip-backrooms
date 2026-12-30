package dev.noclip.client;

import com.mojang.blaze3d.vertex.*;
import dev.noclip.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

/** What falling out of the world looks like, see Slip. Only the camera moves. */
final class SlipView {
    private enum Part { NONE, GO, WAIT, LAND }
    /** The picture sticks for so long, then everything goes past. */
    private static final int STUCK = 9, THROUGH = 62, DROP = 9, LIE = 24, UP = 50;
    private static final RandomSource R = RandomSource.create();
    private static BlockPos at; private static Direction face; private static int age; private static Fx.Loop hum;
    private static Part part = Part.NONE; private static int t; private static Entity eye; private static Vec3 from = Vec3.ZERO, way = Vec3.ZERO; private static float yaw, pitch; private static String title; private static boolean cull;

    static boolean on() { return part != Part.NONE; }
    static void receive(Net.Slip m) {
        Minecraft mc = Minecraft.getInstance(); if (m.what() == Net.Slip.SIGN) { at = m.at(); face = Direction.from3DDataValue(m.face()); age = 0; return; }
        at = null; if (m.what() != Net.Slip.GO || mc.player == null || mc.level == null) return; end(); if (mc.screen != null) mc.setScreen(null);
        part = Part.GO; t = 0; from = mc.player.getEyePosition(); yaw = mc.player.getYRot(); pitch = mc.player.getXRot(); Direction d = Direction.from3DDataValue(m.face()); way = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ()); cull = mc.smartCull; camera(mc); play("glitch", .8F, .8F);
    }
    /** A new place. True: its name has to wait until somebody can stand again. */
    static boolean title(String s) { at = null; if (part != Part.GO) { if (on()) end(); return false; } if (Levels.get(s) == null) { end(); return false; } title = s; part = Part.WAIT; t = 0; Minecraft.getInstance().smartCull = cull; eye = null; return true; }
    static void end() { Minecraft mc = Minecraft.getInstance(); if (on()) mc.smartCull = cull; if (eye != null && mc.player != null && mc.getCameraEntity() == eye) mc.setCameraEntity(mc.player); if (title != null) { String s = title; title = null; Fx.title(s); } part = Part.NONE; eye = null; }

    static void register() {
        var g = NeoForge.EVENT_BUS; g.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance())); g.addListener((RenderFrameEvent.Pre e) -> place(e.getPartialTick().getGameTimeDeltaPartialTick(true))); g.addListener(SlipView::spot);
        g.addListener((RenderGuiLayerEvent.Pre e) -> { if (on() && !e.getName().equals(Noclip.id("overlay"))) e.setCanceled(true); }); g.addListener((ScreenEvent.Render.Pre e) -> { if (on() && e.getScreen() instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen) { e.getGuiGraphics().fill(0, 0, e.getScreen().width, e.getScreen().height, 0xFF000000); e.setCanceled(true); } }); g.addListener((RenderHandEvent e) -> { if (on()) e.setCanceled(true); }); g.addListener((RenderPlayerEvent.Pre e) -> { if (on() && e.getEntity() == Minecraft.getInstance().player) e.setCanceled(true); }); g.addListener((RenderBlockScreenEffectEvent e) -> { if (on()) e.setCanceled(true); });
        g.addListener((MovementInputUpdateEvent e) -> { if (on()) { var i = e.getInput(); i.forwardImpulse = i.leftImpulse = 0; i.jumping = i.shiftKeyDown = false; } }); g.addListener((InputEvent.InteractionKeyMappingTriggered e) -> { if (on()) { e.setCanceled(true); e.setSwingHand(false); } });
        g.addListener((ViewportEvent.ComputeCameraAngles e) -> { if (on()) e.setRoll(e.getRoll() + roll((float) e.getPartialTick())); }); g.addListener((ClientTickEvent.Pre e) -> { if (on()) { var o = Minecraft.getInstance().options; for (KeyMapping k : new KeyMapping[]{o.keyDrop, o.keyInventory, o.keySwapOffhand, o.keyTogglePerspective}) while (k.consumeClick()) {} } });
    }
    private static void play(String s, float v, float p) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Noclip.SOUND.get(s).get(), p, v)); }
    private static void camera(Minecraft mc) { eye = new Marker(EntityType.MARKER, mc.level); mc.setCameraEntity(eye); mc.options.setCameraType(CameraType.FIRST_PERSON); place(0); }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { at = null; title = null; part = Part.NONE; eye = null; hum = null; return; } if (mc.isPaused()) return; if (at != null && Levels.of(mc.level) != null) at = null; age++;
        float near = part == Part.GO ? Mth.clamp((t - STUCK) / 40F, .1F, .8F) : at == null ? 0 : (float) Mth.clamp(1.15 - at.getCenter().distanceTo(mc.player.getEyePosition()) / 9, 0, .7) * Math.min(1, age / 40F); // the lamps can be heard through it
        if (near > 0 && (hum == null || hum.isStopped())) mc.getSoundManager().play(hum = new Fx.Loop("hum_lobby", SoundSource.AMBIENT)); if (hum != null) { hum.want = near; if (near <= 0) hum = null; } if (at != null && age % 50 == 20 && R.nextInt(3) == 0) mc.getSoundManager().play(new SimpleSoundInstance(Noclip.SOUND.get("glitch").get(), SoundSource.AMBIENT, .25F, 1.4F, R, at.getX() + .5, at.getY() + .5, at.getZ() + .5));
        if (!on()) return; t++;
        if (part == Part.GO) { if (!mc.player.isAlive() || t > THROUGH + 200) { end(); return; } mc.smartCull = false; if (t == STUCK) play("fall", .9F, .9F); }
        else if (part == Part.WAIT) { int x = mc.player.blockPosition().getX() >> 4, z = mc.player.blockPosition().getZ() >> 4; boolean here = Levels.of(mc.level) != null; for (int i = -1; i <= 1 && here; i++) for (int k = -1; k <= 1 && here; k++) here = mc.level.getChunkSource().hasChunk(x + i, z + k); if (eye == null && here) camera(mc); if (here && t > 24 || t > 160) { part = Part.LAND; t = 0; if (eye == null) camera(mc); } }
        else { if (t == DROP) { boolean loud = Settings.JUMPSCARES.get(); play("bang", loud ? .8F : .3F, .6F); Fx.shake(loud ? 14 : 6, loud ? 1.1F : .3F); } if (t == LIE) play("breath", .5F, .9F); if (t >= UP) end(); }
    }
    private static float ease(float f) { f = Mth.clamp(f, 0, 1); return f * f * (3 - 2 * f); }
    private static void place(float pt) {
        Minecraft mc = Minecraft.getInstance(); if (!on() || eye == null || mc.level == null || mc.player == null) return; if (mc.getCameraEntity() != eye) mc.setCameraEntity(eye); if (mc.isPaused()) pt = 0; float f = t + pt; Vec3 v; float y = yaw, p = pitch;
        if (part == Part.GO) { // through, and then down and down
            float k = Math.max(0, f - STUCK) / (THROUGH - STUCK), in = ease(k * 2.4F), sink = way.y < 0 ? k : Math.max(0, k - .22F) / .78F; v = from.add(way.x * in * 3.2, -Math.pow(sink, 1.7) * 21 - (way.y < 0 ? in * 1.2 : 0), way.z * in * 3.2); p = Mth.lerp(ease(sink * 1.5F), pitch, -62); y = yaw + ease(sink) * 24;
            if (f < STUCK && !Settings.FLASHES.get()) v = v.add((Lamps.hash((long) f, 3) - .5) * .09, (Lamps.hash((long) f, 4) - .5) * .09, (Lamps.hash((long) f, 5) - .5) * .09);
        } else { // out of the ceiling, on the floor, and up again
            Vec3 to = mc.player.getEyePosition(pt); float g = part == Part.WAIT ? 0 : f, h = to.y > 0 ? mc.player.getEyeHeight() : 1.62F; double fall = Mth.clamp(g / DROP, 0, 1), up = ease((g - LIE) / (UP - LIE)); double low = to.y - h + .28, top = to.y - h + 2.75; v = new Vec3(to.x, up > 0 ? Mth.lerp(up, low, to.y) : top - (top - low) * fall * fall, to.z);
            y = mc.player.getYRot(); p = up > 0 ? Mth.lerp((float) up, 38, mc.player.getXRot()) : Mth.lerp((float) fall, 78, 38);
        }
        eye.setPos(v); eye.xo = eye.xOld = v.x; eye.yo = eye.yOld = v.y; eye.zo = eye.zOld = v.z; eye.setYRot(y); eye.yRotO = y; eye.setXRot(p); eye.xRotO = p; eye.setYHeadRot(y);
    }
    private static float roll(float pt) { float f = t + pt; return part == Part.GO ? ease((f - STUCK) / 50) * -14 : part == Part.LAND ? f < DROP ? 26 * f / DROP : 26 * (1 - ease((f - LIE) / (UP - LIE))) : 0; }

    /** The picture tears, and gets dark at the end. */
    static void overlay(GuiGraphics g, float pt) {
        if (!on()) return; int w = g.guiWidth(), h = g.guiHeight(); float f = t + pt, dark = part == Part.WAIT ? 1 : part == Part.GO ? ease((f - 34) / 24) : part == Part.LAND ? 1 - Mth.clamp(f / 5, 0, 1) : 0;
        if (part == Part.GO && f < STUCK + 14) { boolean calm = Settings.FLASHES.get(); float k = f < STUCK ? 1 : 1 - (f - STUCK) / 14; long s = (long) (f / (calm ? 6 : 1.5F)); for (int i = 0; i < 9; i++) { int y = (int) (Lamps.hash(s * 31 + i, 7) * h), b = 2 + (int) (Lamps.hash(s * 31 + i, 8) * h * .05F), a = (int) (k * (calm ? 40 : 110) * Lamps.hash(s * 31 + i, 9)); g.fill(0, y, w, y + b, a << 24 | (i % 3 == 0 ? 0xE8D88A : i % 3 == 1 ? 0x101010 : 0x9A8A50)); } }
        int a = (int) (dark * 255); if (a > 3) g.fill(0, 0, w, h, a << 24);
    }

    // ------------------------------------------------------------------ the spot
    /** The wallpaper from over there shines through, in strips that don't fit together. */
    private static void spot(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || at == null || on()) return; Minecraft mc = Minecraft.getInstance(); if (mc.level == null) return;
        boolean floor = face == Direction.UP, calm = Settings.FLASHES.get(); float f = age + e.getPartialTick().getGameTimeDeltaPartialTick(true), come = Math.min(1, f / 60); long beat = (long) (f / 3); float all = calm ? .30F + .12F * Mth.sin(f * .06F) : Lamps.hash(beat, 21) < .22F ? 0 : .62F + .36F * Lamps.hash(beat, 22);
        TextureAtlasSprite s = mc.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(Noclip.id("block/" + (floor ? "carpet" : "wallpaper"))); Vec3 c = e.getCamera().getPosition(); PoseStack p = e.getPoseStack(); p.pushPose(); p.translate(at.getX() + .5 - c.x, at.getY() + .5 - c.y, at.getZ() + .5 - c.z);
        if (floor) p.translate(0, .506, 0); else { p.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180 - face.toYRot() + 180)); p.translate(0, 0, .506); }
        var src = mc.renderBuffers().bufferSource(); VertexConsumer b = src.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS)); PoseStack.Pose q = p.last(); int n = floor ? 8 : 16;
        for (int i = 0; i < n; i++) {
            long k = beat / (1 + i % 3); float j = calm ? 0 : (Lamps.hash(k * 53 + i, 23) - .5F) * (Lamps.hash(k, 24) < .3F ? .5F : .1F), al = come * all * (calm ? 1 : .35F + .65F * Lamps.hash(k * 17 + i, 25)); float lo = i / 8F - .5F, hi = lo + .125F, x0 = -.5F + j, x1 = .5F + j; int col = (int) (al * 255) << 24 | 0xFFF4D0;
            float v0 = s.getV(1 - i % 8 / 8F), v1 = s.getV(1 - (i % 8 + 1) / 8F), u0 = s.getU(0), u1 = s.getU(1);
            if (floor) { put(b, q, x0, 0, hi, u0, v1, col); put(b, q, x1, 0, hi, u1, v1, col); put(b, q, x1, 0, lo, u1, v0, col); put(b, q, x0, 0, lo, u0, v0, col); } else { put(b, q, x0, lo, 0, u0, v0, col); put(b, q, x1, lo, 0, u1, v0, col); put(b, q, x1, hi, 0, u1, v1, col); put(b, q, x0, hi, 0, u0, v1, col); }
        }
        src.endBatch(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS)); p.popPose();
    }
    private static void put(VertexConsumer b, PoseStack.Pose p, float x, float y, float z, float u, float v, int c) { b.addVertex(p, x, y, z).setColor(c).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0); }
}
