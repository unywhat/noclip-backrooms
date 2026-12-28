package dev.noclip.gen;

import dev.noclip.Lamps;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The levels beside the main road: 12, 13, 14, 19, 21, 22, 24, 25, 33 and 188. Ideas from the Backrooms Wiki, everything else is our own. */
final class More {
    static Builders.Column of(String id, long s) {
        return switch (id) { case "level_12" -> new White(s); case "level_13" -> new Flats(s); case "level_14" -> new Woods(s); case "level_19" -> new Attic(s); case "level_21" -> new Doors(s); case "level_22" -> new Ruins(s); case "level_24" -> new Moon(s); case "level_25" -> new Arcade(s); case "level_33" -> new Mall(s); case "level_188" -> new Court(s); default -> null; };
    }
    /** A post with an arrow on two sides, in open land. True: this column belongs to one. */
    static boolean post(Kit k, int x, int z, int every, Out o, int ground, BlockState wood) {
        int sx = Kit.fm(x, every) - every / 2, sz = Kit.fm(z, every) - every / 2; if (sx < 0 || sz < 0 || sx + sz > 1) return false; if (sx + sz == 0) o.fill(ground, ground + 2, wood); else if (o.free(ground + 2)) o.set(ground + 2, k.arrow(x, z, sx == 1 ? Kit.E : Kit.S)); return true;
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 12
    static class White extends Kit implements Builders.Column {
        final BlockState white = m("white_void"), wall = m("wallpaper"); static final String[] LOST = {"sofa", "armchair", "television", "grandfather_clock", "gothic_bed", "office_desk", "dining_table", "bookshelf", "street_lamp", "mono_chair", "stove", "school_chair", "wheelchair", "side_table", "bust", "suitcase", "wooden_crate", "cardboard_box"}; White(long s) { super(s); }
        public void at(int x, int z, Out o) {
            int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1]; o.fill(F - 8, F - 1, white).fill(F, 110, AIR);
            if (Math.abs(dx) <= 12 && Math.abs(dz) <= 12) { // one wall of somewhere else
                if (dz == -1 && Math.abs(dx) <= 3) o.fill(F, F + 3, wall); if (dz >= 0 && dz <= 4 && Math.abs(dx) <= 3) o.set(F - 1, m("carpet")); if (dz == 0 && dx == 0) o.set(F, live("door_white", S)); if (dz == 0 && dx == 1) o.set(F + 2, p("exit_sign", S)); if (dz == 0 && dx == -2) o.set(F, live("door_office", S)); if (dz == 3 && dx == 3) o.set(F, p("jug", S)); return; }
            if (post(this, x, z, 44, o, F, wall)) return; int C = 19, cx = fd(x, C), cz = fd(z, C); if (r(20, cx, cz) < .55F && fm(x, C) == 4 + ri(21, cx, cz, 11) && fm(z, C) == 4 + ri(22, cx, cz, 11)) { boolean sunk = r(23, cx, cz) < .45F; if (sunk) o.set(F - 1, AIR); o.set(sunk ? F - 1 : F, p(LOST[ri(24, cx, cz, LOST.length)], dir(25, cx, cz))); }
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 13
    static class Flats extends Kit implements Builders.Column, Builders.Solid {
        final BlockState wall = m("beige_wall"), white = m("office_wall"), floor = m("lino"), wood = m("wood_floor"), tile = m("white_tile"), carpet = m("carpet"), ceil = m("hotel_ceiling"), lamp = m("lamp_warm"); static final int CX = 44, CZ = 22; Flats(long s) { super(s); }
        int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], CX), fd(e[1], CZ)}; }
        @Override int[] door(int x, int z) { int[] g = goal(x, z); return new int[]{g[0] * CX + 22, g[1] * CZ + 11}; }
        /** which flat (-1: none), place across, place from its door, side, 1 if it is the hall with the lift */
        int[] flat(int x, int z) { int X = fm(x, CX), Z = fm(z, CZ); if (X < 4 || X == 43 || X == 16 || X == 29 || Z < 4 || Z == 12 || Z == 21) return null; int n = X < 16 ? 0 : X < 29 ? 1 : 2, u = X - (n == 0 ? 4 : n == 1 ? 17 : 30); boolean b = Z > 12; int[] g = goal(x, z); return new int[]{n, u, b ? 20 - Z : Z - 4, b ? 1 : 0, !b && n == 1 && g[0] == fd(x, CX) && g[1] == fd(z, CZ) ? 1 : 0}; }
        boolean open(int cx, int cz, int n, int side) { return r(30 + n + side * 3, cx, cz) < .55F; }
        public boolean at(int x, int z) {
            int X = fm(x, CX), Z = fm(z, CZ); if (X < 3 || Z < 3) return false; int cx = fd(x, CX), cz = fd(z, CZ); if (Z == 3 || Z == 21) { int n = X < 16 ? 0 : X < 29 ? 1 : 2, u = X - (n == 0 ? 4 : n == 1 ? 17 : 30); int[] g = goal(x, z); if (Z == 3 && n == 1 && g[0] == cx && g[1] == cz) return !(u >= 3 && u <= 8); return !(u == 3 && open(cx, cz, n, Z == 3 ? 0 : 1)); }
            int[] f = flat(x, z); if (f == null) return true; if (f[4] == 1) return false; return f[1] == 7 && f[2] != 2 && f[2] != 6 || f[1] > 7 && f[2] == 4;
        }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int X = fm(x, CX), Z = fm(z, CZ), cx = fd(x, CX), cz = fd(z, CZ), H = 3; int[] f = X < 3 || Z < 3 ? null : flat(x, z); boolean bath = f != null && f[4] == 0 && f[1] > 7 && f[2] < 4; o.fill(F - 3, F - 1, f == null ? floor : f[4] == 1 ? floor : bath ? tile : f[1] > 7 ? carpet : wood).fill(F + H, F + 7, ceil); if (w) { o.fill(F, F + 5, r(29, fd(x, 13), fd(z, 11)) < .4F ? white : wall); return; } o.fill(F, F + H - 1, AIR); Direction d = Builders.wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z);
            if (f == null) { if (Z < 3 && Z == 1 && fm(X, 7) == 3 || X == 1 && fm(z, 7) == 5) o.set(F + H, lamp); if (d != null && (d.getAxis() == Direction.Axis.Z) && X > 3) { int n = X < 16 ? 0 : X < 29 ? 1 : 2, u = X - (n == 0 ? 4 : n == 1 ? 17 : 30); if (u == 3) { o.set(F, p(r(41, x, z) < .7F ? "door_white" : "door_office", d)); return; } if (u == 4 && h < .35F) { o.set(F, p(h < .12F ? "trashbag" : h < .22F ? "cardboard_box" : "plant", d)); return; } } if (d != null) { if (h < .025F) o.set(F + 1, arrow(x, z, d)); else if (h < .030F) o.set(F + 1, p("poster", d)); else if (h < .034F) o.set(F + 1, p("t_home", d)); else if (h < .040F) o.set(F, p("extinguisher", d)); else if (h < .046F) o.set(F + 1, p("cage_lamp", d)); } return; }
            int u = f[1], q = f[2], s = f[3]; Direction in = s == 0 ? S : N; // away from the door
            if (f[4] == 1) { if (u == 6 && q == 3) o.set(F + H, lamp); if (u == 5 && q == 7) o.set(F, live("elevator", N)); else if (u == 7 && q == 7) o.set(F + 2, p("exit_sign", N)); else if (u == 0 && q == 3) o.set(F, live("door_exit", E)); else if (u == 11 && q == 3) o.set(F, live("door_office", W)); else if (u == 10 && q == 7) o.set(F, p("plant", N)); else if (u == 1 && q == 7) o.set(F, p("sofa", N)); return; }
            if (u == 3 && q == 4 || u == 9 && q == 1 || u == 9 && q == 6) o.set(F + H, r(42, x, z) < .5F ? lamp : m("lamp_dim")); int fl = cx * 7 + cz * 13 + f[0] * 3 + s; float look = r(44, fl, cx);
            if (u < 7) { if (u == 1 && q == 7) o.set(F, p("sofa", in.getOpposite())); else if (u == 0 && q == 4) o.set(F, p("television", E)); else if (u == 4 && q == 7) o.set(F, p("bookshelf", in.getOpposite())); else if (u == 6 && q == 0) o.set(F, p("stove", in)); else if (u == 5 && q == 0) o.set(F, p("cooler", in)); else if (u == 4 && q == 3 && look < .8F) o.set(F, p("dining_table", E)); else if (u == 2 && q == 3 && look < .5F) o.set(F, p("dining_chair", E)); else if (d != null && h < .05F) o.set(F, p(h < .02F ? "cardboard_box" : "plant", d)); else if (d != null && h < .09F) o.set(F + 1, p("picture", d)); }
            else if (q > 4) { if (u == 10 && q == 6) o.set(F, p(look < .6F ? "day_bed" : "bed_frame", in.getOpposite())); else if (u == 8 && q == 7) o.set(F, p("nightstand", in.getOpposite())); else if (d != null && u == 11 && q == 7 && look < .5F) o.set(F, p("locker", in.getOpposite())); }
            else if (d != null) { if (u == 11 && q == 0) o.set(F, p("cooler", W)); else if (h < .06F) o.set(F + 1, p("mold", d)); else if (h < .10F) o.set(F, p("jug", d)); else if (h < .13F) o.set(F, p("medical_box", d)); }
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 14
    static class Woods extends Kit implements Builders.Column {
        final BlockState red = m("grass_red"), dirt = m("dirt"), bark = m("bark"), leaf = m("grass"), rock = m("cave_dark"), stone = m("concrete_dark"); Woods(long s) { super(s); }
        /** the topmost block of the ground; under F - 1 there is water */
        int h(int x, int z) { float n = fbm(50, x / 54F, z / 54F); return n < .36F ? F - 1 - Math.min(4, 1 + (int) ((.36F - n) * 36)) : F - 1 + (int) ((n - .36F) * 13); }
        public void at(int x, int z, Out o) {
            int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1], a = Math.max(Math.abs(dx), Math.abs(dz)), y = h(x, z); if (a <= 15) y = a <= 8 ? F : F + Integer.signum(y - F) * Math.min(Math.abs(y - F), a - 8); boolean wet = y < F - 1; o.fill(F - 14, y - 1, dirt).set(y, wet ? m("sand") : red).fill(y + 1, 110, AIR); if (wet) o.fill(y + 1, F - 1, water()); int f = y + 1;
            if (a <= 5) { boolean edge = a == 5; o.set(F, m("slab_tile")); if (edge && !(dz == 5 && Math.abs(dx) <= 1) && r(60, x, z) < .9F) o.fill(F + 1, F + 2 + (int) (r(61, x, z) * 4), stone); if (dz == -4 && dx == 0) o.set(F + 1, live("castle_door", S)); else if (dz == -4 && Math.abs(dx) == 2) o.set(F + 2, p("cage_lamp", S)); return; }
            // trunks, and a roof of leaves with holes in it
            int C = 13; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { int cx = fd(x, C) + i, cz = fd(z, C) + j; if (r(62, cx, cz) > .72F) continue; int tx = cx * C + 3 + ri(63, cx, cz, 7), tz = cz * C + 3 + ri(64, cx, cz, 7); if (Math.max(Math.abs(tx - e[0]), Math.abs(tz - e[1])) < 11 || h(tx, tz) < F - 1) continue; double d = Math.hypot(x - tx, z - tz), R = .8 + r(65, cx, cz) * 1.3; int top = F + 20 + ri(66, cx, cz, 12); if (d <= R) o.fill(y - 1, top, bark); if (d < 6.5) { int l = (int) ((6.5 - d) * .8 + noise(69, x / 3F, z / 3F) * 3); for (int k = top - l / 2; k <= top + l; k++) if (o.free(k)) o.set(k, leaf); } }
            if (!o.free(f) || post(this, x, z, 44, o, f, m("planks"))) return; if (wet) return; float q = r(70, x, z), t = noise(58, x / 12F, z / 12F); if (q < .0012F) o.set(f, p("rock", dir(71, x, z))); else if (q < .0022F) o.set(f, p("dead_trunk", dir(71, x, z))); else if (q < .0027F) o.set(f, p("wheelchair", dir(71, x, z))); else if (q < .0034F) o.set(f, p("suitcase", dir(71, x, z))); else if (q < .0040F) o.set(f, p("jug", dir(71, x, z))); else if (q < .0046F) o.set(f, p("globe_lamp", S)); else if (q < .02F + t * .35F) o.set(f, p("weeds", dir(71, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 19
    static class Attic extends Kit implements Builders.Column, Builders.Solid {
        final BlockState boards = m("wood_floor"), roof = m("planks"), beam = m("hotel_wood"), pink = m("insulation"), glow = m("glow_board"), brick = m("bricks"); static final int P = 18, C = 30; Attic(long s) { super(s); }
        int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{e[0], fd(e[1], P) * P + 9}; } @Override int[] door(int x, int z) { return goal(x, z); }
        public boolean at(int x, int z) {
            int lz = fm(z, P), lx = fm(x, C), cx = fd(x, C), cz = fd(z, P); if (lz == 0) { int g = 4 + ri(20, cx, cz, 20); return !(lx >= g && lx <= g + 2); } int[] g = goal(x, z); if (Math.abs(x - g[0]) < 9 && Math.abs(z - g[1]) < 9) return false; if (lx == 0 && r(21, cx, cz) < .6F) return lz < 7 || lz > 11; return r(22, cx, cz) < .3F && lx >= 14 && lx <= 16 && lz >= 8 && lz <= 10;
        }
        /** a hole in the floor: 2 inside, 1 on the edge */
        int hole(int x, int z) { int[] g = goal(x, z); int a = Math.max(Math.abs(x - g[0]), Math.abs(z - g[1])); if (a <= 3) return a <= 1 ? 2 : 1; if (a <= 2) return a <= 1 ? 2 : 1; int cx = fd(x, C), cz = fd(z, P); if (r(23, cx, cz) >= .035F) return 0; a = Math.max(Math.abs(fm(x, C) - 22), Math.abs(fm(z, P) - 5)); return a == 0 ? 2 : a == 1 ? 1 : 0; }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int lz = fm(z, P), lx = fm(x, C), cx = fd(x, C), cz = fd(z, P), t = Math.abs(lz - 9), H = 2 + (int) ((9 - t) * .8F); boolean raf = fm(x, 5) == 2; int hl = hole(x, z); boolean soft = fbm(24, x / 9F, z / 9F) > .56F && lz > 2 && lz < 16;
            if (hl == 2) o.fill(4, F - 1, AIR).fill(0, 3, roof); else o.fill(hl == 1 ? 4 : F - 3, F - 1, hl == 1 ? glow : soft ? (fm(x, 3) == 0 ? beam : pink) : boards); o.fill(F + H, F + 12, roof); if (raf && H > 3) o.set(F + H - 1, beam); if (w) { o.fill(F, F + 11, lx >= 14 && lx <= 16 && lz >= 8 && lz <= 10 ? brick : roof); return; } o.fill(F, F + H - (raf && H > 3 ? 2 : 1), AIR); if (hl > 0) return;
            float h = r(70, x, z); Direction d = Builders.wallBehind(x, z, this, (x ^ z) & 3); if (raf && t <= 3) { o.set(F + 6, beam); if (t == 0 && fm(x, 10) == 2) { o.set(F + 5, p("globe_lamp", S)); return; } } if (raf && t == 5 && h < .10F) { o.set(F + 1, p("cables", E)); return; }
            if (!soft && fm(z, P) == 9 && r(25, fd(x, 4), cz) < .10F) o.set(F - 1, glow); if (soft) { if (h < .01F) o.set(F, p("cardboard_box", dir(71, x, z))); return; }
            if (d != null && h < .016F && H >= 2) { o.set(F, arrow(x, z, d)); return; } boolean side = t >= 4; String s = h < .016F ? null : side ? h < .075F ? "cardboard_box" : h < .085F ? "suitcase" : h < .10F ? "wooden_crate" : h < .106F ? "bust" : h < .111F ? "horse" : h < .116F ? "side_table" : h < .121F ? "television" : h < .125F ? "tool_chest" : h < .128F ? "gnome" : h < .130F ? "medical_box" : null : h < .020F ? "mono_chair" : h < .023F ? "armchair" : h < .0255F ? "bed_frame" : h < .0275F ? "sofa" : h < .029F && H >= 4 ? "grandfather_clock" : h < .031F && H >= 4 ? "bookshelf" : h < .032F ? "note" : null; if (s != null) o.set(F, p(s, dir(71, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 21
    static class Doors extends Kit implements Builders.Column, Builders.Solid {
        final BlockState wall = m("office_wall"), low = m("hotel_wood"), floor = m("checker"), ceil = m("ceiling_white"), lamp = m("lamp"); static final int C = 96; static final int[] NUM = {0, 5, 9, 10, 11, 12, 13, 14, 19, 22, 24, 25, 33, 37, 188}; Doors(long s) { super(s); }
        int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C) * C + 48, fd(e[1], C) * C + 48}; } @Override int[] door(int x, int z) { return goal(x, z); }
        public boolean at(int x, int z) { int a = Math.abs(fm(x, C) - 48), b = Math.abs(fm(z, C) - 48); return a > 2 && b > 2 && !(a <= 7 && b <= 7); }
        public void at(int x, int z, Out o) {
            int X = fm(x, C) - 48, Z = fm(z, C) - 48, a = Math.abs(X), b = Math.abs(Z), H = a <= 7 && b <= 7 ? 6 : 4; o.fill(F - 3, F - 1, floor).fill(F + H, F + 8, ceil); if (at(x, z)) { o.fill(F, F + 7, wall).set(F, low); return; } o.fill(F, F + H - 1, AIR); int[] g = goal(x, z); boolean home = Math.abs(x - g[0]) < 24 && Math.abs(z - g[1]) < 24; Direction d = Builders.wallBehind(x, z, this, 0); float h = r(70, x, z);
            if (H == 6) { if (a == 4 && b == 4) o.set(F + H, lamp); if (a == 0 && b == 0) o.set(F, p("office_desk", S)); else if (a == 0 && Z == 2) o.set(F, p("school_chair", N)); else if (b == 0 && a == 3) o.set(F, p("school_chair", X < 0 ? E : W)); else if (a == 7 && b == 7) o.set(F, p("plant", X < 0 ? E : W)); else if (d != null && (a == 5 || b == 5)) o.set(F + 1, arrow(x, z, d)); return; }
            boolean ew = b <= 2; int l = ew ? x : z; if ((ew ? b : a) == 0 && fm(l, 8) == 4) o.set(F + H, lamp); if (d == null) return; int k = fm(l, 4); if (k == 1) { boolean open = r(75, x, z) < (home ? .34F : .035F); int n = NUM[ri(76, x, z, NUM.length)]; o.set(F, p("door_n" + n, d).setValue(dev.noclip.content.PropBlock.LIVE, open)); } else if (k == 3) { if (h < .05F) o.set(F + 1, arrow(x, z, d)); else if (h < .09F) o.set(F + 1, p("picture", d)); else if (h < .10F) o.set(F + 1, p("tally", d)); else if (h < .115F) o.set(F, p("mono_chair", d)); else if (h < .125F) o.set(F, p("suitcase", d)); }
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 22
    static class Ruins extends Kit implements Builders.Column, Builders.Solid {
        final BlockState floor = m("concrete_floor"), slab = m("concrete_ceiling"), con = m("concrete_wall"), dark = m("concrete_dark"), rust = m("rust"), haz = m("hazard"), dirt = m("dirt"); static final int C = 48; Ruins(long s) { super(s); }
        public boolean at(int x, int z) { int[] e = nearest(x, z); if (Math.abs(x - e[0]) < 7 && Math.abs(z - e[1]) < 7) return false; if (fm(x, 9) == 4 && fm(z, 9) == 4) return true; int lx = fm(x, C), lz = fm(z, C), cx = fd(x, C), cz = fd(z, C); return lx == 0 && (r(1, cx, cz) < .4F ? noise(2, z / 5F, cx) < .6F : false) || lz == 0 && (r(3, cx, cz) < .4F ? noise(4, x / 5F, cz) < .6F : false); }
        int up(int x, int z) { int[] e = nearest(x, z); if (Math.abs(x - e[0]) < 8 && Math.abs(z - e[1]) < 8) return 0; return Math.max(0, Math.min(5, (int) ((fbm(50, x / 13F, z / 13F) - .53F) * 26))); }
        double hole(int x, int z) { int[] e = nearest(x, z); double d = Math.hypot(x - e[0], z - e[1]) - 1.5; int cx = fd(x, C), cz = fd(z, C); if (r(5, cx, cz) < .04F) d = Math.min(d, Math.hypot(fm(x, C) - 24, fm(z, C) - 24) - .6); return d - noise(6, x / 2F, z / 2F) * 1.6; }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int f = F + up(x, z), T = F + 23; double q = hole(x, z); float n1 = fbm(51, x / 17F, z / 17F), n2 = fbm(54, x / 21F, z / 21F); int a = F + 7, b = F + 14; o.fill(F - 4, F - 1, floor).fill(F, T, AIR).fill(T, T + 2, dark); if (f > F) o.fill(F, f - 1, up(x, z) > 2 ? dark : dirt); if (q < 0) { o.fill(4, F - 1, AIR).fill(0, 3, dark); return; } if (q < 2.2) o.fill(10, F - 1, dark);
            boolean s1 = n1 < .53F, s2 = n2 < .56F; if (s1) { o.set(a, slab); if (n1 > .515F) o.set(a, rust); } if (s2) { o.set(b, slab); if (n2 > .545F) o.set(b, rust); } if (w) { boolean pil = fm(x, 9) == 4 && fm(z, 9) == 4; o.fill(F, pil ? (s2 ? b : s1 ? a : F + 3 + ri(7, x, z, 6)) : F + 2 + (int) (noise(8, (x + z) / 3F, 1) * 5), con); if (pil) o.set(F, haz); return; }
            if (!s1 && n1 < .56F && r(9, x, z) < .4F) o.fill(a - 1 - ri(10, x, z, 3), a - 1, rust); float h = r(70, x, z); Direction d = Builders.wallBehind(x, z, this, (x ^ z) & 3); int[] e = nearest(x, z); if (Math.abs(x - e[0]) < 8 && Math.abs(z - e[1]) < 8) { int ea = Math.abs(x - e[0]), eb = Math.abs(z - e[1]); if (ea == 6 && eb == 6) o.set(F, p("street_lamp", S)); else if (ea == 6 && eb == 2 || eb == 6 && ea == 2) o.set(F, p("barrier", ea == 6 ? E : S)); return; }
            if (d != null && f == F && h < .07F) { o.set(F + 1, arrow(x, z, d)); return; } if (d != null && f == F && h < .22F) { o.set(F + 2, p("cage_lamp", d)); return; } if (s1 && f == F && fm(x, 9) == 0 && fm(z, 9) == 0 && h < .8F) { o.set(a - 1, p("tube_light", S)); return; }
            if (f == F && fm(x, 5) == 2 && fm(z, 9) == 1 && r(11, x, z) < .22F) { o.set(F, p("covered_car", dir(12, x, z))); return; } String s = h > .9988F ? "wheelchair" : h > .9972F ? "barrier" : h > .994F ? "tyre" : h > .991F ? "rock" : h > .989F ? "barrel" : h > .987F ? "trashbag" : h > .985F ? "cardboard_box" : h > .9840F ? "boulder" : h > .9833F ? "day_bed" : h > .9826F ? "jug" : h > .9822F ? "note" : null; if (s != null) o.set(f, p(s, dir(71, x, z))); else if (s1 && s2 && h > .15F && h < .152F) o.set(a + 1, p("covered_car", dir(12, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 24
    static class Moon extends Kit implements Builders.Column {
        final BlockState dust = m("moon"), dark = m("cave_dark"), metal = m("metal_plates"); Moon(long s) { super(s); }
        int h(int x, int z) {
            double y = F - 1 + fbm(50, x / 70F, z / 70F) * 9; int C = 46; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { int a = fd(x, C) + i, b = fd(z, C) + j; if (r(53, a, b) > .7F) continue; double R = 4 + r(54, a, b) * 13, d = Math.hypot(x - a * C - ri(55, a, b, C), z - b * C - ri(56, a, b, C)) / R; if (d < 1) y -= (1 - d * d) * R * .32; else if (d < 1.5) y += (1.5 - d) * R * .22; else continue; if (d < 1) y += R * .11; }
            return Math.max(18, (int) y);
        }
        public void at(int x, int z, Out o) {
            int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1], a = Math.max(Math.abs(dx), Math.abs(dz)), y = h(x, z), g = F + 3; if (a <= 22) y = a <= 6 ? g : g + Integer.signum(y - g) * Math.min(Math.abs(y - g), a - 6); o.fill(0, y - 3, dark).fill(y - 2, y, dust).fill(y + 1, 126, AIR); int f = y + 1;
            if (a <= 6) { if (dz == -1 && Math.abs(dx) <= 3) o.fill(f, f + 4, metal); else if (dz == 0 && dx == 0) o.set(f, live("castle_door", S)); else if (dz == 0 && Math.abs(dx) == 2) o.set(f + 1, p("cage_lamp", S)); else if (dz == 5 && Math.abs(dx) == 4) o.set(f, p("street_lamp", S)); return; }
            if (post(this, x, z, 48, o, f, metal)) return; float q = r(70, x, z); String s = q < .0010F ? "rock" : q < .0016F ? "boulder" : q < .0018F ? "street_lamp" : q < .0020F ? "mono_chair" : q < .0022F ? "television" : q < .00235F ? "tool_chest" : q < .0025F ? "suitcase" : null; if (s != null) o.set(f, p(s, dir(71, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 25
    static class Arcade extends Kit implements Builders.Column, Builders.Solid {
        final BlockState wall = m("arcade_wall"), floor = m("arcade_carpet"), ceil = m("ceiling_white"), lamp = m("lamp_dim"), red = m("lamp_red"), cool = m("lamp_cool"); static final int C = 16; Arcade(long s) { super(s); }
        int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C) * C, fd(e[1], C) * C}; } @Override int[] door(int x, int z) { int[] g = goal(x, z); return new int[]{g[0] + 8, g[1] + 1}; }
        public boolean at(int x, int z) { int cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C); if (lx != 0 && lz != 0) return false; if (lx == 0 && lz == 0) return true; boolean west = lx == 0; int l = west ? lz : lx; int[] g = goal(x, z); if (!west && g[0] == cx * C && g[1] == cz * C) return true; float h = r(west ? 5 : 6, cx, cz); if (h < .30F) return false; boolean open = west ? openW(1, cx, cz, .4F) : openN(1, cx, cz, .4F); return !(open && l >= 6 && l <= 10); }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C), H = 3; int[] g = goal(x, z); boolean exit = g[0] == cx * C && g[1] == cz * C; o.fill(F - 3, F - 1, floor).fill(F + H, F + H + 3, ceil); if (w) { o.fill(F, F + H + 1, wall); return; } o.fill(F, F + H - 1, AIR); if (fm(x, 8) == 4 && fm(z, 8) == 4) { float c = r(26, cx, cz); o.set(F + H, c < .6F ? lamp : c < .8F ? cool : red); } Direction d = Builders.wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z); if (lx == 0 || lz == 0) return;
            if (exit && lz <= 3) { if (lz == 1 && (lx == 8 || lx == 5 || lx == 11)) o.set(F, live("arcade_on", S)); else if (lz == 1 && lx == 9) o.set(F + 2, p("exit_sign", S)); return; }
            int k = exit ? 3 : ri(36, cx, cz, 4); if (k <= 1 && lz > 2 && lz < 14 && lx > 2 && lx < 14 && fm(lz, 5) < 2 && lz % 5 < 2 && lx != 8) { boolean back = fm(lz, 5) == 0; if (r(37, x, z) < .86F) o.set(F, r(38, x, z) < .012F ? live("arcade_on", back ? N : S) : p("arcade", back ? N : S)); return; } if (k == 2 && fm(lx, 5) == 3 && fm(lz, 5) == 3) { o.set(F, p("dining_table", E)); return; } if (k == 2 && fm(lx, 5) == 1 && fm(lz, 5) == 3 && h < .7F) { o.set(F, p("mono_chair", E)); return; }
            if (d != null) { if (h < .30F) o.set(F, r(38, x, z) < .012F ? live("arcade_on", d) : p("arcade", d)); else if (h < .33F) o.set(F + 1, arrow(x, z, d)); else if (h < .345F) o.set(F + 1, p("poster", d)); else if (h < .355F) o.set(F, p("trash_can", d)); else if (h < .365F) o.set(F, p("cardboard_box", d)); else if (h < .37F) o.set(F, p("payphone", d).setValue(dev.noclip.content.PropBlock.LIVE, false)); }
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 33
    static class Mall extends Kit implements Builders.Column, Builders.Solid {
        final BlockState wall = m("office_wall"), floor = m("slab_tile"), check = m("checker"), ceil = m("ceiling_white"), cool = m("lamp_cool"), slab = m("concrete_smooth"), gone = m("corrugated"), rail = m("dark_metal"), carpet = m("office_carpet"); static final int CX = 72, CZ = 40, H = 13; static final String[] SIGN = {"s_shoes", "s_music", "s_food", "s_toys", "s_photo", "s_sale", "s_closed", "s_closed"}; Mall(long s) { super(s); }
        int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], CX) * CX, fd(e[1], CZ) * CZ}; } @Override int[] door(int x, int z) { int[] g = goal(x, z); return new int[]{g[0] + 11, g[1] + 22}; }
        boolean hall(int X, int Z) { return X < 12 || Z < 16; }
        boolean shop(int cx, int cz, int n, int side) { return r(30 + n + side * 6, cx, cz) < .62F; }
        public boolean at(int x, int z) { int X = fm(x, CX), Z = fm(z, CZ); if (hall(X, Z)) return false; int u = (X - 12) % 12, n = (X - 12) / 12, side = Z < 28 ? 0 : 1; if (X == 71 || Z == 27 || Z == 28 || u == 0) return true; if (Z == 16 || Z == 39) return !(shop(fd(x, CX), fd(z, CZ), n, side) && u >= 3 && u <= 9); return false; }
        boolean flood(int x, int z) { int[] g = goal(x, z); return fbm(24, x / 40F, z / 40F) > .55F && Math.max(Math.abs(x - g[0] - 6), Math.abs(z - g[1] - 20)) > 22; }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int X = fm(x, CX), Z = fm(z, CZ), cx = fd(x, CX), cz = fd(z, CZ); boolean hl = hall(X, Z), wet = !w && flood(x, z); BlockState fl = hl ? (fm(X < 12 ? X : Z, 8) == 7 ? check : floor) : carpet; o.fill(F - 4, F - 1, fl); if (wet) o.set(F - 1, water()); float h = r(70, x, z);
            if (w) { boolean front = Z == 16 || Z == 39; int u = (X - 12) % 12; o.fill(F, F + H + 2, front && u >= 3 && u <= 9 ? gone : wall); if (front && u >= 3 && u <= 9) o.fill(F + 4, F + H + 2, wall); if (front) o.set(F + 5, slab); return; }
            if (!hl) { o.fill(F, F + 3, AIR).fill(F + 4, F + H + 2, wall); int u = (X - 12) % 12, n = (X - 12) / 12, side = Z < 28 ? 0 : 1, q = side == 0 ? Z - 17 : 38 - Z; boolean open = shop(cx, cz, n, side); if (u == 6 && (q == 2 || q == 7) && r(33, cx * 9 + n, cz * 2 + side) < .6F) o.set(F + 4, m("lamp_dim")); int k = ri(34, cx * 9 + n, cz * 2 + side, 5); if (!open || q < 1) return;
                if (k == 0 && fm(u, 3) == 2 && q % 3 == 1) o.set(F, p("shelves", E)); else if (k == 1 && fm(u, 4) == 2 && q % 3 == 2) o.set(F, p("dining_table", E)); else if (k == 2 && (u == 1 || u == 11) && h < .7F) o.set(F, p("shelf_cabinet", u == 1 ? E : W)); else if (k == 3 && h < .05F) o.set(F, p(h < .02F ? "gnome" : h < .035F ? "horse" : "duck", dir(71, x, z))); else if (k == 4 && h < .06F) o.set(F, p("mono_chair", dir(71, x, z))); else if (h < .02F) o.set(F, p("cardboard_box", dir(71, x, z))); else if (h > .996F) o.set(F, p("locker", side == 0 ? N : S)); return; }
            o.fill(F, F + H - 1, AIR).fill(F + H, F + H + 2, ceil); if (fm(x, 6) == 3 && fm(z, 8) == 3) o.set(F + H, cool); boolean cross = X < 12 && Z < 16, edge = !cross && X >= 12 && (Z < 3 || Z > 12);
            int st = X - 26; boolean esc = X >= 12 && Z >= 3 && Z <= 4; if (edge) { o.set(F + 5, slab); if ((Z == 2 || Z == 13) && !(Z == 2 && st >= 6 && st <= 8)) o.set(F + 6, rail); if (fm(X, 9) == 4 && Z == 1) o.set(F + 5, m("lamp_dim")); } if (esc && st >= 0 && st < 9) { if (st < 6) o.set(F + st, gone); else o.set(F + 5, slab); return; }
            if (X >= 12 && (Z == 15 || Z == 0)) { int u = (X - 12) % 12, n = (X - 12) / 12; if (u == 6) { boolean open = shop(cx, Z == 15 ? cz : cz - 1, n, Z == 15 ? 0 : 1); o.set(F + 4, p(open ? SIGN[ri(35, cx * 9 + n, cz * 2 + Z, 6)] : SIGN[5 + ri(35, cx * 9 + n, cz * 2 + Z, 3)], Z == 15 ? N : S)); return; } if (u == 1 && h < .6F) { o.set(F + 1, arrow(x, z, Z == 15 ? N : S)); return; } }
            int[] g = goal(x, z); if (g[0] == cx * CX && g[1] == cz * CZ && X == 11) { if (Z == 22) { o.set(F, live("door_exit", W)); return; } if (Z == 23) { o.set(F + 2, p("exit_sign", W)); return; } if (Z == 33) { o.set(F, live("door_metal", W)); return; } } if (X == 11 && Z == 26 || X == 0 && Z == 26) { if (at(X == 11 ? x + 1 : x - 1, z)) o.set(F + 1, arrow(x, z, X == 11 ? W : E)); return; }
            if (cross) { double d = Math.hypot(X - 5.5, Z - 7.5); if (d < 4) { if (d > 3) o.set(F, slab); else o.set(F - 1, water()).set(F, water()); if (d < 1) o.fill(F - 1, F + 2, slab); } return; } if (!edge && Z > 5 && Z < 11 && fm(X, 14) == 7) { if (Z == 7) o.set(F, p("plant", S)); else if (Z == 9) o.set(F, p("sofa", h < .5F ? S : N)); return; } if (h < .0012F) o.set(F, p("trashbag", dir(71, x, z))); else if (h < .0022F) o.set(F, p("wet_floor", dir(71, x, z))); else if (h < .0030F) o.set(F, p("trash_can", dir(71, x, z))); else if (h < .0034F) o.set(F, p("wheelchair", dir(71, x, z))); else if (h < .0038F) o.set(F, p("balloon", S));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 188
    static class Court extends Kit implements Builders.Column, Builders.Solid {
        final BlockState wall = m("courtyard"), floor = m("concrete_smooth"), wood = m("planks"), dark = m("concrete_dark"); static final int C = 60, R = 22, H = 30; Court(long s) { super(s); }
        int[] goal(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C) * C + 30, fd(e[1], C) * C + 30}; } @Override int[] door(int x, int z) { int[] g = goal(x, z); return new int[]{g[0] + 6, g[1] - R}; }
        public boolean at(int x, int z) { int a = Math.abs(fm(x, C) - 30), b = Math.abs(fm(z, C) - 30); return (a > R || b > R) && a > 1 && b > 1; }
        public void at(int x, int z, Out o) {
            int X = fm(x, C) - 30, Z = fm(z, C) - 30, a = Math.abs(X), b = Math.abs(Z), cx = fd(x, C), cz = fd(z, C); boolean in = a <= R && b <= R; double d = Math.hypot(X, Z); o.fill(F - 3, F - 1, floor); if (at(x, z)) { o.fill(F, F + H + 1, wall); return; }
            if (!in) { o.fill(F, F + 2, AIR).fill(F + 3, F + H + 1, wall); if (fm(a <= 1 ? z : x, 8) == 3 && (a <= 1 ? X == 0 : Z == 0)) o.set(F + 3, m("lamp_dim")); return; } o.fill(F, 110, AIR); if (d < 4.6) { o.set(F - 1, wood); return; } if (a <= 1 || b <= 1) o.set(F - 1, dark);
            Direction w = X == R ? W : X == -R ? E : Z == R ? N : Z == -R ? S : null; float h = r(70, x, z); if (w == null) { if (h < .0012F) o.set(F, p("mono_chair", dir(71, x, z))); else if (h < .0018F) o.set(F, p("plant", S)); return; } if (a == R && b == R) return; int t = w.getAxis() == Direction.Axis.X ? Z : X; int[] g = goal(x, z);
            if (Math.abs(t) > 2 && fm(t, 4) == 0) for (int y = F + 5; y < F + H - 2; y += 4) o.set(y, p(Lamps.hash(x * 7919L + z * 104729L + y, 5) < .06F ? "window_lit" : "window_dark", w)); if (g[0] == cx * C + 30 && g[1] == cz * C + 30 && w == S) { if (t == 6) { o.set(F, live("door_exit", S)); return; } if (t == 7) { o.set(F + 2, p("exit_sign", S)); return; } } if (Math.abs(t) == 4) { o.set(F + 1, arrow(x, z, w)); return; } if (fm(t, 9) == 5 && h < .5F) o.set(F, p("cardboard_box", w));
        }
    }
}
