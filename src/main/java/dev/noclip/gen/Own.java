package dev.noclip.gen;

import dev.noclip.gen.Wild.Kind;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Big places that exist in one level only. What they are like comes from the Backrooms Wiki, the shapes are our own. In every one of them the outer two blocks stay free. */
final class Own {
    private static final int F = Kit.F;
    private static final BlockState AIR = Kit.AIR;

    /** Half the width, half the depth and the height, or null: not one of ours. */
    static int[] size(Kind t, float u, float v, float w) {
        int a = (int) (u * 15), b = (int) (v * 15);
        return switch (t) {
            case PITS, ARCHES -> new int[]{26 + a, 26 + b, 8};
            case DEPOT -> new int[]{30 + a, 28 + b, 18};
            case DECKS -> new int[]{28 + a, 24 + b, 24};
            case BORE -> new int[]{30 + a, 30 + b, 12};
            case PLANT -> new int[]{28 + a, 28 + b, 12};
            case VOID -> new int[]{26 + a, 26 + b, 24};
            case CAGES -> new int[]{26 + a, 26 + b, 7};
            case TURBINES -> new int[]{34 + a / 2, 24 + b / 3, 16};
            case SANCTUM -> new int[]{40, 18, 22};
            case CUBICLES -> new int[]{30 + a, 30 + b, 6};
            case WINDOWS -> new int[]{28 + a, 28 + b, 6};
            case BEVERLY -> new int[]{24, 24, 16};
            case BOILERS -> new int[]{26 + a, 26 + b, 8};
            case GRAND -> new int[]{36 + a / 2, 20, 16};
            case SERPENT -> new int[]{24 + a, 24 + b, 5};
            case SLITS -> new int[]{24 + a, 24 + b, 16};
            case EMPTY -> new int[]{38 + a / 3, 38 + b / 3, 40};
            case COLONNADE -> new int[]{30 + a, 30 + b, 14};
            case WELLS -> new int[]{32 + a / 2, 32 + b / 2, 10};
            case CAROUSEL -> new int[]{24, 24, 16};
            case STAGE -> new int[]{32 + a / 2, 22 + b / 2, 10};
            case BENDS -> new int[]{34 + a / 2, 28 + b, 5};
            case GALLERIES -> new int[]{38, 16, 32};
            case TRUSS -> new int[]{36 + a / 2, 24 + b / 3, 22};
            case HOARD -> new int[]{26 + a, 26 + b, 10};
            case CHIMNEYS -> new int[]{30 + a, 26 + b / 2, 12};
            case MINE -> new int[]{38 + a / 3, 38 + b / 3, 24};
            case SLABS -> new int[]{30 + a, 30 + b, 16};
            case LANES -> new int[]{30 + a / 2, 22 + b / 2, 7};
            case TIERS -> new int[]{28 + a / 2, 28 + b / 2, 12};
            case BACKSTAGE -> new int[]{28 + a, 28 + b, 5};
            case FOODCOURT -> new int[]{32 + a / 2, 32 + b / 2, 14};
            case STORE -> new int[]{34 + a / 2, 30 + b / 2, 14};
            case GARDEN -> new int[]{32 + a / 2, 32 + b / 2, 16};
            case OVERPASS -> new int[]{38 + a / 3, 38 + b / 3, 25};
            case UNDERPASS -> new int[]{34 + a / 2, 14, 7};
            case UPWARDS -> new int[]{23, 23, 44};
            default -> null;
        };
    }

    /** One column between the walls. */
    private record At(Kit k, Wild.Zone q, int x, int z, int dx, int dz, int in, Out o, BlockState wall, BlockState alt, BlockState floor, BlockState ceil, BlockState lamp) {
        int ax() { return Math.abs(dx); }
        int az() { return Math.abs(dz); }
        int top() { return F + q.h(); }
        float r(int salt) { return k.r(salt, x, z); }
        int cell(int salt, int a, int b, int n) { return k.ri(salt, q.s() + a, b, n); }
        /** Floor, air and a ceiling at c. */
        void room(BlockState fl, int c) { o.fill(F - 8, F - 1, fl).fill(F, c - 1, AIR).fill(c, top() + 2, ceil); }
        void solid(BlockState s) { o.fill(F - 8, F - 1, floor).fill(F, top() + 2, s); }
        /** A lamp that hangs down from the ceiling at c. */
        void hang(int y, int c) { o.set(y, lamp).fill(y + 1, c - 1, Kit.m("dark_metal")); }
        /** Nothing there, for a long way down. */
        void hole(BlockState bottom) { o.fill(4, F - 1, AIR).fill(0, 3, bottom); }
        boolean grid(int n, int a) { return Kit.fm(dx, n) == a && Kit.fm(dz, n) == a; }
        /** From the closest wall into the room. */
        Direction inward() { return q.rx() - ax() < q.rz() - az() ? dx > 0 ? Kit.W : Kit.E : dz > 0 ? Kit.N : Kit.S; }
        /** Place along the closest wall. */
        int along() { return q.rx() - ax() < q.rz() - az() ? dz : dx; }
    }

    static void fill(Kit k, Wild.Zone q, int x, int z, int dx, int dz, int in, Out o, BlockState wall, BlockState alt, BlockState floor, BlockState ceil, BlockState lamp) {
        At a = new At(k, q, x, z, dx, dz, in, o, wall, alt, floor, ceil, lamp);
        switch (q.kind()) {
            case PITS -> pits(a); case ARCHES -> arches(a);
            case DEPOT -> depot(a); case DECKS -> decks(a);
            case BORE -> bore(a); case PLANT -> plant(a); case VOID -> nothing(a);
            case CAGES -> cages(a); case TURBINES -> turbines(a); case SANCTUM -> sanctum(a);
            case CUBICLES -> cubicles(a); case WINDOWS -> windows(a);
            case BEVERLY -> beverly(a); case BOILERS -> boilers(a); case GRAND -> grand(a);
            case SERPENT -> serpent(a); case SLITS -> slits(a); case EMPTY -> empty(a);
            case COLONNADE -> colonnade(a); case WELLS -> wells(a);
            case CAROUSEL -> carousel(a); case STAGE -> stage(a);
            case BENDS -> bends(a); case GALLERIES -> galleries(a);
            case TRUSS -> truss(a); case HOARD -> hoard(a); case CHIMNEYS -> chimneys(a);
            case MINE -> mine(a); case SLABS -> slabs(a);
            case LANES -> lanes(a); case TIERS -> tiers(a); case BACKSTAGE -> backstage(a);
            case FOODCOURT -> foodcourt(a); case STORE -> store(a); case GARDEN -> garden(a);
            case OVERPASS -> Hub.decks(k, x, z, dx, dz, in, q.rx(), q.rz(), o); case UNDERPASS -> Hub.flooded(k, x, z, dx, dz, in, q.rx(), q.rz(), o); case UPWARDS -> Hub.shaft(k, x, z, dx, dz, in, q.h(), o);
            default -> {}
        }
    }

