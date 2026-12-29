package dev.noclip;

import dev.noclip.content.PropBlock;
import dev.noclip.entity.Creature;
import dev.noclip.entity.Creature.Kind;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Every ending is shown before it happens. The stage is built far away from everything, one for each player; the camera is in client/Cutscene. What the ending does to the player comes after the scene, also when it was skipped or the game was closed in the middle of it. */
public final class Scenes {
    /** In ticks, and the level whose air it is played in. */
    private record Play(int length, String level) {}
    private static final Map<String, Play> ALL = Map.of("home", new Play(260, "level_10"), "together", new Play(290, "level_5"), "woke", new Play(270, "level_5"), "checkout", new Play(280, "level_5"), "stay", new Play(260, "level_0"), "roots", new Play(260, "level_14"), "window", new Play(290, "level_188"), "face", new Play(260, "level_4"), "party", new Play(260, "level_fun"));
    public static final Set<String> NAMES = new TreeSet<>(ALL.keySet());
    private static final int X = 260000, Z = 260000, F = Levels.FLOOR;
    /** The player waits below the stage, where nothing can get. */
    private static final int BOX = F - 7;
    private static final class Run { UUID who; String how; ServerLevel level; int z, wait, t = -1; final List<Creature> cast = new ArrayList<>(); }
    private static final List<Run> RUNS = new ArrayList<>();

    static void clear() { RUNS.clear(); }
    public static boolean in(net.minecraft.world.entity.player.Player p) { return RUNS.stream().anyMatch(r -> r.who.equals(p.getUUID())); }
    /** The end begins. */
    static void start(ServerPlayer p, String how) {
        Play y = ALL.get(how); if (in(p)) return; ServerLevel l = y == null ? null : p.server.getLevel(Levels.get(y.level).key); if (l == null || p instanceof net.neoforged.neoforge.common.util.FakePlayer) { after(p, how); return; }
        Wanderer w = Wanderer.of(p); if (Levels.of(p.level()) == null) { w.home = p.level().dimension().location().toString(); w.hx = p.getX(); w.hy = p.getY(); w.hz = p.getZ(); } w.scene = how; w.hiding = null; w.chased = 0; w.near = 99; w.sanity = Math.max(w.sanity, 60); p.stopRiding(); p.closeContainer();
        Run r = new Run(); r.who = p.getUUID(); r.how = how; r.level = l; int k = 0; while (true) { int z = Z + k * 128; if (RUNS.stream().noneMatch(o -> o.level == l && o.z == z)) break; k++; } r.z = Z + k * 128; RUNS.add(r);
        fill(r, 11, 13, -8, -5, -1, 1, "concrete_dark"); r.level.setBlock(at(r, 12, -7, 0), AIR, 18); r.level.setBlock(at(r, 12, -6, 0), AIR, 18); for (Creature c : l.getEntitiesOfClass(Creature.class, new AABB(X - 40, 0, r.z - 40, X + 80, 128, r.z + 40), c -> true)) c.discard(); build(r);
        p.teleportTo(l, X + 12.5, BOX + .02, r.z + .5, -90, 0); p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0; Net.send(p, new Net.Scene(how, X, F, r.z, y.length));
    }
    /** The player sees the stage now, or wants to see no more. */
    static void key(ServerPlayer p, boolean skip) { for (Run r : List.copyOf(RUNS)) if (r.who.equals(p.getUUID())) { if (skip) finish(p, r); else if (r.t < 0) r.t = 0; } }
    static void tick(MinecraftServer s) {
        for (Run r : List.copyOf(RUNS)) {
            ServerPlayer p = s.getPlayerList().getPlayer(r.who); if (p == null) { over(r); continue; } if (!p.isAlive()) continue; if (p.level() != r.level) { finish(p, r); continue; }
            if (r.t < 0) { if (++r.wait > 300) r.t = 0; continue; } if (p.getY() < BOX - .5 || p.distanceToSqr(X + 12.5, BOX, r.z + .5) > 4) { p.teleportTo(X + 12.5, BOX + .02, r.z + .5); p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0; }
            Wanderer w = Wanderer.of(p); w.near = 99; w.chased = 0; w.calm = Math.max(w.calm, 200); act(r, r.t); if (++r.t > ALL.get(r.how).length) finish(p, r);
        }
    }
    private static void over(Run r) { RUNS.remove(r); r.cast.forEach(Creature::discard); }
    private static void finish(ServerPlayer p, Run r) { over(r); after(p, r.how); }
    /** Somebody comes back who has left in the middle of a scene. */
    static void joined(ServerPlayer p) { String how = Wanderer.of(p).scene; if (how.isEmpty()) return; UUID u = p.getUUID(); Director.later(p.serverLevel(), 20, () -> { ServerPlayer q = p.server.getPlayerList().getPlayer(u); if (q != null && q.isAlive() && !in(q) && Wanderer.of(q).scene.equals(how)) after(q, how); }); }
    private static void after(ServerPlayer p, String how) {
        Wanderer.of(p).scene = ""; switch (how) { case "home", "together" -> Story.leave(p, how); case "stay" -> Transit.arrive(p, "stayed", p.getRandom().nextLong()); case "woke" -> Finale.bed(p); case "checkout" -> Finale.end(p, "checkout"); default -> Finale.fallen(p, how); }
    }

