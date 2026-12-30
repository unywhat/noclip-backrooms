package dev.noclip.client;

import com.mojang.blaze3d.platform.*;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.noclip.*;
import dev.noclip.content.LightItem;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.joml.*;

@Mod(value = Noclip.ID, dist = Dist.CLIENT)
public class ClientSetup {
    /** Off for now, but the saved setting stays on. So nobody loses their shaders by closing the game in here. */
    private static void keepIris() {
        try { Object c = Class.forName("net.irisshaders.iris.Iris").getMethod("getIrisConfig").invoke(null); var on = c.getClass().getMethod("setShadersEnabled", boolean.class); on.invoke(c, true); c.getClass().getMethod("save").invoke(c); on.invoke(c, false); } catch (Throwable t) { Noclip.LOG.warn("Iris setting", t); }
    }
    static final KeyMapping LIGHT = new KeyMapping("key.noclip.light", InputConstants.KEY_G, "key.categories.noclip"), THROW = new KeyMapping("key.noclip.throw", InputConstants.KEY_R, "key.categories.noclip"); private static boolean started, iris; private static Boolean irisWas;

    public ClientSetup(IEventBus bus, ModContainer mod) {
        Net.client = Fx::receive; Cutscene.register(); SlipView.register(); mod.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new); iris = ModList.get().isLoaded("iris");
        bus.addListener((RegisterKeyMappingsEvent e) -> { e.register(LIGHT); e.register(THROW); }); bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> Noclip.LIFE.values().forEach(t -> e.registerEntityRenderer(t.get(), Creatures::new))); bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Noclip.id("overlay"), Fx::overlay));
        bus.addListener(Creatures::layers); NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderGuiEvent.Pre e) -> white(Minecraft.getInstance())); bus.addListener((RegisterDimensionSpecialEffectsEvent e) -> e.register(Noclip.id("backrooms"), new Look()));
        var g = NeoForge.EVENT_BUS; g.addListener(this::stage); g.addListener((ClientTickEvent.Post e) -> tick()); g.addListener(Fx::camera); g.addListener(this::hand);
        g.addListener((RenderFrameEvent.Pre e) -> { if (started) { if (!Pipeline.broken) Meshes.ahead(); GLx.pump(Minecraft.getInstance().level == null ? 14 : 8); } });
        g.addListener((ViewportEvent.RenderFog e) -> { if (Pipeline.on()) { e.setNearPlaneDistance(4000); e.setFarPlaneDistance(5000); e.setCanceled(true); } }); g.addListener((ViewportEvent.ComputeFogColor e) -> { if (Pipeline.on()) { e.setRed(0); e.setGreen(0); e.setBlue(0); } });
        g.addListener((RenderHighlightEvent.Block e) -> { if (Pipeline.on() && !Minecraft.getInstance().player.isCreative()) e.setCanceled(true); }); g.addListener((RenderBlockScreenEffectEvent e) -> { if (Pipeline.on() && e.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.WATER) e.setCanceled(true); });
        g.addListener((MovementInputUpdateEvent e) -> { if (Fx.down()) { var i = e.getInput(); i.forwardImpulse = i.leftImpulse = 0; i.jumping = false; } if (Fx.hiding) { var i = e.getInput(); i.forwardImpulse = i.leftImpulse = 0; i.jumping = false; if (i.shiftKeyDown && Minecraft.getInstance().player.tickCount % 5 == 0) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.Key(1)); } });
        g.addListener((InputEvent.InteractionKeyMappingTriggered e) -> { if (Fx.down()) { e.setCanceled(true); e.setSwingHand(false); } });
        g.addListener((ChunkEvent.Load e) -> { if (e.getLevel() instanceof ClientLevel l && Levels.of(l) != null) for (int i = l.getMinSection(); i < l.getMaxSection(); i++) LightVolume.dirty(e.getChunk().getPos().x, i, e.getChunk().getPos().z); });
        g.addListener((net.neoforged.neoforge.event.level.LevelEvent.Unload e) -> { if (e.getLevel() instanceof ClientLevel) LightVolume.clear(); });
    }
    /** Called by the mixin whenever a block changes. */
    public static void changed(ClientLevel l, net.minecraft.core.BlockPos p) { if (Levels.of(l) != null) LightVolume.dirty(SectionPos.blockToSectionCoord(p.getX()), SectionPos.blockToSectionCoord(p.getY()), SectionPos.blockToSectionCoord(p.getZ())); }

    private void tick() {
        Minecraft mc = Minecraft.getInstance(); if (!started && mc.getOverlay() == null) { started = true; try { Pipeline.init(); } catch (Throwable t) { Noclip.LOG.error("The renderer could not start", t); Pipeline.broken = true; } finally { GLx.restore(); } }
        while (LIGHT.consumeClick()) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.Key(0)); while (THROW.consumeClick()) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.Key(3)); if (Fx.down() && mc.player.tickCount % 4 == 0 && mc.options.keyUse.isDown() && Fx.kit()) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.Key(2)); Fx.tick(mc); Audio.tick(mc);
        if (iris) try { Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null), cfg = api.getClass().getMethod("getConfig").invoke(api); Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig"); boolean in = Levels.of(mc.level) != null, on = (boolean) c.getMethod("areShadersEnabled").invoke(cfg); if (in && on) { irisWas = true; c.getMethod("setShadersEnabledAndApply", boolean.class).invoke(cfg, false); keepIris(); } else if (!in && irisWas != null && mc.level != null) { irisWas = null; c.getMethod("setShadersEnabledAndApply", boolean.class).invoke(cfg, true); } } catch (Throwable t) { Noclip.LOG.warn("Iris", t); iris = false; }
    }
    private void stage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return; Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; float pt = e.getPartialTick().getGameTimeDeltaPartialTick(true); if (Levels.of(mc.level) != null) { held(mc, e.getCamera(), pt); Creatures.queue(mc, e.getCamera(), pt); }
        try { Pipeline.render(mc, e.getCamera(), new Matrix4f(e.getModelViewMatrix()), new Matrix4f(e.getProjectionMatrix()), pt); } catch (Throwable t) { Noclip.LOG.error("The renderer stopped", t); Pipeline.broken = true; GLx.restore(); mc.getMainRenderTarget().bindWrite(true); }
    }

    private static boolean dimmed; private static void white(Minecraft mc) { if (!dimmed) return; dimmed = false; LightTexture t = mc.gameRenderer.lightTexture(); for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) t.lightPixels.setPixelRGBA(j, i, -1); t.lightTexture.upload(); }
    // ------------------------------------------------------------------ things in hands
    private static float bobX, bobY, sway, swayP, lastYaw, lastPitch; private static final float[] up = {1, 1};
    static String mesh(ItemStack s) { return s.is(Noclip.FLASHLIGHT.get()) ? "flashlight" : s.is(Noclip.LANTERN.get()) ? "lantern_torch" : s.is(Noclip.CAMCORDER.get()) ? "video_camera" : null; }
    private void hand(RenderHandEvent e) { if (Pipeline.on() && mesh(e.getItemStack()) != null) e.setCanceled(true); }
    private static void held(Minecraft mc, Camera cam, float pt) {
        var p = mc.player; if (mc.options.getCameraType().isFirstPerson() && !p.isSpectator() && !mc.options.hideGui && !Fx.hiding && !Cutscene.on() && !SlipView.on()) for (InteractionHand h : InteractionHand.values()) {
            ItemStack s = p.getItemInHand(h); String m = mesh(s); if (m == null || m.equals("video_camera") && Pipeline.nv > .3F) continue; boolean right = h == InteractionHand.MAIN_HAND == (p.getMainArm() == HumanoidArm.RIGHT); float yaw = cam.getYRot(), pit = cam.getXRot(); sway = Mth.lerp(.12F, sway, Mth.clamp(Mth.wrapDegrees(yaw - lastYaw) * 2.2F, -14, 14)); swayP = Mth.lerp(.12F, swayP, Mth.clamp((pit - lastPitch) * 2.2F, -12, 12)); lastYaw = yaw; lastPitch = pit;
            float w = -(p.walkDist + (p.walkDist - p.walkDistO) * pt) * (float) java.lang.Math.PI, b = Mth.lerp(pt, p.oBob, p.bob); float x = (right ? 1 : -1) * .19F + Mth.sin(w) * b * .10F, y = -.155F - java.lang.Math.abs(Mth.cos(w) * b) * .10F, z = -.36F; double t = System.nanoTime() / 1e9; y += java.lang.Math.sin(t * 1.4) * .002; float sw = p.getAttackAnim(pt); y -= Mth.sin(sw * 3.14F) * .05F;
            Matrix4f q = new Matrix4f().rotation(cam.rotation()).translate(x, y, z).rotateY((float) java.lang.Math.toRadians((right ? 7 : -7) + sway)).rotateX((float) java.lang.Math.toRadians(4 + swayP)); grip(m, q); Vec3 c = cam.getPosition(); var d = Meshes.add(m, c.x, c.y, c.z, q); d.view = true;
        }
        for (var o : mc.level.players()) { if (o == p && mc.options.getCameraType().isFirstPerson() || o.isInvisible() || o.distanceToSqr(cam.getPosition()) > 1600) continue; for (InteractionHand h : InteractionHand.values()) { ItemStack s = o.getItemInHand(h); String m = mesh(s); if (m == null) continue; boolean right = h == InteractionHand.MAIN_HAND == (o.getMainArm() == HumanoidArm.RIGHT); Vec3 v = o.getViewVector(pt), side = new Vec3(-v.z, 0, v.x).normalize().scale(right ? .30 : -.30), at = o.getEyePosition(pt).add(side).add(0, -.42, 0).add(new Vec3(v.x, 0, v.z).normalize().scale(.42)); Matrix4f q = new Matrix4f().rotationY((float) java.lang.Math.toRadians(180 - o.getViewYRot(pt))).rotateX((float) java.lang.Math.toRadians(-o.getViewXRot(pt))); grip(m, q); var d = Meshes.add(m, at.x, at.y, at.z, q); d.glow = LightItem.on(s) ? 5 : 0; } }
        for (var x : mc.level.entitiesForRendering()) if (x instanceof net.minecraft.world.entity.item.ItemEntity i && mesh(i.getItem()) != null && x.distanceToSqr(cam.getPosition()) < 900) { Vec3 at = i.getPosition(pt); String m = mesh(i.getItem()); Matrix4f q = new Matrix4f().rotationY(-i.bobOffs - (float) java.lang.Math.PI / 2); grip(m, q); Meshes.add(m, at.x, at.y + .05, at.z, q).glow = LightItem.on(i.getItem()) ? 4 : 0; }
    }
    /** Turns a model so that its lens looks to -z. */
    private static void grip(String m, Matrix4f q) { switch (m) { case "flashlight" -> q.rotateY((float) java.lang.Math.PI); case "lantern_torch" -> q.rotateY((float) java.lang.Math.PI).translate(0, -.03F, 0); default -> q.rotateY((float) java.lang.Math.PI).scale(.9F); } }

    /** The game's own light picture: white while the level is drawn, right for the hand afterwards. */
    static void handLight(Minecraft mc, float b) { LightTexture t = mc.gameRenderer.lightTexture(); int v = (int) (b * 255), c = 0xFF000000 | v << 16 | v << 8 | v; for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) t.lightPixels.setPixelRGBA(j, i, c); t.lightTexture.upload(); t.updateLightTexture = true; dimmed = true; }

    static final class Look extends DimensionSpecialEffects {
        Look() { super(Float.NaN, false, SkyType.NONE, false, true); }
        @Override public Vec3 getBrightnessDependentFogColor(Vec3 c, float b) { return Vec3.ZERO; } @Override public boolean isFoggyAt(int x, int z) { return false; }
        @Override public void adjustLightmapColors(ClientLevel l, float pt, float sd, float fl, float sk, int x, int y, Vector3f c) { if (Pipeline.broken) c.set(.55F, .53F, .47F); else c.set(1, 1, 1); }
        @Override public boolean renderSky(ClientLevel l, int t, float pt, Matrix4f m, Camera c, Matrix4f p, boolean f, Runnable r) { return true; } @Override public boolean renderClouds(ClientLevel l, int t, float pt, PoseStack s, double x, double y, double z, Matrix4f m, Matrix4f p) { return true; } @Override public boolean renderSnowAndRain(ClientLevel l, int t, float pt, LightTexture lt, double x, double y, double z) { return true; } @Override public boolean tickRain(ClientLevel l, int t, Camera c) { return true; }
    }
}