    // ------------------------------------------------------------------ level 0: segments, and floors that are not there
    private static void pits(At a) {
        a.room(a.floor, F + 4);
        int px = Kit.fm(a.dx, 6), pz = Kit.fm(a.dz, 6);
        if (a.in > 4 && px < 3 && pz < 3) a.hole(a.wall);
        else if (px == 4 && pz == 4) a.o.set(F + 4, a.lamp);
    }
    /** Wall after wall, and every one of them has arches. */
    private static void arches(At a) {
        int l = Kit.fm(a.dx, 7), t = Kit.fm(a.dz + a.cell(1300, Kit.fd(a.dx, 7), 0, 6), 6);
        a.room(a.floor, F + 7);
        if (l == 0 && a.in > 2) { int open = t == 0 ? 0 : t == 1 || t == 5 ? 3 : 4; a.o.fill(F + open, F + 6, a.wall); }
        else if (l == 3 && Kit.fm(a.dz, 6) == 3) a.o.set(F + 7, a.lamp);
    }

    // ------------------------------------------------------------------ level 1: half car park, half warehouse
    private static void depot(At a) {
        a.room(a.floor, F + 18);
        int l = Kit.fm(a.dx, 8), t = Kit.fm(a.dz, 22); boolean rack = l < 2 && t >= 5 && a.in > 3;
        if (!rack) {
            if (l == 4 && Kit.fm(a.dz, 10) == 5) a.hang(F + 9, F + 18);
            if (a.in > 3 && (l == 2 || l == 7) && t >= 5) a.o.set(F - 1, Kit.m("parking_line"));
            return;
        }
        if (Kit.fm(t, 4) == 1) { a.o.fill(F, F + 14, Kit.m("dark_metal")); return; }
        for (int i = 0; i < 4; i++) {
            int y = F + i * 4, c = a.cell(1301 + i, Kit.fd(a.dx, 8), Kit.fd(a.z, 2), 10);
            if (i > 0) a.o.set(y - 1, Kit.m("corrugated"));
            if (c < 7) a.o.fill(y, y + (c < 3 ? 0 : 1), Kit.m(c % 3 == 0 ? "planks" : c % 3 == 1 ? "hazard" : "corrugated"));
        }
    }
    /** Cars, floor above floor. Two ramps that take turns. */
    private static void decks(At a) {
        a.room(a.floor, F + 24); int az = a.az(), dx = a.dx; BlockState slab = Kit.m("concrete_ceiling"), haz = Kit.m("hazard");
        for (int i = 0; i < 3; i++) {
            boolean lane = i % 2 == 0 ? dx >= -5 && dx <= -2 : dx >= 2 && dx <= 5; int up = (a.dz + 12) / 4, y = F + i * 6 - 1;
            if (lane && az <= 12) { if (up > 0) a.o.fill(Math.max(F, y + up - 1), y + up, slab); if (a.dz < 12) continue; }
            a.o.set(y + 6, slab);
            boolean rim = az <= 11 && (i % 2 == 0 ? dx == -6 || dx == -1 : dx == 1 || dx == 6); if (rim) a.o.set(y + 7, haz);
        }
        boolean pillar = Kit.fm(dx, 9) == 0 && Kit.fm(a.dz, 9) == 0 && a.in > 2; if (pillar) { a.o.fill(F, F + 23, a.wall); return; }
        for (int i = 0; i < 4; i++) {
            int y = F + i * 6; if (Kit.fm(dx, 9) == 5 && Kit.fm(a.dz, 9) == 4 && a.ax() > 6) a.o.set(y + 4 + (i == 3 ? 1 : 0), Kit.p("tube_light", Kit.S));
            if (Kit.fm(dx, 5) == 2 && Kit.fm(a.dz, 14) == 7 && a.ax() > 8 && a.in > 4 && a.cell(1306 + i, dx, a.dz, 10) < 3) a.o.set(y, Kit.p("covered_car", Kit.S));
        }
    }

    // ------------------------------------------------------------------ level 2: inside of the pipes
    /** Pipes so wide that people walk in them. */
    private static void bore(At a) {
        if (a.in <= 2) { a.room(a.floor, F + 3); return; }
        double u = Math.abs(Kit.fm(a.dz + 7, 14) - 7), v = Math.abs(Kit.fm(a.dx + 8, 17) - 8); double hu = u < 4.4 ? Math.sqrt(4.4 * 4.4 - u * u) : 0, hv = v < 3.6 ? Math.sqrt(3.6 * 3.6 - v * v) : 0; double h = Math.max(hu, hv);
        if (h <= 0) { a.solid(a.wall); return; }
        int c = F + 1 + (int) Math.max(2, h + (hu >= hv ? 1.5 : .8)); boolean long_ = hu >= hv; int l = long_ ? a.dx : a.dz; BlockState skin = Kit.m(Kit.fm(l, 9) == 0 ? "dark_metal" : "rust");
        a.o.fill(F - 8, F - 1, u == 0 || v == 0 ? Kit.m("concrete_dark") : skin).fill(F, c - 1, AIR).fill(c, a.top() + 2, skin);
        if ((long_ ? u : v) == 0 && Kit.fm(l, 7) == 3) a.o.set(c - 1, Kit.p("tube_light", long_ ? Kit.S : Kit.E));
        if (long_ && u == 0 && v == 0 && a.r(1310) < .4F) a.o.set(F, Kit.p("pipe_up", Kit.S));
    }
    private static void plant(At a) {
        a.room(Kit.m("diamond_plate"), F + 12); int n = 11, lx = Kit.fm(a.dx, n) - 5, lz = Kit.fm(a.dz, n) - 5; double d = Math.hypot(lx, lz); int i = Kit.fd(a.dx, n), j = Kit.fd(a.dz, n), t = a.cell(1311, i, j, 5);
        if (lx == -5 && lz == -5) { a.hang(F + 7, F + 12); return; }
        if (a.in > 4 && d < 3.4 && t > 0) { int h = F + 5 + t; a.o.fill(F, h - (d > 2.4 ? 1 : 0), Kit.m(t % 2 == 0 ? "rust" : "metal_plates")); if (d > 2.4) a.o.set(F + 3, Kit.m("hazard")); if (d < 1) a.o.fill(h, F + 11, Kit.m("dark_metal")); return; }
        if (lz == -5 && a.in > 2) a.o.set(F + 5, Kit.p("pipe_big", Kit.S)); else if (lz == -4 && a.in > 2) a.o.set(F + 4, Kit.p("pipe_mid", Kit.S)); else if (lx == -5 && a.in > 2 && j % 2 == 0) a.o.set(F + 8, Kit.p("pipe_bundle", Kit.E));
    }
    /** Behind some doors there is only a path. */
    private static void nothing(At a) {
        BlockState dark = Kit.m("concrete_dark"); boolean path = a.in <= 3 || a.az() <= 1 || a.ax() <= 1 || a.in == 13 || a.in == 14;
        a.o.fill(F - 8, F - 1, dark).fill(F, F + 23, AIR).fill(F + 24, a.top() + 2, dark); if (a.in <= 3) { a.o.fill(F + 3, a.top() + 2, dark); if (a.in == 2 && Kit.fm(a.dx + a.dz, 13) == 0) a.o.set(F + 3, a.lamp); return; }
        if (!path) { a.hole(dark); return; } a.hole(dark); a.o.set(F - 1, Kit.m("diamond_plate"));
    }

