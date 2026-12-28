package dev.noclip;

import dev.noclip.entity.Creature;
import dev.noclip.entity.Creature.Kind;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;
import net.minecraft.world.phys.*;

/** Level !: one long hall, and everything that happens in it. Two ways through: they hunt, or they come to say goodbye. */
public final class RedHall {
    public static final int LEN = 500, CHECK = 246;
    // ------------------------------------------------------------------ its shape, also used by the generator
    /** Middle of the way. It bends, and the last part is straight. */
    public static int mid(int lane, int x) { return x < 24 ? 32 : 32 + (int) Math.round((Math.sin(x / 23.0 + lane) * 7 + Math.sin(x / 9.0 + lane * 2) * 3) * Math.min(1, (x - 24) / 40.0) * Mth.clamp((440 - x) / 50.0, 0, 1)); }
    public static boolean ward(int x) { return x >= 112 && x < 150; } public static boolean broken(int x) { return x >= 254 && x < 308; } public static boolean tall(int x) { return x >= 315 && x < 366; }
    public static int half(int x) { return ward(x) ? 7 : tall(x) ? 11 : 3; }
    /** Where to walk at this place, in the world. */
    public static Vec3 way(double x, double z, double off) { int a = Mth.clamp(Mth.floor(x), 1, LEN - 1), lane = Math.floorDiv(Mth.floor(z), 64); double o = Mth.clamp(off, -half(a) + 1, half(a) - 1); return new Vec3(a + .5, Levels.FLOOR, lane * 64 + mid(lane, a) + .5 + o); }

    // ------------------------------------------------------------------ what happens
    private static final class Run { int lane, age, on = -1, noise = 60, side = 80, more, step, next; boolean calm; double from, lead, last, front; final Set<Integer> done = new HashSet<>(); }
    private static final Map<Integer, Run> RUNS = new HashMap<>(); static void clear() { RUNS.clear(); }

    /** Somebody has come in. Friends come into the same hall. */
    static void enter(ServerLevel l, ServerPlayer p) {
        int lane = Math.floorDiv(p.getBlockZ(), 64); Run r = RUNS.get(lane); if (r != null && r.calm) { UUID u = p.getUUID(); Wanderer.of(p).walk = true; Director.later(l, 5, () -> { ServerPlayer q = l.getServer().getPlayerList().getPlayer(u); if (q != null && q.level() == l) Net.fx(q, Net.CALM, 1, 1); }); return; } if (r == null || people(l, r).stream().noneMatch(q -> q != p)) { for (Creature c : l.getEntitiesOfClass(Creature.class, box(lane), c -> true)) c.discard(); r = new Run(); r.lane = lane; r.from = r.lead = r.last = p.getX(); r.front = r.from - 14; r.next = (int) r.from + 14; RUNS.put(lane, r); }
        if (Story.complete(l, p)) { r.calm = true; Story.calm(l, p); }
    }
    /** Whoever falls on the quiet way goes on in the same hall. */
    static int same(ServerPlayer p) { Run r = Levels.of(p.level()) != null && Levels.of(p.level()).id.equals("level_run") ? RUNS.get(Math.floorDiv(p.getBlockZ(), 64)) : null; return r != null && r.calm ? r.lane : -1; }
    private static AABB box(int lane) { return new AABB(-8, 0, lane * 64, LEN + 8, 80, lane * 64 + 64); }
    private static List<ServerPlayer> people(ServerLevel l, Run r) { List<ServerPlayer> o = new ArrayList<>(); for (ServerPlayer p : l.players()) if (Math.floorDiv(p.getBlockZ(), 64) == r.lane && p.isAlive() && !p.isSpectator() && !p.isCreative()) o.add(p); return o; }

    static void tick(MinecraftServer s) {
        if (RUNS.isEmpty()) return; ServerLevel l = s.getLevel(Levels.get("level_run").key); if (l == null) return;
        for (Run r : List.copyOf(RUNS.values())) { if (l.players().stream().noneMatch(p -> Math.floorDiv(p.getBlockZ(), 64) == r.lane)) { RUNS.remove(r.lane); continue; } List<ServerPlayer> all = people(l, r); if (all.isEmpty() || Director.quiet) continue; r.age++; r.lead = 0; r.last = LEN; for (ServerPlayer p : all) { r.lead = Math.max(r.lead, p.getX()); r.last = Math.min(r.last, p.getX()); } if (r.calm) goodbye(l, r, all); else hunt(l, r, all); }
    }
    /** True once, when the first one gets this far. */
    private static boolean at(Run r, int x) { return r.lead >= x && r.from < x && r.done.add(x); }

