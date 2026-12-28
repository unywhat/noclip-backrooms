package dev.noclip.content;

import dev.noclip.*;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public class DrinkItem extends Item {
    private final int calm, heal; public DrinkItem(Properties p, int calm, int heal) { super(p); this.calm = calm; this.heal = heal; }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 36; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return heal > 10 ? UseAnim.BOW : UseAnim.DRINK; }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { return ItemUtils.startUsingInstantly(l, p, h); }
    @Override public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) { if (!l.isClientSide && e instanceof Player p) { p.heal(heal); Wanderer w = Wanderer.of(p); w.sanity = Math.min(100, w.sanity + calm); if (!p.isCreative()) s.shrink(1); } return s; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { t.add(Component.translatable(getDescriptionId() + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY)); }
}