    // ------------------------------------------------------------------ level 3: machines and bars
    private static void cages(At a) {
        a.room(Kit.m("concrete_floor"), F + 5); int n = 8, lx = Kit.fm(a.dx, n), lz = Kit.fm(a.dz, n), i = Kit.fd(a.dx, n), j = Kit.fd(a.dz, n); BlockState bar = Kit.m("dark_metal");
        if (a.in < 4) { if (a.in == 2 && Kit.fm(a.dx + a.dz, 9) == 0) a.o.set(F + 5, a.lamp); return; }
        if (lx == 4 && lz == 4) { if (a.cell(1320, i, j, 7) > 0) a.o.set(F + 4, Kit.p("tube_light", Kit.S)); return; }
        if (lx != 0 && lz != 0) { int t = a.cell(1321, i, j, 6); if (lx == 2 && lz == 6 && t < 3) a.o.set(F, Kit.p(t == 0 ? "bed_frame" : t == 1 ? "utility_box" : "generator", Kit.N)); if (lx == 6 && lz == 2 && t == 4) a.o.set(F, Kit.p("tool_chest", Kit.S)); return; }
        boolean west = lx == 0; int l = west ? lz : lx; if (lx == 0 && lz == 0) { a.o.fill(F, F + 4, bar); return; }
        // the same rule as the mazes: every cell has a gate to the west or to the north
        boolean gate = west ? a.k.openW(1322, a.q.s() + i, j, .35F) : a.k.openN(1322, a.q.s() + i, j, .35F); if (gate && l >= 3 && l <= 5) { a.o.set(F + 4, bar); return; }
        a.o.set(F, bar).set(F + 2, bar).set(F + 4, bar); if (l % 2 == 0) a.o.fill(F, F + 4, bar);
    }
    private static void turbines(At a) {
        a.room(a.floor, F + 16); int row = Math.round(a.dz / 14F), n = Kit.fm(a.dx + 11, 23); double u = Math.abs(a.dz - row * 14); BlockState walk = Kit.m("diamond_plate"), bar = Kit.m("dark_metal");
        if (Math.abs(row) <= 1 && u < 4.6 && n < 16 && a.in > 5) { double R = n < 2 || n > 13 ? 3.2 : 4.6; if (u < R) { a.o.fill(F, F + 1 + (int) Math.sqrt(R * R - u * u), Kit.m(n % 7 == 3 ? "hazard" : "metal_plates")); return; } }
        if (u == 0 && Math.abs(row) <= 1 && a.in > 5) { a.o.fill(F, F + 2, bar); return; }
        int e = a.az() - 7, s = a.dx + a.q.rx() - 4; // two paths up in the air, and the stairs to them
        if (e >= 0 && e <= 1 && s >= 0 && a.q.rx() - a.dx > 3) { if (s < 8) a.o.fill(F, F + s, walk); else { a.o.set(F + 7, walk); if (Kit.fm(a.dx, 11) == 0 && e == 0) a.o.fill(F, F + 6, bar); } }
        if (e == 0 && Kit.fm(a.dx, 8) == 6) a.hang(F + 10, F + 16); if (a.az() == 0 && n == 19) a.hang(F + 7, F + 16); if (e == 1 && Kit.fm(a.dx, 8) == 2 && s >= 9 && a.q.rx() - a.dx > 3) a.o.set(F + 6, Kit.p("tube_light", Kit.S)); if (a.in == 3 && Kit.fm(a.along(), 9) == 0) a.hang(F + 6, F + 16);
    }
    /** Somebody has built a church down here, for the current. */
    private static void sanctum(At a) {
        int az = a.az(), end = a.q.rx() - a.dx; boolean nave = az <= 8; int c = nave ? F + 20 - az * az / 10 : F + 9; a.room(nave && az <= 2 ? Kit.m("checker") : Kit.m("concrete_smooth"), c);
        if (az == 8 && Kit.fm(a.dx, 7) <= 1 && a.in > 2) { a.o.fill(F, c, a.alt); return; } if (az == 8 && a.in > 2) a.o.fill(F + 7, c, a.wall);
        if (end >= 3 && end <= 11 && az <= 7) {
            int up = Math.min(3, (12 - end) / 2); if (up > 0) a.o.fill(F, F + up - 1, Kit.m("slab_tile"));
            if (end == 5 && az <= 4) { BlockState m = Kit.m("dark_metal"); if (az <= 1) a.o.fill(F + 3, F + 13, m); a.o.fill(F + 9, F + 10, m); if (az == 4) a.o.fill(F + 9, F + 13, m); if (az == 0) a.o.set(F + 12, a.lamp); }
            else if (end == 7 && az == 5) a.o.set(F + up, Kit.p("generator", Kit.W)); return; }
        if (Kit.fm(a.dx, 14) == 7 && az == 0) a.hang(F + 10, c); if (Kit.fm(a.dx, 14) == 3 && az == 12) a.o.set(F + 8, Kit.p("tube_light", Kit.S));
        if (Kit.fm(a.dx, 4) == 1 && (az == 4 || az == 6) && a.dx > 6 - a.q.rx() && end > 14 && a.r(1325) < .8F) a.o.set(F, Kit.p("mono_chair", Kit.E)); if (az == 14 && Kit.fm(a.dx, 7) == 4) a.o.set(F, Kit.p("bust", a.dz > 0 ? Kit.N : Kit.S));
    }