    private static void hunt(ServerLevel l, Run r, List<ServerPlayer> all) {
        RandomSource n = l.random;
        if (r.on < 0) { if (r.age < 50 || r.age < 200 && r.lead < r.from + 12) return; r.on = 0; each(all, p -> { p.playNotifySound(Noclip.SOUND.get("power_down").get(), SoundSource.HOSTILE, 1.4F, .8F); Net.send(p, new Net.Out((float) r.last, r.lane * 64 + 32, 34, 26)); }); return; }
        r.on++; if (r.on < 26) return; for (ServerPlayer p : all) { Wanderer w = Wanderer.of(p); w.grace = 0; w.chased = Math.max(w.chased, 25); }
        if (r.on == 26) { Kind[] k = {Kind.HOWLER, Kind.HOUND, Kind.WRETCH, Kind.HOWLER}; for (int i = 0; i < k.length; i++) pack(l, r, k[i], r.last - 11 - i * 1.5, i - 1.5); sound(l, r.last - 10, r, 0, "howler_scream", 3.5F, .85F); sound(l, r.last - 8, r, 0, "bang", 3, .6F); shake(all, 34, .9F); each(all, p -> Actions.say(p, "run")); }
        dark(l, r, all, 15); if (--r.noise <= 0) { r.noise = 34 + n.nextInt(56); sound(l, r.last - 9 - n.nextInt(8), r, 0, new String[]{"howler_scream", "hound_bark", "wretch_scream", "metal_drag", "bang", "hound_bark"}[n.nextInt(6)], 2.8F, .75F + n.nextFloat() * .35F); }
        if (--r.side <= 0) { r.side = 26 + n.nextInt(60); double x = r.lead + n.nextInt(12) - 3; boolean b = n.nextInt(3) > 0; sound(l, x, r, n.nextBoolean() ? 9 : -9, b ? "bang" : n.nextBoolean() ? "door_slam" : "knock", 2, .6F + n.nextFloat() * .4F); if (b) shake(all, 7, .22F); }
        if (at(r, 64)) burst(l, r, all, Kind.HOUND, r.lead - 5, 2);
        if (at(r, 98)) hang(l, r, 131);
        if (at(r, 168)) { each(all, p -> { p.playNotifySound(Noclip.SOUND.get("power_down").get(), SoundSource.HOSTILE, 1.4F, .9F); Net.send(p, new Net.Out((float) r.lead + 16, r.lane * 64 + 32, 46, 120)); }); put(l, r, Kind.SMILER, r.lead + 24, l.random.nextBoolean() ? 2 : -2); }
        if (at(r, 212)) burst(l, r, all, Kind.WRETCH, r.lead - 5, -2);
        if (at(r, 252)) { shake(all, 60, .7F); sound(l, r.lead + 12, r, 0, "creak", 3, .5F); sound(l, r.lead + 18, r, 0, "bang", 3, .5F); }
        if (at(r, 334)) { burst(l, r, all, Kind.HOUND, r.lead - 7, 9); burst(l, r, all, Kind.HOUND, r.lead - 7, -9); sound(l, r.lead - 14, r, 0, "howler_scream", 3.5F, .7F); }
        if (at(r, 402)) { each(all, p -> p.playNotifySound(Noclip.SOUND.get("power_down").get(), SoundSource.HOSTILE, 1.5F, .6F)); pack(l, r, Kind.HOWLER, r.last - 11, 1); pack(l, r, Kind.WRETCH, r.last - 12, -1); shake(all, 40, .8F); }
        if (r.lead > 440 && r.on % 18 == 0) shake(all, 18, .3F);
        /* it is never over before the door */ if (r.more > 0) r.more--; else if (r.on % 20 == 0 && r.last > r.from + 16 && l.getEntitiesOfClass(Creature.class, box(r.lane), c -> c.runner && Math.abs(c.getX() - r.last) < 34).size() < 3) { r.more = 50; pack(l, r, n.nextBoolean() ? Kind.HOWLER : Kind.HOUND, r.last - 15, n.nextInt(3) - 1); }
    }

