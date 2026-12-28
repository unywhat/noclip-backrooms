package dev.noclip.gen;

import dev.noclip.RedHall;
import dev.noclip.Levels;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The shape of every level. Each builder fills one column at a time and only looks at the place, so chunks always fit together. */
final class Builders {
    interface Column { void at(int x, int z, Out o); }
    static Column of(Levels l, long seed) {
        Column more = More.of(l.id, seed); if (more != null) return more;
        return switch (l.id) { case "level_0" -> new Lobby(seed, false); case "level_fun" -> new Lobby(seed, true); case "level_1" -> new Garage(seed); case "level_2" -> new Pipes(seed); case "level_3" -> new Station(seed); case "level_4" -> new Office(seed); case "level_5" -> new Towns.Hotel(seed); case "level_6" -> new Dark(seed); case "level_7" -> new Ocean(seed); case "level_8" -> new Cave(seed); case "level_9" -> new Towns.Suburbs(seed); case "level_10" -> new Wheat(seed); case "level_11" -> new Towns.City(seed); case "level_37" -> new Pool(seed); default -> new Run(seed); };
    }

    /** Side of the wall next to an air column: the direction from the wall into the room, or null. */
    interface Solid { boolean at(int x, int z); }
    static Direction wallBehind(int x, int z, Solid s, int pick) { for (int i = 0; i < 4; i++) { Direction d = Direction.from2DDataValue(i + pick & 3); if (s.at(x - d.getStepX(), z - d.getStepZ())) return d; } return null; }

