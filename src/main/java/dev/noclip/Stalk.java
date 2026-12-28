package dev.noclip;

import dev.noclip.content.*;
import dev.noclip.entity.Creature;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** One of them goes with you, through every level. Seldom seen. It learns what somebody does, and gets bolder. */
public final class Stalk {
    public enum Act { GLIMPSE, PEEK, FOLLOW, BEHIND, CHASE, LOCKER, HOME, CROSS }
    /** Somewhere with height: other floors, balconies, the far end. */ static boolean big(Wanderer w) { return w.zone != null && w.zone.h() >= 14; }

    /** Once per tick for every player inside. */
    static void tick(ServerLevel sl, Levels l, ServerPlayer p, Wanderer w) {
        learn(p, w); if (w.free || w.down > 0 || Rooms.safe(p) || w.chased > 0 || w.grace > 0 || Settings.STALKER.get() <= 0 || l.id.equals("level_7") || l.id.equals("level_fun") || Transit.travelling(p)) return;
        if (w.hiding != null) { if (++w.inside == 50 && w.bold > .2F && w.hides > 2.5F && sl.random.nextFloat() < .25F + w.bold * .5F) visit(sl, p, Act.LOCKER); } else w.inside = 0;
        if (--w.visit > 0) return; Act a = pick(w, sl.random); boolean ok = visit(sl, p, a); w.visit = ok ? pause(w, sl.random) : 80; if (ok) w.bold = Math.min(1, w.bold + .025F);
    }
    static int pause(Wanderer w, RandomSource r) { return (int) (20 * 60 * Mth.lerp(w.bold, 6.5F, 3.2F) * (.65F + r.nextFloat() * .7F) / Math.max(.05, Settings.STALKER.get())); }

    private static void learn(ServerPlayer p, Wanderer w) {
        if (p.tickCount % 10 != 0) return; float d = Math.abs(Mth.wrapDegrees(p.getYRot() - w.yaw)); w.yaw = p.getYRot(); if (d > 110) w.looks = Math.min(12, w.looks + 1); if (w.noise > .75F) w.runs = Math.min(12, w.runs + .04F); w.looks *= .9995F; w.runs *= .9995F; w.hides *= .9999F;
    }
    private static Act pick(Wanderer w, RandomSource r) {
        float watch = w.looks / 12, x = big(w) ? 5 : 0, a = big(w) ? 6 : 3, b = 3.5F, c = w.bold > .12F ? 3.2F * (1 - watch) + 1 : 0, d = w.bold > .42F ? 1.3F + watch : 0, e = w.bold > .5F && w.chases == 0 ? 9 : w.bold > .6F ? .9F + w.runs / 12 : 0, q = r.nextFloat() * (a + b + c + d + e + x); if ((q -= x) < 0) return Act.CROSS;
        return (q -= a) < 0 ? Act.GLIMPSE : (q -= b) < 0 ? Act.PEEK : (q -= c) < 0 ? Act.FOLLOW : (q - d) < 0 ? Act.BEHIND : Act.CHASE;
    }

