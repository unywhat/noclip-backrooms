package dev.noclip;

import dev.noclip.content.*;
import dev.noclip.entity.Creature;
import dev.noclip.entity.Creature.Kind;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Two ways out that have nothing to do with the red hall: a phone call, and a dinner. */
public final class Finale {
    static void clear() { CALLS.clear(); DINNERS.clear(); Scenes.clear(); }
    /** Nothing else happens to people who are busy with this. */
    static boolean busy(ServerPlayer p) { return Scenes.in(p) || dining(p) || CALLS.stream().anyMatch(c -> c.level == p.level() && c.at.distToCenterSqr(p.position()) < 24 * 24); }
    static void end(ServerPlayer p, String how) { Wanderer w = Wanderer.of(p); w.seen = 0; w.chases = 0; w.beat = 0; w.digits = 0; w.courtesy = 0; w.visit = 20 * 60 * 5; w.bold = Math.min(w.bold, .15F); w.chased = 0; Transit.home(p, how); }
    private static void sound(ServerPlayer p, String s, float v, float pitch) { p.playNotifySound(Noclip.SOUND.get(s).get(), SoundSource.PLAYERS, v, pitch); }

    // ------------------------------------------------------------------ the number
    public static final int DIGITS = 5, FULL = (1 << DIGITS) - 1;
    /** Every world has its own. */
    public static String number(MinecraftServer s) { long h = s.overworld().getSeed() * 0x9E3779B97F4A7C15L; h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32; return Long.toString(10000 + Math.floorMod(h, 90000L)); }
    /** Somebody finds one figure of it. Friends close by know it too. */
    static boolean digit(ServerLevel l, ServerPlayer who) {
        List<ServerPlayer> all = new ArrayList<>(); for (ServerPlayer q : l.players()) if (q == who || !q.isSpectator() && q.distanceTo(who) < 24) all.add(q); int have = 0; for (ServerPlayer q : all) have |= Wanderer.of(q).digits; if ((have & FULL) == FULL) { for (ServerPlayer q : all) Wanderer.of(q).digits = have; return false; } int n; do n = l.random.nextInt(DIGITS); while ((have & 1 << n) != 0); have |= 1 << n;
        String num = number(l.getServer()); for (ServerPlayer q : all) { Wanderer.of(q).digits = have; Actions.say(q, have == FULL ? "number.all" : "number.so", shown(num, have)); } int note = 100 + n * 10 + num.charAt(n) - '0'; ItemStack t = new ItemStack(Noclip.NOTE.get()); t.set(Noclip.CHARGE.get(), note); Transit.give(who, t); Net.send(who, new Net.Note(note)); return true;
    }
    private static String shown(String num, int have) { StringBuilder b = new StringBuilder(); for (int i = 0; i < DIGITS; i++) b.append(i > 0 ? " " : "").append((have & 1 << i) != 0 ? num.charAt(i) : '_'); return b.toString(); }

    // ------------------------------------------------------------------ the call
    private static final class Call { ServerLevel level; BlockPos at; int age; boolean right; UUID who; final List<Creature> guests = new ArrayList<>(); }
    private static final List<Call> CALLS = new ArrayList<>();
    private static final int LINE = 100, LINES = 9;
    /** A phone, in the hands of somebody who knows a number. True: the phone is theirs now. */
    static boolean phone(ServerLevel l, BlockPos p, ServerPlayer who) { Wanderer w = Wanderer.of(who); if ((w.digits & FULL) != FULL) return false; if (CALLS.stream().anyMatch(c -> c.level == l && c.at.equals(p))) return true; w.phone = p.immutable(); l.playSound(null, p, Noclip.SOUND.get("phone_up").get(), SoundSource.BLOCKS, .8F, 1); Net.send(who, new Net.Dial(shown(number(l.getServer()), FULL))); return true; }
    static void dial(ServerPlayer who, String n) {
        Wanderer w = Wanderer.of(who); BlockPos p = w.phone; w.phone = null; if (p == null || n.length() != DIGITS || (w.digits & FULL) != FULL || who.distanceToSqr(p.getCenter()) > 36 || w.down > 0 || !(who.serverLevel().getBlockState(p).getBlock() instanceof PropBlock b) || !b.prop.name.equals("payphone") || CALLS.stream().anyMatch(c -> c.level == who.level() && c.at.equals(p))) return;
        if (w.chased > 0) { Actions.say(who, "call.busy"); return; } Call c = new Call(); c.level = who.serverLevel(); c.at = p; c.who = who.getUUID(); c.right = n.equals(number(who.server)); CALLS.add(c); lamp(c, true);
    }
    private static List<ServerPlayer> line(Call c, double r) { List<ServerPlayer> o = new ArrayList<>(); for (ServerPlayer q : c.level.players()) if (q.isAlive() && !q.isSpectator() && Wanderer.of(q).down <= 0 && q.distanceToSqr(c.at.getCenter()) < r * r) o.add(q); return o; }
    private static void at(Call c, String s, float v, float pitch) { c.level.playSound(null, c.at, Noclip.SOUND.get(s).get(), SoundSource.BLOCKS, v, pitch); }
    private static void tell(Call c, String key, Object... a) { for (ServerPlayer q : line(c, 12)) Actions.say(q, key, a); }

