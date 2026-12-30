package dev.noclip.gen;

import dev.noclip.*;
import dev.noclip.content.PropBlock;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.state.BlockState;

/** Breaks the pattern of a level: halls that are far too big, floors above floors, and places nobody would build. One zone per cell; a path around every zone keeps all of it connected. */
public final class Wild {
    static final int CELL = 140, F = Kit.F, RING = 3;
    public enum Kind { HALL, ATRIUM, RINGS, NEST, SHRINK, SUNK, RUIN, STAIRS, HIGH, LOW, BLACK, MARK, /* outside */ TOWERS, SQUARE, CIRCLE, CHASM, CAVERN, PIER, ISLAND, /* see Own: every one of these in one level only */ PITS, ARCHES, DEPOT, DECKS, BORE, PLANT, VOID, CAGES, TURBINES, SANCTUM, CUBICLES, WINDOWS, BEVERLY, BOILERS, GRAND, SERPENT, SLITS, EMPTY, COLONNADE, WELLS, CAROUSEL, STAGE, BENDS, GALLERIES, TRUSS, HOARD, CHIMNEYS, MINE, SLABS, LANES, TIERS, BACKSTAGE, FOODCOURT, STORE, GARDEN, OVERPASS, UNDERPASS, UPWARDS }
    public record Zone(Kind kind, int x, int z, int rx, int rz, int h, int s) {}
    private record Look(String wall, String alt, String floor, String ceil, String lamp) {}
    private static final Map<String, Look> LOOK = new HashMap<>(Map.of("level_0", new Look("wallpaper", "wallpaper_stained", "carpet", "ceiling", "lamp"), "level_fun", new Look("party_wall", "party_wall", "hotel_carpet", "ceiling", "lamp"), "level_1", new Look("concrete_wall", "bricks", "concrete_floor", "concrete_ceiling", "lamp_cool"), "level_2", new Look("concrete_wall", "rust", "concrete_dark", "concrete_wall", "lamp_dim"), "level_3", new Look("bricks", "metal_plates", "diamond_plate", "concrete_ceiling", "lamp_cool"), "level_4", new Look("office_wall", "slab_tile", "office_carpet", "ceiling_white", "lamp_cool"), "level_5", new Look("hotel_wall", "hotel_wood", "hotel_carpet", "hotel_ceiling", "lamp_dim"), "level_6", new Look("concrete_dark", "dark_metal", "concrete_dark", "concrete_dark", "lamp_cool"), "level_37", new Look("pool_tile", "pool_tile_blue", "pool_tile", "pool_tile", "lamp_cool")));
    /** Only the landmark, nothing else fits in here. */ private static final Set<String> BARE = Set.of("level_12", "level_14", "level_21", "level_24", "level_188");
    static { LOOK.putAll(Map.of("level_13", new Look("beige_wall", "office_wall", "lino", "hotel_ceiling", "lamp_warm"), "level_19", new Look("planks", "hotel_wood", "wood_floor", "planks", "lamp_dim"), "level_21", new Look("office_wall", "hotel_wood", "checker", "ceiling_white", "lamp"), "level_22", new Look("concrete_wall", "rust", "concrete_floor", "concrete_dark", "lamp_cool"), "level_25", new Look("arcade_wall", "dark_metal", "arcade_carpet", "ceiling_white", "lamp_dim"), "level_33", new Look("office_wall", "corrugated", "slab_tile", "ceiling_white", "lamp_cool"), "level_188", new Look("courtyard", "concrete_smooth", "concrete_smooth", "white_void", "lamp"))); }
    static { LOOK.put("level_hub", new Look("concrete_wall", "concrete_paint", "concrete_smooth", "concrete_ceiling", "lamp_warm")); }
    /** What there is in the levels with a ceiling. A shape belongs to one level, so no level is another one with different wallpaper. (Lamps that are out are not a shape.) */
    private static final Map<String, Kind[]> IN = Map.ofEntries(
        Map.entry("level_0", new Kind[]{Kind.PITS, Kind.ARCHES, Kind.SHRINK, Kind.NEST, Kind.HIGH, Kind.BLACK}),
        Map.entry("level_1", new Kind[]{Kind.HALL, Kind.DEPOT, Kind.DECKS}),
        Map.entry("level_2", new Kind[]{Kind.BORE, Kind.PLANT, Kind.VOID, Kind.BLACK}),
        Map.entry("level_3", new Kind[]{Kind.CAGES, Kind.TURBINES, Kind.SANCTUM, Kind.LOW}),
        Map.entry("level_4", new Kind[]{Kind.ATRIUM, Kind.CUBICLES, Kind.WINDOWS}),
        Map.entry("level_5", new Kind[]{Kind.BEVERLY, Kind.BOILERS, Kind.GRAND}),
        Map.entry("level_6", new Kind[]{Kind.SERPENT, Kind.SLITS, Kind.EMPTY}),
        Map.entry("level_37", new Kind[]{Kind.SUNK, Kind.COLONNADE, Kind.WELLS}),
        Map.entry("level_fun", new Kind[]{Kind.RINGS, Kind.CAROUSEL, Kind.STAGE}),
        Map.entry("level_13", new Kind[]{Kind.STAIRS, Kind.BENDS, Kind.GALLERIES}),
        Map.entry("level_19", new Kind[]{Kind.TRUSS, Kind.HOARD, Kind.CHIMNEYS}),
        Map.entry("level_22", new Kind[]{Kind.RUIN, Kind.MINE, Kind.SLABS}),
        Map.entry("level_25", new Kind[]{Kind.LANES, Kind.TIERS, Kind.BACKSTAGE}),
        Map.entry("level_hub", new Kind[]{Kind.OVERPASS, Kind.UNDERPASS, Kind.UPWARDS}),
        Map.entry("level_33", new Kind[]{Kind.FOODCOURT, Kind.STORE, Kind.GARDEN}));
    private static final Map<String, Kind[]> OUT = Map.of("level_12", new Kind[]{Kind.MARK}, "level_14", new Kind[]{Kind.MARK}, "level_24", new Kind[]{Kind.MARK}, "level_7", new Kind[]{Kind.TOWERS, Kind.PIER, Kind.PIER, Kind.ISLAND}, "level_8", new Kind[]{Kind.CAVERN, Kind.CAVERN, Kind.CHASM}, "level_9", new Kind[]{Kind.TOWERS, Kind.CIRCLE, Kind.SQUARE}, "level_10", new Kind[]{Kind.CIRCLE, Kind.TOWERS}, "level_11", new Kind[]{Kind.SQUARE, Kind.TOWERS, Kind.HALL});

