package dev.noclip;

import dev.noclip.content.MatBlock;
import dev.noclip.gen.BackroomsGenerator;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Moves people between the levels. */
public final class Transit {
    private record Trip(UUID who, String to, long seed, int at) {}
    private static final List<Trip> TRIPS = new ArrayList<>();

    /** Somebody falls out of the world. Friends who stand close come along. */
    public static void noclip(ServerPlayer p) {
        long seed = p.getRandom().nextLong(); for (ServerPlayer q : p.serverLevel().players()) if (q == p || q.distanceTo(p) < 7 && !q.isSpectator() && !q.isCreative()) start(q, "level_0", seed, Net.FALL, 46);
    }
    /** The screen goes dark first, then the trip happens. seed: people with the same number end up in the same place. */
    public static void start(ServerPlayer p, String to, long seed, int fx, int delay) {
        if (TRIPS.stream().anyMatch(t -> t.who.equals(p.getUUID()))) return; if (Levels.of(p.level()) == null) { Wanderer w = Wanderer.of(p); w.home = p.level().dimension().location().toString(); w.hx = p.getX(); w.hy = p.getY(); w.hz = p.getZ(); }
        Net.fx(p, fx, delay + 22, 1); if (fx == Net.FALL) p.playNotifySound(Noclip.SOUND.get("fall").get(), SoundSource.MASTER, 1, 1); TRIPS.add(new Trip(p.getUUID(), to, seed, p.server.getTickCount() + delay));
    }
    static boolean travelling(ServerPlayer p) { return TRIPS.stream().anyMatch(t -> t.who.equals(p.getUUID())); }
    static void tick(net.minecraft.server.MinecraftServer s) { for (Trip t : List.copyOf(TRIPS)) if (s.getTickCount() >= t.at) { TRIPS.remove(t); ServerPlayer p = s.getPlayerList().getPlayer(t.who); if (p != null && p.isAlive()) arrive(p, t.to, t.seed); } }
    static void clear() { TRIPS.clear(); }