    // ------------------------------------------------------------------------------------------------ LEVEL 0 and FUN
    static class Lobby extends Kit implements Column, Solid {
        final boolean fun; final BlockState wall, bad, floor, ceil, lamp; Lobby(long s, boolean fun) { super(s + (fun ? 99 : 0)); this.fun = fun; wall = m(fun ? "party_wall" : "wallpaper"); bad = m(fun ? "party_wall" : "wallpaper_stained"); floor = m(fun ? "hotel_carpet" : "carpet"); ceil = m("ceiling"); lamp = m("lamp"); }
        int zone(int x, int z) { float h = r(40, fd(x + 7, 30), fd(z + 7, 30)); return h < .42F ? 0 : h < .56F ? 1 : h < .70F ? 2 : h < .84F ? 3 : 4; }
        public boolean at(int x, int z) {
            int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1]; if (Math.abs(dx) <= 5 && Math.abs(dz) <= 5) { boolean edge = Math.abs(dx) == 5 || Math.abs(dz) == 5; return edge && !(dz == 5 && Math.abs(dx) <= 1) && !(Math.abs(dx) == 5 && dz >= 1 && dz <= 3); } if (Math.abs(dx) <= 7 && Math.abs(dz) <= 7) return false;
            int C = 6, cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C), q = zone(cx * C, cz * C); if (lx != 0 && lz != 0) { return q == 1 && lx == 3 && lz == 3 && r(60, cx, cz) < .4F; } if (lx == 0 && lz == 0) return q != 3 || r(61, cx, cz) < .3F;
            if (q == 1) return false; if (q == 3 && r(62, fd(cx, 2), fd(cz, 2)) < .8F) return false; boolean west = lx == 0; boolean open = west ? openW(1, cx, cz, 0) : openN(1, cx, cz, 0); float h = r(west ? 5 : 6, cx, cz); int l = west ? lz : lx;
            float gone = q == 2 ? .22F : .52F; if (h < gone) return false; if (open || h < gone + .22F) { int w = h * 1000 % 1 < .5 ? 2 : 1, o = 1 + ri(west ? 7 : 8, cx, cz, 4 - w); return !(l >= o && l <= o + w); } return true;
        }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int q = zone(fd(x, 6) * 6, fd(z, 6) * 6), H = 3; int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1]; o.fill(F - 3, F - 1, floor).fill(F + H, F + H + 2, ceil);
            if (w) { boolean st = q == 4 || r(63, fd(x, 9), fd(z, 9)) < .16F; o.fill(F, F + H - 1, st ? bad : wall); return; }
            o.fill(F, F + H - 1, AIR); if (fm(x, 4) == 1 && fm(z, 4) == 2 && !(q == 4 && r(64, x, z) < .82F)) o.set(F + H, lamp);
            if (dx == 0 && dz == -4) { o.set(F, live(fun ? "door_exit" : "door_metal", S)); return; } if (dx == 1 && dz == -4) { o.set(F + 2, p("exit_sign", S)); return; } if (Math.abs(dx) < 5 && Math.abs(dz) < 5) { if (dx == -3 && dz == -4) o.set(F, p("jug", S)); if (dx == 3 && dz == -4) o.set(F, p("cardboard_box", S)); return; }
            Direction d = wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z);
            if (fun) {
                if (h < .018F) o.set(F, p("balloon", S)); else if (h < .026F) o.set(F, p("dining_table", dir(71, x, z))); else if (h < .0275F) o.set(F, p("cake", S)); else if (h < .034F) o.set(F, p("mono_chair", dir(71, x, z))); else if (d != null && h < .05F) o.set(F + 1, p("smile", d)); else if (d != null && h < .075F) o.set(F + 2, p("banner", d)); else if (d != null && h < .083F) o.set(F + 1, p("handprints", d)); else if (d != null && h < .097F) o.set(F + 1, arrow(x, z, d)); else if (h > .9985F) o.set(F, p("medical_box", S)); return;
            }
            if (d != null && r(74, x, z) < .014F) { o.set(F + 1, arrow(x, z, d)); return; }
            if (d != null) { if (h < .010F) o.set(F + 1, arrow(x, z, d)); else if (h < .016F) o.set(F + 1, p("mold", d)); else if (h < .0185F) o.set(F + 1, p("tally", d)); else if (h < .0225F) o.set(F + 1, p(new String[]{"t_hears", "t_dontrun", "t_notme", "t_home", "t_behind", "t_exit", "smile", "handprints"}[ri(72, x, z, 8)], d)); else if (h < .0265F) o.set(F, p("cardboard_box", d)); else if (h < .029F) o.set(F, p("jug", d)); else if (h < .030F) o.set(F, p("poster", d)); else if (h < .0312F) o.set(F, p("door_white", d).setValue(dev.noclip.content.PropBlock.LIVE, r(73, x, z) < .35F)); else if (h < .0325F) o.set(F, p("suitcase", d)); }
            if (h > .9990F) o.set(F, p("school_chair", dir(71, x, z))); else if (h > .9984F) o.set(F, p("note", dir(71, x, z))); else if (h > .9980F) o.set(F, p("television", dir(71, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 1
    static class Garage extends Kit implements Column, Solid {
        final BlockState wall = m("concrete_wall"), floor = m("concrete_floor"), line = m("parking_line"), ceil = m("concrete_ceiling"), haz = m("hazard"), cor = m("corrugated"), brick = m("bricks"); Garage(long s) { super(s); }
        static final int C = 32, H = 6;
        public boolean at(int x, int z) {
            int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1]; if (Math.abs(dx) <= 6 && Math.abs(dz) <= 5) return (Math.abs(dx) == 6 || Math.abs(dz) == 5) && !(dz == 5 && Math.abs(dx) <= 2); if (Math.abs(dx) <= 8 && Math.abs(dz) <= 7) return false;
            int cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C); if (lx == 0 || lz == 0) { boolean west = lx == 0; int l = west ? lz : lx; if (l == 0) return true; boolean open = west ? openW(1, cx, cz, .3F) : openN(1, cx, cz, .3F); float h = r(west ? 5 : 6, cx, cz); if (open && h < .45F) return false; if (open) { int q = 5 + ri(9, cx, cz, 16); return l < q || l > q + 5; } return true; }
            int px = fm(x, 8), pz = fm(z, 8); if (px == 4 && pz == 4) return true; if (r(12, cx, cz) < .35F) { int a = lx - 9, b = lz - 9; if (a >= 0 && b >= 0 && a <= 12 && b <= 9) return (a == 0 || b == 0 || a == 12 || b == 9) && !(b == 0 && a >= 4 && a <= 6); } return false;
        }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1], cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C); boolean out = Math.abs(dx) <= 6 && Math.abs(dz) <= 5; o.fill(F - 3, F - 1, floor).fill(F + H, F + H + 2, ceil);
            if (w) { boolean pil = fm(x, 8) == 4 && fm(z, 8) == 4; o.fill(F, F + H - 1, out ? brick : r(12, cx, cz) < .35F && lx >= 9 && lx <= 21 && lz >= 9 && lz <= 18 ? cor : wall); if (pil && !out) o.set(F, haz); return; }
            o.fill(F, F + H - 1, AIR); boolean park = r(13, cx, cz) < .55F; if (park && !out && fm(x, 4) == 0 && lz % 16 >= 2 && lz % 16 <= 7) o.set(F - 1, line);
            if (fm(x, 8) == 0 && fm(z, 8) == 1 || out && dx == 0 && dz == 0) o.set(F + H - 1, p("tube_light", S)); else if (fm(z, 16) == 6 && r(14, 0, fd(z, 16)) < .7F) o.set(F + H - 1, p("pipe_bundle", S)); else if (fm(x, 32) == 14) o.set(F + H - 1, p("pipe_big", E));
            if (out) { if (dx == -3 && dz == -4) o.set(F, live("door_metal", S)); if (dx == -2 && dz == -4) o.set(F + 2, p("exit_sign", S)); if (dx == 3 && dz == -4 && r(15, e[0], e[1]) < .5F) o.set(F, live("elevator", S)); if (dx == -5 && dz == 1) o.set(F, p("locker", E)); if (dx == 5 && dz == 2) o.set(F, p("medical_box", W)); if (dx == 5 && dz == 0) o.set(F, p("jug", W)); return; }
            Direction d = wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z);
            if (park && fm(x, 4) == 2 && lz % 16 == 5 && r(16, x, z) < .30F) { o.set(F, p("covered_car", r(17, x, z) < .5F ? S : N)); return; }
            if (d != null && r(74, x, z) < .012F) { o.set(F + 1, arrow(x, z, d)); return; } if (d != null) { float s = r(79, x, z); if (s < .0006F) { o.set(F, live(s < .0003F ? "door_office" : "door_white", d)); return; } }
            if (d != null) { String t = h < .012F ? "barrel" : h < .022F ? "barrel_red" : h < .040F ? "wooden_crate" : h < .052F ? "shelves" : h < .060F ? "utility_box" : h < .067F ? "trash_can" : h < .074F ? "trashbag" : h < .080F ? "tyre" : h < .084F ? "locker" : h < .087F ? "tool_chest" : h < .089F ? "generator" : null; if (t != null) { o.set(F, p(t, d)); return; } if (h < .099F) o.set(F + 1, arrow(x, z, d)); else if (h < .107F) o.set(F + 1, p("mold", d)); else if (h < .112F) o.set(F + 1, p(new String[]{"t_hears", "t_light", "t_notme", "blood", "handprints", "poster"}[ri(72, x, z, 6)], d)); else if (h < .116F) o.set(F + 2, p("camera", d)); else if (h < .121F) o.set(F, p("extinguisher", d)); else if (h < .124F) o.set(F + 1, p("power_box", d)); }
            if (h > .9985F) o.set(F, p("barrier", dir(71, x, z))); else if (h > .9975F) o.set(F, p("wet_floor", dir(71, x, z))); else if (h > .9966F) o.set(F, p("cardboard_box", dir(71, x, z))); else if (h > .9960F) o.set(F, p("wheelchair", dir(71, x, z))); else if (h > .9953F) o.set(F, p("wooden_crate", dir(71, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ tunnels: LEVEL 2, 3, 6
    static abstract class Tunnels extends Kit implements Column, Solid {
        int C = 9, wide = 1; float more = .22F, rooms = .12F; Tunnels(long s) { super(s); }
        boolean room(int cx, int cz) { return r(20, cx, cz) < rooms; }
        @Override int[] door(int x, int z) { return cellExit(x, z); }
        int[] cellExit(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C) * C + C / 2, fd(e[1], C) * C + C / 2}; }
        public boolean at(int x, int z) {
            int cx = fd(x, C), cz = fd(z, C), c = C / 2, lx = fm(x, C) - c, lz = fm(z, C) - c; int[] e = cellExit(x, z); boolean ex = e[0] == cx * C + c && e[1] == cz * C + c; int R = ex || room(cx, cz) ? c - 1 : wide; if (Math.abs(lx) <= R && Math.abs(lz) <= R) return false;
            if (Math.abs(lz) <= wide) { if (lx < 0 && openW(1, cx, cz, more)) return false; if (lx > 0 && openW(1, cx + 1, cz, more)) return false; } if (Math.abs(lx) <= wide) { if (lz < 0 && openN(1, cx, cz, more)) return false; if (lz > 0 && openN(1, cx, cz + 1, more)) return false; } return true;
        }
        boolean isRoom(int x, int z) { int cx = fd(x, C), cz = fd(z, C), c = C / 2; int[] e = cellExit(x, z); return (room(cx, cz) || e[0] == cx * C + c && e[1] == cz * C + c) && Math.abs(fm(x, C) - c) < c && Math.abs(fm(z, C) - c) < c; }
        boolean alongX(int x, int z) { return !at(x - 1, z) && !at(x + 1, z) && (at(x, z - 1) || at(x, z + 1) || at(x, z - 2) || at(x, z + 2)); }
    }
    static class Pipes extends Tunnels {
        final BlockState wall = m("concrete_wall"), floor = m("concrete_dark"), rust = m("rust"), paint = m("concrete_paint"), br = m("bricks"); Pipes(long s) { super(s); C = 9; }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int H = 3; float q = r(30, fd(x, 27), fd(z, 27)); o.fill(F - 3, F - 1, floor).fill(F + H, F + H + 2, wall); if (w) { o.fill(F, F + H - 1, q < .6F ? wall : q < .8F ? br : paint); return; } o.fill(F, F + H - 1, AIR); int[] e = cellExit(x, z); int dx = x - e[0], dz = z - e[1]; int c = C / 2, lx = fm(x, C) - c, lz = fm(z, C) - c; boolean rm = isRoom(x, z); Direction d = wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z);
            if (Math.abs(dx) < c && Math.abs(dz) < c) { if (dx == 0 && dz == -c + 1 && at(x, z - 1)) { o.set(F, live("door_metal", S)); return; } if (dx == -c + 1 && dz == -c + 1) { o.set(F, live("door_metal", E)); return; } if (dx == -c + 1 && dz == -c + 2) { o.set(F + 2, p("exit_sign", E)); return; } if (dx == 0 && dz == 0) { o.set(F + H - 1, p("tube_light", S)); return; } if (dx == c - 1 && dz == c - 1) o.set(F, p("jug", W)); if (dx == c - 1 && dz == -c + 1) o.set(F, p("tool_chest", W)); return; }
            boolean ax = !rm && Math.abs(lz) <= 1 && Math.abs(lx) > 1, az = !rm && Math.abs(lx) <= 1 && Math.abs(lz) > 1; if (ax) { if (lz == -1) o.set(F + 2, p("pipe_bundle", S)); else if (lz == 1) { if (r(31, 0, fd(z, C)) < .6F) o.set(F + 2, p("pipe_mid", S)); if (r(32, fd(x, C), fd(z, C)) < .4F) o.set(F, p("pipe_big", S)); } } if (az) { if (lx == -1) o.set(F + 2, p("pipe_bundle", E)); else if (lx == 1) { if (r(31, fd(x, C), 0) < .6F) o.set(F + 2, p("pipe_mid", E)); if (r(33, fd(x, C), fd(z, C)) < .3F) o.set(F, p("cables", E)); } }
            if (!rm && lx == 0 && lz == 0) o.set(F + 2, p(r(34, x, z) < .3F ? "cables" : "pipe_mid", S));
            if (d != null && o.free(F + 1)) { if (h < .055F) { o.set(F + 1, p("cage_lamp", d)); return; } if (h < .068F) o.set(F + 1, arrow(x, z, d)); else if (h < .078F) o.set(F + 1, p("mold", d)); else if (h < .084F) o.set(F + 1, p(new String[]{"t_hears", "t_dontrun", "t_light", "blood", "handprints", "t_look"}[ri(72, x, z, 6)], d)); if (o.free(F)) { if (h > .985F) o.set(F, p("pipe_up", S)); else if (rm) { String t = h > .94F ? "barrel" : h > .90F ? "utility_box" : h > .87F ? "wooden_crate" : h > .85F ? "generator" : h > .83F ? "tool_chest" : h > .80F ? "locker" : null; if (t != null) o.set(F, p(t, d)); if (h > .80F && h < .82F) o.set(F, p("pipes", d)); } else if (h > .980F) o.set(F, p("cardboard_box", d)); else if (h > .976F) o.set(F, p("jug", d)); } }
            if (rm && lx == 0 && lz == 0) o.set(F + 2, p("tube_light", S));
        }
    }
    static class Station extends Tunnels {
        final BlockState wall = m("bricks"), floor = m("diamond_plate"), ceil = m("concrete_ceiling"), met = m("metal_plates"), conc = m("concrete_wall"); Station(long s) { super(s); C = 11; rooms = .34F; more = .3F; }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int cx = fd(x, C), cz = fd(z, C), c = C / 2, lx = fm(x, C) - c, lz = fm(z, C) - c; boolean rm = isRoom(x, z); int H = rm ? 4 : 3; o.fill(F - 3, F - 1, rm ? conc : floor).fill(F + H, F + 6, ceil); if (w) { o.fill(F, F + 3, r(30, fd(x, 22), fd(z, 22)) < .65F ? wall : met); return; } o.fill(F, F + H - 1, AIR); int[] e = cellExit(x, z); int dx = x - e[0], dz = z - e[1]; Direction d = wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z);
            if (Math.abs(dx) < c && Math.abs(dz) < c) { if (dx == -c + 2 && dz == -c + 1) o.set(F, live("elevator", S)); else if (dx == -c + 1 && dz == c - 2) o.set(F + 2, p("exit_sign", E)); else if (dx == 0 && dz == 0) o.set(F + H - 1, p("tube_light", S)); else if (dx == c - 1 && dz == c - 1) o.set(F, p("medical_box", W)); else if (dx == c - 1 && dz == -c + 1) o.set(F, p("jug", W)); return; }
            if (rm) { if (lx == 0 && lz == 0) { o.set(F + H - 1, p("tube_light", S)); return; } if (d != null && lx == -c + 1 && lz == 2 && r(35, cx, cz) < .62F && at(x - 1, z)) { o.set(F + 1, live("power_box", E)); return; } int k = ri(36, cx, cz, 3); if (k == 0 && Math.abs(lx) == 2 && fm(lz, 2) == 0) { o.set(F, p("utility_box", lx < 0 ? E : W)); return; } if (k == 1 && fm(lx, 3) == 0 && Math.abs(lz) == 2) { o.set(F, p("generator", dir(71, x, z))); return; } if (d != null) { String t = h < .10F ? "utility_box" : h < .14F ? "barrel_red" : h < .18F ? "locker" : h < .22F ? "tool_chest" : h < .25F ? "wooden_crate" : h < .28F ? "extinguisher" : null; if (t != null) { o.set(F, p(t, d)); return; } } }
            else { if (Math.abs(lz) <= 1 && Math.abs(lx) > 1) { if (lz == -1) o.set(F + 2, p("cables", S)); if (lz == 1 && r(33, cx, cz) < .6F) o.set(F + 2, p("pipe_mid", S)); } else if (Math.abs(lx) <= 1 && Math.abs(lz) > 1) { if (lx == 1) o.set(F + 2, p("cables", E)); if (lx == -1 && r(33, cx, cz) < .6F) o.set(F + 2, p("pipe_mid", E)); } }
            if (d != null && o.free(F + 1)) { if (h > .945F) o.set(F + 1, p("cage_lamp", d)); else if (h > .930F) o.set(F + 1, arrow(x, z, d)); else if (h > .920F) o.set(F + 1, p("mold", d)); else if (h > .914F) o.set(F + 1, p(new String[]{"t_dontrun", "t_look", "blood", "handprints", "t_light"}[ri(72, x, z, 5)], d)); else if (h > .907F) o.set(F, p("cardboard_box", d)); }
        }
    }
    static class Dark extends Tunnels {
        final BlockState wall = m("concrete_dark"), floor = m("concrete_dark"), met = m("dark_metal"), rust = m("rust"); Dark(long s) { super(s); C = 8; rooms = .2F; more = .35F; }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int[] e = cellExit(x, z); int dx = x - e[0], dz = z - e[1], H = isRoom(x, z) ? 4 : 3; float q = r(30, fd(x, 24), fd(z, 24)); if (dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1) { o.fill(4, F + H - 1, AIR).fill(0, 3, wall).fill(F + H, F + 6, wall); return; }
            o.fill(Math.abs(dx) < 4 && Math.abs(dz) < 4 ? 4 : F - 3, F - 1, floor).fill(F + H, F + 6, wall); if (w) { o.fill(F, F + 3, q < .6F ? wall : q < .85F ? met : rust); return; } o.fill(F, F + H - 1, AIR); if (Math.abs(dx) < 3 && Math.abs(dz) < 3) return; Direction d = wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z);
            if (d != null) { if (h < .020F) o.set(F + 1, arrow(x, z, d)); else if (h < .034F) o.set(F + 1, p(new String[]{"t_light", "smile", "smile", "t_look", "handprints", "blood", "t_behind"}[ri(72, x, z, 7)], d)); else if (h < .042F) o.set(F, p("locker", d)); else if (h < .048F) o.set(F, p("cardboard_box", d)); else if (h < .054F) o.set(F, p("bed_frame", d)); else if (h < .058F) o.set(F, p("jug", d)); else if (h < .064F) o.set(F, p("pipe_up", d)); } if (h > .997F) o.set(F, p("wheelchair", dir(71, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 4
    static class Office extends Kit implements Column, Solid {
        final BlockState wall = m("office_wall"), floor = m("office_carpet"), ceil = m("ceiling_white"), lamp = m("lamp_cool"); static final int C = 12; Office(long s) { super(s); }
        int[] ex(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C) * C, fd(e[1], C) * C}; }
        boolean hall(int cx, int cz) { return fm(cx, 3) == 0 || fm(cz, 4) == 0; }
        public boolean at(int x, int z) {
            int cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C); if (lx != 0 && lz != 0) return false; if (lx == 0 && lz == 0) return true; boolean west = lx == 0; int l = west ? lz : lx; boolean h1 = hall(cx, cz), h2 = west ? hall(cx - 1, cz) : hall(cx, cz - 1); if (h1 && h2) return l < 2 || l > 10; boolean open = west ? openW(1, cx, cz, .45F) : openN(1, cx, cz, .45F); if (!open) return true; float h = r(west ? 5 : 6, cx, cz); if (h < .16F) return false; int o = 2 + ri(8, cx, cz, 7); return l < o || l > o + 1;
        }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int H = 3, cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C); o.fill(F - 3, F - 1, floor).fill(F + H, F + H + 2, ceil); if (w) { o.fill(F, F + H - 1, wall); return; } o.fill(F, F + H - 1, AIR); if (fm(x, 4) == 2 && fm(z, 4) == 2) o.set(F + H, lamp); int[] e = ex(x, z); int dx = x - e[0], dz = z - e[1]; boolean exit = dx > 0 && dz > 0 && dx < C && dz < C; Direction d = wallBehind(x, z, this, (x ^ z) & 3); float h = r(70, x, z);
            if (exit) { if (dz == 1 && dx == 1 && false) return; if (dx == 1 && dz == 2) { o.set(F, live("elevator", E)); return; } if (dx == 1 && dz == 5) { o.set(F + 2, p("exit_sign", E)); return; } if (dx == 1 && dz < 5) return; if (dx == 11 && dz == 1) o.set(F, p("plant", W)); if (dx == 11 && dz == 11) o.set(F, p("sofa", W)); return; }
            if (hall(cx, cz)) { if (d != null) { String t = h < .025F ? "plant" : h < .045F ? "cooler" : h < .055F ? "mono_chair" : h < .062F ? "extinguisher" : h < .070F ? "cardboard_box" : null; if (t != null) o.set(F, p(t, d)); else if (h < .082F) o.set(F + 1, arrow(x, z, d)); else if (h < .090F) o.set(F + 1, p("picture", d)); else if (h < .094F) o.set(F + 1, p("window_dark", d)); else if (h < .096F) o.set(F, p("door_white", d).setValue(dev.noclip.content.PropBlock.LIVE, r(73, x, z) < .3F)); else if (h < .099F) o.set(F + 1, p("t_notme", d)); else if (h < .103F) o.set(F, p("door_office", d).setValue(dev.noclip.content.PropBlock.LIVE, r(79, x, z) < .12F)); } if (h > .998F) o.set(F, p("wet_floor", dir(71, x, z))); return; }
            int k = ri(36, cx, cz, 5); if (k <= 2) { if ((lx == 3 || lx == 8) && fm(lz, 3) == 2 && lz < 11) { if (r(37, x, z) < .82F) o.set(F, p("office_desk", lx == 3 ? E : W)); float t = r(38, x, z); if (t < .45F && !o.free(F)) { } return; } if ((lx == 2 || lx == 9) && fm(lz, 3) == 2 && lz < 11) { if (r(39, x, z) < .8F) o.set(F, p("school_chair", lx == 2 ? E : W)); return; } } else if (k == 3) { if (lx == 6 && lz == 6) o.set(F, p("dining_table", E)); else if (Math.abs(lx - 6) == 2 && Math.abs(lz - 6) <= 1 && r(39, x, z) < .7F) o.set(F, p("mono_chair", lx < 6 ? E : W)); } else if (fm(lx, 3) == 1 && lz > 2 && lz < 10 && fm(lz, 2) == 0) { o.set(F, p("shelves", E)); return; }
            if (d != null && o.free(F)) { String t = h < .03F ? "shelf_cabinet" : h < .05F ? "plant" : h < .07F ? "cardboard_box" : h < .085F ? "cooler" : h < .10F ? "bookshelf" : h < .112F ? "trash_can" : h < .118F ? "locker" : h < .124F ? "television" : null; if (t != null) o.set(F, p(t, d)); else if (h < .150F) o.set(F + 1, p("window_dark", d)); else if (h < .158F) o.set(F + 1, arrow(x, z, d)); else if (h < .162F) o.set(F + 1, p("t_notme", d)); else if (h < .166F) o.set(F + 1, p("blood", d)); }
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 5

    // ------------------------------------------------------------------------------------------------ LEVEL 7
    static class Ocean extends Kit implements Column {
        final BlockState sand = m("sand"), top = m("concrete_dark"), rock = m("cave_dark"), wall = m("wallpaper_stained"), wood = m("planks"), lamp = m("lamp_dim"), conc = m("concrete_wall"); static final int SEA = 80, C = 56; Ocean(long s) { super(s); }
        public void at(int x, int z, Out o) {
            float n = fbm(50, x / 46F, z / 46F), r = fbm(54, x / 13F, z / 13F); int ground = 44 + (int) (n * 26) + (r > .66F ? (int) ((r - .66F) * 40) : 0); o.fill(0, ground - 1, r > .66F ? rock : sand).fill(ground, SEA - 1, water()).fill(SEA, 99, AIR).fill(100, 103, top); int cx = fd(x, C), cz = fd(z, C), lx = fm(x, C) - 28, lz = fm(z, C) - 28; int ox = ri(41, cx, cz, 17) - 8, oz = ri(42, cx, cz, 17) - 8; lx -= ox; lz -= oz;
            int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1]; int g = 52; if (Math.abs(dx) <= 9 && Math.abs(dz) <= 9) { // the shaft down there
                int a = Math.max(Math.abs(dx), Math.abs(dz)); if (a <= 4) { o.fill(0, g - 1, conc); boolean edge = a == 4; o.fill(g, g + 4, edge && !(dz == 4 && Math.abs(dx) <= 1) ? conc : water()).fill(g + 5, g + 5, conc).fill(g + 6, SEA - 1, water()); if (dx == 0 && dz == -3) o.set(g, live("door_metal", S)); if (dx == 1 && dz == -3) o.set(g + 2, p("exit_sign", S)); if (dx == 0 && dz == 0) o.set(g + 5, m("lamp_cool")); } else { int h = Math.min(ground, g); o.fill(0, h - 1, sand).fill(h, SEA - 1, water()); if (Math.abs(dx) == 5 && dz == 5) { o.fill(h, SEA + 1, conc); o.set(SEA + 2, m("lamp_red")); } } return; }
            if (Math.abs(lx) <= 5 && Math.abs(lz) <= 5) { // a room that stands in the water
                boolean edge = Math.abs(lx) == 5 || Math.abs(lz) == 5, door = Math.abs(lx) <= 1 && lz == 5 || Math.abs(lz) <= 1 && lx == 5; o.fill(ground, SEA - 1, edge ? conc : wood); o.set(SEA - 1, wood).fill(SEA, SEA + 2, edge && !door ? wall : AIR).fill(SEA + 3, SEA + 4, conc); if (!edge && Math.abs(lx) % 4 == 0 && Math.abs(lz) % 4 == 0 && (lx == 0 && lz == 0)) o.set(SEA + 3, lamp);
                float v = r(43, cx, cz); if (lx == -4 && lz == -4) o.set(SEA, p(v < .5F ? "bookshelf" : "grandfather_clock", S)); if (lx == 0 && lz == -4) o.set(SEA, p("sofa", S)); if (lx == 4 && lz == -4) o.set(SEA, p("television", W)); if (lx == -4 && lz == 1) o.set(SEA, p("shelf_cabinet", E)); if (lx == -4 && lz == 4) o.set(SEA, p(v < .6F ? "jug" : "medical_box", E)); if (lx == 4 && lz == 3) o.set(SEA, p("suitcase", W)); if (lx == -4 && lz == -1) o.set(SEA + 1, p("t_water", E)); if (lx == 3 && lz == 4) o.set(SEA + 1, p("lifebuoy", N)); if (lx == 2 && lz == -4) o.set(SEA + 1, arrow(x, z, S)); if (lx == -4 && lz == 3) o.set(SEA + 1, arrow(x, z, E)); return; }
            float h = r(70, x, z); if (h < .012F) o.set(ground, p("boulder", dir(71, x, z))); else if (h < .016F) o.set(ground, p("rock", dir(71, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 8
    static class Cave extends Kit implements Column {
        final BlockState a = m("cave_wall"), b = m("cave_floor"), c = m("cave_dark"); Cave(long s) { super(s); }
        int floor(int x, int z) { return 28 + (int) (fbm(50, x / 30F, z / 30F) * 9 + noise(57, x / 6F, z / 6F) * 1.2F); }
        int roof(int x, int z) { float p = fbm(60, x / 15F, z / 15F), q = noise(66, x / 40F, z / 40F); int f = floor(x, z); int h = (int) (2.6F + q * 7 + noise(67, x / 5F, z / 5F) * 2.2F - Math.max(0, p - .52F) * 46); return f + h; }
        public void at(int x, int z, Out o) {
            int f = floor(x, z), t = roof(x, z); int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1], far = Math.max(Math.abs(dx), Math.abs(dz)); if (far <= 7) { int g = floor(e[0], e[1]); f = g; t = g + (far <= 5 ? 5 : 4); } boolean dark = noise(80, x / 50F, z / 50F) > .6F; BlockState wall = dark ? c : a; if (t - f < 2) { o.fill(0, 127, null); o.fill(12, 62, wall); return; }
            o.fill(12, f - 1, b).fill(f, t - 1, AIR).fill(t, 62, wall); float h = r(70, x, z); int room = t - f;
            if (far <= 7) { if (dx == 0 && dz == -4) { o.set(f, live("castle_door", S)); return; } if (dz == -5 && Math.abs(dx) <= 4) { o.fill(f, t, wall); return; } if (dx == -2 && dz == -4 || dx == 2 && dz == -4) { o.set(f + 1, p("cage_lamp", S)); return; } if (dx == 3 && dz == -3) o.set(f, p("wooden_crate", S)); if (dx == -3 && dz == -3) o.set(f, p("jug", S)); return; }
            if (h < .030F && room >= 4) o.set(t - 1, p("stalactite", dir(71, x, z))); else if (h < .050F) o.set(f, p("stalagmite", dir(71, x, z))); else if (h < .075F) o.set(f, p("rock", dir(71, x, z))); else if (h < .085F) o.set(f, p("boulder", dir(71, x, z))); else if (h < .0875F) o.set(f, p("roots", dir(71, x, z))); else if (h < .0885F) o.set(f, p("dead_trunk", dir(71, x, z)));
            else { Direction d = null; for (int i = 0; i < 4 && d == null; i++) { Direction q = Direction.from2DDataValue(i); int X = x - q.getStepX(), Z = z - q.getStepZ(); if (floor(X, Z) >= f + 2 && floor(X, Z) < f + 6 || roof(X, Z) - floor(X, Z) < 2) d = q; } if (d != null) { if (h > .987F) o.set(f + 1, p("cage_lamp", d)); else if (h > .972F) o.set(f + 1, arrow(x, z, d)); else if (h > .966F) o.set(f, p("wooden_crate", d)); else if (h > .962F) o.set(f + 1, p("handprints", d)); else if (h > .958F) o.set(f, p("jug", d)); } }
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 9

    // ------------------------------------------------------------------------------------------------ LEVEL 10
    static class Wheat extends Kit implements Column {
        final BlockState grass = m("grass"), dirt = m("dirt"), pl = m("planks"), roof = m("corrugated"); Wheat(long s) { super(s); }
        int h(int x, int z) { return F - 1 + (int) (fbm(50, x / 60F, z / 60F) * 5); }
        public void at(int x, int z, Out o) {
            int[] e = nearest(x, z); int dx = x - e[0], dz = z - e[1]; int y = h(x, z); if (Math.abs(dx) <= 11 && Math.abs(dz) <= 11) { int g = h(e[0], e[1]), a = Math.max(Math.abs(dx), Math.abs(dz)); y = a <= 8 ? g : g + Integer.signum(y - g) * Math.min(Math.abs(y - g), a - 8); } boolean path = Math.abs(fm(x + (int) (fbm(55, z / 40F, 3) * 24), 88) - 44) <= 1 || Math.abs(fm(z + (int) (fbm(56, x / 40F, 9) * 24), 88) - 44) <= 1; o.fill(F - 12, y - 1, dirt).set(y, path || Math.abs(dx) <= 8 && Math.abs(dz) <= 8 ? dirt : grass).fill(y + 1, 110, AIR); int f = y + 1;
            if (Math.abs(dx) <= 6 && Math.abs(dz) <= 5) { boolean edge = Math.abs(dx) == 6 || Math.abs(dz) == 5; int up = 5 - Math.abs(dz); o.set(y, pl); if (edge && !(dz == 5 && Math.abs(dx) <= 1)) o.fill(f, f + 3 + (Math.abs(dx) == 6 ? up : 0), pl); if (dz == 5 && Math.abs(dx) <= 1) o.fill(f + 3, f + 3, pl); o.set(f + 4 + up, roof).set(f + 3 + up, edge && Math.abs(dx) == 6 ? pl : roof); if (dx == 0 && dz == -4) o.set(f, live("castle_door", S)); if (dx == 2 && dz == -4 || dx == -2 && dz == -4) o.set(f + 1, p("cage_lamp", S)); if (dx == 5 && dz == 0) o.set(f, p("wine_barrel", W)); if (dx == 5 && dz == 2) o.set(f, p("wooden_crate", W)); if (dx == -5 && dz == 1) o.set(f, p("tool_chest", E)); return; }
            int sx = fm(x, 44) - 20, sz = fm(z, 44) - 20; if (sx >= 0 && sz >= 0 && sx + sz <= 1 && (Math.abs(dx) > 14 || Math.abs(dz) > 14)) { // a sign post
                int g = h(x - sx, z - sz) + 1; if (sx + sz == 0) o.fill(f, g + 2, pl); else o.set(g + 2, arrow(x, z, sx == 1 ? E : S)); return; }
            float q = r(70, x, z); if (path) { if (q < .003F) o.set(f, p("tyre", dir(71, x, z))); else if (q < .005F) o.set(f, p("jug", dir(71, x, z))); else if (q < .0065F) o.set(f, p("wooden_crate", dir(71, x, z))); else if (q < .05F) o.set(f, p("weeds", S)); return; } if (Math.abs(dx) <= 8 && Math.abs(dz) <= 8) return; float thin = noise(58, x / 18F, z / 18F); if (q < .0009F) { o.set(f, p("street_lamp", dir(71, x, z))); return; } if (q < .0016F) { o.set(f, p("dead_trunk", dir(71, x, z))); return; } if (q < (thin > .75F ? .25F : .86F)) o.set(f, p("wheat", dir(71, x, z)));
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL 11

    // ------------------------------------------------------------------------------------------------ LEVEL 37
    static class Pool extends Kit implements Column, Solid {
        final BlockState tile = m("pool_tile"), blue = m("pool_tile_blue"), lamp = m("lamp_cool"), warm = m("lamp"); static final int C = 14; Pool(long s) { super(s); }
        int[] ex(int x, int z) { int[] e = nearest(x, z); return new int[]{fd(e[0], C) * C, fd(e[1], C) * C}; }
        int high(int cx, int cz) { float h = r(30, fd(cx, 2), fd(cz, 2)); return h < .35F ? 4 : h < .7F ? 6 : 10; }
        public boolean at(int x, int z) {
            int cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C); if (lx < 2 || lz < 2) { if (lx < 2 && lz < 2) return true; boolean west = lx < 2; int l = west ? lz : lx; boolean open = west ? openW(1, cx, cz, .5F) : openN(1, cx, cz, .5F); if (!open) return true; float h = r(west ? 5 : 6, cx, cz); if (h < .3F) return fm(l, 4) == 3; if (h < .6F) return l < 5 || l > 10; return l < 6 || l > 8; } int k = ri(31, cx, cz, 5); if (k == 1) return (lx == 5 || lx == 10) && (lz == 5 || lz == 10); if (k == 2) return lx >= 7 && lx <= 8 && lz >= 7 && lz <= 8; return false;
        }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z); int cx = fd(x, C), cz = fd(z, C), lx = fm(x, C), lz = fm(z, C), H = high(cx, cz); boolean wallLine = lx < 2 || lz < 2; int HH = wallLine ? 4 : H; float h = r(70, x, z); int[] e = ex(x, z); int dx = x - e[0], dz = z - e[1]; boolean exit = dx > 1 && dz > 1 && dx < C && dz < C;
            int k = ri(32, cx, cz, 5), depth = wallLine ? 1 : exit ? 0 : k == 0 ? 0 : k == 1 ? 1 : k == 2 ? 1 : k == 3 ? 2 : 4; if (!wallLine && depth > 1 && (lx == 2 || lz == 2 || lx == 13 || lz == 13)) depth = 1; BlockState fl = depth >= 2 ? blue : tile; o.fill(F - 8, F - 1 - depth, fl); if (depth > 0) o.fill(F - depth, F - 1, water()); if (w) { o.fill(F - 8, F + 14, tile); return; }
            o.fill(F, F + HH - 1, AIR).fill(F + HH, F + 14, tile); if (!wallLine && fm(lx - 2, 4) == 1 && fm(lz - 2, 4) == 1) o.set(F + HH, H == 10 ? warm : lamp); Direction d = wallBehind(x, z, this, (x ^ z) & 3);
            if (exit) { if (dx == 7 && dz == 2 && at(x, z - 1)) o.set(F, live("door_white", S)); else if (dx == 2 && dz == 2) o.set(F, live("door_white", E)); else if (dx == 2 && dz == 3) o.set(F + 2, p("exit_sign", E)); else if (dx == 12 && dz == 12) o.set(F, p("jug", W)); return; }
            if (depth == 0) { if (h < .006F) o.set(F, p("mono_chair", dir(71, x, z))); else if (h < .009F) o.set(F, p("duck", dir(71, x, z))); else if (d != null && h < .03F) o.set(F, p("plant", d)); else if (d != null && h < .04F) o.set(F, p("jug", d)); } if (d != null) { if (h > .985F) o.set(F + 1, p("lifebuoy", d)); else if (h > .972F) o.set(F + 1, arrow(x, z, d)); else if (h > .964F && depth > 0) { o.set(F, p("ladder", d)); } }
        }
    }

    // ------------------------------------------------------------------------------------------------ LEVEL !
    static class Run extends Kit implements Column, Solid {
        final BlockState wall = m("hospital_wall"), floor = m("checker"), ceil = m("ceiling_white"), red = m("lamp_red"), conc = m("concrete_wall"), metal = m("dark_metal"), plank = m("planks"); static final int LEN = RedHall.LEN; Run(long s) { super(s); } @Override int[] door(int x, int z) { int n = fd(z, 64); return new int[]{LEN, n * 64 + RedHall.mid(n, LEN)}; }
        public boolean at(int x, int z) { int lane = fd(z, 64), l = fm(z, 64), h = RedHall.half(x); return x < 0 || x > LEN || Math.abs(l - RedHall.mid(lane, x)) > h && Math.abs(l - RedHall.mid(lane, x - 1)) > Math.min(h, RedHall.half(x - 1)) - 1 && Math.abs(l - RedHall.mid(lane, x + 1)) > Math.min(h, RedHall.half(x + 1)) - 1; }
        public void at(int x, int z, Out o) {
            boolean w = at(x, z), tall = RedHall.tall(x), ward = RedHall.ward(x), broken = RedHall.broken(x), by = x > 311 && x < 370; int H = tall ? 8 : 3; o.fill(F - 3, F - 1, floor); if (by) o.fill(F + H, F + 11, wall); o.fill(F + H, F + H + 2, ceil); if (w) { o.fill(F, F + (by ? 11 : 2), wall); return; } o.fill(F, F + H - 1, AIR); int lane = fd(z, 64), l = fm(z, 64) - RedHall.mid(lane, x); float h = r(70, x, z);
            if (broken) { if (fm(x, 4) == 1 && l == 0) o.set(F + 3, m("lamp_dim")); int n = fd(x, 9), side = r(74, n, lane) < .5F ? -2 : 1; if (x > 256 && x < 305 && fm(x, 9) < 2) { o.fill(F - 3, F - 1, AIR); if (l == side || l == side + 1) o.set(F - 1, plank); } return; }
            if (tall) { if (fm(x, 8) == 4 && fm(l + 6, 6) == 0) o.set(F + 8, red); if (fm(x, 8) == 0 && Math.abs(l) == 7) o.fill(F, F + 7, metal); return; }
            if (l == 0 && fm(x, 6) == 2 || ward && Math.abs(l) == 5 && fm(x, 6) == 5) o.set(F + 3, x > LEN - 8 ? m("lamp") : red); if (x == LEN && l == 0) { o.set(F, live("door_exit", W)); return; } if (x >= 236 && x <= 238 && at(x, z - 1) && !at(x, z + 1) && l < 0) { if (x == 237) o.set(F, live("door_white", S)); return; } if (x == LEN && l == 1) { o.set(F + 2, p("exit_sign", W)); return; } if (x < 14 || x > LEN - 6 || x > 243 && x < 254) { if (x == 3 && l == 2) o.set(F, p("jug", N)); return; }
            if (ward) { int a = Math.abs(l); if (x > 113 && x < 148 && fm(x, 4) == 1 && (a == 3 || a == 6)) { o.set(F, p(h < .8F ? "bed_frame" : "wheelchair", l < 0 ? S : N)); return; } if (x > 116 && fm(x, 9) == 4 && l == (ri(75, x, lane, 2) == 0 ? -2 : 2)) { o.set(F, p(h < .5F ? "wheelchair" : "bed_frame", dir(71, x, z))); return; } if (a < 3) return; }
            Direction d = wallBehind(x, z, this, 0);
            if (h < .040F && Math.abs(l) <= 2) o.set(F, p(new String[]{"bed_frame", "wheelchair", "barrel", "wooden_crate", "trash_can", "side_table", "utility_box"}[ri(72, x, z, 7)], dir(71, x, z))); else if (d != null && h < .06F) o.set(F + 1, p("handprints", d)); else if (d != null && h < .075F) o.set(F + 1, p("blood", d)); else if (d != null && h < .085F) o.set(F + 1, p("t_behind", d)); else if (d != null && h < .16F) o.set(F, p("door_office", d));
        }
    }
}
