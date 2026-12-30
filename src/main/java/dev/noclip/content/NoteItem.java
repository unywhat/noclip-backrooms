package dev.noclip.content;

import dev.noclip.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public class NoteItem extends Item {
    public static final int COUNT = 18; /* from here on: the pages of the story */ /** 28 to 34: one for each creature that lives in one level only, 35 the dinner, 36 the number, 37 to 44 the levels beside the road and what can go wrong, 45 and 46 the hub and its keys, 47 to 54 only in the camps, see Camps */
    private static final java.util.Map<String, Integer> LOCAL = java.util.Map.ofEntries(java.util.Map.entry("level_1", 28), java.util.Map.entry("level_2", 29), java.util.Map.entry("level_3", 30), java.util.Map.entry("level_4", 31), java.util.Map.entry("level_5", 32), java.util.Map.entry("level_8", 33), java.util.Map.entry("level_9", 34), java.util.Map.entry("level_14", 37), java.util.Map.entry("level_188", 38), java.util.Map.entry("level_25", 39), java.util.Map.entry("level_19", 40), java.util.Map.entry("level_22", 41), java.util.Map.entry("level_21", 42), java.util.Map.entry("level_fun", 43), java.util.Map.entry("level_hub", 45));
    /** More often than not it is about the place where it was written. */
    public static int hint(net.minecraft.util.RandomSource r, Levels l) { Integer n = l == null ? null : LOCAL.get(l.id); if (n != null && r.nextFloat() < .4F) return n; int k = r.nextInt(COUNT - 1 + 19); return k < COUNT - 1 ? k + 1 : 28 + k - (COUNT - 1); }
    public NoteItem(Properties p) { super(p); }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { ItemStack s = p.getItemInHand(h); if (p instanceof ServerPlayer sp) Net.send(sp, new Net.Note(s.getOrDefault(Noclip.CHARGE.get(), 0))); return InteractionResultHolder.consume(s); }
}