    // ------------------------------------------------------------------ level 4: nobody works here
    private static void cubicles(At a) {
        a.room(a.floor, F + 4); if (Kit.fm(a.dx, 4) == 2 && Kit.fm(a.dz, 4) == 2) a.o.set(F + 4, a.lamp); if (a.in < 5) return;
        int lx = Kit.fm(a.dx, 5), lz = Kit.fm(a.dz, 11), i = Kit.fd(a.dx, 5), j = Kit.fd(a.dz, 11); if (Kit.fm(a.dx, 25) >= 23) return; if (lz >= 9) return; // the ways between them
        boolean back = lz == 4; if (back || lx == 0) { a.o.set(F, a.wall); return; } boolean south = lz > 4; int t = a.cell(1330, i, j * 2 + (south ? 1 : 0), 9);
        if (lx == 2 && (lz == 3 || lz == 5) && t < 5) a.o.set(F, Kit.p("office_desk", south ? Kit.S : Kit.N)); else if (lx == 2 && (lz == 2 || lz == 6) && t < 3) a.o.set(F, Kit.p("school_chair", south ? Kit.N : Kit.S)); else if (lx == 4 && lz == 7 && t == 6) a.o.set(F, Kit.p("cardboard_box", Kit.S)); else if (lx == 4 && lz == 1 && t == 7) a.o.set(F, Kit.p("plant", Kit.S));
    }
    /** Long galleries of windows. There is no outside between them. */
    private static void windows(At a) {
        int l = Kit.fm(a.dz, 9), i = Kit.fd(a.dz, 9), t = Kit.fm(a.dx + a.cell(1331, i, 0, 19), 19); a.room(a.floor, F + 4); boolean row = l < 2 && a.in > 2;
        if (row && t > 2) { a.solid(a.wall); return; } if (l == 5 && Kit.fm(a.dx, 5) == 2) a.o.set(F + 4, a.lamp); if (a.in <= 2 || t <= 4 || t >= 18) return;
        if ((l == 2 || l == 8) && t % 3 == 0) a.o.set(F + 1, Kit.p(a.r(1332) < .05F ? "window_lit" : "window_dark", l == 2 ? Kit.S : Kit.N)); else if (l == 2 && t == 7 && a.r(1333) < .4F) a.o.set(F, Kit.p("cooler", Kit.S));
    }

    // ------------------------------------------------------------------ level 5: the good rooms, and the ones below them
    private static boolean round(int dx, int dz) { double d = Math.hypot(dx, dz); return d >= 17 && d < 18.6 && Math.abs(dx) > 1 && Math.abs(dz) > 1; }
    private static void beverly(At a) {
        double d = Math.hypot(a.dx, a.dz); if (round(a.dx, a.dz)) { a.solid(a.wall); a.o.set(F, a.alt); return; }
        if (d >= 17) { a.room(a.floor, F + 3); if (d > 20 && a.in == 3 && Kit.fm(a.dx + a.dz, 6) == 0) a.o.set(F + 3, a.lamp); return; }
        int c = F + 5 + (int) (9 * (1 - d * d / 290)); a.room(d < 4 || d > 13 ? Kit.m("wood_floor") : (int) d % 4 < 2 ? Kit.m("checker") : a.floor, c);
        if (a.dx == 0 && a.dz == 0) { a.o.set(F, Kit.p("dining_table", Kit.S)); a.o.fill(F + 7, c - 1, Kit.m("dark_metal")).set(F + 6, Kit.p("chandelier", Kit.S)); return; }
        if (d >= 7 && d < 8.4 && (a.ax() == a.az() || a.ax() == 0 || a.az() == 0)) { a.hang(F + 5, c); return; } if (a.ax() == 3 && a.az() == 3) { a.o.set(F, Kit.p("armchair", a.dx > 0 ? Kit.W : Kit.E)); return; }
        Direction w = Builders.wallBehind(a.x, a.z, (x, z) -> round(x - a.q.x(), z - a.q.z()), 0); if (w == null) return; int l = w.getAxis() == Direction.Axis.X ? a.dz : a.dx; if (Kit.fm(l, 3) == 0) a.o.set(F, Kit.p("door_hotel", w)); else if (Kit.fm(l, 3) == 1) a.o.set(F + 1, Kit.p("cage_lamp", w));
    }
    private static void boilers(At a) {
        BlockState brick = Kit.m("bricks"); a.o.fill(F - 8, F - 1, Kit.m("concrete_dark")).fill(F, F + 6, AIR).fill(F + 7, a.top() + 2, brick); int lx = Kit.fm(a.dx, 9), lz = Kit.fm(a.dz, 12), t = a.cell(1340, Kit.fd(a.dx, 9), Kit.fd(a.dz, 12), 6); if (a.in < 4) { if (a.in == 2 && Kit.fm(a.dx + a.dz, 11) == 0) a.o.set(F + 7, a.lamp); return; }
        if (t > 0 && lx >= 2 && lx <= 6 && lz >= 3 && lz <= 9) { int h = lx == 4 ? 4 : lx == 3 || lx == 5 ? 3 : 2; a.o.fill(F, F + h, Kit.m(lz == 3 || lz == 6 || lz == 9 ? "dark_metal" : "rust")); if (lz == 3 && lx == 4) a.o.set(F + 1, Kit.m("lamp_red")); if (lz == 6 && lx == 4) a.o.fill(F + 5, F + 6, Kit.m("dark_metal")); return; }
        if (lx == 8 && lz == 6) { a.o.set(F + 6, Kit.p("tube_light", Kit.E)); return; } if (lx == 0) a.o.set(F + 5, Kit.p("pipe_big", Kit.E)); else if (lx == 1) a.o.set(F + 4, Kit.p("pipe_bundle", Kit.E)); if (lz == 1) a.o.set(F + 6, Kit.p("pipe_mid", Kit.S)); if (t == 0 && lx == 4 && lz == 6) a.o.set(F, Kit.p("barrel", Kit.S));
    }
    private static void grand(At a) {
        int az = a.az(), c = F + 14, s = a.dx + 11; a.room(az <= 2 ? a.floor : Kit.m("checker"), c); boolean bridge = a.dx >= -4 && a.dx <= -1; BlockState wood = a.alt;
        if (az >= 9) { a.o.set(F + 6, wood); if (az == 9 && !bridge) a.o.set(F + 7, wood); if (az == 12 && Kit.fm(a.dx, 8) == 4) a.o.set(F + 6, a.lamp); if (az == 13 && a.in > 2 && Kit.fm(a.dx, 5) == 2) a.o.set(F + 7, Kit.p("armchair", a.dz > 0 ? Kit.N : Kit.S)); }
        else if (bridge) { a.o.set(F + 6, wood); if (a.dx == -1 || a.dx == -4 && az > 3) a.o.set(F + 7, wood); } else if (az <= 3 && s >= 0 && s <= 6) a.o.fill(F, F + s, az == 3 ? wood : Kit.m("wood_floor"));
        if (az == 8 && Kit.fm(a.dx + 2, 8) == 0 && a.in > 3 && a.dx != -2) a.o.fill(F, c, wood); if (az == 0 && Kit.fm(a.dx, 13) == 6) { a.o.fill(F + 11, c - 1, Kit.m("dark_metal")).set(F + 10, Kit.p("chandelier", Kit.S)); } if (az == 5 && Kit.fm(a.dx, 13) == 6) a.hang(F + 9, c);
        if (az == 6 && Kit.fm(a.dx, 8) == 2 && a.in > 4) a.o.set(F, Kit.p(a.r(1341) < .5F ? "sofa" : "plant", a.dz > 0 ? Kit.N : Kit.S));
    }