    private static void call(Call c) {
        c.age++; Vec3 m = c.at.getCenter(); for (ServerPlayer q : line(c, 24)) { Wanderer w = Wanderer.of(q); w.calm = Math.max(w.calm, 200); w.visit = Math.max(w.visit, 400); }
        if (line(c, 4).isEmpty()) { cut(c); return; } if (c.age % 60 == 10 && c.age < 160) at(c, "call_ring", .9F, 1);
        if (!c.right) { if (c.age == 170) { at(c, "call_busy", 1, 1); tell(c, "call.wrong"); Creature.lure(c.level, m); CALLS.remove(c); } return; }
        if (c.age < 190) { for (Creature x : c.level.getEntitiesOfClass(Creature.class, new AABB(c.at).inflate(26), x -> x.witness == 0)) if (c.age == 20) x.discard(); return; }
        int t = c.age - 190, i = t / LINE; if (t == 0) at(c, "phone_up", .8F, .8F);
        if (t % LINE == 6 && i < LINES) { tell(c, "call." + i); ServerPlayer q = c.level.getServer().getPlayerList().getPlayer(c.who); if (q != null && (i == 0 || i == 3 || i == 6)) { if (!Voices.say(c.who, q, true)) at(c, new String[]{"voice_who", "voice_here", "voice_wait"}[i / 3], .8F, .9F); } else at(c, "stealer_breath", .5F, .9F); }
        if (t % LINE == 60 && i < LINES - 1) { /* the lamps, from the outside in */ double r = 30 - i * 2; for (int k = 0; k < 7; k++) { double a = k / 7.0 * 6.283 + i; Net.Out o = new Net.Out((float) (m.x + Math.cos(a) * r), (float) (m.z + Math.sin(a) * r), 9, 20 * 70); for (ServerPlayer q : line(c, 60)) Net.send(q, o); } at(c, "lamp_out", 1.6F, .7F + i * .04F); }
        if (t % LINE == 40 && i > 0 && c.guests.size() < 7) guest(c); c.guests.removeIf(x -> !x.isAlive()); for (Creature x : c.guests) x.ring = Math.max(2.9F, 13 - t / 70F);
        if (t == LINES * LINE) { for (ServerPlayer q : line(c, 60)) { Net.send(q, new Net.Out((float) m.x, (float) m.z, 60, 200)); sound(q, "lamp_out", 2, .6F); } } if (t == LINES * LINE + 30) for (ServerPlayer q : line(c, 6)) Net.fx(q, Net.FALL, 60, .6F);
        if (t >= LINES * LINE + 70) { CALLS.remove(c); lamp(c, false); c.guests.forEach(Creature::discard); for (ServerPlayer q : line(c, 6)) { Scenes.start(q, "woke"); UUID u = q.getUUID(); Director.later(q.serverLevel(), 20 * 100, () -> { ServerPlayer s = c.level.getServer().getPlayerList().getPlayer(u); if (s != null && Levels.of(s.level()) == null) sound(s, "phone", .35F, 1); }); } }
    }
    /** One small lamp over the phone. It is the last one. */
    private static void lamp(Call c, boolean on) { BlockPos q = c.at.above(); BlockState s = c.level.getBlockState(q), p = c.level.getBlockState(c.at); boolean own = s.getBlock() instanceof PropBlock b && b.prop.name.equals("cage_lamp"); if (on ? s.isAir() : own) c.level.setBlock(q, on ? prop("cage_lamp", p.getValue(PropBlock.FACING)) : Blocks.AIR.defaultBlockState(), 3); }
    /** Wakes up where one goes to sleep, not where one fell. */
    static void bed(ServerPlayer q) { end(q, "woke"); BlockPos b = q.getRespawnPosition(); ServerLevel l = q.server.getLevel(q.getRespawnDimension()); if (b == null || l == null) return; var at = q.findRespawnPositionAndUseSpawnBlock(true, net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING); if (!at.missingRespawnBlock()) q.teleportTo(at.newLevel(), at.pos().x, at.pos().y, at.pos().z, at.yRot(), 0); }
    private static void guest(Call c) {
        Kind[] k = {Kind.FACELING, Kind.WRETCH, Kind.HOWLER, Kind.FACELING, Kind.HOUND, Kind.WRETCH, Kind.HOWLER}; List<ServerPlayer> all = line(c, 6); if (all.isEmpty()) return;
        for (int i = 0; i < 50; i++) { double a = c.level.random.nextDouble() * 6.283, r = 9 + c.level.random.nextDouble() * 8; BlockPos b = Director.ground(c.level, BlockPos.containing(c.at.getX() + Math.cos(a) * r, c.at.getY(), c.at.getZ() + Math.sin(a) * r), 2); if (b == null) continue; boolean seen = all.stream().anyMatch(q -> Stalk.clear(c.level, q, q.getEyePosition(), Vec3.atBottomCenterOf(b)) && q.getViewVector(1).dot(Vec3.atBottomCenterOf(b).subtract(q.position()).normalize()) > .5); if (seen && i < 35) continue;
            Creature x = Noclip.LIFE.get(k[c.guests.size()].id).get().create(c.level); if (x == null) return; x.moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0); var path = x.getNavigation(); x.setOnGround(true); var way = path.createPath(all.get(0), 2); if (way == null || !way.canReach()) continue; x.witness = 3; x.ring = 13; c.level.addFreshEntity(x); c.guests.add(x); return; }
    }
    /** Whoever lets go of the phone is alone with everything that came to listen. */
    private static void cut(Call c) { CALLS.remove(c); at(c, "call_busy", 1.4F, 1); for (ServerPlayer q : line(c, 40)) { Wanderer.of(q).grace = 0; Actions.say(q, "call.cut"); if (!c.guests.isEmpty()) Net.fx(q, Net.GLITCH, 20, .7F); } for (Creature x : c.guests) { ServerPlayer n = line(c, 60).stream().min(Comparator.comparingDouble(x::distanceToSqr)).orElse(null); x.witness = 0; x.life = 20 * 40; if (n != null) { x.prey = n.getUUID(); x.mood(Creature.Mood.CHASE); } } }

    // ------------------------------------------------------------------ the dinner
    private static final int X = 200000, Z = 200000, LONG = 25;
    private static final class Dinner { ServerLevel level; int z, age; Creature host; final Set<UUID> in = new HashSet<>(), ate = new HashSet<>(); int fed = -1; }
    private static final List<Dinner> DINNERS = new ArrayList<>();
    static boolean dining(ServerPlayer p) { Levels l = Levels.of(p.level()); return l != null && l.id.equals("level_5") && p.getX() > X - 40 && p.getX() < X + 80 && p.getZ() > Z - 40; }
    /** The table is laid. Friends who stand close are invited too. */
    public static void invite(ServerPlayer p) {
        ServerLevel l = p.server.getLevel(Levels.get("level_5").key); if (l == null || dining(p)) return; List<UUID> who = new ArrayList<>(); for (ServerPlayer q : p.serverLevel().players()) if (q == p || q.isAlive() && !q.isSpectator() && Wanderer.of(q).down <= 0 && q.distanceTo(p) < 24) { who.add(q.getUUID()); Wanderer.of(q).chased = 0; Wanderer.of(q).grace = 400; Net.fx(q, Net.FADE, 60, 1); sound(q, "host_bell", 1, .8F); }
        for (UUID u : who) CALLS.removeIf(c -> c.who.equals(u)); int k = 0; while (true) { int z = Z + k * 64; if (DINNERS.stream().noneMatch(d -> d.z == z)) break; k++; } Dinner d = new Dinner(); d.level = l; d.z = Z + k * 64; DINNERS.add(d);
        Director.later(l, 34, () -> { build(l, d.z); int i = 0; for (UUID u : who) { ServerPlayer q = l.getServer().getPlayerList().getPlayer(u); if (q == null || !q.isAlive()) continue; if (Levels.of(q.level()) == null) { Wanderer w = Wanderer.of(q); w.home = q.level().dimension().location().toString(); w.hx = q.getX(); w.hy = q.getY(); w.hz = q.getZ(); } Wanderer.of(q).hiding = null; q.teleportTo(l, X + 1.8, Levels.FLOOR + .02, d.z + .5 + (i % 3 - 1) * .9, -90, 0); q.setDeltaMovement(Vec3.ZERO); q.fallDistance = 0; d.in.add(u); Net.fx(q, Net.FADE, 12, 1); i++; } seat(d); });
    }
    private static void build(ServerLevel l, int z0) {
        int F = Levels.FLOOR; BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(); for (int x = -1; x <= LONG; x++) for (int z = -6; z <= 6; z++) for (int y = -1; y <= 6; y++) {
            boolean side = x == -1 || x == LONG || Math.abs(z) == 6; BlockState s = y == -1 ? mat("hotel_carpet") : y == 6 ? mat("hotel_ceiling") : side ? mat(y < 2 ? "hotel_wood" : "hotel_wall") : Blocks.AIR.defaultBlockState();
            if (!side && y == 6 && x % 6 == 3 && z == 0) s = mat("lamp_warm"); if (y == 5 && z == 0 && !side && x % 6 == 0 && x > 0) s = prop("chandelier", Direction.SOUTH);
            if (y == 0 && !side) { if (z == 0 && x >= 5 && x <= 19 && x % 2 == 1) s = prop("dining_table", Direction.SOUTH); else if (Math.abs(z) == 1 && x >= 5 && x <= 19 && x % 2 == 1) s = prop("dining_chair", z < 0 ? Direction.SOUTH : Direction.NORTH); else if (x == 0 && z == 0) s = prop("door_hotel", Direction.EAST).setValue(PropBlock.LIVE, true); else if (x == LONG - 1 && Math.abs(z) == 3) s = prop("grandfather_clock", Direction.WEST); else if (Math.abs(z) == 5 && x % 8 == 4) s = prop("bust", z < 0 ? Direction.SOUTH : Direction.NORTH); }
            if (y == 1 && z == 0 && x >= 5 && x <= 19) { if (x == 5) s = prop("jug", Direction.WEST); else if (x % 4 == 3) s = prop("cake", Direction.WEST); } if (y == 2 && Math.abs(z) == 5 && x % 8 == 0 && x > 0 && !side) s = prop("picture", z < 0 ? Direction.SOUTH : Direction.NORTH);
            l.setBlock(m.set(X + x, F + y, z0 + z), s, 2 | 16); }
    }
    private static BlockState mat(String n) { return Noclip.MAT.get(n).get().defaultBlockState(); } private static BlockState prop(String n, Direction d) { return Noclip.PROP.get(n).get().defaultBlockState().setValue(PropBlock.FACING, d); }
    private static Creature put(Dinner d, Kind k, double x, double z) { Creature c = Noclip.LIFE.get(k.id).get().create(d.level); if (c == null) return null; c.moveTo(X + x, Levels.FLOOR, d.z + .5 + z, 90, 0); c.witness = 1; c.setOnGround(true); d.level.addFreshEntity(c); return c; }
    private static void seat(Dinner d) { for (Creature c : d.level.getEntitiesOfClass(Creature.class, box(d), c -> true)) c.discard(); d.host = put(d, Kind.HOST, 22.5, 0); Kind[] k = {Kind.FACELING, Kind.WRETCH, Kind.SKIN_STEALER, Kind.FACELING, Kind.HOWLER, Kind.PARTYGOER, Kind.WRETCH, Kind.SMILER, Kind.FACELING, Kind.HOWLER}; for (int i = 0; i < k.length; i++) put(d, k[i], 9.5 + i / 2 * 2, i % 2 == 0 ? -2.1 : 2.1); }
    private static AABB box(Dinner d) { return new AABB(X - 1, 20, d.z - 7, X + LONG + 1, 60, d.z + 8); }
    private static List<ServerPlayer> party(Dinner d) { List<ServerPlayer> o = new ArrayList<>(); for (ServerPlayer p : d.level.players()) if (dining(p) && Math.abs(p.getZ() - d.z) < 10) o.add(p); return o; }

    private static void dinner(Dinner d) {
        d.age++; if (d.age < 40) return; List<ServerPlayer> all = party(d); if (all.isEmpty()) { DINNERS.remove(d); for (Creature c : d.level.getEntitiesOfClass(Creature.class, box(d), c -> true)) c.discard(); return; } int t = d.age - 40;
        for (ServerPlayer p : all) { Wanderer w = Wanderer.of(p); w.near = 99; w.chased = 0; w.sanity = Math.min(100, w.sanity + .02F); } if (t == 50) say(d, "dinner.0", "host_bell"); if (t == 170) say(d, "dinner.1", null); if (t == 290) say(d, "dinner.2", null);
        if (t % 300 == 200) { Creature[] c = d.level.getEntitiesOfClass(Creature.class, box(d), c2 -> c2 != d.host).toArray(new Creature[0]); if (c.length > 0) { Creature x = c[d.level.random.nextInt(c.length)]; d.level.playSound(null, x.blockPosition(), Noclip.SOUND.get(d.level.random.nextBoolean() ? "faceling_hum" : "eat").get(), SoundSource.HOSTILE, .7F, .8F); } }
        if (d.fed >= 0) { int f = t - d.fed; if (f == 90) say(d, "dinner.4", null); if (f == 280) say(d, "dinner.7", null); if (f == 190) { say(d, "dinner.5", "host_bell"); BlockPos b = new BlockPos(X + 5, Levels.FLOOR + 1, d.z); d.level.setBlock(b, prop("note", Direction.WEST), 3); } }
        else if (t > 0 && t % 600 == 0) say(d, "dinner.2", null); if (t > 20 * 60 * 6) for (ServerPlayer p : all) back(p, false);
    }
    private static void say(Dinner d, String k, String s) { for (ServerPlayer p : party(d)) { Actions.say(p, k); if (s != null) sound(p, s, .9F, 1); } }
    /** Without paying. It will remember that. */
    private static void back(ServerPlayer p, boolean ran) { Wanderer w = Wanderer.of(p); w.courtesy = 0; UUID u = p.getUUID(); sound(p, "door_open", 1, 1); Transit.start(p, "level_5", p.getRandom().nextLong(), Net.FADE, 20); if (ran) Actions.say(p, "dinner.left"); if (ran) Director.later(p.serverLevel(), 20 * 26, () -> { ServerPlayer q = p.server.getPlayerList().getPlayer(u); if (q == null || Levels.of(q.level()) == null || dining(q)) return; Creature c = Director.spawn(q.serverLevel(), q, Kind.HOST); if (c != null) { c.prey = u; c.mood(Creature.Mood.CHASE); Actions.say(q, "rude"); } }); }
    private static void strip(ServerPlayer p) { var inv = p.getInventory(); for (int i = 0; i < inv.getContainerSize(); i++) { ItemStack s = inv.getItem(i); if (!s.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(Noclip.ID)) inv.setItem(i, ItemStack.EMPTY); } Wanderer w = Wanderer.of(p); w.kit = false; w.pages = 0; }
    /** Everything somebody found in here stays in here. */
    private static void pay(ServerPlayer p) {
        strip(p);
        Actions.say(p, "dinner.6"); sound(p, "sign", 1, 1); UUID u = p.getUUID(); Net.send(p, new Net.Out(X + 12, (float) p.getZ(), 60, 160)); Director.later(p.serverLevel(), 34, () -> { ServerPlayer q = p.server.getPlayerList().getPlayer(u); if (q != null) { sound(q, "host_bell", 1, .7F); Net.fx(q, Net.FADE, 50, 1); } }); Director.later(p.serverLevel(), 74, () -> { ServerPlayer q = p.server.getPlayerList().getPlayer(u); if (q != null && q.isAlive() && dining(q)) Scenes.start(q, "checkout"); });
    }

    // ------------------------------------------------------------------ the bad ones
    /** Back to the start, with nothing. What belongs to the other world stays with its owner. */
    private static void lost(ServerPlayer p, String how) {
        Wanderer w = Wanderer.of(p); if (w.losing || Transit.travelling(p)) return; w.losing = true; UUID u = p.getUUID(); sound(p, how.equals("party") ? "party_laugh" : "choir", 1, how.equals("party") ? .8F : .7F); Net.fx(p, how.equals("face") ? Net.GLITCH : Net.FADE, 80, 1); w.grace = Math.max(w.grace, 200);
        Director.later(p.serverLevel(), 58, () -> { ServerPlayer q = p.server.getPlayerList().getPlayer(u); if (q == null) return; Wanderer.of(q).losing = false; if (q.isAlive()) Scenes.start(q, how); });
    }
    /** After the scene. */
    static void fallen(ServerPlayer p, String how) {
        strip(p); Wanderer v = Wanderer.of(p); UUID u = p.getUUID(); v.seen = 0; v.chases = 0; v.beat = 0; v.digits = 0; v.courtesy = 0; v.free = false; v.sanity = 60; v.bold = .3F; v.stayed = 0; v.circle = 0; v.zero = 0; v.losing = false; Transit.arrive(p, "level_0", p.getRandom().nextLong());
        Director.later(p.serverLevel(), 45, () -> { ServerPlayer q = p.server.getPlayerList().getPlayer(u); if (q != null && Levels.of(q.level()) != null) Net.send(q, new Net.Title(how)); });
    }
    private static void lose(ServerPlayer p) {
        Levels l = Levels.of(p.level()); Wanderer w = Wanderer.of(p); if (l == null || !p.isAlive()) { w.zero = 0; w.circle = 0; if (l == null) { w.stayed = 0; w.losing = false; } return; } if (!Settings.BAD.get() || p.isCreative() || p.isSpectator() || w.down > 0 || w.losing || busy(p) || Transit.travelling(p) || l.id.equals("level_run")) return;
        if (l.id.equals("level_14")) { int t = ++w.stayed; if (t == 200 || t == 320 || t == 440 || t == 540) { Actions.say(p, "stay14." + (t == 200 ? 0 : t == 320 ? 1 : t == 440 ? 2 : 3)); if (t >= 440) sound(p, "whisper", .8F, .8F); } if (t >= 600) { Actions.say(p, "stay14.4"); lost(p, "roots"); return; } } else if (w.stayed > 0) w.stayed--;
        if (l.id.equals("level_188")) circle(p, w); else w.circle = 0;
        if (w.sanity <= .5F) { int t = ++w.zero; if (t == 4 || t == 24 || t == 44) { Actions.say(p, "face." + (t / 20)); sound(p, t == 4 ? "whisper" : "stealer_breath", .9F, .8F); if (t == 44) Net.fx(p, Net.GLITCH, 30, .6F); } if (t >= 64) lost(p, "face"); } else if (w.sanity > 4) w.zero = 0;
    }
    /** The wood in the middle of the courtyard. Everybody can see it from their window. */
    private static void circle(ServerPlayer p, Wanderer w) {
        ServerLevel l = p.serverLevel(); BlockState under = l.getBlockState(BlockPos.containing(p.getX(), Levels.FLOOR - .5, p.getZ())); if (!under.is(Noclip.MAT.get("planks").get()) || p.getY() > Levels.FLOOR + 2) { if (w.circle >= 4) Actions.say(p, "court.left"); w.circle = 0; return; }
        int t = ++w.circle; if (t == 4 || t == 9 || t == 14) Actions.say(p, "court." + (t / 5)); if (t < 3) return; int cx = Math.floorDiv(p.getBlockX(), 60) * 60 + 30, cz = Math.floorDiv(p.getBlockZ(), 60) * 60 + 30;
        for (int i = 0, n = 0; i < 60 && n < t / 2; i++) { int a = (l.random.nextInt(11) - 5) * 4, s = l.random.nextInt(4); BlockPos b = new BlockPos(cx + (s == 0 ? 22 : s == 1 ? -22 : a), Levels.FLOOR + 5 + 4 * l.random.nextInt(4), cz + (s == 2 ? 22 : s == 3 ? -22 : a)); BlockState o = l.getBlockState(b); if (!(o.getBlock() instanceof PropBlock q) || !q.prop.name.equals("window_dark")) continue; n++; l.setBlock(b, prop("window_lit", o.getValue(PropBlock.FACING)), 3); if (n == 1) l.playSound(null, b, Noclip.SOUND.get("click").get(), SoundSource.BLOCKS, 2, 1); Director.later(l, 20 * 40, () -> { if (l.isLoaded(b) && l.getBlockState(b).getBlock() instanceof PropBlock) l.setBlock(b, o, 3); }); }
        if (t >= 19) lost(p, "window");
    }
    static void cake(ServerLevel l, BlockPos p, ServerPlayer who) {
        Levels lv = Levels.of(l); if (lv == null || !lv.id.equals("level_fun") || !Settings.BAD.get()) { Actions.say(who, "cake.no"); return; } Wanderer w = Wanderer.of(who); int now = l.getServer().getTickCount(); if (w.losing) return; if (w.cake < 0 || now - w.cake > 400) { w.cake = now; Actions.say(who, "cake.0"); sound(who, "party_laugh", .5F, .7F); return; } if (now - w.cake < 15) return;
        w.cake = -9999; l.removeBlock(p, false); l.playSound(null, who.blockPosition(), Noclip.SOUND.get("eat").get(), SoundSource.PLAYERS, 1, 1); Actions.say(who, "cake.1"); w.grace = 200; lost(who, "party");
    }
    /** For tests: just before it happens. */
    static void nearly(ServerPlayer p, String how) { Wanderer w = Wanderer.of(p); switch (how) { case "roots" -> { if (Levels.of(p.level()) != null && Levels.of(p.level()).id.equals("level_14")) w.stayed = 535; else lost(p, how); } case "face" -> { if (Levels.of(p.level()) == null) lost(p, how); else { w.sanity = 0; w.zero = 40; } } case "window", "party" -> lost(p, how); default -> Scenes.start(p, how); } }
    /** On the moon everybody jumps further and lands softer. */
    static void light(ServerPlayer p, boolean on) {
        for (var a : List.of(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY, net.minecraft.world.entity.ai.attributes.Attributes.SAFE_FALL_DISTANCE)) { boolean g = a == net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY; var i = p.getAttribute(a); if (i == null || i.hasModifier(Noclip.id("moon")) == on) continue; if (on) i.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(Noclip.id("moon"), g ? -.62 : 14, g ? net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE : net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE)); else i.removeModifier(Noclip.id("moon")); }
    }

    /** True: that was all. */
    static boolean use(ServerLevel l, BlockPos p, String n, ServerPlayer who) {
        if (dining(who)) { Dinner d = DINNERS.stream().filter(x -> Math.abs(p.getZ() - x.z) < 10).findFirst().orElse(null); if (d == null) return true; if (n.equals("door_hotel")) { if (!Transit.travelling(who)) back(who, true); return true; }
            if (n.equals("jug")) { if (d.age < 40 + 290 || !d.ate.add(who.getUUID())) return true; l.playSound(null, who.blockPosition(), Noclip.SOUND.get("eat").get(), SoundSource.PLAYERS, 1, 1); Net.fx(who, Net.GLITCH, 40, .5F); who.heal(20); Wanderer.of(who).sanity = 100; for (ServerPlayer q : party(d)) Actions.say(q, "dinner.3"); if (d.fed < 0) d.fed = d.age - 40; return true; }
            if (n.equals("note") && who.isAlive() && !PAYING.contains(who.getUUID())) { UUID u = who.getUUID(); PAYING.add(u); Director.later(l, 120, () -> PAYING.remove(u)); pay(who); } return true; }
        return n.equals("payphone") && phone(l, p, who);
    }
    private static final Set<UUID> PAYING = new HashSet<>();

    static void tick(MinecraftServer s) {
        Scenes.tick(s); for (Call c : List.copyOf(CALLS)) call(c); for (Dinner d : List.copyOf(DINNERS)) dinner(d); if (s.getTickCount() % 20 == 0) for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) lose(p);
        /* the game was closed in the middle of it */ if (s.getTickCount() % 40 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) if (dining(p) && DINNERS.stream().noneMatch(d -> Math.abs(p.getZ() - d.z) < 10) && !Transit.travelling(p) && !p.isCreative() && !p.isSpectator()) Transit.start(p, "level_5", p.getRandom().nextLong(), Net.FADE, 10);
    }
    /** For tests. */ public static String shown() { return "calls=" + CALLS.size() + (CALLS.isEmpty() ? "" : " age=" + CALLS.get(0).age + " guests=" + CALLS.get(0).guests.size()) + " dinners=" + DINNERS.size() + (DINNERS.isEmpty() ? "" : " age=" + DINNERS.get(0).age + " fed=" + DINNERS.get(0).fed); }
}
