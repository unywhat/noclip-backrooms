package dev.noclip.client;

import dev.noclip.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What happens to the screen and the ears of the player. */
final class Fx {
    static float sanity = 100, near = 99, fear, hurt, glow; static int dark, mood; static boolean under, hiding; private static int glitch, glitchMax, fade, fadeMax, shake, shakeMax, scare, titleAt; private static float glitchPower, shakePower; private static Entity scareBy; private static String title; private static int beat; private static Loop hum, chase, close;
    private static final RandomSource R = RandomSource.create();

    static void receive(CustomPacketPayload m) {
        Minecraft mc = Minecraft.getInstance();
        if (m instanceof Net.Slip s) { SlipView.receive(s); return; } if (m instanceof Net.Title n && SlipView.title(n.level())) { calm = false; Lamps.out = new float[0][]; fade = glitch = 0; return; }
        if (m instanceof Net.Scene s) { Cutscene.begin(s); mood = 0; dark = 0; fade = glitch = shake = scare = 0; hiding = false; return; } if (m instanceof Net.Title) { calm = false; Cutscene.end(); } if (m instanceof Net.Title) Lamps.out = new float[0][]; if (m instanceof Net.State s) { sanity = s.sanity(); dark = s.dark(); mood = s.chase(); hiding = s.hiding(); near = s.near(); }
        else if (m instanceof Net.Title t) { title = t.level(); titleAt = 0; fade = fadeMax = 12; if (Levels.get(t.level()) == null) { mood = 0; dark = 0; } }
        else if (m instanceof Net.Down d) { if (d.ticks() > 0) DOWN.put(d.id(), new float[]{d.ticks(), d.help()}); else DOWN.remove(d.id()); if (mc.level != null && mc.level.getEntity(d.id()) instanceof net.minecraft.world.entity.player.Player q) q.setForcedPose(d.ticks() > 0 ? Pose.SWIMMING : null); }
        else if (m instanceof Net.Out o && mc.level != null) { float[][] a = java.util.Arrays.copyOf(Lamps.out, Lamps.out.length + 1); a[a.length - 1] = new float[]{o.x(), o.z(), o.r(), o.ticks()}; Lamps.out = a; again(mc, a[a.length - 1]); }
        else if (m instanceof Net.Dial d) mc.setScreen(new DialScreen(d.known())); else if (m instanceof Net.Note n) mc.setScreen(new NoteScreen(n.number()));
        else if (m instanceof Net.Fx f) switch (f.kind()) {
            case Net.GLITCH -> { glitch = glitchMax = f.ticks(); glitchPower = f.power() * (Settings.FLASHES.get() ? .4F : 1); } case Net.FALL -> { fade = fadeMax = f.ticks(); glitch = glitchMax = f.ticks(); glitchPower = Settings.FLASHES.get() ? .35F : 1; } case Net.CALM -> calm = true; case Net.FADE -> fade = fadeMax = f.ticks(); case Net.SHAKE -> { shake = shakeMax = f.ticks(); shakePower = f.power(); }
            case Net.HIT, Net.SCARE -> { hurt = 1; shake = shakeMax = f.ticks(); shakePower = Settings.JUMPSCARES.get() ? 1.6F : .5F; if (f.kind() == Net.SCARE) { scare = f.ticks(); try { scareBy = mc.level == null ? null : mc.level.getEntity(Integer.parseInt(f.text())); } catch (NumberFormatException e) { scareBy = null; } if (Settings.JUMPSCARES.get()) mc.getSoundManager().play(SimpleSoundInstance.forUI(Noclip.SOUND.get("caught").get(), 1, 1)); glitch = glitchMax = 30; glitchPower = .7F; } } default -> {}
        }
    }
    static void title(String s) { title = s; titleAt = 0; }
    static void shake(int ticks, float power) { shake = shakeMax = ticks; shakePower = power; }
    private static void again(Minecraft mc, float[] o) { for (int x = Mth.floor(o[0] - o[2]) >> 4; x <= Mth.floor(o[0] + o[2]) >> 4; x++) for (int z = Mth.floor(o[1] - o[2]) >> 4; z <= Mth.floor(o[1] + o[2]) >> 4; z++) for (int y = mc.level.getMinSection(); y < mc.level.getMaxSection(); y++) LightVolume.dirty(x, y, z); }
    private static void lamps(Minecraft mc) { if (Lamps.out.length == 0) return; java.util.List<float[]> k = new java.util.ArrayList<>(), g = new java.util.ArrayList<>(); for (float[] o : Lamps.out) (--o[3] > 0 ? k : g).add(o); if (!g.isEmpty()) { Lamps.out = k.toArray(new float[0][]); g.forEach(o -> again(mc, o)); } }
    static final java.util.Map<Integer, float[]> DOWN = new java.util.HashMap<>(); static boolean kit() { var p = Minecraft.getInstance().player; return p != null && p.getInventory().countItem(Noclip.MEDKIT.get()) > 0; } static boolean calm; static boolean down() { var p = Minecraft.getInstance().player; return p != null && DOWN.containsKey(p.getId()); }
    static float glitch(float pt) { return glitch <= 0 ? (sanity < 25 ? .06F * (float) Math.max(0, Math.sin(System.nanoTime() / 1.3e9)) : 0) : glitchPower * Mth.clamp((glitch - pt) / glitchMax * 1.6F, 0, 1); }
    /** Dark at the end of a fall, and until the new place is ready. */
    static float fade(float pt) { if (fade <= 0) return 0; float t = 1 - (fade - pt) / fadeMax; return fadeMax <= 12 ? Mth.clamp(1 - t, 0, 1) : Mth.clamp(t * 2.2F - .5F, 0, 1); }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { title = null; DOWN.clear(); calm = false; Lamps.out = new float[0][]; hum = chase = close = null; mood = 0; dark = 0; fade = glitch = shake = scare = 0; hiding = false; Meshes.QUEUE.clear(); return; } if (mc.isPaused()) return; lamps(mc); Levels l = Levels.of(mc.level); if (glitch > 0) glitch--; if (fade > 0 && (fade > 3 || fadeMax <= 12)) fade--; if (shake > 0) shake--; if (scare > 0) scare--; else scareBy = null; if (title != null && ++titleAt > 130) title = null; if (dark > 0) dark--; hurt *= .92F; if (hurt < .01F) hurt = 0; fear += ((mood == 2 ? 1 : mood == 1 ? .4F : 0) - fear) * .08F;
        if (l == null) { if (hum != null) { hum.want = 0; hum = null; } if (chase != null) { chase.want = 0; chase = null; } if (close != null) { close.want = 0; close = null; } mood = 0; dark = 0; near = 99; hiding = false; if (fade > 0 && fade <= 3) fade = 0; return; }
        String h = calm ? "hum_hotel" : l.hum; if (hum == null || !hum.name.equals(h) || hum.isStopped()) { if (hum != null) hum.want = 0; mc.getSoundManager().play(hum = new Loop(h, SoundSource.AMBIENT)); } boolean red = l.id.equals("level_run") && !calm; hum.want = red ? mood == 2 ? 1 : .25F : (dark > 0 && !h.equals("hum_ocean") && !l.outdoor ? .12F : .75F) * (under ? .35F : 1);
        if (chase == null || chase.isStopped()) mc.getSoundManager().play(chase = new Loop("chase_loop", SoundSource.HOSTILE)); chase.want = mood == 2 ? red ? 1 : .85F : 0; if (close == null || close.isStopped()) mc.getSoundManager().play(close = new Loop("near_loop", SoundSource.HOSTILE)); close.want = mood == 1 ? Mth.clamp(1.2F - near / 13, 0, .8F) : 0;
        float stress = Math.max(mood == 2 ? 1 : mood == 1 ? .5F : 0, Mth.clamp((45 - sanity) / 45, 0, .8F)); if (stress > .15F && ++beat > 34 - stress * 20) { beat = 0; mc.getSoundManager().play(SimpleSoundInstance.forUI(Noclip.SOUND.get("heartbeat").get(), .95F + stress * .15F, stress * .7F)); } if (sanity < 30 && R.nextInt(400) == 0) { glitch = glitchMax = 12; glitchPower = .35F; }
    }
    static void camera(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance(); if (Levels.of(mc.level) == null && shake <= 0) return; float pt = (float) e.getPartialTick(); double t = System.nanoTime() / 1e9; if (shake > 0) { float k = shakePower * (shake - pt) / shakeMax * 2.2F; e.setYaw(e.getYaw() + (float) Math.sin(t * 61) * k); e.setPitch(e.getPitch() + (float) Math.sin(t * 53 + 1) * k); e.setRoll(e.getRoll() + (float) Math.sin(t * 47 + 2) * k * 1.4F); }
        e.setRoll(e.getRoll() + (float) (Math.sin(t * .7) * .25 + Math.sin(t * 1.9) * fear * .5)); e.setPitch(e.getPitch() + (float) (Math.sin(t * 1.1) * .18)); if (scareBy != null && mc.player != null) { Vec3 d = scareBy.getEyePosition(pt).subtract(mc.player.getEyePosition(pt)); e.setYaw((float) (Mth.atan2(d.z, d.x) * 57.2958) - 90 + (float) Math.sin(t * 60)); e.setPitch((float) (-Mth.atan2(d.y, d.horizontalDistance()) * 57.2958)); }
    }
    static void overlay(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance(); int w = g.guiWidth(), h = g.guiHeight(); Font f = mc.font; if (SlipView.on()) { SlipView.overlay(g, dt.getGameTimeDeltaPartialTick(true)); return; } if (Cutscene.on()) { Cutscene.overlay(g, dt.getGameTimeDeltaPartialTick(true)); return; }
        if (hiding && mc.options.getCameraType().isFirstPerson()) { int c = 0xF8060706; g.fill(0, 0, w, h * 30 / 100, c); g.fill(0, h * 72 / 100, w, h, c); for (int i = 1; i < 5; i++) { int y = h * 30 / 100 + i * h * 42 / 500; g.fill(0, y - h / 90, w, y + h / 60, c); } g.fill(0, 0, w * 12 / 100, h, c); g.fill(w * 88 / 100, 0, w, h, c); }
        if (Pipeline.nv > .5F) { boolean rec = System.currentTimeMillis() / 600 % 2 == 0; if (rec) g.fill(14, 14, 20, 20, 0xFFE02020); g.drawString(f, "REC", 24, 13, 0xFFE8E8E8, false); long s = mc.level == null ? 0 : mc.level.getGameTime() / 20; g.drawString(f, String.format("%02d:%02d:%02d", s / 3600 % 24, s / 60 % 60, s % 60), w - 60, 13, 0xFFE8E8E8, false); int c = 0x90E8E8E8, b = 26; g.fill(b, b, b + 24, b + 1, c); g.fill(b, b, b + 1, b + 16, c); g.fill(w - b - 24, b, w - b, b + 1, c); g.fill(w - b - 1, b, w - b, b + 16, c); g.fill(b, h - b, b + 24, h - b + 1, c); g.fill(b, h - b - 16, b + 1, h - b, c); g.fill(w - b - 24, h - b, w - b, h - b + 1, c); g.fill(w - b - 1, h - b - 16, w - b, h - b, c); }
        if (mc.player != null && !DOWN.isEmpty()) { float[] me = DOWN.get(mc.player.getId()); if (me != null) { float k = 1 - me[0] / 900F; int c = (int) (90 + k * 130) << 24 | 0x140000; g.fill(0, 0, w, h * 18 / 100, c); g.fill(0, h * 82 / 100, w, h, c); g.fill(0, h * 18 / 100, w, h * 82 / 100, (int) (40 + k * 120) << 24 | 0x200000); String s = Component.translatable(kit() ? "noclip.selfhelp" : "noclip.isdown", (int) Math.ceil(me[0] / 20)).getString(); g.drawString(f, s, (w - f.width(s)) / 2, h * 60 / 100, 0xFFE0D8C8, false); bar(g, w, h, me[1]); }
            else for (var e : DOWN.entrySet()) { Entity q = mc.level.getEntity(e.getKey()); if (q == null || q.distanceTo(mc.player) > 4) continue; String s = Component.translatable("noclip.helpup", q.getDisplayName()).getString(); g.drawString(f, s, (w - f.width(s)) / 2, h * 60 / 100, 0xFFE0D8C8, false); bar(g, w, h, e.getValue()[1]); break; } }
        if (title != null && titleAt > 14) { float t = titleAt + dt.getGameTimeDeltaPartialTick(true); float a = Mth.clamp((t - 14) / 16, 0, 1) * Mth.clamp((128 - t) / 24, 0, 1); int al = (int) (a * 255); if (al > 8) { Levels l = Levels.get(title); String n = l == null ? Component.translatable("noclip." + title).getString() : l.number, s = l == null ? Component.translatable("noclip." + title + ".sub").getString() : l.title, r = l == null ? "" : l.risk; int j = t < 24 || R.nextInt(26) == 0 ? R.nextInt(5) - 2 : 0; var p = g.pose(); p.pushPose(); p.translate(w / 2F + j, h * .36F, 0); p.scale(3, 3, 1); g.drawString(f, n, -f.width(n) / 2, 0, al << 24 | 0xF2EFE0, false); p.popPose(); g.fill(w / 2 - 60, (int) (h * .36F) + 31, w / 2 + 60, (int) (h * .36F) + 32, al / 2 << 24 | 0xF2EFE0); g.drawString(f, s, (w - f.width(s)) / 2, (int) (h * .36F) + 38, al << 24 | 0xCFC9B0, false); g.drawString(f, r, (w - f.width(r)) / 2, (int) (h * .36F) + 51, al * 3 / 4 << 24 | 0xB04838, false); } }
    }

    private static void bar(GuiGraphics g, int w, int h, float v) { int x = w / 2 - 40, y = h * 60 / 100 + 12; g.fill(x, y, x + 80, y + 3, 0x80000000); g.fill(x, y, x + (int) (80 * v), y + 3, 0xFFE0D8C8); }
    /** A sound that goes on and changes its volume slowly. */
    static final class Loop extends AbstractTickableSoundInstance { final String name; float want; Loop(String n, SoundSource s) { super(Noclip.SOUND.get(n).get(), s, SoundInstance.createUnseededRandom()); name = n; looping = true; delay = 0; volume = .001F; relative = true; attenuation = Attenuation.NONE; } @Override public void tick() { volume += Mth.clamp(want - volume, -.03F, .03F); if (want <= 0 && volume < .004F && !name.endsWith("_loop")) stop(); if (volume < .001F) volume = .0011F; } @Override public boolean canStartSilent() { return true; } }
}