    // ------------------------------------------------------------------ level 6: only for hands
    /** One single way, folded up. */
    private static void serpent(At a) {
        int l = Kit.fm(a.dz, 4), n = Kit.fd(a.dz, 4); boolean gap = Kit.fm(n, 2) == 0 ? a.dx > a.q.rx() - 6 : a.dx < 6 - a.q.rx(); if (l == 0 && a.in > 2 && !gap) { a.solid(a.wall); return; } a.room(a.floor, F + 3);
    }
    /** As wide as a person, and very high. */
    private static void slits(At a) {
        if (a.in <= 2) { a.room(a.floor, F + 3); return; } int i = Kit.fd(a.dx, 6), j = Kit.fd(a.dz, 9); boolean ew = Kit.fm(a.dz, 9) == a.cell(1350, i, j, 1), ns = Kit.fm(a.dx, 6) == 0;
        if (ns || ew) a.room(a.floor, F + 14); else a.solid(Kit.m(a.cell(1351, i, j, 4) == 0 ? "dark_metal" : "concrete_dark"));
    }
    /** The hands find nothing at all. */
    private static void empty(At a) { a.room(a.floor, F + 40); if (a.ax() <= 1 && a.az() <= 1) a.o.fill(F, F + 39, a.wall); }

    // ------------------------------------------------------------------ level 37: more water
    private static void colonnade(At a) {
        int lx = Kit.fm(a.dx, 8), lz = Kit.fm(a.dz, 8), up = Math.min(Math.abs(lx - 4), 4), vp = Math.abs(lz - 4); int c = F + 11 - Math.max(up, vp) - (Math.max(up, vp) == 4 ? 1 : 0); a.room(a.floor, c); if (a.in > 2) a.o.fill(F - 8, F - 2, a.alt).set(F - 1, Kit.water());
        boolean pier = (lx <= 1) && (lz <= 1) && a.in > 2; if (pier) { a.o.fill(F - 8, a.top() + 2, a.floor); return; } if (lx == 4 && lz == 4 && a.k.noise(1360, a.x / 22F, a.z / 22F) > .42F) a.o.set(c, a.lamp);
    }
    /** Stairs that go down, in the water, for no reason. */
    private static void wells(At a) {
        a.room(a.floor, F + 7); int lx = Kit.fm(a.dx + 8, 16) - 8, lz = Kit.fm(a.dz + 8, 16) - 8; double d = Math.hypot(lx, lz); if (a.grid(8, 0) && d > 5) a.o.set(F + 7, a.lamp); if (a.in < 7 && d < 6 || d >= 5.6) return;
        double an = (Math.atan2(lz, lx) + Math.PI) / 6.2832; int deep = d < 1.1 ? 0 : d < 2.6 ? 14 : 1 + (int) (an * 12.99); a.o.fill(F - 18, F - 1, a.alt); if (deep > 0) a.o.fill(F - deep, F - 1, Kit.water()); else a.o.fill(F, F + 6, a.floor);
    }

    // ------------------------------------------------------------------ level fun
    private static void carousel(At a) {
        double d = Math.hypot(a.dx, a.dz); a.room(d < 14 ? Kit.m("wood_floor") : a.floor, F + 14); double an = Math.atan2(a.dz, a.dx);
        if (d < 1.6) { a.o.fill(F, F + 13, a.wall); return; } if (d < 10.5) { a.o.set(F, Kit.m("wood_floor")); int r = F + 6 + (int) ((10.5 - d) * .5); a.o.fill(r, r, Kit.fm((int) Math.floor(an * 8 / Math.PI), 2) == 0 ? a.wall : Kit.m("hotel_carpet")); if (d > 9.5) a.o.set(F + 5, a.wall); }
        int n = (int) Math.round(an * 5 / Math.PI); double w = n * Math.PI / 5; int px = (int) Math.round(Math.cos(w) * 7), pz = (int) Math.round(Math.sin(w) * 7); if (a.dx == px && a.dz == pz) { a.o.set(F + 1, Kit.p(n % 2 == 0 ? "mono_chair" : "wheelchair", Math.abs(px) > Math.abs(pz) ? px > 0 ? Kit.S : Kit.N : pz > 0 ? Kit.W : Kit.E)); a.o.set(F + 5, Kit.m("lamp_warm")); return; }
        if (d > 13 && Kit.fm(a.dx, 8) == 4 && Kit.fm(a.dz, 8) == 4) { a.hang(F + 8, F + 14); return; } if (d > 13 && a.r(1370) < .03F) a.o.set(F, Kit.p("balloon", Kit.S));
    }
    private static void stage(At a) {
        int end = a.q.rx() - a.dx, l = Kit.fm(a.dz, 7), t = a.dx + a.q.rx(); a.room(a.floor, F + 8); if (end <= 10 && end > 2 && a.az() < a.q.rz() - 4) { if (end == 10) a.o.set(F, Kit.m("planks")); else a.o.fill(F, F + 1, Kit.m("planks")); if (end == 9) a.o.set(F - 1, a.lamp); if (end == 3) a.o.fill(F + 2, F + 7, a.wall); if (end == 4 && Kit.fm(a.dz, 4) == 0) a.o.set(F + 5, Kit.p("banner", Kit.W)); if (end == 4 && l == 3) a.o.set(F + 2, Kit.p("balloon", Kit.S)); if (end == 7 && a.dz == 0) a.o.set(F + 2, Kit.p("mono_chair", Kit.W)); if (end == 6 && l == 0) a.o.set(F + 8, Kit.m("lamp_red")); return; }
        if (Kit.fm(a.dx, 7) == 3 && l == 3) a.o.set(F + 8, a.lamp); if (t < 6 || end < 14 || a.in < 4) return; int m = Kit.fm(t, 3); if (l == 3 && m == 0) { a.o.set(F, Kit.p("dining_table", Kit.S)); if (a.r(1371) < .12F) a.o.set(F + 1, Kit.p("cake", Kit.S)); } else if ((l == 2 || l == 4) && m == 0 && a.r(1372) < .85F) a.o.set(F, Kit.p("dining_chair", l == 2 ? Kit.S : Kit.N)); else if (l == 0 && a.r(1373) < .08F) a.o.set(F, Kit.p("balloon", Kit.S));
    }

