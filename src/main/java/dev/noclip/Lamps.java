package dev.noclip;

import net.minecraft.core.BlockPos;

/** Decides which lamps are dead and which ones flicker. The same on every machine, so nothing has to be sent. */
public final class Lamps {
    private static long mix(long h) { h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L; h = (h ^ h >>> 27) * 0x94D049BB133111EBL; return h ^ h >>> 31; }
    public static float hash(long a, long b) { return (mix(a * 0x9E3779B97F4A7C15L + b) >>> 40) / (float) (1 << 24); }
    public static long hashSeed(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    /** Only on the client: x, z, radius of the places where the lamps are out. */
    public static volatile float[][] out = {};
    public static boolean out(int px, int pz) { for (float[] o : out) { float x = px + .5F - o[0], z = pz + .5F - o[1]; if (x * x + z * z < o[2] * o[2]) return true; } return false; }
    /** 0 dead, 1 steady, 2 flickers */
    public static int kind(BlockPos p, Levels l) { if (out(p.getX(), p.getZ())) return 0; float h = hash(p.asLong(), 77); return h < l.dead ? 0 : h < l.dead + l.flicker ? 2 : 1; }
    public static float flicker(long seed, double ticks) {
        long c = (long) (ticks / 46); float mood = hash(seed, c); if (mood < .45F) return 1; double t = ticks % 46; long f = (long) (ticks / 2.3); float v = hash(seed + 5, f);
        if (mood > .93F) return t < 40 ? .0F : v; return v < .38F ? .06F : v < .55F ? .5F : 1;
    }
}
