package dev.noclip.content;

import dev.noclip.*;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;

/** Opens a way to the level it was made for. In the hub it can be used again and again, everywhere else it breaks. The idea is from the "Level Keys" of the Backrooms Wiki. */
public class KeyItem extends Item {
    public KeyItem(Properties p) { super(p); }
    private static final Set<String> NONE = Set.of("level_run", "level_fun", "level_hub");
    private static Levels level(ItemStack s) { int i = s.getOrDefault(Noclip.CHARGE.get(), 0); return i < 0 || i >= Levels.ALL.size() || NONE.contains(Levels.ALL.get(i).id) ? Levels.ALL.get(0) : Levels.ALL.get(i); }
    public static ItemStack of(Levels l) { ItemStack s = new ItemStack(Noclip.LEVEL_KEY.get()); s.set(Noclip.CHARGE.get(), l.index); return s; }
    /** More often than not it belongs to the place where it was lost. */
    public static ItemStack found(RandomSource r, Levels here) { if (here != null && !NONE.contains(here.id) && r.nextFloat() < .55F) return of(here); List<Levels> a = Levels.ALL.stream().filter(l -> !NONE.contains(l.id)).toList(); return of(a.get(r.nextInt(a.size()))); }
    @Override public Component getName(ItemStack s) { return Component.translatable("item.noclip.level_key.of", level(s).number.replace("LEVEL ", "")); }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { l.add(Component.translatable("item.noclip.level_key.tip").withStyle(ChatFormatting.GRAY)); }

    /** Somebody tries a door that is locked. True: it was opened, or at least something was said. */
    public static boolean turn(ServerLevel l, BlockPos p, Levels lv, ServerPlayer who) {
        boolean hub = lv != null && lv.id.equals("level_hub"); ItemStack s = who.getMainHandItem().is(Noclip.LEVEL_KEY.get()) ? who.getMainHandItem() : who.getOffhandItem();
        if (!s.is(Noclip.LEVEL_KEY.get())) { if (!hub) return false; Actions.tell(who, who.getInventory().contains(x -> x.is(Noclip.LEVEL_KEY.get())) ? "sealed.key" : "sealed"); l.playSound(null, p, Noclip.SOUND.get("door_locked").get(), net.minecraft.sounds.SoundSource.BLOCKS, .7F, .7F); return true; }
        if (lv == null || lv.id.equals("level_run")) return false; Levels to = level(s); if (to == lv) { Actions.tell(who, "key.here"); return true; } return Actions.unlock(l, p, to, who, hub ? null : s);
    }
}