    // ------------------------------------------------------------------ level 13: more floors than there are
    /** Halls that bend like an S. */
    private static void bends(At a) {
        int v = Kit.fm(a.dz + (int) Math.round(5 * Math.sin(a.dx / 6.5)), 11), u = Kit.fm(a.dx, 27); boolean hall = v < 3, cross = u < 3; if (a.in > 2 && !hall && !cross) { a.solid(a.cell(1380, Kit.fd(a.dx, 13), 0, 3) == 0 ? a.alt : a.wall); return; } a.room(a.floor, F + 3); if (hall && v == 1 && Kit.fm(a.dx, 6) == 2) a.o.set(F + 3, a.lamp); if (a.in <= 2 || cross) return;
        // the peaks of the bends are straight enough for a door
        if (Math.abs(Math.cos(a.dx / 6.5)) < .3 && (v == 0 || v == 2) && Kit.fm(a.dx, 3) == 0) a.o.set(F, Kit.p("door_white", v == 0 ? Kit.S : Kit.N));
    }
    /** Front doors above front doors above front doors, and a gap between them that is far too deep. */
    private static void galleries(At a) {
        int az = a.az(), dx = a.dx; if (a.in <= 2) { a.room(a.floor, F + 3); return; } if (az > 7) { if (Kit.fm(dx, 15) < 3) a.room(a.floor, F + 3); else a.solid(a.wall); return; } int n = 6; a.room(a.floor, F + 30); BlockState slab = Kit.m("concrete_smooth"); Direction w = a.dz > 0 ? Kit.N : Kit.S;
        for (int i = 0; i < n; i++) {
            int y = F + i * 5, s = dx - (i % 2 == 0 ? -4 : 6), p = dx - (i % 2 == 0 ? 6 : -4); boolean stair = i < n - 1 && a.dz <= -3 && a.dz >= -4;
            if (i > 0 && az >= 5) { a.o.set(y - 1, slab); if (az == 5 && !(a.dz < 0 && (dx == (i % 2 == 0 ? -5 : 5) || dx == (i % 2 == 0 ? 11 : 1)))) a.o.set(y, a.alt); if (az == 6 && Kit.fm(dx, 9) == 4) a.o.set(y - 1, a.lamp); }
            if (stair) { if (s >= 0 && s < 5) a.o.fill(Math.max(F, y + s - 1), y + s, slab); else if (s == 5) a.o.set(y + 4, slab); else if (s == -1 && i > 0) a.o.set(y - 1, slab); }
            if (az == 7 && Kit.fm(dx, 15) >= 3 && Kit.fm(dx, 5) == 0) a.o.set(y, Kit.p("door_white", w)); else if (az == 7 && Kit.fm(dx, 15) >= 3 && Kit.fm(dx, 5) == 2 && a.cell(1381 + i, dx, a.dz, 4) == 0) a.o.set(y + 1, Kit.p("window_lit", w));
        }
        if (a.dz == 0 && Kit.fm(dx, 12) == 6) a.hang(F + 8, F + 30);
    }

    // ------------------------------------------------------------------ level 19: under one roof
    private static void truss(At a) {
        int az = a.az(), c = Math.min(a.top(), F + 4 + (int) ((a.q.rz() - az) * .65)); boolean soft = Kit.fm(a.dz, 6) > 2 && a.in > 3 && a.cell(1390, Kit.fd(a.dx, 8), Kit.fd(a.dz, 6), 3) > 0; a.room(soft ? Kit.m("insulation") : a.floor, c); if (soft && Kit.fm(a.dx, 4) == 0) a.o.set(F - 1, a.alt);
        if (Kit.fm(a.dx, 8) == 0) { a.o.set(c - 1, a.alt); if (c > F + 8) { a.o.set(F + 7, a.alt); if (az == 0) a.o.fill(F + 8, c - 1, a.alt); int y = F + 8 + az; if (az < 8 && y < c) a.o.set(y, a.alt); if (Kit.fm(a.dx, 16) == 0 && Kit.fm(az, 9) == 0) a.o.set(F + 6, Kit.p("globe_lamp", Kit.S)); } }
        if (!soft && a.r(1391) < .012F) a.o.set(F - 1, Kit.m("glow_board"));
    }
    /** Everything anybody ever carried up. */
    private static void hoard(At a) {
        a.room(a.floor, F + 9); boolean way = Math.abs(Kit.fm(a.dx + (int) (5 * Math.sin(a.dz / 7.0)), 17) - 8) < 2 || Math.abs(Kit.fm(a.dz + (int) (5 * Math.sin(a.dx / 6.0)), 15) - 7) < 2; if (a.in < 4 || way) { if (Kit.fm(a.dx, 7) == 2 && Kit.fm(a.dz, 7) == 3) a.o.set(F + 8, Kit.p("globe_lamp", Kit.S)); return; }
        int i = Kit.fd(a.dx, 2), j = Kit.fd(a.dz, 2), h = (int) (a.k.noise(1392, a.x / 5F, a.z / 5F) * 5 + a.cell(1393, i, j, 3)); if (h > 0) a.o.fill(F, F + h - 1, Kit.m(new String[]{"planks", "hotel_wood", "planks", "wood_floor", "corrugated"}[a.cell(1394, i, j, 5)])); float r = a.r(1395); if (h > 4 || r > .45F) return;
        a.o.set(F + h, Kit.p(r < .16F ? "cardboard_box" : r < .22F ? "suitcase" : r < .27F ? "mono_chair" : r < .31F ? "bust" : r < .35F ? "side_table" : r < .38F ? "television" : r < .42F ? "armchair" : "grandfather_clock", a.k.dir(1396, a.x, a.z)));
    }
    private static void chimneys(At a) {
        int c = F + 11 - a.az() * 6 / a.q.rz(); a.room(a.floor, c); if (Kit.fm(a.dx, 5) == 0) a.o.set(c - 1, a.alt); else if (Kit.fm(a.dx, 10) == 9 && Kit.fm(a.dz, 10) == 9) a.o.set(c - 1, Kit.p("globe_lamp", Kit.S)); int i = Kit.fd(a.dx, 10), j = Kit.fd(a.dz, 10), lx = Kit.fm(a.dx, 10) - 2 - a.cell(1397, i, j, 4), lz = Kit.fm(a.dz, 10) - 2 - a.cell(1398, i, j, 4); if (a.in < 5 || a.cell(1399, i, j, 8) == 0) return;
        if (lx >= 0 && lx < 3 && lz >= 0 && lz < 3) { a.o.fill(F, a.top(), Kit.m("bricks")); if (a.cell(1400, i, j, 3) > 0 && lx == 1) { if (lz == 1) a.o.set(F, Kit.m("lamp_dim")); if (lz == 2) a.o.set(F, AIR); } } else if (lx == 3 && lz == 2 && a.r(1401) < .4F) a.o.set(F, Kit.p("armchair", Kit.S));
    }

