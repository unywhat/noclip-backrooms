package dev.noclip.gen;

import dev.noclip.content.PropBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Ground plans of their own for the levels 2, 6 and FUN. */
final class Fresh {
    /** One wall in the middle of a room, with the way out in it. It looks to the south. True: this column belongs to it. */
    private static boolean gate(Kit k, int dx, int dz, String door, Out o, BlockState wall) {
        if (dz == -1 && Math.abs(dx) <= 1) { o.fill(Kit.F, Kit.F + 2, wall); return true; } if (dz != 0 || Math.abs(dx) > 1) return Math.abs(dx) <= 1 && dz == 1; if (dx == 0) o.set(Kit.F, Kit.live(door, Kit.S)); else if (dx == 1) o.set(Kit.F + 2, Kit.p("exit_sign", Kit.S)); return true;
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 2
    /** Narrow tunnels that turn by 45 degrees, and some that only go across. */
    static class Pipes extends Kit implements Builders.Column, Builders.Solid {
        static final int C = 16; final BlockState wall = m("concrete_wall"), floor = m("concrete_dark"), paint = m("concrete_paint"), brick = m("bricks"); Pipes(long s) { super(s); }
        /** Where the tunnels of a cell meet. */
        int nx(int cx, int cz) { return cx * C + 6 + ri(21, cx, cz, 5); }
        int nz(int cx, int cz) { return cz * C + 6 + ri(22, cx, cz, 5); }
        int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C), fd(e[1], C)}; }
        @Override int[] door(int x, int z) { int[] g = goal(x, z); return new int[]{nx(g[0], g[1]), nz(g[0], g[1])}; }
        /** How far beside the middle of a tunnel from a to b somebody is at t, straight, then across, then straight. */
        private static double off(int t, int s, int a, int sa, int b, int sb) { if (t < a || t > b) return 99; double m = (a + b) / 2.0, h = Math.abs(sb - sa) / 2.0; double at = t <= m - h ? sa : t >= m + h ? sb : sa + Math.signum(sb - sa) * (t - m + h); return s - at; }
        private static double line(int x, int z, int ax, int az, int bx, int bz) { double ux = bx - ax, uz = bz - az, t = Math.max(0, Math.min(1, ((x - ax) * ux + (z - az) * uz) / (ux * ux + uz * uz))); return Math.hypot(x - ax - ux * t, z - az - uz * t); }
        boolean room(int cx, int cz, int[] g) { return g[0] == cx && g[1] == cz || r(23, cx, cz) < .22F; }
        /** 0 wall, 1 room, 2 tunnel to the east, 3 tunnel to the south, 4 across. The second number: the side of the tunnel. */
        int[] what(int x, int z) {
            int cx = fd(x, C), cz = fd(z, C), X = nx(cx, cz), Z = nz(cx, cz), a = Math.max(Math.abs(x - X), Math.abs(z - Z)); int[] g = goal(x, z); if (room(cx, cz, g) && a <= 4) return new int[]{1, 0}; int[] best = null;
            for (int i = 0; i < 2; i++) { int c = cx + i; if (openW(1, c, cz, .3F)) { double d = off(x, z, nx(c - 1, cz), nz(c - 1, cz), nx(c, cz), nz(c, cz)); if (Math.abs(d) <= 1.5) best = new int[]{d == Math.rint(d) && (z == nz(c, cz) + (int) d || z == nz(c - 1, cz) + (int) d) ? 2 : 4, (int) Math.rint(d)}; } }
            if (best == null) for (int i = 0; i < 2; i++) { int c = cz + i; if (openN(1, cx, c, .3F)) { double d = off(z, x, nz(cx, c - 1), nx(cx, c - 1), nz(cx, c), nx(cx, c)); if (Math.abs(d) <= 1.5) best = new int[]{d == Math.rint(d) && (x == nx(cx, c) + (int) d || x == nx(cx, c - 1) + (int) d) ? 3 : 4, (int) Math.rint(d)}; } }
            if (best != null) return best; if (a <= 1) return new int[]{1, 0};
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) if (r(24, cx + i, cz + j) < .28F && line(x, z, nx(cx + i - 1, cz + j - 1), nz(cx + i - 1, cz + j - 1), nx(cx + i, cz + j), nz(cx + i, cz + j)) < 1.4) return new int[]{4, 0}; return new int[]{0, 0};
        }
        public boolean at(int x, int z) { return what(x, z)[0] == 0; }
        public void at(int x, int z, Out o) {
            int[] w = what(x, z); int H = 3, cx = fd(x, C), cz = fd(z, C), lx = x - nx(cx, cz), lz = z - nz(cx, cz); int[] g = goal(x, z); boolean exit = g[0] == cx && g[1] == cz && Math.max(Math.abs(lx), Math.abs(lz)) <= 4, rm = w[0] == 1; float q = r(30, fd(x, 32), fd(z, 32)); o.fill(F - 3, F - 1, floor).fill(F + H, F + H + 2, wall);
            if (w[0] == 0) { o.fill(F, F + H - 1, q < .55F ? wall : q < .8F ? brick : paint); return; } o.fill(F, F + H - 1, AIR); float h = r(70, x, z); Direction d = Builders.wallBehind(x, z, this, (x ^ z) & 3);
            if (exit) { if (gate(this, lx, lz, "door_metal", o, brick)) return; if (lx == 0 && lz == 3) o.set(F + H - 1, p("tube_light", S)); else if (lx == 4 && lz == 4) o.set(F, p("jug", W)); else if (lx == 4 && lz == -4) o.set(F, p("tool_chest", W)); else if (lx == -4 && lz == -4) o.set(F, p("locker", E)); return; }
            if (w[0] == 2) { if (w[1] == -1) o.set(F + 2, p("pipe_bundle", S)); else if (w[1] == 1 && r(31, 0, cz) < .6F) o.set(F + 2, p("pipe_mid", S)); if (w[1] == 1 && r(32, cx, cz) < .35F) o.set(F, p("pipe_big", S)); } else if (w[0] == 3) { if (w[1] == -1) o.set(F + 2, p("pipe_bundle", E)); else if (w[1] == 1 && r(31, cx, 0) < .6F) o.set(F + 2, p("pipe_mid", E)); if (w[1] == 1 && r(33, cx, cz) < .3F) o.set(F, p("cables", E)); }
            if (rm && lx == 0 && lz == 0 && room(cx, cz, g)) { o.set(F + 2, p("tube_light", S)); return; }
            // the lamps hang on one line: whole blocks of tunnels are lit, others are not
            if (d == null || !o.free(F + 1)) return; boolean line = r(34, fd(cx, 3), fd(cz, 3)) < .74F; if (line && h < .085F) { o.set(F + 1, p("cage_lamp", d)); return; } if (h < .10F) o.set(F + 1, arrow(x, z, d)); else if (h < .11F) o.set(F + 1, p("mold", d)); else if (h < .116F) o.set(F + 1, p(new String[]{"t_hears", "t_dontrun", "t_light", "blood", "handprints", "t_look"}[ri(72, x, z, 6)], d));
            if (!o.free(F)) return; if (h > .985F) o.set(F, p("pipe_up", S)); else if (rm) { String t = h > .94F ? "barrel" : h > .90F ? "utility_box" : h > .87F ? "wooden_crate" : h > .85F ? "generator" : h > .83F ? "tool_chest" : h > .80F ? "locker" : h > .77F ? "pipes" : null; if (t != null) o.set(F, p(t, d)); } else if (h > .980F) o.set(F, p("cardboard_box", d)); else if (h > .976F) o.set(F, p("jug", d));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 6
    /** Smooth, tight and cold. Not one of the halls is straight, so a hand on the wall says nothing about the way. */
    static class Dark extends Builders.Tunnels {
        final BlockState wall = m("concrete_dark"), met = m("dark_metal"); Dark(long s) { super(s); C = 9; rooms = .05F; more = .3F; }
        /** Straight close to the way out, bent everywhere else. */
        private int[] bend(int x, int z) { int[] e = cellExit(x, z); double k = Math.max(0, Math.min(1, (Math.max(Math.abs(x - e[0]), Math.abs(z - e[1])) - 10) / 24.0)); return new int[]{x + (int) Math.round(k * 5 * Math.sin(z / 11.0)), z + (int) Math.round(k * 5 * Math.sin(x / 12.0 + 1))}; }
        @Override public boolean at(int x, int z) { int[] b = bend(x, z); return super.at(b[0], b[1]); }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int[] e = cellExit(x, z); int dx = x - e[0], dz = z - e[1], H = 3 + (int) (Math.max(0, noise(31, x / 9F, z / 9F) - .55F) * 14); if (dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1) { o.fill(4, F + 2, AIR).fill(0, 3, wall).fill(F + 3, F + 10, wall); return; }
            o.fill(Math.abs(dx) < 4 && Math.abs(dz) < 4 ? 4 : F - 3, F - 1, wall).fill(F + H, F + 10, wall); if (w) { o.fill(F, F + 10, r(30, fd(x, 40), fd(z, 40)) < .8F ? wall : met); return; } o.fill(F, F + H - 1, AIR); if (Math.abs(dx) < 3 && Math.abs(dz) < 3) return; Direction d = Builders.wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z); if (d == null) return;
            if (h < .024F) o.set(F + 1, arrow(x, z, d)); else if (h < .034F) o.set(F + 1, p(new String[]{"t_light", "smile", "handprints", "handprints", "t_behind"}[ri(72, x, z, 5)], d)); else if (h < .042F) o.set(F, p("locker", d)); else if (h < .047F) o.set(F, p("cardboard_box", d)); else if (h < .052F) o.set(F, p("jug", d));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL FUN
    /** Halls for parties, all of them round or nearly, and long soft corridors that swing from one to the next. */
    static class Party extends Kit implements Builders.Column, Builders.Solid {
        static final int C = 34, M = 17; final BlockState wall = m("party_wall"), floor = m("hotel_carpet"), wood = m("wood_floor"), ceil = m("ceiling"), lamp = m("lamp"), warm = m("lamp_warm"); Party(long s) { super(s + 99); }
        int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C), fd(e[1], C)}; } @Override int[] door(int x, int z) { int[] g = goal(x, z); return new int[]{g[0] * C + M, g[1] * C + M}; }
        /** 0 the way out, 1 dance floor, 2 long tables, 3 a ring around something, 4 only a corner to wait in */
        int kind(int cx, int cz, int[] g) { if (g[0] == cx && g[1] == cz) return 0; float h = r(20, cx, cz); return h < .28F ? 1 : h < .58F ? 2 : h < .78F ? 3 : 4; }
        /** 0 wall, 1 hall, 2 corridor */
        int what(int x, int z) {
            int cx = fd(x, C), cz = fd(z, C), lx = fm(x, C) - M, lz = fm(z, C) - M, k = kind(cx, cz, goal(x, z)); double d = Math.hypot(lx, lz); boolean in = switch (k) { case 0 -> d < 8.4; case 1 -> d < 12.5; case 2 -> Math.abs(lx) <= 12 && Math.abs(lz) <= 9 && Math.abs(lx) + Math.abs(lz) <= 18; case 3 -> d < 12.5 && d > 5.4; default -> d < 5.6; }; if (in) return 1; if (k == 3 && d <= 5.4) return 0;
            double swing = 4 * Math.sin(lx / 17.0 * Math.PI), sway = 4 * Math.sin(lz / 17.0 * Math.PI); if (Math.abs(lz - swing) <= 2 && openW(1, lx < 0 ? cx : cx + 1, cz, .45F)) return 2; if (Math.abs(lx - sway) <= 2 && openN(1, cx, lz < 0 ? cz : cz + 1, .45F)) return 2; return 0;
        }
        public boolean at(int x, int z) { return what(x, z) == 0; }
        public void at(int x, int z, Out o) {
            int w = what(x, z), cx = fd(x, C), cz = fd(z, C), lx = fm(x, C) - M, lz = fm(z, C) - M; int[] g = goal(x, z); int k = kind(cx, cz, g), H = w == 1 ? k == 1 ? 7 : k == 4 ? 3 : 5 : 3; double d = Math.hypot(lx, lz); o.fill(F - 3, F - 1, w == 1 && k == 1 && d < 9 ? (fm(x, 4) < 2 == fm(z, 4) < 2 ? wood : m("checker")) : floor).fill(F + H, F + 9, ceil); if (w == 0) { o.fill(F, F + 8, wall); return; } o.fill(F, F + H - 1, AIR); Direction s = Builders.wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z);
            if (w == 2) { if (fm(x, 5) == 2 && fm(z, 5) == 2) o.set(F + H, lamp); if (s != null) { if (h < .05F) o.set(F + 2, p("banner", s)); else if (h < .08F) o.set(F + 1, p("smile", s)); else if (h < .10F) o.set(F + 1, p("handprints", s)); else if (h < .125F) o.set(F + 1, arrow(x, z, s)); } else if (h < .02F) o.set(F, p("balloon", S)); return; }
            if (k == 0) { if (gate(this, lx, lz, "door_exit", o, wall)) return; if (lx == 0 && lz == 4) o.set(F + H, lamp); else if (lx == 0 && lz == -4) o.set(F + H, lamp); else if (lx == -4 && lz == 0) o.set(F, p("jug", S)); return; }
            if (s != null) { if (h < .03F) { o.set(F + 1, arrow(x, z, s)); return; } if (h < .13F) { o.set(F + 2, p("banner", s)); return; } if (h < .16F) { o.set(F + 1, p("smile", s)); return; } }
            switch (k) {
                case 1 -> { if (d > 5 && d < 6.6 && (lx == 0 || lz == 0 || Math.abs(lx) == Math.abs(lz))) o.set(F + H, (lx + lz & 1) == 0 ? m("lamp_red") : warm); else if (lx == 0 && lz == 0) o.set(F + H, lamp); else if (d > 9.5 && h < .10F) o.set(F, p("mono_chair", s == null ? S : s)); else if (h > .988F) o.set(F, p("balloon", S)); }
                case 2 -> { if (fm(lx, 6) == 0 && Math.abs(lz) == 4) o.set(F + H, lamp); boolean row = Math.abs(lz) == 3 && Math.abs(lx) <= 8; if (row && fm(lx, 3) == 0) { o.set(F, p("dining_table", S)); if (h < .06F) o.set(F + 1, p("cake", S)); } else if ((Math.abs(lz) == 2 || Math.abs(lz) == 4) && Math.abs(lx) <= 8 && fm(lx, 3) == 0 && o.free(F + H - 1) && h < .8F) o.set(F, p("dining_chair", Math.abs(lz) == 2 == lz > 0 ? S : N)); else if (h > .985F) o.set(F, p("balloon", S)); }
                case 3 -> { if (d > 8 && d < 9.6 && (lx == 0 || lz == 0 || Math.abs(lx) == Math.abs(lz))) o.set(F + H, warm); else if (h > .97F) o.set(F, p(h > .985F ? "balloon" : "mono_chair", S)); }
                default -> { if (lx == 0 && lz == 0) o.set(F + H, m("lamp_dim")); else if (lx == -3 && lz == -2) o.set(F, p("sofa", S)); else if (lx == 3 && lz == 2) o.set(F, p("television", N)); else if (lx == 2 && lz == -3 && h < .3F) o.set(F, p("medical_box", S)); }
            }
        }
    }
}
