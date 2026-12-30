package dev.noclip;

import dev.noclip.content.*;
import dev.noclip.gen.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** What happens in the small places. */
public final class Rooms {
    /** Seconds that a quiet room stays quiet. */ static final int QUIET = 90;
    static Places.Place at(ServerLevel l, BlockPos p) { return l.getChunkSource().getGenerator() instanceof BackroomsGenerator g ? g.place(l.getChunkSource().randomState(), p) : null; }
    private static String key(ServerLevel l, Places.Place p, String what) { return what + ":" + l.dimension().location().getPath() + ":" + p.key(); }
    public static BlockPos nearest(ServerLevel l, BlockPos p, Places.Kind k) { if (!(l.getChunkSource().getGenerator() instanceof BackroomsGenerator g)) return null; BlockPos b = null; int n = k == null ? 3 : 12; for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) { var q = g.cell(l.getChunkSource().randomState(), p.getX() + x * Places.CELL, p.getZ() + z * Places.CELL); if (q == null || k != null && q.kind() != k) continue; BlockPos c = new BlockPos(q.x(), Levels.FLOOR, q.z()); if (b == null || c.distSqr(p) < b.distSqr(p)) b = c; } return b; }
    /** Nothing comes in here, as long as the lamp is on. */
    public static boolean safe(ServerPlayer p) { return Wanderer.of(p).safe; }

    static void tick(ServerLevel l, Levels lv, ServerPlayer p, Wanderer w, int now) {
        if ((now + p.getId()) % 10 == 0 && l.getChunkSource().getGenerator() instanceof BackroomsGenerator g) { var q = g.zone(l.getChunkSource().randomState(), p.getBlockX(), p.getBlockZ()); boolean in = q != null && Math.abs(p.getX() - q.x()) < q.rx() + 4 && Math.abs(p.getZ() - q.z()) < q.rz() + 4; w.zone = in ? q : null; step(p, in || lv.id.equals("level_5") || lv.id.equals("level_9") || lv.id.equals("level_11") || lv.id.equals("level_14") || lv.id.equals("level_22") || lv.id.equals("level_24") || lv.id.equals("level_33")); Finale.light(p, lv.id.equals("level_24")); }
        if ((now + p.getId()) % 20 != 0) return; Places.Place q = at(l, p.blockPosition()); w.safe = false; if (q == null) { ring(l, p, w); return; }
        if (q.kind() == Places.Kind.SAFE && !p.isSpectator() && l.getBlockState(new BlockPos(q.x(), Levels.FLOOR + 3, q.z())).is(Noclip.MAT.get("lamp_warm").get())) { /* older parts of a world have no rooms */ World d = World.of(l.getServer()); String k = key(l, q, "safe"); int t = d.used.getOrDefault(k, 0); if (t >= QUIET) return; w.safe = true; w.sanity = Math.min(100, w.sanity + 1.2F); if (t == 0) Actions.say(p, "safe"); d.used.put(k, t + 1); d.setDirty(); BlockPos c = new BlockPos(q.x(), Levels.FLOOR + 3, q.z()); if (t == QUIET - 12 || t == QUIET - 5) { Stalk.lamps(l, c.getCenter(), 6, 8); } if (t + 1 >= QUIET) { w.safe = false; Stalk.lamps(l, c.getCenter(), 6, 60); for (int i = -3; i <= 3; i += 3) if (l.getBlockState(c.offset(i, 0, 0)).getBlock() instanceof MatBlock) l.setBlock(c.offset(i, 0, 0), Noclip.MAT.get("ceiling_white").get().defaultBlockState(), 3); for (ServerPlayer o : l.players()) if (o.distanceToSqr(c.getCenter()) < 80) Actions.say(o, "unsafe"); } }
        if (q.kind() == Places.Kind.OUTPOST && Camps.safe(l, p, q, key(l, q, "camp"))) { w.safe = true; w.sanity = Math.min(100, w.sanity + 1.2F); }
        if (q.kind() == Places.Kind.LIFT) w.lift = q;
    }
    /** Stairs are made of whole blocks in the big places. Nobody should have to jump up seventy of them. */
    static void step(ServerPlayer p, boolean on) { var a = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT); if (a == null || a.hasModifier(Noclip.id("stairs")) == on) return; if (on) a.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(Noclip.id("stairs"), .45, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE)); else a.removeModifier(Noclip.id("stairs")); }
    /** A phone rings somewhere. */
    private static void ring(ServerLevel l, ServerPlayer p, Wanderer w) {
        if (--w.ring > 0 || !(l.getChunkSource().getGenerator() instanceof BackroomsGenerator g)) return; w.ring = 7; var q = g.cell(l.getChunkSource().randomState(), p.getBlockX(), p.getBlockZ()); if (q == null || q.kind() != Places.Kind.CALL || World.of(l.getServer()).used.containsKey(key(l, q, "call")) || !(l.getBlockState(new BlockPos(q.x() + 4, Levels.FLOOR + 1, q.z())).getBlock() instanceof PropBlock b && b.prop.name.equals("payphone"))) return; l.playSound(null, q.x() + 4.5, Levels.FLOOR + 1, q.z() + .5, Noclip.SOUND.get("phone").get(), SoundSource.BLOCKS, 2, 1);
    }

    /** True: that was all. */
    static boolean use(ServerLevel l, BlockPos p, BlockState s, PropBlock b, ServerPlayer who) {
        Places.Place q = at(l, p); if (q == null) return false; World d = World.of(l.getServer()); Levels lv = Levels.of(l); Wanderer w = Wanderer.of(who); String n = b.prop.name;
        switch (q.kind()) {
            case CALL -> { if (!n.equals("payphone")) return false; String k = key(l, q, "call"); if (d.used.containsKey(k)) { Actions.sound(l, p, "click", .7F, .8F); Actions.say(who, "deadline"); return true; } d.used.put(k, 1); d.setDirty(); Actions.sound(l, p, "click", .8F, 1); Finale.digit(l, who); BlockPos e = Actions.exit(l, p); int dx = e.getX() - p.getX(), dz = e.getZ() - p.getZ(), m = (int) (Math.round(Math.hypot(dx, dz) / 10) * 10); String dir = Math.abs(dx) > 2 * Math.abs(dz) ? dx > 0 ? "east" : "west" : Math.abs(dz) > 2 * Math.abs(dx) ? dz > 0 ? "south" : "north" : (dz > 0 ? "south" : "north") + (dx > 0 ? "east" : "west");
                Director.later(l, 25, () -> Actions.sound(l, p, "stealer_breath", .9F, .9F)); Director.later(l, 60, () -> { Actions.sound(l, p, "voice_here", 1, .9F); for (ServerPlayer o : l.players()) if (o.distanceToSqr(p.getCenter()) < 100) o.displayClientMessage(net.minecraft.network.chat.Component.translatable("noclip.call", m, net.minecraft.network.chat.Component.translatable("noclip.dir." + dir)), false); }); return true; }
            case SCREENS -> { if (!n.equals("television")) return false; if (s.getValue(PropBlock.USED)) return true; l.setBlock(p, s.setValue(PropBlock.USED, true), 3); Actions.sound(l, p, "tape_static", .9F, .9F + l.random.nextFloat() * .2F); w.noise = Math.max(w.noise, .9F); int on = 0; for (int x : new int[]{-4, 4}) for (int z : new int[]{-2, 2}) { var t = l.getBlockState(new BlockPos(q.x() + x, Levels.FLOOR, q.z() + z)); if (t.getBlock() instanceof PropBlock t2 && t2.prop.name.equals("television") && t.getValue(PropBlock.USED)) on++; } Actions.say(who, "screens", on); String k = key(l, q, "tv");
                if (on == 4 && !d.used.containsKey(k)) { d.used.put(k, 1); d.setDirty(); Stalk.lamps(l, who.position(), 9, 50); Director.later(l, 45, () -> { Actions.sound(l, p, "sting", 1, 1); for (ServerPlayer o : l.players()) if (o.distanceToSqr(who) < 144) Net.fx(o, Net.GLITCH, 20, .5F); for (ItemStack i : new ItemStack[]{new ItemStack(Noclip.BATTERY.get(), 3), new ItemStack(Noclip.MEDKIT.get()), new ItemStack(Noclip.GLOWSTICK.get(), 6), l.random.nextBoolean() ? new ItemStack(Noclip.LANTERN.get()) : new ItemStack(Noclip.CAMCORDER.get())}) net.minecraft.world.level.block.Block.popResource(l, new BlockPos(q.x(), Levels.FLOOR + 1, q.z() + 1), i); }); } return true; }
            case LIFT -> { String k = key(l, q, "lift"); if (n.equals("power_box")) { if (d.used.containsKey(k)) return true; long now = l.getGameTime(); Map<BlockPos, Long> m = PULLED.computeIfAbsent(k, x -> new HashMap<>()); m.put(p, now); m.values().removeIf(t -> now - t > 20 * 9); w.noise = 1; Actions.sound(l, p, "breaker", 1.4F, .9F + m.size() * .1F); for (ServerPlayer o : l.players()) if (o.distanceToSqr(who) < 144) Actions.say(o, "lift", m.size()); if (m.size() >= 3) { PULLED.remove(k); d.used.put(k, 1); d.setDirty(); Actions.sound(l, p, "power_up", 1, 1); BlockPos e = new BlockPos(q.x() + 4, Levels.FLOOR, q.z()); var es = l.getBlockState(e); if (es.getBlock() instanceof PropBlock eb && eb.prop.name.equals("elevator")) l.setBlock(e, es.setValue(PropBlock.LIVE, true), 3); Actions.sound(l, e, "elevator_ding", 1, 1); } return true; }
                if (n.equals("elevator") && d.used.containsKey(k)) { if (!Transit.travelling(who)) { Actions.sound(l, p, "elevator_ding", 1, 1); Transit.start(who, lv.doors.values().iterator().next(), p.asLong() * 31, Net.FADE, 24); } return true; } if (n.equals("elevator")) { Actions.sound(l, p, "door_locked", .8F, .8F); Actions.say(who, "lift", 0); return true; } return false; }
            case OUTPOST -> { return Camps.use(l, p, n, who, q, key(l, q, "camp")); }
            default -> { return false; }
        }
    }
    private static final Map<String, Map<BlockPos, Long>> PULLED = new HashMap<>();
}
