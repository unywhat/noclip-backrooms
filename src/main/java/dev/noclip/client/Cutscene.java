package dev.noclip.client;

import dev.noclip.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** The camera of the endings. It flies on its own while the player waits somewhere safe, see Scenes. */
final class Cutscene {
    /** From t0 to t1: where the camera is and what it looks at, at the beginning and at the end. x y z, x y z */
    private record Shot(int t0, int t1, double[] a, double[] b) {}
    private record Line(int t0, int t1, String key) {}
    private record Cue(int t, String sound, float volume, float pitch) {}
    /** Moments when the eyes are closed: from, to. */
    private record Film(List<Shot> shots, List<Line> lines, List<Cue> cues, int[][] blinks) {}
    private static Shot s(int t0, int t1, double... p) { return new Shot(t0, t1, Arrays.copyOfRange(p, 0, 6), Arrays.copyOfRange(p, 6, 12)); }
    private static Line l(int t0, int t1, String k) { return new Line(t0, t1, "noclip.scene." + k); }
    private static Cue c(int t, String n, double v, double p) { return new Cue(t, n, (float) v, (float) p); }
    private static final double M = .5;
    private static final Map<String, Film> FILMS = Map.of(
        "home", new Film(List.of(s(0, 100, 2, 1.6, M, 33, 1.7, M, 14, 1.6, M, 33, 1.7, M), s(100, 145, 14, 1.6, M, 33, 1.7, M, 19, 1.6, M, 33, 2, M), s(145, 260, 17, 1.6, .9, 8, 1.6, M, 20.5, 1.6, .9, 8, 1.7, M)), List.of(l(20, 85, "home.0"), l(105, 145, "home.1"), l(168, 212, "home.2"), l(228, 256, "home.3")), List.of(c(6, "door_open", .9, .9), c(140, "patient_breath", .6, 1), c(200, "lamp_out", 1, .9), c(214, "lamp_out", 1, .7), c(224, "door_slam", .9, .9)), new int[0][]),
        "together", new Film(List.of(s(0, 95, 2.5, 1.4, 2.6, 6.5, 1.6, -3.5, 4.2, 1.5, 1.6, 7.5, 2, -3.5), s(95, 190, 10.6, 1.5, 2.8, 5.6, 1.5, -.8, 9.4, 1.5, 2.2, 5.4, 1.6, -1), s(190, 290, 10.2, 1.6, -2.6, 5.4, 1.4, 1.6, 9, 1.5, -2, 6, 1, .8)), List.of(l(16, 86, "together.0"), l(104, 180, "together.1"), l(192, 226, "together.2"), l(236, 280, "together.3")), List.of(c(8, "door_open", .6, 1), c(100, "patient_breath", .7, .9), c(222, "patient_gone", .8, 1)), new int[0][]),
        "woke", new Film(List.of(s(0, 150, 3.9, .95, M, 5.1, 3, .7, 3.9, .95, M, 5.1, 3, M), s(150, 205, 3.9, .95, M, 5.1, 3, M, 4.2, 1.5, M, 9, 1.5, M), s(205, 270, 4.2, 1.5, M, 9, 1.5, M, 7.3, 1.55, M, 9, 1.5, M)), List.of(l(24, 80, "woke.0"), l(118, 172, "woke.1"), l(206, 262, "woke.2")), List.of(c(10, "call_ring", .5, 1), c(66, "call_ring", .8, 1), c(120, "call_ring", 1, 1), c(212, "phone_up", .8, 1), c(226, "dial_tone", .7, 1)), new int[][]{{84, 118}, {140, 148}}),
        "checkout", new Film(List.of(s(0, 100, 6.6, 1.5, M, 3, 1.4, M, 9, 1.7, M, 2.4, 1.6, M), s(100, 215, 9, 1.7, M, 2.4, 1.6, M, 23.6, 1.6, M, 2.4, 1.4, M), s(215, 280, 23.6, 1.6, M, 2.4, 1.4, M, 23.8, 1.6, M, 2.4, 1.5, M)), List.of(l(20, 90, "checkout.0"), l(108, 178, "checkout.1"), l(240, 276, "checkout.2")), List.of(c(4, "sign", .9, 1), c(34, "host_bell", .9, 1), c(120, "lamp_out", .8, 1), c(146, "lamp_out", .9, .95), c(172, "lamp_out", 1, .9), c(198, "lamp_out", 1.1, .85), c(212, "elevator_ding", .9, 1), c(236, "door_slam", .6, .8)), new int[0][]),
        "stay", new Film(List.of(s(0, 180, 1, 1.5, 1.3, 5, 1.7, -1, 18, 1.5, 1.3, 22, 1.7, -1), s(180, 260, 22.4, 1.6, 1.4, 14, 1.6, -.6, 23.4, 1.6, 1.4, 12, 1.5, -.4)), List.of(l(20, 76, "stay.0"), l(92, 160, "stay.1"), l(188, 220, "stay.2"), l(232, 258, "stay.3")), List.of(c(14, "sign", .7, .8), c(44, "sign", .7, .9), c(70, "sign", .7, .8), c(94, "sign", .7, .85), c(118, "sign", .7, .8), c(146, "sign", .7, .9), c(218, "fall", .45, 1), c(222, "lamp_out", .6, 1), c(236, "lamp_out", .7, .9)), new int[0][]),
        "roots", new Film(List.of(s(0, 200, 11, 1.62, M, 20, 1.5, M, 11.6, .32, M, 17, .7, M), s(200, 260, 11.6, .32, M, 17, .7, M, 11.6, .12, M, 14, 5, M)), List.of(l(18, 74, "roots.0"), l(92, 158, "roots.1"), l(184, 240, "roots.2")), List.of(c(20, "whisper", .5, .8), c(120, "stealer_breath", .5, .7), c(190, "whisper", .8, .7)), new int[][]{{150, 160}}),
        "window", new Film(List.of(s(0, 122, 6, 1.6, M, 20, 5, M, 8.5, 1.6, M, 20, 6.5, M), s(122, 186, 8.5, 1.6, M, 20, 6.5, M, 22.4, 6.6, M, 27, 6.5, M), s(186, 290, 24, 6.7, M, 7.5, .9, M, 21.8, 6.6, M, 7.5, .9, M)), List.of(l(20, 84, "window.0"), l(96, 150, "window.1"), l(200, 270, "window.2")), List.of(c(24, "click", .8, 1), c(45, "click", .8, .95), c(66, "click", .8, 1.05), c(87, "click", .8, 1), c(108, "click", .8, .9), c(130, "choir", .5, .8)), new int[][]{{178, 192}}),
        "face", new Film(List.of(s(0, 150, 3.5, 1.6, M, 12, 1.55, M, 6.9, 1.6, M, 12, 1.6, M), s(150, 176, 6.9, 1.6, M, 12, 1.6, M, 6.9, 1.6, M, 9, 1.6, 2.6), s(176, 260, 7.4, 1.6, M, 1.2, 1.6, .9, 5.6, 1.6, M, 1.2, 1.6, .9)), List.of(l(16, 72, "face.0"), l(84, 146, "face.1"), l(186, 250, "face.2")), List.of(c(20, "drip", .7, 1), c(80, "drip", .7, .9), c(120, "glitch", .5, .9), c(150, "glitch", .5, .8), c(190, "stealer_breath", .5, .8)), new int[][]{{172, 180}}),
        "party", new Film(List.of(s(0, 190, 1.6, 1.45, M, 9, 1.4, M, 2.2, 1.4, M, 8, 1.6, M), s(190, 260, 2.2, 1.4, M, 8, 1.6, M, 2.3, 1.4, M, 4.2, 1.7, -1.4)), List.of(l(14, 62, "party.0"), l(90, 170, "party.1"), l(204, 252, "party.2")), List.of(c(10, "party_laugh", .5, .9), c(70, "lamp_out", .8, 1), c(126, "lamp_out", .9, .95), c(140, "party_laugh", .6, .8), c(182, "lamp_out", 1, .9), c(214, "eat", .8, .9), c(240, "party_laugh", .8, .7)), new int[0][]));