    static boolean indoor(Levels l) { return LOOK.containsKey(l.id); }
    static Zone zone(Kit k, Levels l, int x, int z) { if (l == null) return null; long c = BlockPos.asLong(Kit.fd(x, CELL), 0, Kit.fd(z, CELL)); var o = k.zones.get(c); if (o == null) { if (k.zones.size() > 20000) k.zones.clear(); k.zones.put(c, o = Optional.ofNullable(find(k, l, x, z))); } return o.orElse(null); }
    private static Zone find(Kit k, Levels l, int x, int z) {
        boolean in = indoor(l); if (!in && !OUT.containsKey(l.id)) return null; int a = Kit.fd(x, CELL), b = Kit.fd(z, CELL); float q = k.r(960, a, b); int cx = a * CELL + CELL / 2 + k.ri(961, a, b, 25) - 12, cz = b * CELL + CELL / 2 + k.ri(962, a, b, 25) - 12, s = k.ri(963, a, b, 1 << 16); boolean mark = Kit.fm(a, 3) == k.ri(964, Kit.fd(a, 3), Kit.fd(b, 3), 3) && Kit.fm(b, 3) == k.ri(965, Kit.fd(a, 3), Kit.fd(b, 3), 3);
        if (!mark && (q > .86F || BARE.contains(l.id))) return null; Kind[] list = in ? IN.get(l.id) : OUT.get(l.id); Kind t = mark ? Kind.MARK : list[k.ri(966, a, b, list.length)]; float u = k.r(967, a, b), v = k.r(968, a, b); 
        int rx, rz, h; switch (t) {
            case HALL -> { rx = 27 + (int) (u * 19); rz = 27 + (int) (v * 19); h = 28 + (int) (k.r(969, a, b) * 32); } case ATRIUM -> { rx = rz = 13 + (int) (u * 5); h = 5 * (5 + (int) (v * 7)); } case RINGS -> { rx = rz = 28 + (int) (u * 15); h = 5 + (int) (v * 4); } case NEST -> { rx = rz = 28 + (int) (u * 3) * 5; h = 4 + rx / 3; } case SHRINK -> { boolean w = u < .5F; rx = w ? 44 : 9; rz = w ? 9 : 44; h = 14; }
            case SUNK -> { rx = 24 + (int) (u * 16); rz = 24 + (int) (v * 16); h = 26; } case RUIN -> { rx = 28 + (int) (u * 14); rz = 28 + (int) (v * 14); h = 22; } case STAIRS -> { rx = 24 + (int) (u * 14); rz = 24 + (int) (v * 14); h = 17; } case HIGH -> { rx = 36 + (int) (u * 10); rz = 36 + (int) (v * 10); h = 2 + (int) (k.r(969, a, b) * 8); } case LOW, BLACK -> { rx = 26 + (int) (u * 18); rz = 26 + (int) (v * 18); h = 0; }
            default -> { int[] own = Own.size(t, u, v, k.r(969, a, b)); rx = own == null ? 44 : own[0]; rz = own == null ? 44 : own[1]; h = own == null ? 60 : own[2]; } }
        int[] e = k.nearest(cx, cz); int gap = in ? 32 : 66; if (Math.abs(e[0] - cx) < rx + gap && Math.abs(e[1] - cz) < rz + gap) return null; return new Zone(t, cx, cz, rx, rz, h, s);
    }
    static boolean touches(Kit k, Levels l, int x, int z, int r) { for (int a = -r; a <= r; a += r) for (int b = -r; b <= r; b += r) { Zone q = zone(k, l, x + a, z + b); if (q != null && q.kind != Kind.HIGH && q.kind != Kind.BLACK && Math.abs(x - q.x) <= q.rx + RING + r && Math.abs(z - q.z) <= q.rz + RING + r) return true; } return false; }