    public static void arrive(ServerPlayer p, String to, long seed) {
        Wanderer w = Wanderer.of(p); w.hiding = null; p.stopRiding(); Levels was = Levels.of(p.level()); int same = RedHall.same(p); boolean half = was != null && was.id.equals("level_run") && p.getX() > RedHall.CHECK + 4; if (to.equals("home")) { Story.out(p); return; } if (to.equals("stay")) { Scenes.start(p, "stay"); return; } if (to.equals("stayed")) { Story.stay(p); to = "level_0"; } Levels l = Levels.get(to); ServerLevel sl = l == null ? null : p.server.getLevel(l.key); if (sl == null) { Noclip.LOG.error("no level {}", to); return; }
        Random r = new Random(seed ^ to.hashCode() * 31L); int[] far = far(sl, r); int x = far[0], z = far[1]; if (to.equals("level_0")) { ServerPlayer f = sl.players().stream().filter(q -> q != p && q.isAlive()).findFirst().orElse(null); if (f != null) { double a = r.nextDouble() * 6.28; x = f.getBlockX() + (int) (Math.cos(a) * 34); z = f.getBlockZ() + (int) (Math.sin(a) * 34); } }
        BlockPos b = to.equals("level_run") ? hall(same >= 0 ? same : r.nextInt(2000), half) : spot(sl, l, x, z); go(p, sl, l, b, to.equals("level_run") ? -90 : p.getYRot());
    }
    private static void go(ServerPlayer p, ServerLevel sl, Levels l, BlockPos b, float yaw) {
        Wanderer w = Wanderer.of(p); double off = (p.getId() % 3 - 1) * .3; p.teleportTo(sl, b.getX() + .5 + off, b.getY() + .02, b.getZ() + .5, yaw, 0); p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0; w.calm = 1100 + p.getRandom().nextInt(900); w.grace = 200; w.entered = b; w.near = 99; w.chased = 0; if (l.id.equals("level_run")) RedHall.enter(sl, p); boolean first = (w.seen & 1 << l.index) == 0; if (first) { if (Integer.bitCount(w.seen) > 0) w.bold = Math.min(1, w.bold + .065F); w.beat = 0; if (!w.free) w.visit = Math.min(w.visit, w.seen == 0 ? 20 * 60 * 5 : 20 * 90 + p.getRandom().nextInt(20 * 120)); } w.seen |= 1 << l.index; Net.send(p, new Net.Title(l.id));
        if (!w.kit) { w.kit = true; ItemStack t = new ItemStack(Noclip.FLASHLIGHT.get()); give(p, t); give(p, new ItemStack(Noclip.BATTERY.get(), 2)); give(p, new ItemStack(Noclip.ALMOND_WATER.get(), 2)); ItemStack n = new ItemStack(Noclip.NOTE.get()); n.set(Noclip.CHARGE.get(), 0); give(p, n); }
    }
    public static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }
    /** Back to where it began. */
    public static void home(ServerPlayer p, boolean won) { home(p, won ? "home" : null); }
    static void home(ServerPlayer p, String how) {
        Wanderer w = Wanderer.of(p); ServerLevel l = w.home.isEmpty() ? null : p.server.getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, ResourceLocation.parse(w.home))); if (l != null) p.teleportTo(l, w.hx, w.hy, w.hz, p.getYRot(), 0); else { BlockPos s = p.server.overworld().getSharedSpawnPos(); p.teleportTo(p.server.overworld(), s.getX() + .5, s.getY(), s.getZ() + .5, 0, 0); }
        p.fallDistance = 0; p.invulnerableTime = 60; w.sanity = 100; w.overworld = 0; if (how != null) Net.send(p, new Net.Title(how));
    }
    /** Dead in here: everything goes on somewhere else in the same level, close to a friend if there is one. */
    static void wake(ServerPlayer p, Levels l) {
        ServerLevel sl = p.server.getLevel(l.key); if (sl == null) return; ServerPlayer f = sl.players().stream().filter(q -> q != p && q.isAlive() && !q.isSpectator()).findFirst().orElse(null); Wanderer w = Wanderer.of(p); var r = p.getRandom(); double a = r.nextDouble() * 6.28; var last = p.getLastDeathLocation().filter(g -> g.dimension() == l.key).map(GlobalPos::pos).orElse(null); int[] c = f != null ? new int[]{f.getBlockX(), f.getBlockZ(), 26} : last != null ? new int[]{last.getX(), last.getZ(), 45} : null; if (c == null) { int[] q = far(sl, new Random()); c = new int[]{q[0], q[1], 0}; } int x = c[0] + (int) (Math.cos(a) * c[2]), z = c[1] + (int) (Math.sin(a) * c[2]); w.sanity = 70;
        BlockPos b = l.id.equals("level_run") ? hall(f != null ? Math.floorDiv(f.getBlockZ(), 64) : r.nextInt(2000), last != null && last.getX() > RedHall.CHECK + 4) : spot(sl, l, x, z); go(p, sl, l, b, l.id.equals("level_run") ? -90 : 0); p.setHealth(p.getMaxHealth());
    }

    /** Whoever got past the middle of the last hall starts there. */
    private static BlockPos hall(int lane, boolean half) { return half ? new BlockPos(RedHall.CHECK, Levels.FLOOR, lane * 64 + RedHall.mid(lane, RedHall.CHECK)) : new BlockPos(4, Levels.FLOOR, lane * 64 + 32); }
    private static int[] far(ServerLevel sl, Random r) { return sl.getChunkSource().getGenerator() instanceof BackroomsGenerator g ? g.far(sl.getChunkSource().randomState(), r) : new int[]{0, 0}; }
    /** A free place to stand near x z. Only asks the generator, so nothing has to be loaded. */
    public static BlockPos spot(ServerLevel sl, Levels l, int x, int z) {
        if (!(sl.getChunkSource().getGenerator() instanceof BackroomsGenerator g)) return new BlockPos(x, Levels.FLOOR, z); int lo = Levels.FLOOR, hi = Levels.FLOOR; switch (l.id) { case "level_7" -> lo = hi = 80; case "level_8" -> { lo = 24; hi = 46; } case "level_10", "level_14", "level_22" -> { lo = 28; hi = 40; } case "level_24" -> { lo = 20; hi = 50; } default -> {} }
        for (int R = 0; R < 90; R++) for (int a = -R; a <= R; a++) for (int b = -R; b <= R; b++) { if (Math.max(Math.abs(a), Math.abs(b)) != R) continue; NoiseColumn c = g.getBaseColumn(x + a, z + b, sl, sl.getChunkSource().randomState()); for (int y = lo; y <= hi; y++) if (c.getBlock(y).isAir() && c.getBlock(y + 1).isAir() && c.getBlock(y - 1).getBlock() instanceof MatBlock && (l.outdoor || roofed(c, y)) && roomy(g, sl, x + a, y, z + b)) return new BlockPos(x + a, y, z + b); }
        return new BlockPos(x, lo, z);
    }
    /** Nobody should wake up in a room without a door. */
    private static boolean roomy(BackroomsGenerator g, ServerLevel sl, int x, int y, int z) {
        Map<Long, Integer> seen = new HashMap<>(); ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[]{x, y, z}); seen.put(BlockPos.asLong(x, 0, z), y); while (!q.isEmpty()) { int[] c = q.poll(); if (seen.size() > 420) return true; for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int a = c[0] + o[0], b = c[2] + o[1]; if (Math.abs(a - x) > 45 || Math.abs(b - z) > 45 || seen.containsKey(BlockPos.asLong(a, 0, b))) continue; NoiseColumn n = g.getBaseColumn(a, b, sl, sl.getChunkSource().randomState()); for (int t = c[1] + 1; t >= c[1] - 3; t--) if (!(n.getBlock(t).getBlock() instanceof MatBlock) && !(n.getBlock(t + 1).getBlock() instanceof MatBlock) && (n.getBlock(t - 1).getBlock() instanceof MatBlock || !n.getBlock(t - 1).getFluidState().isEmpty())) { seen.put(BlockPos.asLong(a, 0, b), t); q.add(new int[]{a, t, b}); break; } } } return false;
    }
    private static boolean roofed(NoiseColumn c, int y) { for (int k = y + 2; k < 125; k++) if (c.getBlock(k).getBlock() instanceof MatBlock) return true; return false; }
}
