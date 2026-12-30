package dev.noclip;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Falling out of the world. First a spot on a wall or on the ground stops being solid, and whoever touches it goes through. Nothing in the world is changed, all of it is only seen. */
public final class Slip {
    /** Ticks until the ground gives way anyway, and how long the way through takes. */
    static final int PATIENCE = 20 * 60, THROUGH = 62;
    /** How far a spot may be away before there is a new one. */
    private static final double FAR = 11;
    private static final class Sign { ServerLevel level; BlockPos at; Direction face; int age; }
    private static final Map<UUID, Sign> SIGNS = new HashMap<>();
    static void clear() { SIGNS.clear(); }
    static boolean waiting(ServerPlayer p) { return SIGNS.containsKey(p.getUUID()); }

    /** It is about to happen. */
    static void sign(ServerPlayer p) { if (waiting(p) || Transit.travelling(p)) return; Sign s = new Sign(); s.level = p.serverLevel(); SIGNS.put(p.getUUID(), s); look(p, s); }
    private static void look(ServerPlayer p, Sign s) { s.at = null; if (!find(p, s)) return; Net.send(p, new Net.Slip(Net.Slip.SIGN, s.at, s.face.get3DDataValue())); }
    private static void drop(ServerPlayer p) { if (SIGNS.remove(p.getUUID()) != null) Net.send(p, new Net.Slip(Net.Slip.NOTHING, BlockPos.ZERO, 0)); }

    static void tick(MinecraftServer server) {
        if (SIGNS.isEmpty()) return;
        for (UUID u : List.copyOf(SIGNS.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(u); Sign s = SIGNS.get(u); if (p == null) { SIGNS.remove(u); continue; }
            if (!p.isAlive() || p.serverLevel() != s.level || p.isCreative() || p.isSpectator() || Transit.travelling(p)) { drop(p); continue; }
            s.age++; boolean ready = p.onGround() && !p.isPassenger() && !p.isSleeping();
            if (s.at != null && touches(p, s)) { SIGNS.remove(u); through(p, s.face.getOpposite()); continue; }
            if (s.age >= PATIENCE && ready) { SIGNS.remove(u); through(p, Direction.DOWN); continue; }
            if (s.age % 60 == 0 && (s.at == null || s.at.getCenter().distanceTo(p.position()) > FAR || !solid(s.level, s.at))) look(p, s);
        }
    }
    private static boolean touches(ServerPlayer p, Sign s) {
        if (s.face == Direction.UP) return p.onGround() && Math.abs(p.getY() - s.at.getY() - 1) < .1 && Math.abs(p.getX() - s.at.getX() - .5) < .8 && Math.abs(p.getZ() - s.at.getZ() - .5) < .8;
        AABB b = new AABB(s.at).expandTowards(0, 1, 0); Vec3 v = p.getLookAngle(); return p.getBoundingBox().inflate(.06, 0, .06).intersects(b) && v.x * -s.face.getStepX() + v.z * -s.face.getStepZ() > .25;
    }

    /** Whoever stands close comes along. */
    static void through(ServerPlayer p, Direction way) {
        if (Transit.travelling(p)) return; long seed = p.getRandom().nextLong();
        for (ServerPlayer q : List.copyOf(p.serverLevel().players())) if (q == p || q.distanceTo(p) < 7 && !q.isSpectator() && !q.isCreative()) one(q, seed, q == p ? way : Direction.DOWN);
    }
    /** Only from outside there is something to fall out of. */
    static void one(ServerPlayer p, long seed, Direction way) {
        if (Transit.travelling(p)) return; if (Levels.of(p.level()) != null) { Transit.start(p, "level_0", seed, Net.FALL, 46); return; }
        SIGNS.remove(p.getUUID()); p.closeContainer(); Net.send(p, new Net.Slip(Net.Slip.GO, p.blockPosition(), way.get3DDataValue())); Transit.start(p, "level_0", seed, Net.NONE, THROUGH);
    }

    // ------------------------------------------------------------------ the spot
    private static boolean solid(ServerLevel l, BlockPos b) { BlockState s = l.getBlockState(b); return s.isSolidRender(l, b) && s.isCollisionShapeFullBlock(l, b); }
    private static boolean free(ServerLevel l, BlockPos b) { return l.getBlockState(b).getCollisionShape(l, b).isEmpty() && l.getFluidState(b).isEmpty(); }
    /** Can be seen from here, and somebody can stand in front of it. */
    private static boolean good(ServerPlayer p, BlockPos b, Direction f) {
        ServerLevel l = p.serverLevel(); if (!solid(l, b)) return false; BlockPos o = b.relative(f); if (!free(l, o) || !free(l, o.above())) return false; if (f != Direction.UP && (!solid(l, b.above()) || free(l, o.below()))) return false;
        Vec3 to = b.getCenter().add(f.getStepX() * .55, f == Direction.UP ? .55 : .5, f.getStepZ() * .55); return l.clip(new ClipContext(p.getEyePosition(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }
    /** Rather a wall than the ground. Never right where somebody stands. */
    private static boolean find(ServerPlayer p, Sign s) {
        BlockPos c = p.blockPosition(); List<BlockPos> walls = new ArrayList<>(), floors = new ArrayList<>(); List<Direction> faces = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-6, -2, -6), c.offset(6, 2, 6))) {
            double d = Math.hypot(q.getX() - c.getX(), q.getZ() - c.getZ()); if (d < 2.5 || d > 6.5 || !solid(p.serverLevel(), q)) continue; BlockPos b = q.immutable();
            for (Direction f : Direction.Plane.HORIZONTAL) if (good(p, b, f)) { walls.add(b); faces.add(f); } if (good(p, b, Direction.UP)) floors.add(b);
        }
        var r = p.getRandom(); if (!walls.isEmpty()) { int i = r.nextInt(walls.size()); s.at = walls.get(i); s.face = faces.get(i); return true; } if (floors.isEmpty()) return false; s.at = floors.get(r.nextInt(floors.size())); s.face = Direction.UP; return true;
    }
}
