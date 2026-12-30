package dev.noclip.client;

import static org.lwjgl.opengl.GL33C.*;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.noclip.*;
import dev.noclip.content.LightItem;
import dev.noclip.entity.Creature;
import java.lang.Math;
import java.nio.ByteBuffer;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.*;

/** Takes over after the game has drawn the level: real materials, lamps, flashlights, haze, water, camera. */
final class Pipeline {
    private static GLx.Prog world, mesh, vol, water, bloom, fin; private static final GLx.Target hdr = new GLx.Target(GL_RGBA16F), vt = new GLx.Target(GL_RGBA16F), lit = new GLx.Target(GL_RGBA16F); private static final GLx.Target[] bl = new GLx.Target[6]; private static int meshFbo, meshTex, meshDepth, empty, albedo, normals; static boolean broken; private static int frame;
    static float power = 1, expo = 1, nv; private static final float[] mp = new float[384], mq = new float[384], ma = new float[384], ml = new float[384];
    static { for (int i = 0; i < 6; i++) bl[i] = new GLx.Target(GL_RGBA16F); }
    /** Is the picture ours right now? */
    static boolean on() { return !broken && Levels.of(Minecraft.getInstance().level) != null; }

    /** Reads all materials in the background, right after the start of the game. */
    static void init() {
        if (!org.lwjgl.opengl.GL.getCapabilities().OpenGL33) throw new IllegalStateException("OpenGL 3.3 is needed. Set earlyWindowControl = true in config/fml.toml, or update the graphics driver.");
        // Otherwise the driver reports from its own threads, Java adopts those, and the game can hang when it closes.
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL43.GL_DEBUG_OUTPUT);

