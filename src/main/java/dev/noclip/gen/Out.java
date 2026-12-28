package dev.noclip.gen;

import net.minecraft.world.level.block.state.BlockState;

/** One column of blocks. */
final class Out {
    final BlockState[] a = new BlockState[128];
    void clear() { java.util.Arrays.fill(a, null); }
    Out set(int y, BlockState s) { if (y >= 0 && y < 128) a[y] = s; return this; }
    Out fill(int y0, int y1, BlockState s) { for (int y = Math.max(0, y0); y <= Math.min(127, y1); y++) a[y] = s; return this; }
    boolean free(int y) { return a[y] == null || a[y].isAir(); }
}
