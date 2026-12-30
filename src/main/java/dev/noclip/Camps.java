package dev.noclip;

import dev.noclip.content.KeyItem;
import dev.noclip.gen.Places;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The camps that others have left behind. A battery makes one of them safe for a while. The idea is from the M.E.G. of the Backrooms Wiki. */
final class Camps {
    /** Ticks for one battery, and how many of them the old generator survives. */
    static final int LASTS = 20 * 90, TIMES = 3;
    private static final int LOGS = 47;
    private static BlockState mat(String n) { return Noclip.MAT.get(n).get().defaultBlockState(); }
    private static BlockPos lamp(Places.Place q) { return new BlockPos(q.x(), Levels.FLOOR + 3, q.z()); }
    /** Older parts of a world have none, there is only the usual level. */
    static boolean there(ServerLevel l, Places.Place q) { return l.getBlockState(lamp(q).offset(4, 0, 4)).is(mat("corrugated").getBlock()) && l.getBlockState(lamp(q).offset(-4, 0, -4)).is(mat("corrugated").getBlock()); }
    private static boolean lit(ServerLevel l, Places.Place q) { return l.getBlockState(lamp(q)).is(mat("lamp_warm").getBlock()); }
    private static void light(ServerLevel l, Places.Place q, boolean on) { for (int i = -3; i <= 3; i += 3) l.setBlock(lamp(q).offset(i, 0, 0), mat(on ? "lamp_warm" : "dark_metal"), 3); }

    /** Once a second for everybody who is in one. True: nothing comes in here. */
    static boolean safe(ServerLevel l, ServerPlayer p, Places.Place q, String key) {
        if (p.isSpectator() || !there(l, q) || !lit(l, q)) return false; World d = World.of(l.getServer()); int left = d.used.getOrDefault("until:" + key, 0) - (int) l.getGameTime();
        if (left <= 0) { light(l, q, false); Stalk.lamps(l, lamp(q).getCenter(), 6, 30); for (ServerPlayer o : l.players()) if (o.distanceToSqr(lamp(q).getCenter()) < 100) Actions.say(o, "camp.off"); return false; }
        if (left <= 240 && left > 220 || left <= 100 && left > 80) Stalk.lamps(l, lamp(q).getCenter(), 6, 8); return true;
    }

    /** True: that was all. */
    static boolean use(ServerLevel l, BlockPos p, String n, ServerPlayer who, Places.Place q, String key) {
        if (!there(l, q)) return false; World d = World.of(l.getServer());
        switch (n) {
            case "generator" -> {
                int times = d.used.getOrDefault("times:" + key, 0); if (lit(l, q)) { Actions.say(who, "camp.on"); return true; } if (times >= TIMES) { Actions.sound(l, p, "click", .8F, .6F); Actions.say(who, "camp.dead"); return true; }
                int i = who.getInventory().findSlotMatchingItem(new ItemStack(Noclip.BATTERY.get())); if (i < 0) { Actions.sound(l, p, "click", .7F, .8F); Actions.say(who, "camp.empty"); return true; }
                who.getInventory().getItem(i).shrink(1); d.used.put("times:" + key, times + 1); d.used.put("until:" + key, (int) l.getGameTime() + LASTS); d.setDirty(); Actions.sound(l, p, "power_up", 1, 1); Director.later(l, 14, () -> light(l, q, true)); Actions.say(who, "camp.start"); return true;
            }
            case "tool_chest" -> {
                String mine = "share:" + key + ":" + who.getUUID(); if (d.used.containsKey(mine)) { Actions.say(who, "camp.share"); return true; } d.used.put(mine, 1); d.setDirty(); Actions.sound(l, p, "search", .8F, 1); var r = l.random;
                List<ItemStack> got = new ArrayList<>(List.of(new ItemStack(Noclip.BATTERY.get(), 2), new ItemStack(Noclip.CANNED_FOOD.get()), r.nextBoolean() ? new ItemStack(Noclip.ALMOND_WATER.get()) : new ItemStack(Noclip.GLOWSTICK.get(), 4))); if (r.nextFloat() < .25F) got.add(new ItemStack(Noclip.MEDKIT.get()));
                if (Lamps.hash(p.asLong(), 88) < .34F) got.add(KeyItem.found(r, Levels.of(l))); for (ItemStack s : got) { Actions.say(who, "found", s.getHoverName()); Transit.give(who, s); } return true;
            }
            case "camp_board" -> { BlockPos e = Actions.exit(l, p); if (e == null) return true; int dx = e.getX() - p.getX(), dz = e.getZ() - p.getZ(); who.displayClientMessage(Component.translatable("noclip.camp.map", Math.round(Math.hypot(dx, dz) / 10) * 10, Component.translatable("noclip.dir." + way(dx, dz))), false); Actions.sound(l, p, "sign", .5F, 1.2F); return true; }
            case "note" -> { if (l.getBlockState(p).getValue(dev.noclip.content.PropBlock.LIVE)) return false; l.removeBlock(p, false); int k = LOGS + Places.camp(q) * 3 + (int) (Lamps.hash(p.asLong(), 89) * (Places.camp(q) == 2 ? 2 : 3)); ItemStack t = new ItemStack(Noclip.NOTE.get()); t.set(Noclip.CHARGE.get(), k); Transit.give(who, t); Net.send(who, new Net.Note(k)); return true; }
            default -> { return false; }
        }
    }
    private static String way(int dx, int dz) { String ns = dz > 0 ? "south" : "north", ew = dx > 0 ? "east" : "west"; return Math.abs(dx) > 2 * Math.abs(dz) ? ew : Math.abs(dz) > 2 * Math.abs(dx) ? ns : ns + ew; }
}
