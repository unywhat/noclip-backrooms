package dev.noclip.content;

import dev.noclip.*;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** Flashlights and the camcorder. The state is part of the item, so every player sees every light. */
public class LightItem extends Item {
    public final boolean big; public LightItem(Properties p, boolean big) { super(p); this.big = big; }
    public static boolean on(ItemStack s) { return s.getItem() instanceof LightItem && s.getOrDefault(Noclip.ON.get(), false) && s.getOrDefault(Noclip.CHARGE.get(), 0) > 0; }
    public static boolean flashlight(ItemStack s) { return s.is(Noclip.FLASHLIGHT.get()) || s.is(Noclip.LANTERN.get()); }
    public static ItemStack lit(LivingEntity e) { ItemStack a = e.getMainHandItem(), b = e.getOffhandItem(); return flashlight(a) && on(a) ? a : flashlight(b) && on(b) ? b : ItemStack.EMPTY; }
    public int full() { return this == Noclip.LANTERN.get() ? 1800 : this == Noclip.CAMCORDER.get() ? 900 : 1200; }
    public static void toggle(Player p, ItemStack s) {
        boolean on = s.getOrDefault(Noclip.ON.get(), false); int c = s.getOrDefault(Noclip.CHARGE.get(), 0);
        if (!on && c <= 0) { int slot = p.getInventory().findSlotMatchingItem(new ItemStack(Noclip.BATTERY.get())); if (slot < 0) { p.displayClientMessage(Component.translatable("noclip.empty"), true); p.level().playSound(null, p.blockPosition(), Noclip.SOUND.get("click").get(), SoundSource.PLAYERS, .5F, .8F); return; } p.getInventory().getItem(slot).shrink(1); s.set(Noclip.CHARGE.get(), ((LightItem) s.getItem()).full()); p.displayClientMessage(Component.translatable("noclip.reloaded"), true); }
        s.set(Noclip.ON.get(), !on); p.level().playSound(null, p.blockPosition(), Noclip.SOUND.get("click").get(), SoundSource.PLAYERS, .6F, on ? .9F : 1.1F);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { ItemStack s = p.getItemInHand(h); if (!l.isClientSide) toggle(p, s); return InteractionResultHolder.consume(s); }
    @Override public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean sel) { if (l.isClientSide || l.getGameTime() % 20 != 0 || !(e instanceof ServerPlayer p) || !on(s) || p.isCreative()) return; int c = s.getOrDefault(Noclip.CHARGE.get(), 0) - 1; s.set(Noclip.CHARGE.get(), Math.max(0, c)); if (c <= 0) { s.set(Noclip.ON.get(), false); l.playSound(null, p.blockPosition(), Noclip.SOUND.get("click").get(), SoundSource.PLAYERS, .6F, .7F); } }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || !a.is(b.getItem()); }
    @Override public boolean isBarVisible(ItemStack s) { return s.getOrDefault(Noclip.CHARGE.get(), 0) < full(); }
    @Override public int getBarWidth(ItemStack s) { return Math.round(13F * s.getOrDefault(Noclip.CHARGE.get(), 0) / full()); }
    @Override public int getBarColor(ItemStack s) { return s.getOrDefault(Noclip.CHARGE.get(), 0) < full() / 5 ? 0xD03020 : 0xE8D060; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { t.add(Component.translatable(getDescriptionId() + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY)); }
}