    /** False: there is no good place for it right now. */
    public static boolean visit(ServerLevel sl, ServerPlayer p, Act a) {
        if (!sl.getEntitiesOfClass(Creature.class, new AABB(p.blockPosition()).inflate(80), c -> c.kind == Creature.Kind.PATIENT || c.mood() == Creature.Mood.CHASE).isEmpty()) return false; RandomSource r = sl.random; boolean big = big(Wanderer.of(p)); Vec3 eye = p.getEyePosition(), look = Vec3.directionFromRotation(0, p.getYRot());
        for (int i = 0; i < 160; i++) {
            double lo = switch (a) { case BEHIND -> 2.2; case FOLLOW -> 13; case LOCKER -> 9; case CHASE -> 20; case CROSS -> 22; default -> 13; }, hi = switch (a) { case BEHIND -> 3.6; case FOLLOW -> 24; case LOCKER -> 20; case CHASE -> 34; case CROSS -> 44; default -> big ? 44 : 32; }, t = r.nextDouble() * 6.2832, d = lo + r.nextDouble() * (hi - lo);
            if (a == Act.HOME) { BlockPos h = Director.ground(sl, BlockPos.containing(p.getX() - 2.5, p.getY(), p.getZ() + r.nextInt(3) - 1), 1); if (h == null) continue; return make(sl, p, a, Vec3.atBottomCenterOf(h), Vec3.atBottomCenterOf(h)) != null; }
            BlockPos b = Director.ground(sl, BlockPos.containing(p.getX() + Math.cos(t) * d, p.getY() + (big && a.ordinal() < 2 && i < 120 ? LEVELS[r.nextInt(LEVELS.length)] : 0), p.getZ() + Math.sin(t) * d), a == Act.BEHIND ? 1 : 4); if (b == null || !roomy(sl, b)) continue; Vec3 at = Vec3.atBottomCenterOf(b); double dot = look.dot(at.subtract(p.position()).multiply(1, 0, 1).normalize()); boolean seen = clear(sl, p, eye, at);
            if (a == Act.CROSS) { // walks from one side to the other, far away
                if (anybody(sl, b)) continue; Vec3 v = p.position().subtract(at).multiply(1, 0, 1).normalize(), side = new Vec3(-v.z, 0, v.x).scale(r.nextBoolean() ? 1 : -1); BlockPos g = Director.ground(sl, BlockPos.containing(at.add(side.scale(16 + r.nextInt(14)))), 3); if (g == null || !roomy(sl, g) || !clear(sl, p, eye, at.add(Vec3.atBottomCenterOf(g)).scale(.5))) continue; Creature c = make(sl, p, a, at, Vec3.atBottomCenterOf(g)); if (c == null) return false; var path = c.getNavigation().createPath(g, 1); if (path == null || !path.canReach()) { c.discard(); continue; } return true;
            }
            if (a == Act.PEEK) {
                if (!seen || dot < .35 || dot > .99) continue; BlockPos back = null; for (Direction o : Direction.Plane.HORIZONTAL) for (int k = 1; k <= 2 && back == null; k++) { BlockPos q = b.relative(o, k); if (!roomy(sl, q) || sl.getBlockState(q.below()).isAir()) break; if (hidden(sl, p, Vec3.atBottomCenterOf(q))) back = q; } if (back == null || anybody(sl, back)) continue; return make(sl, p, a, Vec3.atBottomCenterOf(back), at) != null;
            }
            if (a == Act.GLIMPSE ? !seen || dot > .25 : seen && dot > (a == Act.BEHIND ? -.45 : -.05)) continue; if (a == Act.BEHIND && !seen || a != Act.BEHIND && anybody(sl, b) && a != Act.GLIMPSE) continue; Creature c = make(sl, p, a, at, at); if (c == null) return false;
            if (a == Act.FOLLOW || a == Act.CHASE || a == Act.LOCKER) { var path = c.getNavigation().createPath(p.blockPosition(), a == Act.LOCKER ? 2 : 1); if (path == null || !path.canReach()) { c.discard(); continue; } } if (a == Act.CHASE) { Wanderer.of(p).chases++; out(sl, c, p); } return true;
        } return false;
    }
    private static final int[] LEVELS = {0, 5, 7, 10, 14, 15, 20, -5, -10};
    private static Creature make(ServerLevel l, ServerPlayer p, Act a, Vec3 at, Vec3 to) { Creature c = Noclip.LIFE.get("patient").get().create(l); if (c == null) return null; Vec3 d = p.position().subtract(at); float y = (float) (Mth.atan2(d.z, d.x) * 57.2958) - 90; c.moveTo(at.x, at.y, at.z, y, 0); c.setYHeadRot(y); c.yBodyRot = y; c.setOnGround(true); c.act = a; c.hide = at; c.show = to; c.prey = p.getUUID(); c.life = 20 * 180; c.bold = Wanderer.of(p).bold; if (a.ordinal() < 2 && l.random.nextBoolean()) c.only = p.getUUID(); l.addFreshEntity(c); return c; }
    private static boolean roomy(ServerLevel l, BlockPos b) { for (int i = 0; i < 3; i++) if (l.getBlockState(b.above(i)).getBlock() instanceof MatBlock) return false; return true; }
    static boolean clear(ServerLevel l, ServerPlayer p, Vec3 eye, Vec3 at) { return l.clip(new ClipContext(eye, at.add(0, 2, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS; }
    private static boolean hidden(ServerLevel l, ServerPlayer p, Vec3 at) { Vec3 e = p.getEyePosition(), s = new Vec3(at.z - e.z, 0, e.x - at.x).normalize().scale(.35); return !clear(l, p, e, at) && !clear(l, p, e, at.add(s)) && !clear(l, p, e, at.subtract(s)); }
    private static boolean anybody(ServerLevel l, BlockPos b) { Vec3 at = Vec3.atBottomCenterOf(b); for (ServerPlayer q : l.players()) if (!q.isSpectator() && q.position().distanceTo(at) < 60 && Vec3.directionFromRotation(0, q.getYRot()).dot(at.subtract(q.position()).normalize()) > .2 && clear(l, q, q.getEyePosition(), at)) return true; return false; }

    // ------------------------------------------------------------------ lamps
    /** The lamps around a place go out for a while. */
    public static void lamps(ServerLevel l, Vec3 at, float r, int ticks) { l.playSound(null, at.x, at.y + 2, at.z, Noclip.SOUND.get("lamp_out").get(), SoundSource.AMBIENT, .9F, .9F + l.random.nextFloat() * .2F); Net.Out m = new Net.Out((float) at.x, (float) at.z, r, ticks); for (ServerPlayer q : l.players()) if (q.position().distanceTo(at) < 70) Net.send(q, m); }
    /** One lamp after the other, from the creature to the player. */
    static void out(ServerLevel l, Creature c, ServerPlayer p) { Vec3 a = c.position(), d = p.position().subtract(a); int n = Mth.clamp((int) (d.horizontalDistance() / 4.5), 2, 8); for (int i = 0; i < n; i++) { Vec3 at = a.add(d.scale(i / (double) n)); Director.later(l, 1 + i * 9, () -> { if (c.isAlive()) lamps(l, at, 4.4F, 20 * 13); }); } c.wait = n * 9 + 6; }

    // ------------------------------------------------------------------ doors
    private static final Map<String, String> AJAR = Map.of("door_office", "ajar_office", "door_hotel", "ajar_hotel", "door_metal", "ajar_metal", "door_white", "ajar_white");
    /** A door that led nowhere stands open now. Something came through. */
    public static boolean door(ServerLevel l, BlockPos c) {
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-2, 0, -2), c.offset(2, 0, 2))) if (l.getBlockState(q).getBlock() instanceof PropBlock b && AJAR.containsKey(b.prop.name) && !l.getBlockState(q).getValue(PropBlock.LIVE)) { var s = l.getBlockState(q); l.setBlock(q, Noclip.PROP.get(AJAR.get(b.prop.name)).get().defaultBlockState().setValue(PropBlock.FACING, s.getValue(PropBlock.FACING)), 3); l.playSound(null, q, Noclip.SOUND.get("door_open").get(), SoundSource.BLOCKS, 1, .8F); return true; } return false;
    }
}
