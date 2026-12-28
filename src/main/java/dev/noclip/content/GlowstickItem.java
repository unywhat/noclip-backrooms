package dev.noclip.content;

import dev.noclip.Decoys;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Thrown with a right click. Sneak to put it down instead. */
public class GlowstickItem extends BlockItem {
    public GlowstickItem(Block b, Properties p) { super(b, p); }
    @Override public InteractionResult useOn(UseOnContext c) { return c.getPlayer() == null || c.getPlayer().isShiftKeyDown() ? super.useOn(c) : InteractionResult.PASS; }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { ItemStack s = p.getItemInHand(h); if (p.isShiftKeyDown()) return InteractionResultHolder.pass(s); if (p instanceof ServerPlayer q) Decoys.toss(q, s); return InteractionResultHolder.sidedSuccess(s, l.isClientSide); }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { t.add(Component.translatable("item.noclip.glowstick.tip").withStyle(net.minecraft.ChatFormatting.GRAY)); }
}
