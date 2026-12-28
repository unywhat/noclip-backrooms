package dev.noclip;

import java.util.*;
import dev.noclip.content.PropBlock;
import dev.noclip.entity.Creature;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Things that are thrown make a noise where they land, and whatever hunts by ear goes to look, unless it is after somebody already. */
public final class Decoys {
    private static final class Toss { ItemEntity item; int age; boolean heard; }
    private static final List<Toss> TOSSED = new ArrayList<>(); static void clear() { TOSSED.clear(); }

    /** Throws one of the things in a hand. */
    public static boolean toss(ServerPlayer p, ItemStack s) {
        Wanderer w = Wanderer.of(p); if (s.isEmpty() || w.down > 0 || w.hiding != null || p.isSpectator() || p.getCooldowns().isOnCooldown(s.getItem())) return false; ServerLevel l = p.serverLevel(); ItemStack one = s.copyWithCount(1); p.getCooldowns().addCooldown(s.getItem(), 10); if (!p.isCreative()) s.shrink(1);
        Vec3 d = p.getLookAngle(), e = p.getEyePosition().add(d.scale(.3)); Toss t = new Toss(); t.item = new ItemEntity(l, e.x, e.y - .15, e.z, one); t.item.setPickUpDelay(30); t.item.setThrower(p); t.item.setDeltaMovement(d.scale(1.1).add(0, .08, 0)); l.addFreshEntity(t.item); TOSSED.add(t); p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); l.playSound(null, p.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, .4F, .8F); return true;
    }
    static void tick() {
        for (Toss t : List.copyOf(TOSSED)) {
            ItemEntity i = t.item; if (i.isRemoved() || ++t.age > 200) { TOSSED.remove(t); continue; } boolean down = i.onGround() || i.isInWater(); if (!(i.level() instanceof ServerLevel l)) continue;
            if (!t.heard && t.age > 1 && (down || i.horizontalCollision)) { t.heard = true; BlockState b = l.getBlockState(i.blockPosition().below()); l.playSound(null, i.getX(), i.getY(), i.getZ(), i.isInWater() ? SoundEvents.GENERIC_SPLASH : b.isAir() ? SoundEvents.STONE_HIT : b.getSoundType(l, i.blockPosition().below(), null).getHitSound(), SoundSource.PLAYERS, 1.3F, 1.35F); if (Levels.of(l) != null) Creature.lure(l, i.position()); }
            if (!down || t.age < 4 || i.getDeltaMovement().horizontalDistanceSqr() > .004 && !i.isInWater()) continue; TOSSED.remove(t); if (t.heard && i.position().y > 0 && Levels.of(l) != null && !i.isInWater()) Creature.lure(l, i.position());
            BlockPos p = i.blockPosition(); if (i.getItem().is(Noclip.GLOWSTICK.get()) && l.getBlockState(p).isAir() && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP)) { l.setBlock(p, Noclip.PROP.get("glowstick").get().defaultBlockState().setValue(PropBlock.FACING, Direction.from2DDataValue(l.random.nextInt(4))), 3); ItemStack r = i.getItem().copy(); r.shrink(1); if (r.isEmpty()) i.discard(); else i.setItem(r); }
        }
    }
}