    /** What comes on later in a scene. The rest is found on the stage. */
    private static final Map<String, List<String>> LATER = Map.of("home", List.of("c_patient", "door_exit"), "together", List.of("c_patient", "window_lit"), "woke", List.of("day_bed", "nightstand", "desk_lamp", "payphone", "window_dark", "shelf_cabinet", "armchair", "door_white"), "checkout", List.of("c_host", "c_blank", "c_thin", "c_listener"), "stay", List.of("arrow"), "roots", List.of("bust", "roots", "weeds"), "window", List.of("c_blank", "window_lit"), "face", List.of("c_blank"), "party", List.of("c_guest"));
    /** Everything has its picture. Otherwise the first scene of a game would be half empty. */
    private static boolean dressed(Minecraft mc, BlockPos at) {
        Set<Meshes.Mesh> all = new HashSet<>(); for (String n : LATER.get(now.how())) all.add(Meshes.get(n)); for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, 0, -14), at.offset(40, 9, 14))) if (mc.level.getBlockState(p).getBlock() instanceof dev.noclip.content.PropBlock b) all.add(Meshes.prop(b.prop.id));
        boolean ok = true; for (Meshes.Mesh m : all) { if (!m.asked) m.ask(); ok &= m.ready; } GLx.restore(); return ok || Pipeline.broken;
    }

    private static Net.Scene now; private static Film film; private static Entity eye; private static int t, wait, held; private static boolean told;
    static boolean on() { return now != null; }

    static void begin(Net.Scene m) { end(); film = FILMS.get(m.how()); if (film == null) { PacketDistributor.sendToServer(new Net.Key(4)); return; } now = m; t = -1; wait = held = 0; told = false; Minecraft mc = Minecraft.getInstance(); if (mc.screen != null) mc.setScreen(null); }
    static void end() { Minecraft mc = Minecraft.getInstance(); if (now != null && mc.player != null && mc.getCameraEntity() == eye) mc.setCameraEntity(mc.player); now = null; film = null; eye = null; }

    static void register() {
        var g = NeoForge.EVENT_BUS; g.addListener((ClientTickEvent.Pre e) -> keys(Minecraft.getInstance())); g.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance())); g.addListener((RenderFrameEvent.Pre e) -> place(e.getPartialTick().getGameTimeDeltaPartialTick(true)));
        g.addListener((RenderGuiLayerEvent.Pre e) -> { if (on() && !e.getName().equals(Noclip.id("overlay"))) e.setCanceled(true); }); g.addListener((RenderHandEvent e) -> { if (on()) e.setCanceled(true); });
        g.addListener((MovementInputUpdateEvent e) -> { if (on()) { var i = e.getInput(); i.forwardImpulse = i.leftImpulse = 0; i.jumping = i.shiftKeyDown = false; } }); g.addListener((InputEvent.InteractionKeyMappingTriggered e) -> { if (on()) { e.setCanceled(true); e.setSwingHand(false); } });
    }
    /** Nobody loses anything by pressing a key now. */
    private static void keys(Minecraft mc) { if (!on()) return; for (KeyMapping k : new KeyMapping[]{mc.options.keyDrop, mc.options.keyInventory, mc.options.keySwapOffhand, mc.options.keyTogglePerspective, ClientSetup.LIGHT, ClientSetup.THROW}) while (k.consumeClick()) {} }
    private static void tick(Minecraft mc) {
        if (!on()) return; if (mc.level == null || mc.player == null) { end(); return; } if (mc.isPaused()) return; wait++;
        if (t < 0) { // black until the stage is there and lit
            BlockPos at = new BlockPos(now.x(), now.y(), now.z()); boolean here = Levels.of(mc.level) != null && mc.player.distanceToSqr(at.getX() + 12, at.getY(), at.getZ()) < 400; for (int x = -16; x <= 32 && here; x += 16) for (int z = -16; z <= 16 && here; z += 16) here = mc.level.getChunkSource().hasChunk(at.getX() + x >> 4, at.getZ() + z >> 4);
            if (here && eye == null) { eye = new Marker(EntityType.MARKER, mc.level); mc.setCameraEntity(eye); mc.options.setCameraType(CameraType.FIRST_PERSON); wait = 0; } if (eye != null && wait > 24 && (wait % 5 == 0 && dressed(mc, at)) || wait > 240) { t = 0; if (!told) PacketDistributor.sendToServer(new Net.Key(5)); told = true; } if (eye == null) return;
        } else t++;
        for (Cue c : film.cues) if (c.t == t) mc.getSoundManager().play(SimpleSoundInstance.forUI(Noclip.SOUND.get(c.sound).get(), c.pitch, c.volume)); if (t >= 0 && mc.options.keyShift.isDown() && held >= 0) { if (++held >= 24) { held = -1; PacketDistributor.sendToServer(new Net.Key(4)); t = now.ticks(); } } else if (held > 0) held--;
        if (t > now.ticks() + 100) end();
    }
    private static void place(float pt) {
        Minecraft mc = Minecraft.getInstance(); if (!on() || eye == null || mc.level == null) return; if (mc.getCameraEntity() != eye) mc.setCameraEntity(eye); if (mc.isPaused()) pt = 0; float f = Math.max(0, t + pt); Shot s = film.shots.get(film.shots.size() - 1); for (Shot q : film.shots) if (f < q.t1) { s = q; break; }
        double k = Mth.clamp((f - s.t0) / (s.t1 - s.t0), 0, 1); k = k * k * (3 - 2 * k); double[] v = new double[6]; for (int i = 0; i < 6; i++) v[i] = Mth.lerp(k, s.a[i], s.b[i]); Vec3 d = new Vec3(v[3] - v[0], v[4] - v[1], v[5] - v[2]); float yaw = (float) (Mth.atan2(d.z, d.x) * 57.2958) - 90, pit = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * 57.2958); double x = now.x() + v[0], y = now.y() + v[1], z = now.z() + v[2];
        eye.setPos(x, y, z); eye.xo = eye.xOld = x; eye.yo = eye.yOld = y; eye.zo = eye.zOld = z; eye.setYRot(yaw); eye.yRotO = yaw; eye.setXRot(pit); eye.xRotO = pit; eye.setYHeadRot(yaw);
    }
    private static float shut(float f) {
        if (t < 0) return 1; float a = Math.max(Mth.clamp(1 - f / 22, 0, 1), Mth.clamp((f - now.ticks() + 24) / 20, 0, 1)); for (int[] b : film.blinks) { float h = Math.min(7, (b[1] - b[0]) / 2F); a = Math.max(a, Mth.clamp(Math.min(f - b[0], b[1] - f) / h, 0, 1)); } return a;
    }
    static void overlay(GuiGraphics g, float pt) {
        if (!on()) return; Minecraft mc = Minecraft.getInstance(); int w = g.guiWidth(), h = g.guiHeight(), bar = h * 11 / 100; float f = Math.max(0, t + pt); int a = (int) (shut(f) * 255); if (a > 3) g.fill(0, 0, w, h, a << 24); g.fill(0, 0, w, bar, 0xFF000000); g.fill(0, h - bar, w, h, 0xFF000000); if (t < 0) return;
        for (Line l : film.lines) if (f > l.t0 && f < l.t1) { int al = (int) (Mth.clamp(Math.min(f - l.t0, l.t1 - f) / 9, 0, 1) * 255); if (al < 8) continue; var rows = mc.font.split(Component.translatable(l.key), w * 7 / 10); int y = h - bar - 8 - rows.size() * 10; for (var r : rows) { g.fill((w - mc.font.width(r)) / 2 - 4, y - 1, (w + mc.font.width(r)) / 2 + 4, y + 9, al * 5 / 9 << 24); g.drawString(mc.font, r, (w - mc.font.width(r)) / 2, y, al << 24 | 0xEDE8D8, true); y += 10; } }
        if (t < now.ticks() - 24 && (t < 110 || held > 0)) { Component c = Component.translatable("noclip.scene.skip", mc.options.keyShift.getTranslatedKeyMessage()); int x = w - mc.font.width(c) - 8, y = h - bar / 2 - 4; g.drawString(mc.font, c, x, y, 0x90B8B2A0, false); if (held > 0) g.fill(x, y + 10, x + mc.font.width(c) * held / 24, y + 11, 0xFFB8B2A0); }
    }
}