    // ------------------------------------------------------------------ level 22: what was dug, and what fell
    private static void mine(At a) {
        int deep = Math.max(0, Math.min(13, (int) ((a.in - 5 + a.k.noise(1410, a.x / 7F, a.z / 7F) * 4) / 2))), f = F - deep; a.o.fill(8, f - 1, Kit.m(deep < 1 ? "concrete_floor" : deep < 4 ? "dirt" : deep < 9 ? "cave_floor" : "cave_dark")).fill(f, F + 23, AIR).fill(F + 24, a.top() + 2, a.ceil); boolean x = Kit.fm(a.dx, 13) == 0, z = Kit.fm(a.dz, 17) == 0;
        if (x) a.o.set(F + 6, Kit.m("rust")); if (z) a.o.set(F + 7, Kit.m("rust")); if (x && z && a.in > 5) { a.o.fill(f, F + 23, a.wall); return; }
        if (deep == 13 && a.ax() <= 4 && a.az() <= 3) { boolean e = a.ax() == 4 || a.az() == 3; a.o.set(f + 3, Kit.m("corrugated")); if (e && !(a.dz == 3 && a.ax() < 1)) a.o.fill(f, f + 2, Kit.m("corrugated")); if (a.dx == 0 && a.dz == 0) a.o.set(f + 2, Kit.p("globe_lamp", Kit.S)); if (a.dx == -3 && a.dz == -2) a.o.set(f, Kit.p("medical_box", Kit.S)); if (a.dx == 2 && a.dz == -1) a.o.set(f, Kit.p("day_bed", Kit.S)); return; }
        if (Kit.fm(a.dx, 13) == 6 && Kit.fm(a.dz, 13) == 6) { a.o.set(f, Kit.p("street_lamp", Kit.S)); return; } float r = a.r(1411); String s = deep == 0 ? null : r < .006F ? "rock" : r < .010F ? "boulder" : r < .013F ? "tyre" : r < .015F ? "barrel" : r < .017F ? "wooden_crate" : null; if (s != null) a.o.set(f, Kit.p(s, a.k.dir(1412, a.x, a.z)));
    }
    /** Every floor came down at its own angle. */
    private static void slabs(At a) {
        a.room(a.floor, F + 14); if (a.in < 4) return; int i = Kit.fd(a.dx, 12), j = Kit.fd(a.dz, 12), lx = Kit.fm(a.dx, 12), lz = Kit.fm(a.dz, 12), sx = a.cell(1413, i, j, 3) - 1, sz = a.cell(1414, i, j, 3) - 1; if (lx == 0 && lz == 0) { a.o.fill(F, F + 2 + a.cell(1415, i, j, 12), a.wall); return; } if (lx == 11 || lz == 11 || lx == 0 || lz == 0) { if (a.r(1416) < .10F) a.o.set(F, Kit.p("rock", Kit.S)); else if (lx == 0 && lz == 6) a.hang(F + 8, F + 14); return; }
        int h = Math.floorDiv(sx * (lx - 6) + sz * (lz - 6), 2); if (h <= 0 || sx == 0 && sz == 0) return; a.o.fill(F, F + h - 1, Kit.m("concrete_dark")).set(F + h - 1, a.r(1417) < .12F ? a.alt : Kit.m("concrete_ceiling"));
    }

    // ------------------------------------------------------------------ level 25: rooms for games
    private static void lanes(At a) {
        int t = a.dx + a.q.rx(), end = a.q.rx() - a.dx, l = Kit.fm(a.dz, 5); boolean lane = t > 11 && end > 3 && a.in > 2; a.room(!lane ? a.floor : l == 0 ? Kit.m("dark_metal") : Kit.m("wood_floor"), F + 5); if (l == 2 && Kit.fm(a.dx, 9) == 4) a.o.set(F + 5, a.lamp);
        if (!lane) { if (t == 7 && l == 2 && a.in > 3) a.o.set(F, Kit.p("sofa", Kit.E)); else if (t == 9 && l == 0 && a.in > 3) a.o.set(F, Kit.p("side_table", Kit.E)); return; } if (end <= 6) { a.o.fill(F + 2, F + 4, a.wall); if (end == 4) a.o.fill(F, F + 4, a.wall); if (l == 0) a.o.fill(F, F + 4, a.wall); else if (end == 6 && (l == 2 || l == 3) || end == 5 && l != 0) a.o.set(F, Kit.p("bust", Kit.W)); return; }
        if (end == 7 && l == 2) a.o.set(F + 5, Kit.m("lamp_cool"));
    }
    /** Down, one row of machines after the other. All of them look at the middle. */
    private static void tiers(At a) {
        int deep = Math.max(0, Math.min(4, (a.in - 3) / 4)), f = F - deep, c = F + 9; a.room(a.floor, c); a.o.fill(f, F - 1, AIR); if (a.in > 3 && Kit.fm(a.in - 3, 4) == 1 && deep < 4) { int t = Kit.fm(a.along(), 11); if (t < 8 && a.q.rx() - a.ax() != a.q.rz() - a.az() && a.r(1420) < .9F) { boolean on = a.r(1421) < .012F; Direction d = a.inward(); a.o.set(f, on ? Kit.live("arcade_on", d) : Kit.p("arcade", d)); return; } }
        if (a.grid(7, 4)) { a.o.set(F + 4, Kit.fm(Kit.fd(a.dx, 7) + Kit.fd(a.dz, 7), 3) > 0 ? Kit.m("lamp") : Kit.m("lamp_red")).fill(F + 5, c - 1, a.alt); }
    }
    /** What the visitors were not supposed to see. */
    private static void backstage(At a) {
        int lx = Kit.fm(a.dx, 10), lz = Kit.fm(a.dz, 10), i = Kit.fd(a.dx, 10), j = Kit.fd(a.dz, 10); boolean hall = lx < 2 || lz < 2 || a.in <= 2; if (hall) { a.room(Kit.m("concrete_floor"), F + 3); if (lx == 0 && lz > 1) a.o.set(F + 2, Kit.p("pipe_bundle", Kit.E)); else if (lz == 0 && lx > 1) a.o.set(F + 2, Kit.p("pipe_mid", Kit.S)); else if (lx == 1 && lz == 1) a.o.set(F + 3, a.lamp); return; }
        boolean south = a.cell(1422, i, j, 2) == 0; if (lx == 2 || lx == 9 || lz == 2 || lz == 9) { if (lx == 5 && lz == (south ? 9 : 2)) { a.room(Kit.m("concrete_floor"), F + 3); a.o.set(F + 2, a.wall); return; } a.solid(a.wall); return; } a.room(Kit.m("concrete_floor"), F + 3); if (lx == 5 && lz == 5) a.o.set(F + 3, Kit.m("lamp_dim")); int t = a.cell(1423, i, j, 4); float r = a.r(1424);
        if (t == 0) { if (lx >= 6 && lz >= 4 && lz <= 7) a.o.fill(F, F + (lx == 7 ? 2 : 1), Kit.m("rust")); } else if (t == 1) { if (lx == 3 || lx == 8) a.o.set(F, Kit.p("shelves", lx == 3 ? Kit.E : Kit.W)); } else if (lx != 5 && r < .35F) a.o.set(F, Kit.p(r < .2F ? "cardboard_box" : r < .27F ? "arcade" : r < .31F ? "barrel" : "trashbag", a.k.dir(1425, a.x, a.z)));
    }

