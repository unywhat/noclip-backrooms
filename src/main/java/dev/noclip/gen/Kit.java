package dev.noclip.gen;

import dev.noclip.*;
import dev.noclip.content.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Shorthand used by the builders, plus random numbers that only depend on the place. */
class Kit {
    static final BlockState AIR = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(); static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST; static final int F = Levels.FLOOR;
    static BlockState m(String n) { return Noclip.MAT.get(n).get().defaultBlockState(); }
    /** front: where the front of the thing looks, its back is at the wall behind it */
    static BlockState p(String n, Direction front) { return Noclip.PROP.get(n).get().defaultBlockState().setValue(PropBlock.FACING, front); }
    static BlockState live(String n, Direction front) { return p(n, front).setValue(PropBlock.LIVE, true); }
    static BlockState water() { return Noclip.WATER.get().defaultBlockState(); }
    /** What was found out about a cell already. */ final java.util.Map<Long, java.util.Optional<Wild.Zone>> zones = new java.util.concurrent.ConcurrentHashMap<>(); final java.util.Map<Long, java.util.Optional<Places.Place>> places = new java.util.concurrent.ConcurrentHashMap<>();
    long seed; Kit(long seed) { this.seed = seed; }
    float r(int salt, int a, int b) { return Lamps.hash(a * 341873128712L + b * 132897987541L + seed, salt); }
    int ri(int salt, int a, int b, int n) { return (int) (r(salt, a, b) * n); }
    Direction dir(int salt, int a, int b) { return Direction.from2DDataValue(ri(salt, a, b, 4)); }
    static int fd(int a, int b) { return Math.floorDiv(a, b); } static int fm(int a, int b) { return Math.floorMod(a, b); }
    float noise(int salt, float x, float z) { int a = (int) Math.floor(x), b = (int) Math.floor(z); float u = x - a, v = z - b; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); return (r(salt, a, b) * (1 - u) + r(salt, a + 1, b) * u) * (1 - v) + (r(salt, a, b + 1) * (1 - u) + r(salt, a + 1, b + 1) * u) * v; }
    float fbm(int salt, float x, float z) { return noise(salt, x, z) * .55F + noise(salt + 1, x * 2.1F, z * 2.1F) * .3F + noise(salt + 2, x * 4.3F, z * 4.3F) * .15F; }

    /** Maze that never ends and has no closed parts: every cell is always open to the west or to the north. */
    boolean openW(int salt, int cx, int cz, float more) { return r(salt, cx, cz) < .5F || r(salt + 1, cx, cz) < more; }
    boolean openN(int salt, int cx, int cz, float more) { return r(salt, cx, cz) >= .5F || r(salt + 2, cx, cz) < more; }

    // one way out per region
    /** People arrive this far away from the way out. */ public static final int FAR = 500; static final int region = 1100; int[] exit(int x, int z) { return exitOf(fd(x, region), fd(z, region)); }
    int[] exitOf(int rx, int rz) { int m = region * 3 / 10, o = region * 35 / 100; return new int[]{rx * region + o + ri(901, rx, rz, m), rz * region + o + ri(902, rx, rz, m)}; }
    /** The block of the door itself. */ int[] door(int x, int z) { return nearest(x, z); }
    int[] nearest(int x, int z) { int rx = fd(x, region), rz = fd(z, region); int[] best = null; long bd = Long.MAX_VALUE; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { int[] e = exitOf(rx + a, rz + b); long d = (long) (e[0] - x) * (e[0] - x) + (long) (e[1] - z) * (e[1] - z); if (d < bd) { bd = d; best = e; } } return best; }
    /** An arrow on a wall that looks to `front`, pointing to the way out. */
    BlockState arrow(int x, int z, Direction front) { int[] e = nearest(x, z); Direction right = front.getCounterClockWise(); int d = (e[0] - x) * right.getStepX() + (e[1] - z) * right.getStepZ(); int on = -(e[0] - x) * front.getStepX() - (e[1] - z) * front.getStepZ(); /* up: on past this wall, down: behind you */ if (Math.abs(d) < Math.abs(on)) return p(on > 0 ? "arrow_u" : "arrow_d", front); return p(d > 0 ? "arrow" : "arrow_l", front); }
}
