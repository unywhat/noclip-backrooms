package dev.noclip;

import dev.noclip.content.*;
import dev.noclip.gen.BackroomsGenerator;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;

/** What happens when somebody uses a thing. */
public final class Actions {
    /** For the creatures. */ public static void tell(ServerPlayer p, String key) { say(p, key); }
    static void say(ServerPlayer p, String key, Object... a) { p.displayClientMessage(Component.translatable("noclip." + key, a), true); }
    static void sound(ServerLevel l, BlockPos p, String s, float v, float pitch) { l.playSound(null, p, Noclip.SOUND.get(s).get(), SoundSource.BLOCKS, v, pitch); }
    static void key(ServerPlayer p, int what) {
        if (what == 4 || what == 5) { Scenes.key(p, what == 4); return; } if (Scenes.in(p)) return;
        if (what == 0) { for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) if (s.getItem() instanceof LightItem) { LightItem.toggle(p, s); return; } for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (LightItem.flashlight(s) && p.getOffhandItem().isEmpty()) { p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, s.copy()); p.getInventory().setItem(i, ItemStack.EMPTY); if (!LightItem.on(p.getOffhandItem())) LightItem.toggle(p, p.getOffhandItem()); return; } } }
        else if (what == 1) unhide(p); else if (what == 2) Friends.alone(p); else if (what == 3) { if (!Decoys.toss(p, p.getMainHandItem())) Decoys.toss(p, p.getOffhandItem()); }
    }
    public static void unhide(ServerPlayer p) { Wanderer w = Wanderer.of(p); if (w.hiding == null) return; BlockPos b = w.hiding; w.hiding = null; BlockState s = p.level().getBlockState(b); var d = s.hasProperty(PropBlock.FACING) ? s.getValue(PropBlock.FACING) : net.minecraft.core.Direction.SOUTH; p.teleportTo(b.getX() + .5 + d.getStepX() * .9, b.getY(), b.getZ() + .5 + d.getStepZ() * .9); sound(p.serverLevel(), b, "locker", .7F, 1.1F); w.noise = Math.max(w.noise, .7F); }

    static String region(ServerLevel l, BlockPos p) { BlockPos e = exit(l, p); return l.dimension().location().getPath() + ":" + (e == null ? "" : e.getX() + "," + e.getZ()); }
    static BlockPos exit(ServerLevel l, BlockPos p) { return l.getChunkSource().getGenerator() instanceof BackroomsGenerator g ? g.exit(l.getChunkSource().randomState(), p) : null; }

    public static void use(ServerLevel l, BlockPos p, BlockState s, PropBlock b, ServerPlayer who) {
        String n = b.prop.name; Levels lv = Levels.of(l); Wanderer w = Wanderer.of(who); w.noise = Math.max(w.noise, .45F); boolean live = s.getValue(PropBlock.LIVE), used = s.getValue(PropBlock.USED); RandomSource r = l.random;
        if (Finale.use(l, p, n, who) || Rooms.use(l, p, s, b, who)) return; if (n.startsWith("door_") || n.equals("elevator") || n.equals("castle_door")) { if (live) leave(l, p, n, lv, who); else if (!KeyItem.turn(l, p, lv, who)) { sound(l, p, "door_locked", .7F, .9F + r.nextFloat() * .2F); if (r.nextFloat() < .12F) Director.later(l, 30 + r.nextInt(50), () -> sound(l, p, r.nextBoolean() ? "knock" : "bang", 1, 1)); } return; }
        switch (n) {
            case "power_box" -> { if (!live) { sound(l, p, "click", .6F, 1); return; } if (used) return; l.setBlock(p, s.setValue(PropBlock.USED, true), 3); World d = World.of(l.getServer()); Set<Long> on = d.on.computeIfAbsent(region(l, p), k -> new HashSet<>()); on.add(p.asLong()); d.setDirty(); sound(l, p, "breaker", 1.6F, 1); w.noise = 1; for (ServerPlayer q : l.players()) if (q.distanceTo(who) < 60) say(q, "breaker", Math.min(on.size(), lv == null ? 3 : lv.breakers), lv == null ? 3 : lv.breakers); }
            case "locker" -> { if (w.hiding != null) { unhide(who); return; } for (ServerPlayer q : l.players()) if (p.equals(Wanderer.of(q).hiding)) { sound(l, p, "door_locked", .6F, 1.2F); return; } w.hides = Math.min(12, w.hides + 1); w.hiding = p; who.teleportTo(l, p.getX() + .5, p.getY() + .05, p.getZ() + .5, s.getValue(PropBlock.FACING).toYRot(), 0); sound(l, p, "locker", .8F, .95F); say(who, "hide"); }
            case "jug" -> { l.removeBlock(p, false); Transit.give(who, new ItemStack(Noclip.ALMOND_WATER.get())); sound(l, p, "search", .5F, 1.2F); }
            case "rations" -> { l.removeBlock(p, false); Transit.give(who, new ItemStack(Noclip.CANNED_FOOD.get(), 2)); sound(l, p, "search", .5F, 1); }
            case "note" -> { if (live) { l.removeBlock(p, false); Story.page(l, who); return; } l.removeBlock(p, false); if (r.nextFloat() < .45F && Finale.digit(l, who)) return; ItemStack t = new ItemStack(Noclip.NOTE.get()); t.set(Noclip.CHARGE.get(), NoteItem.hint(r, lv)); Transit.give(who, t); Net.send(who, new Net.Note(t.get(Noclip.CHARGE.get()))); }
            case "cake" -> Finale.cake(l, p, who);
            case "arcade" -> { if (used) { say(who, "arcade.empty"); return; } l.setBlock(p, s.setValue(PropBlock.USED, true), 3); if (r.nextFloat() < .14F) { sound(l, p, "coin", .9F, 1); Transit.give(who, new ItemStack(Noclip.QUARTER.get())); say(who, "found", new ItemStack(Noclip.QUARTER.get()).getHoverName()); } else { sound(l, p, "click", .7F, .8F); say(who, "arcade.empty"); } }
            case "arcade_on" -> { if (Transit.travelling(who)) return; int i = who.getInventory().findSlotMatchingItem(new ItemStack(Noclip.QUARTER.get())); if (i < 0) { sound(l, p, "click", .7F, 1); say(who, "arcade.coin"); return; } who.getInventory().getItem(i).shrink(1); String to = lv == null ? "level_0" : lv.way(live ? n : "", p.asLong()); if (to == null) to = "level_0"; sound(l, p, "coin", 1, 1); String at = to; Director.later(l, 26, () -> sound(l, p, "game_on", 1, 1)); say(who, "arcade.on", Levels.get(at).number); w.noise = 1; long seed = p.asLong() * 31; for (ServerPlayer q : l.players()) if (q == who || q.distanceToSqr(p.getCenter()) < 16 && !q.isSpectator()) Transit.start(q, at, seed, Net.GLITCH, 50); }
            case "payphone" -> sound(l, p, r.nextFloat() < .5F ? "phone" : "whisper", 1, 1); case "television" -> { l.setBlock(p, s.setValue(PropBlock.USED, !used), 3); sound(l, p, used ? "click" : "tape_static", .8F, 1); w.noise = Math.max(w.noise, .8F); }
            default -> { if (!b.prop.loot) return; if (used) { say(who, "nothing"); return; } l.setBlock(p, s.setValue(PropBlock.USED, true), 3); sound(l, p, "search", .8F, 1); List<ItemStack> got = loot(r, n, lv, who); if (got.isEmpty()) say(who, "nothing"); for (ItemStack i : got) { say(who, "found", i.getHoverName()); Transit.give(who, i); } }
        }
    }
    private static List<ItemStack> loot(RandomSource r, String n, Levels lv, ServerPlayer who) {
        List<ItemStack> o = new ArrayList<>(); if (n.equals("medical_box")) { o.add(new ItemStack(Noclip.MEDKIT.get())); return o; } if (lv != null && lv.key_ && !who.getInventory().contains(new ItemStack(Noclip.ROOM_KEY.get())) && r.nextFloat() < .34F) o.add(new ItemStack(Noclip.ROOM_KEY.get()));
        float f = r.nextFloat(); if (f < .27F) o.add(new ItemStack(Noclip.BATTERY.get(), 1 + r.nextInt(2))); else if (f < .44F) o.add(new ItemStack(Noclip.ALMOND_WATER.get())); else if (f < .60F) o.add(new ItemStack(Noclip.GLOWSTICK.get(), 3 + r.nextInt(5))); else if (f < .70F) o.add(new ItemStack(Noclip.CANNED_FOOD.get())); else if (f < .74F) o.add(new ItemStack(Noclip.MEDKIT.get())); else if (f < .775F) o.add(new ItemStack(Noclip.LANTERN.get())); else if (f < .80F) o.add(new ItemStack(Noclip.CAMCORDER.get())); else if (f < .87F) { ItemStack t = new ItemStack(Noclip.NOTE.get()); t.set(Noclip.CHARGE.get(), NoteItem.hint(r, lv)); o.add(t); } if (r.nextFloat() < .02F) o.add(KeyItem.found(r, lv)); if (r.nextFloat() < .15F) Finale.digit(who.serverLevel(), who); if (r.nextFloat() < .06F) Story.page(who.serverLevel(), who); return o;
    }
    /** Three turns, and there is something else behind the door. Whoever stands close comes along. once: the key breaks. */
    public static boolean unlock(ServerLevel l, BlockPos p, Levels to, ServerPlayer who, ItemStack once) {
        if (Transit.travelling(who)) return true; if (once != null) { once.shrink(1); say(who, "key.broke"); } else say(who, "key.turn", to.number); long seed = p.asLong() * 31 + to.index;
        for (int i = 0; i < 3; i++) { int n = i; Director.later(l, i * 7, () -> sound(l, p, "click", 1, .7F + n * .1F)); } Director.later(l, 24, () -> sound(l, p, "door_open", 1.2F, .7F)); if (once != null) Director.later(l, 26, () -> sound(l, p, "coin", .7F, .6F));
        for (ServerPlayer q : l.players()) if (q == who || q.distanceToSqr(p.getCenter()) < 16 && !q.isSpectator()) Transit.start(q, to.id, seed, Net.FADE, 44); return true;
    }
    static void leave(ServerLevel l, BlockPos p, String kind, Levels lv, ServerPlayer who) {
        if (Transit.travelling(who)) return; String to = lv == null ? "level_0" : lv.way(kind, p.asLong()); if (to == null) { sound(l, p, "door_locked", .7F, 1); return; }
        if (lv != null && lv.breakers > 0) { int on = World.of(l.getServer()).on.getOrDefault(region(l, p), Set.of()).size(); if (on < lv.breakers) { sound(l, p, "door_locked", .8F, .8F); say(who, "nopower", on, lv.breakers); return; } }
        if (lv != null && lv.key_ && kind.equals("door_exit")) { int i = who.getInventory().findSlotMatchingItem(new ItemStack(Noclip.ROOM_KEY.get())); String k = "key:" + p.asLong(); World d = World.of(l.getServer()); if (!d.on.containsKey(k)) { if (i < 0) { sound(l, p, "door_locked", .8F, 1); say(who, "nokey"); return; } who.getInventory().getItem(i).shrink(1); d.on.put(k, new HashSet<>()); d.setDirty(); } }
        sound(l, p, kind.equals("elevator") ? "elevator_ding" : "door_open", 1, 1); Transit.start(who, to, p.asLong() * 31 + l.dimension().location().hashCode(), Net.FADE, 24);
    }
}