    // ------------------------------------------------------------------ level 33: the further in, the older
    private static void foodcourt(At a) {
        a.room(Kit.m("checker"), F + 12); int t = a.along(), m = Kit.fm(t, 9); Direction d = a.inward(); boolean corner = Math.abs(t) > Math.min(a.q.rx(), a.q.rz()) - 9;
        if (!corner && a.in == 4 && m > 0) { a.o.fill(F, F + 4, a.wall); return; } if (!corner && a.in == 5 && m == 4) { a.o.set(F + 3, Kit.p(new String[]{"s_food", "s_food", "s_closed", "s_sale"}[a.cell(1430, Kit.fd(t, 9), d.ordinal(), 4)], d)).set(F, Kit.p("stove", d)); return; } if (!corner && a.in == 5 && (m == 2 || m == 6)) { a.o.set(F, Kit.p("cooler", d)); return; } if (!corner && a.in == 8 && m > 1) { a.o.set(F, a.alt); return; }
        if (a.in < 11) { if (a.in == 9 && m == 0) a.hang(F + 7, F + 12); return; } int lx = Kit.fm(a.dx, 6), lz = Kit.fm(a.dz, 6); if (lx == 0 && lz == 0 && Kit.fm(a.dx, 12) == 0) { a.hang(F + 8, F + 12); return; } if (lx == 3 && lz == 3) a.o.set(F, Kit.p("dining_table", Kit.S)); else if (lx == 3 && (lz == 2 || lz == 4) && a.r(1431) < .75F) a.o.set(F, Kit.p("mono_chair", lz == 2 ? Kit.S : Kit.N)); else if (a.r(1432) < .004F) a.o.set(F, Kit.p("trash_can", Kit.S));
    }
    private static void store(At a) {
        int c = F + 12, s = a.dx - (a.q.rx() - 14); a.room(Kit.m("office_carpet"), c); BlockState slab = Kit.m("concrete_smooth"), rail = Kit.m("dark_metal"); boolean way = a.dx > 0 && a.dz >= -3 && a.dz <= -1;
        if (a.in <= 8) { a.o.set(F + 5, slab); if (a.in == 8 && !(way && s >= 6)) a.o.set(F + 6, rail); if (a.in == 5 && Kit.fm(a.dx + a.dz, 8) == 0) a.o.set(F + 5, a.lamp); if (a.in == 3 && Kit.fm(a.along(), 4) == 1) a.o.set(F + 6, Kit.p("shelf_cabinet", a.inward())); return; } if (way && s >= 0 && s < 6) { a.o.fill(F, F + s, Kit.m("corrugated")); return; }
        if (Kit.fm(a.dx, 14) == 0 && Kit.fm(a.dz, 14) == 0) { a.o.fill(F, c, Kit.m("slab_tile")); return; } if (Kit.fm(a.dx, 14) == 7 && Kit.fm(a.dz, 14) == 7) { a.hang(F + 8, c); return; } if (way || s >= -2 && a.dz >= -4 && a.dz <= 0) return; if (Kit.fm(a.dx, 4) == 2 && Kit.fm(a.dz, 10) > 3 && a.r(1433) < .7F) a.o.set(F, Kit.p("shelves", Kit.E));
    }
    /** Nobody has cut the grass in here. */
    private static void garden(At a) {
        float n = a.in < 4 ? .45F : a.k.fbm(1434, a.x / 12F, a.z / 12F); int c = F + 13; a.room(a.floor, c); if (Kit.fm(a.dx, 11) == 0 && Kit.fm(a.dz, 11) == 0 && a.in > 3) { a.o.fill(F, c, Kit.m(a.cell(1435, a.dx, a.dz, 3) == 0 ? "rust" : "slab_tile")); return; } if (Kit.fm(a.dx, 11) == 5 && Kit.fm(a.dz, 11) == 5) a.hang(F + 9, c);
        if (n > .5F) { int up = Math.min(3, (int) ((n - .5F) * 22)); a.o.fill(F - 3, F - 1 + up, Kit.m("dirt")).set(F - 1 + up, Kit.m("grass")); float r = a.r(1436); if (r < .42F) a.o.set(F + up, Kit.p("weeds", Kit.S)); else if (r < .43F) a.o.set(F + up, Kit.p("dead_trunk", a.k.dir(1437, a.x, a.z))); else if (r < .45F) a.o.set(F + up, Kit.p("plant", Kit.S)); } else if (n < .38F) { a.o.fill(F - 4, F - 3, Kit.m("dirt")).fill(F - (n < .33F ? 2 : 1), F - 1, Kit.water()); }
    }
}
