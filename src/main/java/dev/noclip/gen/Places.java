package dev.noclip.gen;

import dev.noclip.*;
import dev.noclip.content.PropBlock;
import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Small places between the arrival and the way out. A box of 11 x 11 with a path of two blocks around it, so it never cuts anything off. */
public final class Places {
    public static final int CELL = 72, R = 5, RING = 7; private static final Set<String> IN = Set.of("level_0", "level_1", "level_2", "level_3", "level_4", "level_5", "level_6");
    public enum Kind { SAFE, SCREENS, CALL, LIFT, BIRTHDAY, CLOCKS, BEDROOM, CHAIRS, WARD, OUTPOST }
    public record Place(Kind kind, int x, int z) { public String key() { return x + "," + z; } }

    static boolean any(Levels l) { return l != null && IN.contains(l.id); }
    static Place at(Kit k, Levels l, int x, int z) { if (!any(l)) return null; long c = net.minecraft.core.BlockPos.asLong(Kit.fd(x, CELL), 0, Kit.fd(z, CELL)); var o = k.places.get(c); if (o == null) { if (k.places.size() > 20000) k.places.clear(); k.places.put(c, o = Optional.ofNullable(find(k, l, x, z))); } return o.orElse(null); }
    private static Place find(Kit k, Levels l, int x, int z) {
        int a = Kit.fd(x, CELL), b = Kit.fd(z, CELL); float h = k.r(950, a, b); if (h > .94F) return null; /* these cells were empty in older versions, the others must stay what they are */ boolean camp = h > .85F; int px = a * CELL + RING + 1 + k.ri(951, a, b, CELL - 2 * RING - 2), pz = b * CELL + RING + 1 + k.ri(952, a, b, CELL - 2 * RING - 2); int[] e = k.nearest(px, pz); if (Math.abs(e[0] - px) < 34 && Math.abs(e[1] - pz) < 34) return null;
        if (Wild.touches(k, l, px, pz, RING + 1)) return null; float q = k.r(953, a, b); Kind t = camp ? Kind.OUTPOST : q < .30F ? Kind.SAFE : q < .43F ? Kind.SCREENS : q < .56F ? Kind.CALL : q < .66F ? Kind.LIFT : q < .73F ? Kind.BIRTHDAY : q < .80F ? Kind.CLOCKS : q < .87F ? Kind.BEDROOM : q < .94F ? Kind.CHAIRS : Kind.WARD; return new Place(t, px, pz);
    }
    /** Changes a column that is ready when it belongs to a place. */
    static void apply(Kit k, Levels l, int x, int z, Out o) {
        Place p = at(k, l, x, z); if (p == null) return; int dx = x - p.x, dz = z - p.z, a = Math.max(Math.abs(dx), Math.abs(dz)); if (a > RING) return; int F = Kit.F; if (l.id.equals("level_6")) o.fill(F - 3, F - 1, Kit.m("concrete_dark")); o.fill(F, F + 2, Kit.AIR); if (!(o.a[F + 3] != null && !o.a[F + 3].isAir()) || a <= R) o.fill(F + 3, F + 4, Kit.m(ceil(p.kind)));
        if (a > R) { if (o.a[F - 1] == null || o.a[F - 1].isAir()) o.fill(F - 3, F - 1, Kit.m("concrete_floor")); if (a == R + 1 && (dx == 2 && dz == R + 1 || dx == -2 && dz == -R - 1)) o.set(F + 1, sign(p.kind, dz > 0 ? Kit.S : Kit.N)); return; }
        BlockState wall = Kit.m(wall(p.kind)), floor = Kit.m(floor(p.kind)); o.fill(F - 3, F - 1, floor); if (a == R) { if (Math.abs(dx) <= 0 && Math.abs(dz) == R) return; o.fill(F, F + 2, wall); return; }
        BlockState lamp = p.kind == Kind.OUTPOST ? Kit.m("dark_metal") : p.kind == Kind.SAFE ? Kit.m("lamp_warm") : p.kind == Kind.WARD || p.kind == Kind.LIFT ? Kit.m("lamp_cool") : Kit.m("lamp_dim"); if (p.kind == Kind.SAFE || p.kind == Kind.OUTPOST ? dz == 0 && Math.abs(dx) <= 3 && dx % 3 == 0 : p.kind != Kind.SCREENS && lamp(l, p, dx, dz)) o.set(F + 3, lamp); BlockState s = prop(k, p, dx, dz); if (s != null) o.set(s.getBlock() instanceof PropBlock b && (b.prop.wall && !b.prop.name.startsWith("door") && !b.prop.name.equals("elevator")) ? F + 1 : F, s);
    }
    /** The first spot near the middle where a lamp works in this level. */
    private static boolean lamp(Levels l, Place p, int dx, int dz) { if (Math.abs(dx) > 1 || Math.abs(dz) > 1) return false; int[][] o = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, -1}}; for (int[] q : o) if (Lamps.kind(new net.minecraft.core.BlockPos(p.x + q[0], Kit.F + 3, p.z + q[1]), l) == 1) return q[0] == dx && q[1] == dz; return dx == 0 && dz == 0; }
    private static BlockState sign(Kind k, Direction d) { return Kit.p(switch (k) { case SAFE -> "t_home"; case SCREENS -> "t_look"; case CALL -> "t_hears"; case LIFT -> "arrow"; case BIRTHDAY -> "smile"; case CLOCKS -> "tally"; case BEDROOM -> "t_home"; case CHAIRS -> "t_look"; case OUTPOST -> "camp_sign"; default -> "handprints"; }, d); }
    private static String wall(Kind k) { return switch (k) { case SAFE, BEDROOM -> "hotel_wall"; case SCREENS -> "concrete_dark"; case CALL, CHAIRS -> "office_wall"; case LIFT -> "metal_plates"; case BIRTHDAY -> "party_wall"; case CLOCKS -> "hotel_wood"; case OUTPOST -> "corrugated"; default -> "hospital_wall"; }; }
    private static String floor(Kind k) { return switch (k) { case SAFE, BEDROOM, CLOCKS -> "wood_floor"; case SCREENS -> "carpet"; case CALL -> "concrete_smooth"; case LIFT -> "diamond_plate"; case BIRTHDAY -> "hotel_carpet"; case CHAIRS -> "office_carpet"; case OUTPOST -> "planks"; default -> "checker"; }; }
    private static String ceil(Kind k) { return k == Kind.OUTPOST ? "corrugated" : k == Kind.LIFT || k == Kind.SCREENS ? "concrete_ceiling" : "ceiling_white"; }
    /** The doors are in the middle of the walls to the north and to the south. */
    private static BlockState prop(Kit k, Place p, int x, int z) {
        Direction N = Kit.N, S = Kit.S, E = Kit.E, W = Kit.W; int i = x * 16 + z;
        return switch (p.kind) {
            case SAFE -> is(x, z, -4, -1) ? Kit.p("sofa", E) : is(x, z, -4, 2) ? Kit.p("side_table", E) : is(x, z, 4, -2) ? Kit.p("day_bed", W) : is(x, z, 4, 1) ? Kit.p("medical_box", W) : is(x, z, 4, 3) ? Kit.p("jug", W) : is(x, z, -4, -4) ? Kit.p("bookshelf", E) : is(x, z, 4, -4) ? Kit.p("rations", W) : is(x, z, -4, 4) ? Kit.p("locker", E) : is(x, z, -2, 0) ? page(E) : is(x, z, 3, -4) ? Kit.p("plant", S) : is(x, z, -4, 0) ? Kit.p("picture", E) : null;
            case SCREENS -> Math.abs(x) == 4 && Math.abs(z) == 2 ? Kit.p("television", x < 0 ? E : W) : is(x, z, 0, 0) ? Kit.p("mono_chair", S) : is(x, z, 4, 0) ? Kit.p("shelf_cabinet", W) : is(x, z, -3, 4) ? page(N) : null;
            case CALL -> is(x, z, 4, 0) ? Kit.p("payphone", W).setValue(PropBlock.LIVE, true) : is(x, z, -2, 0) ? Kit.p("school_chair", E) : is(x, z, -4, -3) ? Kit.p("t_notme", E) : is(x, z, 3, 3) ? page(N) : is(x, z, -4, 2) ? Kit.p("trash_can", E) : is(x, z, 4, -2) ? Kit.p("cage_lamp", W) : null;
            case LIFT -> is(x, z, 4, 0) ? Kit.p("elevator", W) : is(x, z, -4, -3) ? Kit.p("power_box", E).setValue(PropBlock.LIVE, true) : is(x, z, -4, 3) ? Kit.p("power_box", E).setValue(PropBlock.LIVE, true) : is(x, z, 3, -4) ? Kit.p("power_box", S).setValue(PropBlock.LIVE, true) : is(x, z, 0, 0) ? null : is(x, z, 3, 4) ? Kit.p("tool_chest", N) : is(x, z, -2, 0) ? Kit.p("generator", E) : null;
            case BIRTHDAY -> is(x, z, 0, 0) ? Kit.p("dining_table", S) : is(x, z, 0, -1) ? null : is(x, z, -2, 0) ? Kit.p("dining_chair", E) : is(x, z, 1, 2) ? Kit.p("cake", S) : is(x, z, -4, -4) || is(x, z, 3, 3) || is(x, z, 4, -3) || is(x, z, -3, 4) ? Kit.p("balloon", S) : is(x, z, 4, 0) ? Kit.p("banner", W) : is(x, z, -4, 1) ? Kit.p("t_behind", E) : is(x, z, 2, -3) ? page(S) : null;
            case CLOCKS -> Math.abs(x) == 4 && Math.floorMod(z, 2) == 0 && z != 4 ? Kit.p("grandfather_clock", x < 0 ? E : W) : is(x, z, 1, 0) ? Kit.p("armchair", W) : is(x, z, -1, 1) ? page(E) : null;
            case BEDROOM -> is(x, z, -3, -3) ? Kit.p("gothic_bed", S) : is(x, z, -4, 0) ? Kit.p("nightstand", E) : is(x, z, 4, -3) ? Kit.p("horse", W) : is(x, z, 4, 0) ? Kit.p("window_lit", W) : is(x, z, 4, 3) ? Kit.p("bookshelf", W) : is(x, z, -4, 3) ? Kit.p("suitcase", E) : is(x, z, 2, 2) ? page(W) : is(x, z, -4, -2) ? Kit.p("poster", E) : null;
            case CHAIRS -> x >= -3 && x <= 1 && Math.floorMod(x, 2) == 1 && Math.floorMod(z, 2) == 0 && Math.abs(z) <= 2 && !is(x, z, 1, 0) ? Kit.p("mono_chair", E) : is(x, z, 1, 0) ? page(E) : is(x, z, 4, 0) ? Kit.p("t_look", W) : is(x, z, 3, -3) ? Kit.p("television", W) : is(x, z, -4, 4) ? Kit.p("cardboard_box", E) : null;
            case OUTPOST -> outpost(p, x, z);
            case WARD -> Math.abs(x) == 3 && (z == -3 || z == 1) ? Kit.p("bed_frame", x < 0 ? E : W) : is(x, z, 1, 3) ? Kit.p("wheelchair", N) : is(x, z, -4, 4) ? Kit.p("medical_box", E) : is(x, z, 4, 4) ? Kit.p("locker", W) : is(x, z, 4, -1) ? Kit.p("blood", W) : is(x, z, -1, -2) ? page(S) : null;
        };
    }
    /** 0 somebody has cleaned up before they went, 1 the one with the radios, 2 something has got in */
    public static int camp(Place p) { return (int) (Lamps.hash(net.minecraft.core.BlockPos.asLong(p.x, 7, p.z), 87) * 3); }
    private static BlockState outpost(Place p, int x, int z) {
        Direction N = Kit.N, S = Kit.S, E = Kit.E, W = Kit.W; if (is(x, z, 4, 0)) return Kit.p("generator", W); if (is(x, z, -4, 0)) return Kit.p("camp_board", E); if (is(x, z, 4, 3)) return Kit.p("tool_chest", W);
        return switch (camp(p)) {
            case 0 -> is(x, z, -4, -3) || is(x, z, -4, 3) ? Kit.p("day_bed", E) : is(x, z, 4, -3) ? Kit.p("shelves", W) : is(x, z, 2, -4) ? Kit.p("jug", S) : is(x, z, 3, -4) ? Kit.p("rations", S) : is(x, z, -2, 4) ? Kit.p("locker", N) : is(x, z, -2, -1) ? Kit.p("note", E) : is(x, z, 2, 4) ? Kit.p("plant", N) : null;
            case 1 -> is(x, z, -3, -4) ? Kit.p("office_desk", S) : is(x, z, -3, -2) ? Kit.p("mono_chair", N) : is(x, z, 3, -4) ? Kit.p("utility_box", S) : is(x, z, 4, -2) ? Kit.p("television", W) : is(x, z, -4, 2) ? Kit.p("television", E) : is(x, z, -4, 4) ? Kit.p("shelf_cabinet", E) : is(x, z, -2, 1) ? Kit.p("note", E) : is(x, z, 2, 4) ? Kit.p("medical_box", N) : null;
            default -> is(x, z, -3, -3) ? Kit.p("bed_frame", E) : is(x, z, -3, 2) ? Kit.p("bed_frame", S) : is(x, z, 4, -2) ? Kit.p("blood", W) : is(x, z, -2, 4) ? Kit.p("handprints", N) : is(x, z, 3, -4) ? Kit.p("trashbag", S) : is(x, z, 2, 1) ? Kit.p("mono_chair", E) : is(x, z, -1, -1) ? Kit.p("cardboard_box", W) : is(x, z, 2, -2) ? Kit.p("note", S) : null;
        };
    }
    private static boolean is(int x, int z, int a, int b) { return x == a && z == b; } private static BlockState page(Direction d) { return Kit.p("note", d).setValue(PropBlock.LIVE, true); }
}