    /** For those who know all of it. Nobody runs. They stand along the way, and then they come along. */
    private static void goodbye(ServerLevel l, Run r, List<ServerPlayer> all) {
        RandomSource n = l.random; if (r.age < 60) return; for (ServerPlayer p : all) Wanderer.of(p).grace = 0; dark(l, r, all, 22); boolean moving = all.stream().anyMatch(p -> Wanderer.of(p).still < 5);
        if (moving && r.lead < 470 && ++r.step >= 11) { r.step = 0; sound(l, r.last - 11, r, n.nextInt(3) - 1, new String[]{"patient_step", "howler_step", "wretch_step"}[n.nextInt(3)], .5F + (float) r.lead / 700, .8F + n.nextFloat() * .25F); }
        if (--r.side <= 0) { r.side = 110 + n.nextInt(150); sound(l, r.lead + n.nextInt(14) - 7, r, n.nextBoolean() ? 6 : -6, new String[]{"whisper", "knock", "creak", "whisper", "metal_drag"}[n.nextInt(5)], 1.5F, .75F + n.nextFloat() * .3F); }
        if (r.lead + 30 > r.next && r.next < 312) { Kind[] k = {Kind.FACELING, Kind.WRETCH, Kind.HOUND, Kind.SKIN_STEALER, Kind.HOWLER, Kind.FACELING, Kind.PARTYGOER}; int i = r.next / 13; if (!broken(r.next)) stand(l, r, k[i % k.length], r.next, i % 2 == 0 ? half(r.next) - 1 : 1 - half(r.next), 1); r.next += 13; }
        if (at(r, 40)) each(all, p -> p.playNotifySound(Noclip.SOUND.get("near_loop").get(), SoundSource.AMBIENT, .5F, .8F));
        if (at(r, 168)) out(l, r, all, 110, () -> { double x = r.last; int i = 0; for (Creature c : l.getEntitiesOfClass(Creature.class, box(r.lane), c -> c.witness > 0)) { Vec3 v = way(x - 7 - i * 1.3, r.lane * 64 + 32, i % 3 * 2 - 2); BlockPos g = Director.ground(l, BlockPos.containing(v), 2); if (g != null) c.moveTo(v.x, g.getY(), v.z, -90, 0); c.witness = 2; i++; } sound(l, x - 6, r, 0, "patient_breath", 2, .8F); });
        if (at(r, 252)) { shake(all, 50, .4F); sound(l, r.lead + 14, r, 0, "creak", 2.5F, .5F); }
        if (at(r, 292)) { Kind[] k = {Kind.HOWLER, Kind.FACELING, Kind.WRETCH, Kind.PARTYGOER, Kind.SKIN_STEALER, Kind.HOUND}; for (int i = 0; i < 12; i++) stand(l, r, k[i / 2], 322 + i / 2 * 7, i % 2 == 0 ? 4 : -4, 1); }
        if (at(r, 342)) out(l, r, all, 64, () -> { sound(l, r.last - 10, r, 0, "howler_scream", 2.2F, .55F); shake(all, 50, .6F); for (Creature c : l.getEntitiesOfClass(Creature.class, box(r.lane), c -> c.witness == 1)) c.witness = 2; });
        if (at(r, 396)) voice(l, r, "voice_wait", 0); if (at(r, 414)) voice(l, r, "voice_here", 4); if (at(r, 430)) voice(l, r, "voice_come", -4);
        if (at(r, 466)) { for (Creature c : l.getEntitiesOfClass(Creature.class, box(r.lane), c -> c.witness > 0)) c.witness = 1; sound(l, r.last - 8, r, 0, "bang", 2.4F, .45F); each(all, p -> { p.playNotifySound(Noclip.SOUND.get("power_down").get(), SoundSource.AMBIENT, 1, .6F); Actions.say(p, "goodbye"); }); }
    }