    static boolean mat(BlockState s) { return s != null && s.getBlock() instanceof dev.noclip.content.MatBlock; }
    static void apply(Kit k, Levels l, int x, int z, Out o) {
        Zone q = zone(k, l, x, z); if (q == null) return; int dx = x - q.x, dz = z - q.z, ax = Math.abs(dx), az = Math.abs(dz); if (!indoor(l)) { Outside.apply(k, l, q, x, z, dx, dz, o); return; } if (ax > q.rx + RING || az > q.rz + RING) return; Look L = LOOK.get(l.id); BlockState wall = Kit.m(L.wall), alt = Kit.m(L.alt), floor = Kit.m(L.floor), ceil = Kit.m(L.ceil), lamp = Kit.m(L.lamp); boolean pool = l.id.equals("level_37"), edge = ax <= q.rx && az <= q.rz && (ax == q.rx || az == q.rz), inside = ax < q.rx && az < q.rz;
        if (q.kind == Kind.HIGH || q.kind == Kind.LOW || q.kind == Kind.BLACK) { if (ax <= q.rx && az <= q.rz) keep(q, o, ceil, wall, edge); return; }
        if (!inside && !edge) { o.fill(F - 8, F - 1, floor).fill(F, F + 2, Kit.AIR); for (int y = F + 3; y < F + 6; y++) if (!mat(o.a[y])) o.set(y, ceil); return; }
        int top = F + q.h; if (edge) { int t = ax == q.rx ? dz : dx; boolean open = q.kind == Kind.SHRINK ? (q.rx > q.rz ? ax == q.rx && az < 3 : az == q.rz && ax < 3) : Kit.fm(t, 9) >= 3 && Kit.fm(t, 9) <= 5 && Math.min(q.rx, q.rz) - Math.abs(t) > 2; o.fill(F - 8, F - 1, floor).fill(F, top + 2, wall); if (open) o.fill(F, F + 2, Kit.AIR); else if (q.kind == Kind.HALL || q.kind == Kind.MARK) for (int y = F + 8; y < top; y += 9) o.set(y, alt); return; }
        if (q.kind.ordinal() >= Kind.PITS.ordinal()) { Own.fill(k, q, x, z, dx, dz, Math.min(q.rx - ax, q.rz - az), o, wall, alt, floor, ceil, lamp); if (o.free(F) && mat(o.a[F - 1])) deco(k, l, q, x, z, dx, dz, F, o); return; }
        int f = F, c = top; boolean solid = false; int g = (int) (k.r(970, q.s, 1) * 1000); double d = Math.hypot(dx, dz); int in = Math.min(q.rx - ax, q.rz - az), a = Math.max(ax, az);
        switch (q.kind) {
            case HALL -> { int P = 13 + g % 5; solid = Kit.fm(dx + 1, P) < 3 && Kit.fm(dz + 1, P) < 3 && in > 7 && g % 4 != 0; }
            case RINGS -> { int n = (int) (d / 6); boolean band = d - n * 6 < 1.5 && n > 0 && d < q.rx - 1; if (band) { double an = Math.atan2(dz, dx); solid = true; for (int i = 0; i < 2 + n / 2; i++) { double u = k.r(971 + i, q.s, n) * 6.2832; double w = Math.abs(Math.IEEEremainder(an - u, 6.2832)) * n * 6; if (w < 2.2) solid = false; } } c = F + 3 + (int) (d / q.rx * (q.h - 3)); }
            case NEST -> { int n = a / 5; if (a % 5 == 0 && n > 0) { int side = (k.ri(972, q.s, n, 4)) & 3; boolean gap = side == 0 ? dx == a && az <= 1 : side == 1 ? dz == a && ax <= 1 : side == 2 ? dx == -a && az <= 1 : dz == -a && ax <= 1; solid = !gap; } c = F + 3 + a / 3; }
            case SHRINK -> { int L1 = q.rx > q.rz ? ax : az, w = q.rx > q.rz ? az : ax; int R = Math.max(q.rx, q.rz); int half = L1 * 7 / R, hh = 2 + L1 * 10 / R; solid = w > half; c = F + hh; if (solid) c = top; }
            case SUNK -> { int deep = Math.min(l.id.equals("level_6") ? 7 : 14, Math.max(0, (in - 3) / 2)); f = F - deep; c = F + 4 + Math.min(20, in * 2 / 3); solid = in > 14 && Kit.fm(dx, 12) < 2 && Kit.fm(dz, 12) < 2; }
            case RUIN -> { float n = k.fbm(980, x / 9F, z / 9F), m = k.fbm(984, x / 11F, z / 11F); f = F + (ax <= 1 || az <= 1 || in < 3 ? 0 : Math.max(0, Math.min(5, (int) ((n - .45F) * 22)))); c = F + 7 + Math.max(0, (int) ((m - .45F) * 40)); c = Math.min(c, top); solid = false; }
            case STAIRS, ATRIUM, MARK -> {} default -> {}
        }
        o.fill(Math.min(F, f) - 4, f - 1, q.kind == Kind.RUIN && f > F ? alt : floor).fill(f, c - 1, solid ? (q.kind == Kind.HALL ? alt : wall) : Kit.AIR).fill(c, top + 2, ceil); if (f < F && f < F - 4) o.fill(f - 4, f - 1, pool ? Kit.m("pool_tile_blue") : floor); if (solid) return;
        if (pool && f < F) o.fill(f, F - 1, Kit.water());
        boolean lit = !l.id.equals("level_6");
        switch (q.kind) {
            case HALL -> hall(k, q, dx, dz, in, g, o, L, lit); case ATRIUM -> { atrium(k, q, dx, dz, in, o, L, lit); return; } case STAIRS -> stairs(k, q, dx, dz, in, o, L, lit); case MARK -> { Marks.indoor(k, l, q, dx, dz, in, o, L.wall, L.alt, L.floor, L.lamp); }
            default -> { if (Kit.fm(dx, 6) == 2 && Kit.fm(dz, 6) == 2 && lit && (c - f < 16)) o.set(c, lamp); }
        }
        if (o.a[f] != null && !o.a[f].isAir() || !mat(o.a[f - 1])) return; deco(k, l, q, x, z, dx, dz, f, o);
    }
    /** Things on the floor, and arrows on the walls of the zone. */
    private static void deco(Kit k, Levels l, Zone q, int x, int z, int dx, int dz, int f, Out o) {
        float h = k.r(990, x, z); Direction w = dx == q.rx - 1 ? Kit.W : dx == 1 - q.rx ? Kit.E : dz == q.rz - 1 ? Kit.N : dz == 1 - q.rz ? Kit.S : null; int t = w == null ? 0 : w.getAxis() == Direction.Axis.X ? dz : dx; if (w != null && q.kind != Kind.SHRINK && f == F) { int m = Kit.fm(t, 9); if (m == 0 && Kit.fm(t, 18) == 0) { o.set(F + 1, k.arrow(x, z, w)); return; } if (m == 7 && h < .5F && !l.id.equals("level_6")) { o.set(F + 1, Kit.p("cage_lamp", w)); return; } }
        if (h > .9989F) o.set(f, Kit.p(l.id.equals("level_37") ? "duck" : "mono_chair", k.dir(991, x, z))); else if (h > .9983F && f >= F) o.set(f, Kit.p(l.id.equals("level_37") ? "jug" : "cardboard_box", k.dir(991, x, z)));
    }
    /** The level goes on as it is, only the ceiling is somewhere else, or the lamps are gone. */
    private static void keep(Zone q, Out o, BlockState ceil, BlockState wall, boolean edge) {
        int c = F + 2; while (c < F + 16 && !(mat(o.a[c]) && mat(o.a[c + 1]))) c++; boolean solid = mat(o.a[F]) && mat(o.a[F + 1]);
        if (q.kind == Kind.BLACK) { for (int y = F; y < F + 14; y++) if (o.a[y] != null) { String n = name(o.a[y]); if (n.startsWith("lamp")) o.set(y, ceil); else if (n.equals("tube_light") || n.equals("cage_lamp") || n.equals("chandelier") || n.equals("globe_lamp") || n.equals("desk_lamp")) o.set(y, Kit.AIR); } return; }
        if (q.kind == Kind.LOW) { if (!solid && !edge) { o.set(F + 2, name(o.a[c] == null ? ceil : o.a[c]).startsWith("lamp") ? o.a[c] : ceil); o.fill(F + 3, F + 5, ceil); } return; }
        if (edge) { o.fill(c, c + q.h + 3, wall); if (solid) o.fill(F, c + q.h + 3, wall); return; } if (solid) { BlockState s = o.a[F + 1]; o.fill(F + 3, c + q.h + 3, s); return; } BlockState t = o.a[c]; o.fill(c, c + q.h - 1, Kit.AIR).set(c + q.h, t).fill(c + q.h + 1, c + q.h + 3, ceil);
    }
    private static String name(BlockState s) { return s == null ? "" : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); }

    // ------------------------------------------------------------------ inside
    private static void hall(Kit k, Zone q, int dx, int dz, int in, int g, Out o, Look L, boolean lit) {
        BlockState bulb = Kit.m(L.lamp.equals("lamp_dim") ? "lamp" : L.lamp); int P = 13 + g % 5, top = F + q.h, mx = Kit.fm(dx + 1 + P / 2, P), mz = Kit.fm(dz + 1 + P / 2, P); BlockState ceil = Kit.m(L.ceil);
        if (in > 5 && mx < 3 && mz < 3) { int y = F + 9 + (g / 7) % 4; o.set(y + 1, Kit.m(L.alt)); o.set(y, lit && (mx + mz) % 2 == 0 ? bulb : Kit.m(L.alt)); if (mx == 1 && mz == 1) o.fill(y + 2, top - 1, Kit.m("dark_metal")); }
        if (g % 3 != 0) for (int n = 1; n <= 1 + g % 2 && F + n * 7 < top - 4; n++) { int y = F + n * 7; if (in <= 4) o.set(y, Kit.m(L.floor)); if (in == 4 && !(dz < 0 && Math.abs(dz) == q.rz - 4 && dx >= n * 9 - 8 && dx <= n * 9 - 6)) o.set(y + 1, Kit.m(L.alt)); 
            // stairs up along the north side
            int row = q.rz + dz; if ((row == 5 || row == 6) ) { int s = dx - (n * 9 - 13); if (s >= 0 && s < 7) { int b = F + (n - 1) * 7 + s; o.fill(Math.max(F, b - 1), b, Kit.m(L.alt)); } else if (s == 7) o.set(y, Kit.m(L.floor)); } if (n > 1 && row <= 6 && row > 4 && dx >= (n * 9 - 16) && dx < n * 9 - 13) o.set(y - 7, Kit.m(L.floor)); }
        if (in == 2 && Kit.fm(dx + dz, 23) == 0 && o.a[F + 7] != null && mat(o.a[F + 7])) o.set(F + 8, Kit.p(k.r(992, dx + q.x, dz + q.z) < .5F ? "medical_box" : "suitcase", Kit.S));
    }
    /** Many floors around a hole. The stairs change sides on every floor. */
    private static void atrium(Kit k, Zone q, int dx, int dz, int in, Out o, Look L, boolean lit) {
        int n = q.h / 5; BlockState fl = Kit.m(L.floor), alt = Kit.m(L.alt); int R = q.rx; for (int i = 0; i < n; i++) {
            int y = F + i * 5 - 1; int side = i & 3; int t = side == 0 ? dx : side == 1 ? dz : side == 2 ? -dx : -dz, w = side == 0 ? R + dz : side == 1 ? R - dx : side == 2 ? R - dz : R + dx; int prev = i + 3 & 3; int t0 = prev == 0 ? dx : prev == 1 ? dz : prev == 2 ? -dx : -dz, w0 = prev == 0 ? R + dz : prev == 1 ? R - dx : prev == 2 ? R - dz : R + dx;
            if (i > 0) { if (in <= 4) { o.set(y, fl); if (lit && in == 2 && Kit.fm(dx + dz, 7) == 0) o.set(y, Kit.m(L.lamp)); if (in == 1 && Kit.fm(dx * 3 + dz * 5 + i, 9) == 4 && k.r(993, dx * 40 + dz, i + q.s) < .4F) { Direction d = dx == R - 1 ? Kit.W : dx == 1 - R ? Kit.E : dz == R - 1 ? Kit.N : Kit.S; o.set(y + 1, Kit.p(new String[]{"door_metal", "door_white", "door_office", "door_hotel"}[(q.s + i) % 4], d)); } if (in == 2 && i >= 3 && k.r(994, dx * 40 + dz, i + q.s) < .012F) o.set(y + 1, Kit.p(i > 5 ? "medical_box" : "cardboard_box", Kit.S)); }
                boolean gap = w == 4 && t >= -5 && t <= -4 && i < n - 1 || w0 == 4 && t0 >= 1 && t0 <= 2; if (in == 4 && !gap) o.set(y + 1, alt); }
            if (i < n - 1 && (w == 5 || w == 6) && t >= -4 && t <= 2) { int s = Math.min(5, t + 4); if (t <= 0) o.set(y + 1 + s, alt); else o.set(y + 5, fl); } if (i < n - 1 && i > 0 && (w == 5 || w == 6) && t == -5) o.set(y, fl);
        }
        if (in > 4 && dx == 0 && dz == 0) { o.fill(F + 8, F + q.h - 1, Kit.m("dark_metal")); if (lit) o.set(F + 7, Kit.m(L.lamp)); }
    }
    /** Every one of them ends at the ceiling. */
    private static void stairs(Kit k, Zone q, int dx, int dz, int in, Out o, Look L, boolean lit) {
        int P = 11, a = Kit.fd(dx, P), b = Kit.fd(dz, P), lx = Kit.fm(dx, P), lz = Kit.fm(dz, P), t = k.ri(995, q.s + a, b, 6); BlockState alt = Kit.m(L.alt), wall = Kit.m(L.wall); if (in < 4) return; if (t < 4) { boolean al = t < 2; int s = al ? lx : lz, w = al ? lz : lx; if ((t & 1) == 1) s = P - 1 - s; int from = k.ri(996, q.s + a, b, 3); if (w >= 3 && w <= 5) { int y = F + s * 2 - 2 - from; for (int i = 0; i < 2; i++) if (y + i >= F && y + i < F + q.h) o.set(y + i, alt); if (y > F && w == 3 && y + 2 < F + q.h) o.set(y + 2, wall); } }
        if (t == 4 && lx == 5 && lz >= 2 && lz <= 8) { o.fill(F, F + q.h - 1, wall); return; } if (t == 4 && lx == 6 && lz >= 2 && lz <= 8 && lz % 3 == 0) { o.set(F + 1 + k.ri(997, dx + q.s, dz, 12), Kit.p("door_white", Kit.E)); } if (t == 5 && lx >= 4 && lx <= 6 && lz >= 4 && lz <= 6) { if (lx == 5 && lz == 5) { o.fill(F + 6, F + q.h - 1, wall); if (lit) o.set(F + 5, Kit.m(L.lamp)); } } if (lit && lx == 9 && lz == 9) o.set(F + q.h, Kit.m(L.lamp));
    }
}
