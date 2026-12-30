package dev.noclip.gen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Road tunnels that bend all the time, with sealed doors on both sides. The idea is from "The Hub" of the Backrooms Wiki. */
final class Hub extends Kit implements Builders.Column, Builders.Solid {
    /** From one junction to the next, half of the width of a tunnel, and how big the round junctions are. */
    private static final int C = 60, HALF = 6, ROUND = 13;
    private static final int[] VAULT = {8, 8, 8, 8, 7, 6, 4};
    private final BlockState wall = m("concrete_wall"), low = m("concrete_paint"), smooth = m("concrete_smooth"), road = m("asphalt"), line = m("asphalt_line"), ceil = m("concrete_ceiling"), metal = m("dark_metal"), glow = m("lamp_orange");
    Hub(long s) { super(s); }

    // ------------------------------------------------------------------ the plan
    private static int mid(int c) { return c * C + C / 2; }
    private int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C), fd(e[1], C)}; }
    private boolean round(int cx, int cz) { int[] g = goal(mid(cx), mid(cz)); return g[0] == cx && g[1] == cz || r(41, cx, cz) < .42F; }
    @Override int[] door(int x, int z) { int[] g = goal(x, z); return new int[]{mid(g[0]) - 2, mid(g[1])}; }
    /** ew: along x. s: how far beside the middle of the road, with a sign. t: how far along it, 0 to C. d: from the middle of a junction. */
    private record Spot(boolean node, boolean ew, int s, int t, double d, int cx, int cz, float bay, boolean dark, boolean shaft) {}
    private Spot tunnel(boolean ew, int cx, int cz, int x, int z) { // from the junction before to this one
        int a = ew ? cx : cz, t = (ew ? x : z) - mid(a - 1), side = ew ? z - mid(cz) : x - mid(cx); if (t < 0 || t > C) return null; int k = ew ? 0 : 100;
        double bend = (r(42 + k, cx, cz) * 2 - 1) * 13, wave = Math.sin(Math.PI * t / C); int s = (int) Math.round(side - bend * wave * wave); float bay = r(43 + k, cx, cz); boolean in = Math.abs(t - C / 2) <= 10; int to = bay < .2F && in && s < 0 || bay >= .2F && bay < .4F && in && s > 0 ? HALF + 4 : HALF;
        return Math.abs(s) > to ? null : new Spot(false, ew, s, t, 99, cx, cz, bay, r(44 + k, cx, cz) < .13F, r(45 + k, cx, cz) < .3F);
    }
    private Spot spot(int x, int z) {
        int cx = fd(x, C), cz = fd(z, C); double d = Math.hypot(x - mid(cx), z - mid(cz)); if (d <= (round(cx, cz) ? ROUND + .4 : HALF + 1.4)) return new Spot(true, false, 0, 0, d, cx, cz, 1, false, false); Spot best = null;
        for (int i = 0; i < 2; i++) { if (openW(1, cx + i, cz, .3F)) best = near(best, tunnel(true, cx + i, cz, x, z)); if (openN(1, cx, cz + i, .3F)) best = near(best, tunnel(false, cx, cz + i, x, z)); } return best;
    }
    private static Spot near(Spot a, Spot b) { return b == null || a != null && Math.abs(a.s) <= Math.abs(b.s) ? a : b; }
    public boolean at(int x, int z) { return spot(x, z) == null; }

    // ------------------------------------------------------------------ the blocks
    static BlockState sealed(Kit k, int x, int z, Direction d) { return p("door_hub" + k.ri(46, x, z, 4), d); }
    public void at(int x, int z, Out o) {
        Spot s = spot(x, z); o.fill(F - 4, F - 1, smooth); if (s == null) { o.fill(F, F + 2, low).fill(F + 3, F + 11, wall); return; }
        if (s.node) junction(s, x - mid(s.cx), z - mid(s.cz), x, z, o); else tunnel(s, x, z, o);
    }
    private void tunnel(Spot s, int x, int z, Out o) {
        int a = Math.abs(s.s), h = a > HALF ? 4 : VAULT[a], along = s.ew ? x : z; o.fill(F, F + h - 1, AIR).fill(F + h, F + 11, ceil); if (a <= 4) o.set(F - 1, s.s == 0 && fm(along, 6) < 3 ? line : road);
        boolean up = s.shaft && a <= 2 && Math.abs(s.t - C / 2) <= 2; if (up) { o.fill(F + 8, F + 33, AIR).fill(F + 34, F + 35, a == 0 && s.t == C / 2 ? m("lamp_cool") : metal); if (fm(along, 2) == 0) o.set(F + 8, metal); }
        else if (!s.dark && a == 3 && fm(along, 9) < 4) o.set(F + 8, glow); else if (a == 1 && fm(along, 31) == 5) o.set(F + 7, p("camera", s.ew ? E : S));
        float q = r(70, x, z); Direction d = side(s, x, z);
        if (d != null) {
            int k = fm(along, 7); if (a > HALF && s.bay < .4F) { if (q < .10F) o.set(F, p(q < .03F ? "wooden_crate" : q < .05F ? "tool_chest" : q < .08F ? "barrel" : "generator", d)); return; }
            if (k == 3) { o.set(F, sealed(this, x, z, d)); return; } if (k == 6 && fm(along, 14) == 6 && !s.dark) { o.set(F + 2, p("cage_lamp", d)); return; } if (k == 0 && fm(along, 21) == 0) { o.set(F + 1, arrow(x, z, d)); return; }
            if (k == 5 && q < .16F) { o.set(F + 1, p(q < .04F ? "tally" : q < .07F ? "handprints" : q < .10F ? "power_box" : q < .13F ? "mold" : "t_exit", d)); return; } if (k == 1 && q < .10F) { o.set(F, p(q < .03F ? "extinguisher" : q < .05F ? "trashbag" : q < .07F ? "suitcase" : q < .085F ? "cardboard_box" : "jug", d)); return; }
        }
        if (a == HALF + 1 && s.bay < .4F && fm(s.t, 7) == 2 && q < .7F) o.set(F, p("covered_car", s.ew ? E : S)); else if (a == 2 && q > .9975F) o.set(F, p("barrier", s.ew ? E : S)); else if (a == 5 && q > .994F) o.set(F, p(q > .997F ? "tyre" : "note", dir(71, x, z)));
    }
    /** The wall beside the road, or null. Never one that looks along it. */
    private Direction side(Spot s, int x, int z) { if (Math.abs(s.s) < 5) return null; Direction out = s.ew ? s.s > 0 ? S : N : s.s > 0 ? E : W; return at(x + out.getStepX(), z + out.getStepZ()) ? out.getOpposite() : null; }
    private void junction(Spot s, int dx, int dz, int x, int z, Out o) {
        boolean big = round(s.cx, s.cz); int[] g = goal(x, z); boolean out = g[0] == s.cx && g[1] == s.cz; int h = big ? 8 + (int) (Math.sqrt(Math.max(0, 1 - s.d * s.d / 196)) * 7) : s.d < 6 ? 9 : 7; o.fill(F, F + h - 1, AIR).fill(F + h, F + 17, ceil).set(F - 1, s.d < (big ? 11 : 6) ? road : smooth);
        if (out) { // both of the doors that are always open
            if (dz == -1 && Math.abs(dx) <= 4) { o.fill(F, F + 3, low).set(F + 4, m("hazard")); return; } if (dz == 0 && Math.abs(dx) <= 4) { if (dx == -2) o.set(F, live("door_exit", S)); else if (dx == 2) o.set(F, live("door_metal", S)); else if (dx == -1 || dx == 3) o.set(F + 2, p("exit_sign", S)); return; }
            if (Math.abs(dx) == 6 && dz == 0) { o.set(F, p(dx < 0 ? "jug" : "medical_box", S)); return; }
        } else if (big) { if (s.d < 2.3) { o.fill(F, F + h - 1, s.d < 1.2 ? metal : smooth); if (s.d >= 1.2) o.fill(F + 4, F + h - 1, AIR).set(F + 3, glow); return; } if (s.d < 3.5) { o.set(F - 1, m("hazard")); return; } }
        else if (dx == 0 && dz == 0) o.set(F + h, m("lamp_warm"));
        if (big && s.d >= 7.4 && s.d < 8.4 && fm(dx + dz, 2) == 0) o.set(F + h, glow); if (big && fm((int) Math.round(Math.atan2(dz, dx) * 6), 5) == 0 && s.d > 5.5 && s.d < 6.4) o.set(F - 1, line);
        Direction d = Builders.wallBehind(x, z, this, (x ^ z) & 3); if (d == null) return; float q = r(70, x, z); if (big && q < .34F) o.set(F, sealed(this, x, z, d)); else if (q > .92F) o.set(F + 1, arrow(x, z, d)); else if (q > .80F) o.set(F + 2, p("cage_lamp", d));
    }

    // ------------------------------------------------------------------ its big places. Called by Own.
    /** Roads above roads. Nobody has ever heard a car. */
    static void decks(Kit k, int x, int z, int dx, int dz, int in, int rx, int rz, Out o) {
        int ax = Math.abs(dx), az = Math.abs(dz), top = F + 25; BlockState con = m("concrete_smooth"), edge = m("concrete_paint"); boolean one = az <= 6, two = ax <= 6, third = Math.abs(dx - dz) <= 7;
        o.fill(F - 8, F - 2, con).set(F - 1, Math.min(ax, az) == 0 && fm(dx + dz, 6) < 3 ? m("asphalt_line") : m("asphalt")).fill(F, top - 1, AIR).fill(top, top + 3, m("concrete_ceiling"));
        if (one) { o.fill(F + 7, F + 8, con).set(F + 8, az == 0 && fm(dx, 6) < 3 ? m("asphalt_line") : m("asphalt")); if (az == 6) o.fill(F + 8, F + 9, edge); if (az == 4 && fm(dx, 10) < 4) o.set(F + 7, m("lamp_orange")); }
        if (two) { o.fill(F + 13, F + 14, con).set(F + 14, m("asphalt")); if (ax == 6) o.fill(F + 14, F + 15, edge); if (ax == 4 && fm(dz, 10) < 4) o.set(F + 13, m("lamp_orange")); }
        if (third) { o.fill(F + 19, F + 20, con); if (Math.abs(dx - dz) == 7) o.set(F + 21, edge); if (Math.abs(dx - dz) == 4 && fm(dx, 10) < 3) o.set(F + 19, m("lamp_orange")); }
        boolean pier = in > 3 && (one && az <= 1 && fm(dx + 6, 14) < 2 && ax > 7 || two && ax <= 1 && fm(dz + 6, 14) < 2 && az > 7); if (pier) { o.fill(F, F + (one ? 6 : 12), con); return; }
        if (ax > 9 && az > 9 && fm(dx, 14) == 0 && fm(dz, 14) == 0 && !third) { o.set(F + 6, m("lamp_orange")).fill(F + 7, top - 1, m("dark_metal")); }
        if (in > 4 && o.free(F) && k.r(47, x, z) < .004F) o.set(F, p(k.r(48, x, z) < .5F ? "covered_car" : "barrier", k.dir(49, x, z)));
    }
    /** The road goes down, and so does the water. */
    static void flooded(Kit k, int x, int z, int dx, int dz, int in, int rx, int rz, Out o) {
        int az = Math.abs(dz), deep = Math.max(0, Math.min(6, (rx - Math.abs(dx) - 3) / 3)); if (az > rz - 4) deep = 0; int c = F + 7; o.fill(F - 12, F - deep - 1, m("concrete_smooth")).fill(F - deep, c - 1, AIR).fill(c, c + 6, m("concrete_ceiling")); if (deep > 0) o.set(F - deep - 1, dz == 0 && fm(dx, 6) < 3 ? m("asphalt_line") : m("asphalt"));
        if (deep > 1) o.fill(F - deep, F - 2, water()).set(F - 2, water()); if (deep > 0) o.set(F - 1, water());
        if (az == rz - 4 && fm(dx, 8) < 2 && in > 3) { o.fill(F - 1, c - 1, m("concrete_paint")); return; } if (az == 3 && fm(dx, 8) < 3) o.set(c, m("lamp_orange"));
        if (az == rz - 1 && fm(dx, 5) == 2 && in > 0) o.set(F, sealed(k, x, z, dz > 0 ? N : S)); if (deep == 6 && az == 3 && fm(dx, 11) == 5) o.set(F - 6, p("covered_car", E));
    }
    /** A way up along the wall, past doors that nobody has opened. */
    static void shaft(Kit k, int x, int z, int dx, int dz, int in, int h, Out o) {
        double d = Math.hypot(dx, dz), an = (Math.atan2(dz, dx) + Math.PI) / 6.28319; int top = F + h; BlockState con = m("concrete_wall"), pave = m("concrete_smooth"); o.fill(F - 8, F - 1, pave).fill(F, top - 1, AIR).fill(top, top + 3, m("concrete_ceiling"));
        if (d > 19.4) { boolean way = (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) || in <= 2; o.fill(way ? F + 3 : F, top - 1, con); return; }
        int rise = (int) (an * 33); if (d > 14.6) { int[] turns = {0, 33}; for (int t : turns) { int y = F + t + rise - 1; if (y >= F && y < top - 5) { o.fill(Math.max(F, y - 1), y, pave); if (y > F + 6 && d > 16.4 && d < 17.6 && rise % 4 == 0) o.set(y - 1, m("lamp_orange")); if (d < 15.6 && rise % 2 == 0) o.set(y + 1, m("concrete_paint")); if (d > 18.4 && y > F + 2) { boolean flat = Math.abs(dx) > Math.abs(dz); int e = flat ? dx + Integer.signum(dx) : dx, f = flat ? dz : dz + Integer.signum(dz); if (Math.hypot(e, f) > 19.4 && fm(flat ? dz : dx, 5) == 2) o.set(y + 1, sealed(k, x, z + y, flat ? dx > 0 ? W : E : dz > 0 ? N : S)); else if (Math.hypot(e, f) > 19.4 && fm(flat ? dz : dx, 5) == 0) o.set(y + 3, p("cage_lamp", flat ? dx > 0 ? W : E : dz > 0 ? N : S)); } } } }
        if (d < 1.5) { o.fill(F, top - 1, m("dark_metal")); return; } if (d < 2.6) for (int y = F + 5; y < top; y += 5) o.set(y, m("lamp_orange"));
    }
    /** One door for somebody else. It is not quite closed. */
    static void mark(int dx, int dz, int top, Out o) {
        int ax = Math.abs(dx); BlockState con = m("concrete_smooth"), met = m("dark_metal"), glow = m("glow_board"); if (dz < -22) { boolean frame = ax >= 20 || dz < -26; for (int y = F; y < top; y++) { int h = y - F; boolean gap = dx == 0 && h < 44; o.set(y, h >= 48 || frame ? con : gap ? m("void") : dz == -23 && (ax == 10 && h > 10 && h < 38 || h == 24 && ax > 4 && ax < 16 || Math.abs(ax - 10) + Math.abs(h - 24) == 8) ? glow : met); } return; }
        if (dz == -22 && ax >= 17 && ax < 20) { o.fill(F, F + 47, m("hazard")); return; } if (ax <= 5) o.set(F - 1, ax == 0 && fm(dz, 6) < 3 ? m("asphalt_line") : m("asphalt")); if (fm(dx, 11) == 5 && fm(dz, 11) == 0 && dz > -20) { o.set(F + 10, m("lamp_orange")).fill(F + 11, top - 1, met); } if (dz == -21 && fm(ax, 6) == 2 && ax < 17) o.set(F - 1, m("lamp_orange"));
    }
}