        int n = Mats.ALL.size(); GLx.store(); albedo = array(n, false); normals = array(n, true);
        for (Mats.Mat m : Mats.ALL) { int l = m.id() - 1; GLx.later("mat/" + m.name() + "_a.jpg", false, p -> layer(albedo, l, p)); GLx.later("mat/" + m.name() + "_n.jpg", true, p -> layer(normals, l, p)); int i = m.id() * 4; mp[i] = m.tile(); mp[i + 1] = m.bump(); mp[i + 2] = m.gloss(); mp[i + 3] = m.wet(); if (m.skirt() != null) { System.arraycopy(m.skirt(), 0, mq, i, 3); mq[i + 3] = 1; } System.arraycopy(m.avg(), 0, ma, i, 3); ma[i + 3] = m.rough(); if (m.light() != null) for (int k = 0; k < 3; k++) ml[i + k] = m.light()[k] * m.light()[3]; }
        world = new GLx.Prog("quad.vsh", "world.fsh"); mesh = new GLx.Prog("mesh.vsh", "mesh.fsh"); vol = new GLx.Prog("quad.vsh", "vol.fsh"); water = new GLx.Prog("quad.vsh", "water.fsh"); bloom = new GLx.Prog("quad.vsh", "bloom.fsh"); fin = new GLx.Prog("quad.vsh", "final.fsh"); empty = glGenVertexArrays(); for (Creature.Kind k : Creature.Kind.values()) Meshes.get("c_" + k.id).ask(); for (String q : List.of("flashlight", "lantern_torch", "video_camera")) Meshes.get(q).ask();
    }
    private static int array(int n, boolean normal) { int t = glGenTextures(); glActiveTexture(GL_TEXTURE0); int old = glGetInteger(GL_TEXTURE_BINDING_2D_ARRAY); glBindTexture(GL_TEXTURE_2D_ARRAY, t); int f = !GLx.s3tc() ? GL_RGBA8 : normal ? GLx.DXT5 : GLx.DXT1; for (int l = 0, s = 1024; s > 0; l++, s >>= 1) glTexImage3D(GL_TEXTURE_2D_ARRAY, l, f, s, s, n, 0, GL_RGBA, GL_UNSIGNED_BYTE, (ByteBuffer) null); glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAX_LEVEL, 10); GLx.params(GL_TEXTURE_2D_ARRAY, GL_LINEAR_MIPMAP_LINEAR, GL_LINEAR, GL_REPEAT); GLx.aniso(GL_TEXTURE_2D_ARRAY); glBindTexture(GL_TEXTURE_2D_ARRAY, old); return t; }
    private static void layer(int t, int l, GLx.Pic p) { glBindTexture(GL_TEXTURE_2D_ARRAY, t); for (int i = 0; i < p.mips().length; i++) glTexSubImage3D(GL_TEXTURE_2D_ARRAY, i, 0, 0, l, Math.max(1, p.w() >> i), Math.max(1, p.h() >> i), 1, GL_RGBA, GL_UNSIGNED_BYTE, p.mips()[i]); glBindTexture(GL_TEXTURE_2D_ARRAY, 0); }

    // ------------------------------------------------------------------ flashlights
    private static final float[] lp = new float[32], ld = new float[32], lc = new float[32], ca = new float[160], cb = new float[160]; private static int nl, nc; private static final Vector3f aim = new Vector3f(0, 0, 1); private static long aimAt;
    private record Src(LivingEntity who, Vec3 pos, Vec3 dir, ItemStack item, double dist) {}
    private static void lights(ClientLevel l, LocalPlayer me, Camera cam, float pt, LightVolume.Result r) {
        nl = nc = 0; List<Src> s = new ArrayList<>(); Vec3 c = cam.getPosition(); boolean fp = !cam.isDetached() && cam.getEntity() == me;
        for (Entity e : l.entitiesForRendering()) {
            if (e.distanceToSqr(c) > 64 * 64) continue; if (e instanceof ItemEntity i && LightItem.flashlight(i.getItem()) && LightItem.on(i.getItem())) { float a = (i.getAge() + pt) / 20F * 0 + i.bobOffs; s.add(new Src(null, i.getPosition(pt).add(0, .12, 0), new Vec3(Math.cos(a), -.02, Math.sin(a)), i.getItem(), e.distanceTo(cam.getEntity()))); }
            if (e instanceof Player p && !(p == me && (Cutscene.on() || SlipView.on())) && !p.isSpectator() && p.isAlive()) { ItemStack it = LightItem.lit(p); if (!it.isEmpty()) {
                Vec3 eye = p.getEyePosition(pt), d = p.getViewVector(pt); if (p == me) { Vector3f t = d.toVector3f(); float k = 1 - (float) Math.exp(-14 * dt); aim.lerp(t, k).normalize(); d = new Vec3(aim); if (fp) eye = c; } boolean right = it == p.getMainHandItem() == (p.getMainArm() == HumanoidArm.RIGHT); Vec3 side = new Vec3(-d.z, 0, d.x).normalize().scale(right ? .24 : -.24); Vec3 o = eye.add(side).add(0, p == me && fp ? -.20 : -.45, 0).add(d.scale(p == me && fp ? .12 : .45)); if (p == me && fp) d = eye.add(d.scale(7)).subtract(o).normalize(); if (p.isVisuallySwimming()) o = eye.add(d.scale(.3)); s.add(new Src(p, o, d, it, p == me ? -1 : e.distanceTo(cam.getEntity()))); } }
        }
        s.sort(Comparator.comparingDouble(Src::dist)); float t = (l.getGameTime() % 100000 + pt) / 20F;
        for (Src q : s) {
            if (nl >= 7) break; boolean big = q.item.is(Noclip.LANTERN.get()); int ch = q.item.getOrDefault(Noclip.CHARGE.get(), 0); float k = big ? 46 : 32; long seed = q.who == null ? 1 : q.who.getId(); float near = q.who == me ? Fx.near : 99; if (ch < 60) k *= .35F + .65F * Lamps.flicker(seed, l.getGameTime()) * (.4F + ch / 100F); if (near < 9 && Fx.mood > 0) { float h = Lamps.hash(seed, (long) (t * 14)); if (h < .22F * (1 - near / 9) + .05F) k *= .12F; }
            light(q.pos, q.dir, r, big ? 46 : 36, big ? .84F : .895F, k, k * .93F, k * .80F, 0);
        }
        if (nv > .01F && nl < 8) light(c, cam.getEntity().getViewVector(pt), r, 26, 0, 5 * nv, 5 * nv, 5 * nv, 1);
        if (nl < 8 && Fx.glow > 0) light(c, Vec3.ZERO, r, 6, 0, Fx.glow, Fx.glow, Fx.glow, 1);
        /* lamps that look at somebody */ for (Entity e : l.entitiesForRendering()) if (e instanceof Creature w && w.kind == Creature.Kind.WATCH && nl < 7 && w.distanceToSqr(c) < 60 * 60) { float y = Mth.rotLerp(pt, w.yHeadRotO, w.yHeadRot); Vec3 f = Vec3.directionFromRotation(24, y), h = Vec3.directionFromRotation(0, y), p = w.getPosition(pt).add(h.x * .55, 3.35, h.z * .55); boolean red = w.mood() == Creature.Mood.SPECIAL, off = w.mood() == Creature.Mood.FLEE; float k = off ? 0 : red ? 30 + 22 * (float) Math.sin(t * 9) : w.mood() == Creature.Mood.ALERT ? 40 : 24; if (k > 0) light(p, f, r, 26, .90F, k, k * (red ? .10F : .74F), k * (red ? .06F : .42F), 0); }
        // who throws shadows
        for (Entity e : l.entitiesForRendering()) { if (!(e instanceof LivingEntity le) || e.isInvisible() || e.isSpectator() || e.distanceToSqr(c) > 40 * 40 || nc > 34) continue; int own = 0; for (int i = 0; i < Math.min(nl, s.size()); i++) if (s.get(i).who == e) own = i + 1; if (e == me && fp && own == 0 && s.stream().noneMatch(q -> q.who != me)) continue; Vec3 p = le.getPosition(pt); double ox = p.x - r.ox, oy = p.y - r.oy, oz = p.z - r.oz;
            if (e instanceof Creature cr) { for (float[] b : Creatures.capsules(cr, pt)) if (nc < 40) cap(ox + b[0], oy + b[1], oz + b[2], ox + b[3], oy + b[4], oz + b[5], b[6], own); }
            else { float w = le.getBbWidth() * .42F, h = le.getBbHeight(); if (le instanceof Player) { float y = (float) Math.toRadians(Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot)); double cx = Math.cos(y) * .12, cz = Math.sin(y) * .12; cap(ox, oy + h * .52, oz, ox, oy + h * .72, oz, .21F, own); cap(ox, oy + h * .92, oz, ox, oy + h * .94, oz, .15F, own); cap(ox + cx, oy + .08, oz + cz, ox + cx, oy + h * .5, oz + cz, .085F, own); cap(ox - cx, oy + .08, oz - cz, ox - cx, oy + h * .5, oz - cz, .085F, own); } else cap(ox, oy + w, oz, ox, oy + Math.max(w, h - w), oz, w, own); } }
    }
    private static void light(Vec3 p, Vec3 d, LightVolume.Result r, float range, float edge, float a, float b, float c, float kind) { int i = nl++ * 4; lp[i] = (float) (p.x - r.ox); lp[i + 1] = (float) (p.y - r.oy); lp[i + 2] = (float) (p.z - r.oz); lp[i + 3] = range; ld[i] = (float) d.x; ld[i + 1] = (float) d.y; ld[i + 2] = (float) d.z; ld[i + 3] = edge; lc[i] = a; lc[i + 1] = b; lc[i + 2] = c; lc[i + 3] = kind; }
    private static void cap(double x, double y, double z, double X, double Y, double Z, float rad, int own) { int i = nc++ * 4; ca[i] = (float) x; ca[i + 1] = (float) y; ca[i + 2] = (float) z; ca[i + 3] = rad; cb[i] = (float) X; cb[i + 1] = (float) Y; cb[i + 2] = (float) Z; cb[i + 3] = own; }

    private static float dt; private static long lastFrame; private static final Matrix4f vp = new Matrix4f(), inv = new Matrix4f(); private static final Vector3f cg = new Vector3f();
    private static void common(GLx.Prog p, Levels lv, LightVolume.Result r, float time) {
        p.use(); p.tex("uAmb", 0, GL_TEXTURE_3D, LightVolume.tAmb); p.tex("uDir", 1, GL_TEXTURE_3D, LightVolume.tDir); p.tex("uDirV", 2, GL_TEXTURE_3D, LightVolume.tDirV); p.tex("uVox", 3, GL_TEXTURE_3D, LightVolume.tVox); p.f("uCam", cg.x, cg.y, cg.z); p.f("uGrid", LightVolume.W, LightVolume.H, LightVolume.W); p.f("uOrg", Math.floorMod(r.ox, 240), Math.floorMod(r.oy, 240), Math.floorMod(r.oz, 240)); p.f("uTime", time); p.f("uExpo", expo); p.f("uPower", power); p.f("uFogC", lv.fog[0], lv.fog[1], lv.fog[2], lv.haze); p.f("uSky", lv.sky); p.f("uSunC", lv.sunColor); float[] s = lv.sunDir; float q = (float) Math.sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2]); p.f("uSunD", s[0] / q, s[1] / q, s[2] / q); p.f("uOutdoor", lv.outdoor ? 1 : 0);
        int n = Mats.ALL.size() + 1; p.v4("uMatP", mp, n); p.v4("uMatQ", mq, n); p.v4("uMatA", ma, n); p.v4("uMatL", ml, n); p.f("uFloorY", lv.skirt ? Levels.FLOOR - r.oy : -999); p.f("uWaterY", lv.water > 0 ? lv.water - r.oy - .12F : -999); p.i("uNL", nl); p.v4("uLP", lp, nl); p.v4("uLD", ld, nl); p.v4("uLC", lc, nl); p.i("uNC", nc); p.v4("uCA", ca, nc); p.v4("uCB", cb, nc);
    }
    private static void quad() { glBindVertexArray(empty); glDrawArrays(GL_TRIANGLES, 0, 3); }

    static void render(Minecraft mc, Camera cam, Matrix4f mv, Matrix4f proj, float pt) {
        ClientLevel l = mc.level; Levels lv = Levels.of(l); if (lv == null || broken) { Meshes.QUEUE.clear(); return; } long now = System.nanoTime(); dt = Math.min(.1F, (now - lastFrame) / 1e9F); lastFrame = now; Vec3 c = cam.getPosition(); RenderTarget main = mc.getMainRenderTarget();
        LightVolume.frame(l, c.x, c.y, c.z); LightVolume.Result r = LightVolume.now; if (r == null || world == null) { Meshes.QUEUE.clear(); main.bindWrite(true); RenderSystem.clearColor(0, 0, 0, 1); RenderSystem.clear(GL_COLOR_BUFFER_BIT, false); return; }
        int w = main.width, h = main.height; cg.set((float) (c.x - r.ox), (float) (c.y - r.oy), (float) (c.z - r.oz)); vp.set(proj).mul(mv); inv.set(vp).invert(); float time = (float) ((l.getGameTime() % 72000 + pt) / 20.0); frame++; adapt(mc, lv, c, cam); lights(l, mc.player, cam, pt, r); boolean under = lv.water > 0 && c.y < lv.water - .12 && l.getFluidState(cam.getBlockPosition()).isSource(); Fx.under = under;
        GlStateManager._disableBlend(); GlStateManager._disableDepthTest(); GlStateManager._depthMask(false); GlStateManager._disableCull(); GlStateManager._colorMask(true, true, true, true); GlStateManager._disableScissorTest(); hdr.size(w, h); lit.size(w, h); float bs = Settings.SCALE.get().floatValue(); vt.size(Math.max(64, (int) (w * bs)), Math.max(64, (int) (h * bs))); for (int i = 0; i < 6; i++) bl[i].size(Math.max(2, w >> i + 1), Math.max(2, h >> i + 1)); glPolygonMode(GL_FRONT_AND_BACK, GL_FILL); boolean srgb = glIsEnabled(GL_FRAMEBUFFER_SRGB); if (srgb) glDisable(GL_FRAMEBUFFER_SRGB);
        int depth = main.getDepthTextureId();
        // 1 everything the game has drawn
        hdr.bind(); common(world, lv, r, time); world.tex("uColor", 4, GL_TEXTURE_2D, main.getColorTextureId()); world.tex("uDepth", 5, GL_TEXTURE_2D, depth); world.tex("uAlb", 6, GL_TEXTURE_2D_ARRAY, albedo); world.tex("uNrm", 7, GL_TEXTURE_2D_ARRAY, normals); world.m("uInv", inv); world.f("uRes", w, h); world.f("uSkyTop", lv.skyTop); world.f("uSkyLow", lv.skyLow); if (DBG && frame % 120 == 0) { main.bindRead(); glBindFramebuffer(GL_FRAMEBUFFER, main.frameBufferId); probe("main"); hdr.bind(); Noclip.LOG.info("probe expo {} power {} cg {} nl {} light {} fade {}", expo, power, cg, nl, LightVolume.brightness(c.x, c.y, c.z), Fx.fade(pt)); } world.i("uSkyMode", lv.skyMode); quad(); probe("world");
        // 2 props and creatures, straight into the light
        if (meshFbo == 0) meshFbo = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, meshFbo); { /* every frame: after a resize the new pictures can have the old numbers */ glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, meshTex = hdr.tex, 0); glFramebufferTexture2D(GL_FRAMEBUFFER, main.isStencilEnabled() ? GL_DEPTH_STENCIL_ATTACHMENT : GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, meshDepth = depth, 0); } glActiveTexture(GL_TEXTURE5); glBindTexture(GL_TEXTURE_2D, 0); glActiveTexture(GL_TEXTURE4); glBindTexture(GL_TEXTURE_2D, 0); glViewport(0, 0, w, h); glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDepthMask(true); common(mesh, lv, r, time); mesh.m("uVP", vp); mesh.f("uCam2", cg.x, cg.y, cg.z); mesh.f("uTime2", time); mesh.f("uZ", 0);
        FrustumIntersection fr = new FrustumIntersection(vp); Meshes.props(mesh, r, cg, fr, false); Meshes.queued(mesh, r.ox, r.oy, r.oz, false); glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ZERO); glDepthMask(false); glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(-1, -1); Meshes.props(mesh, r, cg, fr, true); glDisable(GL_POLYGON_OFFSET_FILL); glDisable(GL_BLEND); glDepthMask(true);
        glDisable(GL_DEPTH_TEST); glDepthMask(false);
        probe("mesh");
        // 3 haze
        vt.bind(); common(vol, lv, r, time); vol.tex("uDepth", 5, GL_TEXTURE_2D, depth); vol.m("uInv", inv); vol.f("uFrame", frame % 64); vol.f("uUnder", under ? 1 : 0); quad();
        probe("vol");
        // 4 water, and all of it together
        lit.bind(); common(water, lv, r, time); water.tex("uHdr", 4, GL_TEXTURE_2D, hdr.tex); water.tex("uDepth", 5, GL_TEXTURE_2D, depth); water.tex("uAlb", 6, GL_TEXTURE_2D_ARRAY, albedo); water.tex("uVol", 8, GL_TEXTURE_2D, vt.tex); water.m("uInv", inv); water.m("uVP", vp); water.f("uRes", w, h); water.f("uSkyLow", lv.skyLow); boolean pool = lv.id.equals("level_37") || lv.id.equals("level_33"); if (pool) water.f("uWCol", .16F, .045F, .035F); else water.f("uWCol", .32F, .13F, .10F); water.f("uUnder", under ? 1 : 0); water.f("uWave", pool ? .55F : 1.5F); quad();
        probe("lit");
        // 4b things in the own hands, always in front
        view(mc, cam, lv, r, time, w, h, pt);
        // 5 glow
        bloom.use(); glActiveTexture(GL_TEXTURE4); for (int i = 0; i < 6; i++) { bl[i].bind(); bloom.tex("uSrc", 4, GL_TEXTURE_2D, i == 0 ? lit.tex : bl[i - 1].tex); bloom.i("uMode", i == 0 ? 0 : 1); bloom.f("uMix", 1); quad(); } glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE); for (int i = 4; i >= 0; i--) { bl[i].bind(); bloom.tex("uSrc", 4, GL_TEXTURE_2D, bl[i + 1].tex); bloom.i("uMode", 1); quad(); } glDisable(GL_BLEND);
        // 6 the camera
        GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER, main.frameBufferId); glViewport(0, 0, w, h); fin.use(); fin.tex("uHdr", 4, GL_TEXTURE_2D, lit.tex); fin.tex("uBloom", 9, GL_TEXTURE_2D, bl[0].tex); fin.f("uRes", w, h); fin.f("uTime", time); fin.f("uGrain", Settings.GRAIN.get().floatValue() * (1 + nv)); fin.f("uTape", Math.max(Settings.TAPE.get().floatValue(), nv)); fin.f("uGlitch", Fx.glitch(pt)); fin.f("uFade", Fx.fade(pt)); fin.f("uDread", Mth.clamp((45 - Fx.sanity) / 60F, 0, .75F) + Fx.fear * .3F); fin.f("uHurt", Fx.hurt); fin.f("uDark", Mth.clamp(expo - 1, 0, 1)); fin.f("uUnder", under ? 1 : 0); fin.f("uNV", nv); quad(); probe("final");
        if (srgb) glEnable(GL_FRAMEBUFFER_SRGB); GLx.restore(); GlStateManager._depthMask(true); glDepthMask(true); GlStateManager._enableDepthTest(); glEnable(GL_DEPTH_TEST); GlStateManager._depthFunc(GL_LEQUAL); glDepthFunc(GL_LEQUAL); GlStateManager._enableCull(); glEnable(GL_CULL_FACE); GlStateManager._disableBlend(); glDisable(GL_BLEND); RenderSystem.defaultBlendFunc(); main.bindWrite(true); Meshes.QUEUE.clear();
        ClientSetup.handLight(mc, Mth.clamp((float) Math.sqrt(LightVolume.brightness(c.x, c.y, c.z) * power * expo * 1.3) + (nl > 0 ? .16F : 0), .02F, 1));
    }

    private static void view(Minecraft mc, Camera cam, Levels lv, LightVolume.Result r, float time, int w, int h, float pt) {
        boolean any = false; for (Meshes.Draw d : Meshes.QUEUE) any |= d.view; if (!any) return; int old = meshTex; glBindFramebuffer(GL_FRAMEBUFFER, meshFbo); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, lit.tex, 0); glActiveTexture(GL_TEXTURE4); glBindTexture(GL_TEXTURE_2D, 0); glActiveTexture(GL_TEXTURE5); glBindTexture(GL_TEXTURE_2D, 0); glViewport(0, 0, w, h); glEnable(GL_DEPTH_TEST); glDepthMask(true); common(mesh, lv, r, time);
        Matrix4f v = new Matrix4f().perspective((float) Math.toRadians(58), w / (float) h, .02F, 20).mul(new Matrix4f().rotation(cam.rotation().conjugate(new Quaternionf()))); mesh.m("uVP", v); mesh.f("uCam2", cg.x, cg.y, cg.z); mesh.f("uZ", 1); Meshes.queued(mesh, r.ox, r.oy, r.oz, true); glDisable(GL_DEPTH_TEST); glDepthMask(false); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, old, 0);
    }

    /** Lamps going out and on, eyes getting used to the dark. */
    private static void adapt(Minecraft mc, Levels lv, Vec3 c, Camera cam) {
        float want = Fx.dark > 0 ? 0 : 1; if (power != want) { power += Math.signum(want - power) * dt * (want == 0 ? 1.6F : .8F); power = Mth.clamp(power, 0, 1); }
        Vec3 d = new Vec3(cam.getLookVector()); float s = 0; for (int i = 0; i < 4; i++) { Vec3 p = c.add(d.scale(i * 2.5)); s += Math.max(LightVolume.brightness(p.x, p.y, p.z), 0) * power; } s /= 4; if (nl > 0) s += .16F; float e = Mth.clamp(.40F / (s + .16F), .13F, 2.3F) * lv.exposure * Settings.BRIGHT.get().floatValue(); expo += (e - expo) * (1 - (float) Math.exp(-dt * (e > expo ? .7 : 2.6))); boolean cam2 = mc.player != null && (LightItem.on(mc.player.getMainHandItem()) && mc.player.getMainHandItem().is(Noclip.CAMCORDER.get()) || LightItem.on(mc.player.getOffhandItem()) && mc.player.getOffhandItem().is(Noclip.CAMCORDER.get())); nv = Mth.clamp(nv + (cam2 ? 1 : -1) * dt * 4, 0, 1);
    }
    private static final boolean DBG = System.getenv("NCDBG") != null; private static void probe(String n) { if (!DBG || frame % 120 != 0) return; float[] f = new float[4]; int[] v = new int[4]; glGetIntegerv(GL_VIEWPORT, v); StringBuilder b = new StringBuilder(); for (int i = 1; i < 4; i++) { glReadPixels(v[2] * i / 4, v[3] * i / 4, 1, 1, GL_RGBA, GL_FLOAT, f); b.append(Arrays.toString(f)); } Noclip.LOG.info("probe {} err {} {}", n, glGetError(), b); }
    static float shownPower() { return power; }
}