    // ------------------------------------------------------------------ carpentry. x goes away from the first look, z to its right, y 0 is the floor to stand on
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static BlockPos at(Run r, int x, int y, int z) { return new BlockPos(X + x, F + y, r.z + z); }
    private static BlockState mat(String n) { return n.isEmpty() ? AIR : Noclip.MAT.get(n).get().defaultBlockState(); }
    private static void set(Run r, int x, int y, int z, String m) { r.level.setBlock(at(r, x, y, z), mat(m), 2 | 16); }
    private static void prop(Run r, int x, int y, int z, String n, Direction d) { r.level.setBlock(at(r, x, y, z), Noclip.PROP.get(n).get().defaultBlockState().setValue(PropBlock.FACING, d), 2 | 16); }
    private static void fill(Run r, int x0, int x1, int y0, int y1, int z0, int z1, String m) { BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(); BlockState s = mat(m); for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) r.level.setBlock(b.set(X + x, F + y, r.z + z), s, 2 | 16); }
    /** Free inside from x0 to x1, z0 to z1 and h high. */
    private static void room(Run r, int x0, int x1, int z0, int z1, int h, String wall, String floor, String ceil) { fill(r, x0 - 1, x1 + 1, 0, h, z0 - 1, z1 + 1, wall); fill(r, x0 - 1, x1 + 1, -1, -1, z0 - 1, z1 + 1, floor); fill(r, x0 - 1, x1 + 1, h, h, z0 - 1, z1 + 1, ceil); fill(r, x0, x1, 0, h - 1, z0, z1, ""); }
    /** Somebody who stands there and looks at a place. */
    private static Creature put(Run r, Kind k, double x, double z, double lx, double lz) {
        Creature c = Noclip.LIFE.get(k.id).get().create(r.level); if (c == null) return null; c.witness = 4; c.gaze = new Vec3(X + lx, F + 1.6, r.z + lz); c.moveTo(X + x, F, r.z + z, (float) (Math.atan2(lz - z, lx - x) * 57.2958) - 90, 0); c.setYHeadRot(c.getYRot()); c.yBodyRot = c.getYRot(); c.setOnGround(true); r.level.addFreshEntity(c); r.cast.add(c); return c;
    }
    private static void move(Creature c, Run r, double x, double z) { c.moveTo(X + x, c.getY(), r.z + z, c.getYRot(), 0); }
    private static final Direction N = Direction.NORTH, S = Direction.SOUTH, W = Direction.WEST, E = Direction.EAST;

    private static void build(Run r) {
        fill(r, -3, 40, -1, 16, -14, 14, "");
        switch (r.how) {
            case "home" -> { // the red hall ends, and behind the door is a garden
                fill(r, -3, 40, -5, -2, -14, 14, "dirt"); fill(r, -3, 40, -1, -1, -14, 14, "grass"); room(r, 0, 11, -1, 1, 4, "hospital_wall", "checker", "ceiling_white"); set(r, 3, 4, 0, "lamp_red"); set(r, 8, 4, 0, "lamp_red"); fill(r, 12, 12, 0, 3, -4, 4, "bricks"); fill(r, 12, 12, 0, 1, 0, 0, ""); fill(r, -2, 12, 5, 5, -3, 3, "roof");
                fill(r, 34, 39, 0, 3, -6, 6, "siding"); for (int i = 0; i < 4; i++) fill(r, 33, 40, 4 + i, 4 + i, -7 + i * 2, 7 - i * 2, "roof"); prop(r, 33, 0, 0, "door_white", W); for (int z : new int[]{-4, 4}) prop(r, 33, 1, z, "window_lit", W); fill(r, 13, 33, -1, -1, 0, 0, "slab_tile"); prop(r, 32, 0, 2, "plant", W); prop(r, 26, 0, -4, "picnic_table", S); for (int i = 0; i < 70; i++) { int x = 14 + i * 7 % 25, z = i * 11 % 29 - 14; if (Math.abs(z) > 1 && r.level.getBlockState(at(r, x, 0, z)).isAir()) prop(r, x, 0, z, "weeds", S); }
            }
            case "together" -> { // a room with a second chair
                room(r, 0, 13, -4, 4, 3, "beige_wall", "wood_floor", "ceiling_white"); set(r, 4, 3, 0, "lamp_warm"); set(r, 10, 3, 0, "lamp_warm"); prop(r, 7, 0, 0, "dining_table", S); prop(r, 6, 0, 0, "dining_chair", E); prop(r, 8, 0, 0, "dining_chair", W); prop(r, 7, 2, -4, "arrow", S); prop(r, 7, 1, -4, "arrow", S); prop(r, 0, 0, 3, "bookshelf", E); prop(r, 13, 0, 0, "door_white", W); prop(r, 11, 0, 4, "sofa", N); for (int x : new int[]{3, 6, 9}) prop(r, x, 1, 4, "window_dark", N); prop(r, 1, 0, -4, "day_bed", S);
                put(r, Kind.PATIENT, 4.4, -1.6, 7.5, -3.4);
            }
            case "woke" -> bedroom(r, false);
            case "checkout" -> { // the front desk
                room(r, 0, 25, -4, 4, 4, "hotel_wall", "hotel_carpet", "hotel_ceiling"); for (int z : new int[]{-5, 5}) fill(r, 0, 25, 0, 0, z, z, "hotel_wood"); fill(r, 4, 4, 0, 0, -3, 3, "hotel_wood"); prop(r, 4, 1, 0, "note", E); prop(r, 4, 1, 2, "desk_lamp", E); for (int x : LOBBY) for (int z = -3; z <= 3; z += 3) set(r, x, 4, z, "lamp_warm"); fill(r, -1, -1, 0, 3, -4, 4, "hotel_wood"); prop(r, 0, 0, -3, "grandfather_clock", E); prop(r, 0, 0, 3, "bookshelf", E); prop(r, 6, 0, 1, "suitcase", W); for (int x = 8; x < 20; x += 4) { prop(r, x, 0, -4, "armchair", S); prop(r, x, 0, 4, "armchair", N); }
                fill(r, 21, 21, 0, 3, -4, 4, "hotel_wall"); fill(r, 21, 21, 0, 2, -1, 1, ""); fill(r, 22, 25, 0, 3, -4, 4, "metal_plates"); fill(r, 22, 24, 0, 2, -1, 1, ""); set(r, 23, 3, 0, "lamp_warm");
                put(r, Kind.HOST, 2.4, .5, 20, .5); Kind[] k = {Kind.FACELING, Kind.WRETCH, Kind.FACELING, Kind.HOWLER, Kind.FACELING, Kind.WRETCH}; for (int i = 0; i < 6; i++) put(r, k[i], 10.5 + i / 2 * 4, i % 2 == 0 ? -2.6 : 3.6, 23, .5);
            }
            case "stay" -> { room(r, 0, 28, -1, 2, 3, "wallpaper", "carpet", "ceiling"); for (int x = 3; x < 28; x += 4) set(r, x, 3, 1, "lamp_warm"); prop(r, 24, 0, -1, "jug", S); prop(r, 26, 0, 2, "cardboard_box", N); }
            case "roots" -> { // a good place to sit down
                fill(r, -3, 30, -4, -2, -14, 14, "dirt"); fill(r, -3, 30, -1, -1, -14, 14, "grass_red"); fill(r, -3, 30, 0, 15, -14, 14, ""); prop(r, 20, 0, -4, "dead_trunk", S); prop(r, 22, 0, 5, "dead_trunk", W); prop(r, 17, 0, 3, "rock", S); for (int i = 0; i < 60; i++) { int x = 5 + i * 7 % 23, z = i * 11 % 25 - 12; if ((Math.abs(z) > 1 || x > 19) && r.level.getBlockState(at(r, x, 0, z)).isAir()) prop(r, x, 0, z, "weeds", S); }
            }
            case "window" -> { // the house looks at the wood, and later the other way round
                fill(r, -3, 19, -1, -1, -14, 14, "grass"); fill(r, 2, 10, -1, -1, -4, 4, "planks"); prop(r, 5, 0, -2, "street_lamp", E); fill(r, 20, 20, -1, 15, -14, 14, "concrete_wall"); fill(r, 21, 28, 3, 9, -4, 4, "beige_wall"); fill(r, 21, 27, 4, 4, -3, 3, "wood_floor"); fill(r, 21, 27, 5, 7, -3, 3, ""); fill(r, 21, 27, 8, 8, -3, 3, "ceiling_white"); fill(r, 20, 20, 5, 7, -1, 1, ""); prop(r, 26, 5, 2, "armchair", W); prop(r, 26, 5, -2, "bookshelf", W); for (int[] w : PANES) prop(r, 19, w[0], w[1], "window_dark", W);
            }
            case "face" -> { // a mirror. The room behind it is the same room
                for (int i = 0; i < 2; i++) { int a = i == 0 ? 0 : 10; room(r, a, a + 8, -3, 3, 3, "white_tile", "checker", "ceiling_white"); int m = i == 0 ? 0 : 19; int g = i == 0 ? 1 : -1; set(r, m + g * 5 - (i == 0 ? 0 : 1), 3, 0, "lamp_warm"); int q = m - i; prop(r, q + g * 3, 0, -3, "locker", S); prop(r, q + g * 5, 0, -3, "locker", S); prop(r, q + g * 6, 0, 3, "cooler", N); prop(r, q + g * 2, 0, 3, "mono_chair", N); } fill(r, 9, 9, 0, 2, -3, 3, "white_tile"); fill(r, 9, 9, 1, 2, -1, 1, ""); fill(r, 9, 9, 0, 0, -1, 1, "dark_metal");
                put(r, Kind.FACELING, 15.5, .5, 9, .5);
            }
            default -> { // the party
                room(r, 0, 16, -4, 4, 4, "party_wall", "hotel_carpet", "ceiling"); lamps(r, true); for (int x = 4; x <= 10; x += 2) prop(r, x, 0, 0, "dining_table", S); prop(r, 4, 1, 0, "cake", W); prop(r, 8, 1, 0, "cake", W); for (int x = 5; x <= 11; x += 2) { prop(r, x, 0, -1, "dining_chair", S); prop(r, x, 0, 1, "dining_chair", N); } for (int[] b : new int[][]{{1, -3}, {14, -3}, {15, 3}, {9, 4}, {6, -4}}) prop(r, b[0], 0, b[1], "balloon", S); for (int x : new int[]{4, 10}) { prop(r, x, 2, -4, "banner", S); prop(r, x, 2, 4, "banner", N); }
                for (double[] g : GUESTS) put(r, Kind.PARTYGOER, 14.5, g[1] * 1.3, 2, .5);
            }
        }
    }
    private static final int[] BRUSH = {14, 44, 70, 94, 118, 146}, LOBBY = {3, 8, 13, 18}; private static final int[][] PANES = {{2, -8}, {10, 4}, {6, -8}, {2, 4}, {10, -4}, {6, 8}, {2, 8}, {10, 8}, {6, -4}, {2, -4}, {10, -8}, {6, 4}, {10, 0}, {2, 0}}; private static final double[][] GUESTS = {{4.2, -1.9}, {5.4, 2.8}, {7.6, -2.2}, {8.8, 2.7}, {12.4, .5}};
    private static void bedroom(Run r, boolean home) {
        room(r, 0, 9, -3, 3, 3, home ? "beige_wall" : "wallpaper", home ? "wood_floor" : "carpet", home ? "ceiling_white" : "ceiling"); set(r, 7, 3, 1, "lamp_warm"); prop(r, 3, 0, 0, "day_bed", E); if (!home) return; prop(r, 3, 0, -2, "nightstand", E); prop(r, 3, 1, -2, "desk_lamp", E); prop(r, 9, 1, 0, "payphone", W); prop(r, 6, 1, 3, "window_dark", N); prop(r, 9, 0, -2, "shelf_cabinet", W); prop(r, 8, 0, 3, "armchair", N); prop(r, 0, 0, 2, "door_white", E);
    }
    private static void lamps(Run r, boolean on) { for (int x : new int[]{2, 7, 12}) for (int z : new int[]{-2, 2}) set(r, x, 4, z, on ? "lamp_warm" : "ceiling"); }

    /** What happens on the stage, tick by tick. */
    private static void act(Run r, int t) {
        switch (r.how) {
            case "home" -> { if (t == 100) put(r, Kind.PATIENT, 8.5, .5, 24, .5); if (t == 200) set(r, 3, 4, 0, "ceiling_white"); if (t == 214) { set(r, 8, 4, 0, "ceiling_white"); r.cast.forEach(Creature::discard); } if (t == 224) prop(r, 12, 0, 0, "door_exit", E); }
            case "together" -> { if (t == 96 && !r.cast.isEmpty()) { Creature c = r.cast.get(0); move(c, r, 5.2, -1.2); c.gaze = new Vec3(X + 6.5, F + 1, r.z + .5); } if (t == 200) for (int x : new int[]{3, 6, 9}) prop(r, x, 1, 4, "window_lit", N); if (t == 222) r.cast.forEach(Creature::discard); }
            case "woke" -> { if (t == 100) bedroom(r, true); }
            case "checkout" -> { for (int i = 0; i < LOBBY.length; i++) if (t == 120 + i * 26) for (int z = -3; z <= 3; z += 3) set(r, LOBBY[i], 4, z, "hotel_ceiling"); if (t == 224) { fill(r, 21, 21, 0, 2, -1, -1, "metal_plates"); fill(r, 21, 21, 0, 2, 1, 1, "metal_plates"); } if (t == 236) fill(r, 21, 21, 0, 2, 0, 0, "metal_plates"); }
            case "stay" -> { for (int i = 0; i < 6; i++) if (t == BRUSH[i]) prop(r, 4 + i * 3, i % 2 == 0 ? 1 : 2, -1, "arrow", S); if (t == 222) set(r, 3, 3, 1, "ceiling"); if (t == 236) set(r, 7, 3, 1, "ceiling"); }
            case "roots" -> { int[][] b = {{16, -2}, {17, 0}, {16, 2}, {14, -3}, {14, 4}}; for (int i = 0; i < b.length; i++) if (t == 60 + i * 14) prop(r, b[i][0], 0, b[i][1], "bust", W); int[][] g = {{14, -1}, {13, 1}, {14, 1}, {13, -1}, {15, 0}}; for (int i = 0; i < g.length; i++) if (t == 130 + i * 18) prop(r, g[i][0], 0, g[i][1], i % 2 == 0 ? "roots" : "weeds", W); }
            case "window" -> { for (int i = 0; i < PANES.length; i++) if (t == 24 + i * 7) prop(r, 19, PANES[i][0], PANES[i][1], "window_lit", W); if (t == 170) { put(r, Kind.FACELING, 7.5, .5, 22, .5); } }
            case "face" -> { if (t <= 150 && !r.cast.isEmpty()) { double k = Math.min(1, t / 150.0); k = k * k * (3 - 2 * k); move(r.cast.get(0), r, 15.5 - 3.4 * k, .5); } if (t == 110) for (double[] c : new double[][]{{1.4, -.9}, {.9, .6}, {1.5, 2.1}}) put(r, Kind.FACELING, c[0], c[1], 9, .5); for (int k : new int[]{120, 150, 157}) { if (t == k) mirror(r, false); if (t == k + 4) mirror(r, true); } }
            default -> { for (int i = 0; i < 3; i++) { int a = 70 + i * 56; if (t == a) lamps(r, false); if (t == a + 6) for (int j = 0; j < r.cast.size(); j++) { double k = (i + 1) / 3.0; move(r.cast.get(j), r, 14.5 + (GUESTS[j][0] - 14.5) * k, GUESTS[j][1] * (1.3 - .3 * k)); } if (t == a + 14) lamps(r, true); } }
        }
    }
    private static void mirror(Run r, boolean on) { for (int x : new int[]{5, 13}) set(r, x, 3, 0, on ? "lamp_warm" : "ceiling_white"); }
}