    // ------------------------------------------------------------------ helpers
    private static void each(List<ServerPlayer> a, java.util.function.Consumer<ServerPlayer> f) { a.forEach(f); }
    private static void shake(List<ServerPlayer> a, int t, float p) { for (ServerPlayer q : a) Net.fx(q, Net.SHAKE, t, p); }
    private static void sound(ServerLevel l, double x, Run r, double off, String s, float v, float pitch) { int a = Mth.clamp(Mth.floor(x), 0, LEN); l.playSound(null, a + .5, Levels.FLOOR + 1.5, r.lane * 64 + mid(r.lane, a) + .5 + off, Noclip.SOUND.get(s).get(), SoundSource.HOSTILE, v, pitch); }
    private static void voice(ServerLevel l, Run r, String s, double off) { sound(l, r.last - 7, r, off, s, 1.6F, .9F); }
    /** The lamps die one after the other behind them. */
    private static void dark(ServerLevel l, Run r, List<ServerPlayer> all, int behind) { if (r.last - behind < r.front + 11) return; r.front += 11; int x = Math.max(0, (int) r.front); float z = r.lane * 64 + mid(r.lane, x) + .5F; for (ServerPlayer p : all) Net.send(p, new Net.Out(x, z, tall(x) ? 14 : 8, 20 * 240)); if (x > 0) sound(l, x, r, 0, "lamp_out", 2.4F, .8F + l.random.nextFloat() * .3F); }
    private static void out(ServerLevel l, Run r, List<ServerPlayer> all, int ticks, Runnable then) { for (ServerPlayer p : all) { p.playNotifySound(Noclip.SOUND.get("power_down").get(), SoundSource.AMBIENT, 1.2F, .8F); Net.send(p, new Net.Out((float) r.lead, r.lane * 64 + 32, 60, ticks)); } Director.later(l, ticks - 12, () -> { if (RUNS.get(r.lane) != r) return; then.run(); for (ServerPlayer p : people(l, r)) { Net.fx(p, Net.GLITCH, 10, .5F); p.playNotifySound(Noclip.SOUND.get("power_up").get(), SoundSource.AMBIENT, 1, .8F); } }); }
    private static Creature put(ServerLevel l, Run r, Kind k, double x, double off) {
        for (int i = 0; i < 9; i++) { double a = x - i * 1.5; if (a < 1) a = 1.5 + i * .3; Vec3 v = way(a, r.lane * 64 + 32, off); BlockPos b = Director.ground(l, BlockPos.containing(v), 2); if (b == null) continue; Creature c = Noclip.LIFE.get(k.id).get().create(l); if (c == null) return null; c.moveTo(v.x, b.getY(), v.z, -90, 0); if (i < 8 && !l.noCollision(c, c.getBoundingBox().deflate(.05))) continue; c.life = 20 * 400; l.addFreshEntity(c); return c; } return null;
    }
    private static Creature pack(ServerLevel l, Run r, Kind k, double x, double off) { Creature c = put(l, r, k, x, off); if (c != null) { c.runner = true; c.lane = (float) off; c.mood(Creature.Mood.CHASE); } return c; }
    private static void stand(ServerLevel l, Run r, Kind k, double x, double off, int how) { Creature c = put(l, r, k, x, off); if (c != null) { c.witness = how; c.lane = (float) off; } }
    private static void burst(ServerLevel l, Run r, List<ServerPlayer> all, Kind k, double x, double off) { sound(l, x, r, off, "door_slam", 3, .7F); sound(l, x, r, off, "bang", 3, .8F); shake(all, 16, .6F); if (pack(l, r, k, x, off) != null) sound(l, x, r, off, k == Kind.HOUND ? "hound_bark" : "wretch_scream", 2.6F, 1); }
    private static void hang(ServerLevel l, Run r, int x) { Creature c = put(l, r, Kind.CLUMP, x, l.random.nextBoolean() ? 5 : -5); if (c != null) c.setPos(c.getX(), Levels.FLOOR + 3 - Kind.CLUMP.height + .02, c.getZ()); }

    /** For tests. */ public static String shown() { StringBuilder b = new StringBuilder(); for (Run r : RUNS.values()) b.append("lane=").append(r.lane).append(r.calm ? " calm" : " hunt").append(" on=").append(r.on).append(" lead=").append((int) r.lead).append(" done=").append(new TreeSet<>(r.done)); return b.toString(); }
}
