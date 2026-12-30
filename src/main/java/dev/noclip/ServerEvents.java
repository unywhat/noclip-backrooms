package dev.noclip;

import com.mojang.brigadier.arguments.*;
import dev.noclip.entity.Creature;
import java.util.*;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class ServerEvents {
    static void register(IEventBus b) {
        b.addListener((ServerTickEvent.Post e) -> { Transit.tick(e.getServer()); Decoys.tick(); Director.tick(e.getServer()); }); b.addListener((ServerStoppedEvent e) -> { Transit.clear(); Decoys.clear(); Director.clear(); });
        b.addListener((LivingIncomingDamageEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { if (Transit.travelling(p) || Scenes.in(p) || Wanderer.of(p).down > 0 && !Wanderer.of(p).lost) { e.setCanceled(true); return; } if (e.getSource().is(DamageTypes.IN_WALL) && Levels.of(p.level()) == null && !p.isCreative()) { e.setCanceled(true); if (p.tickCount % 10 == 0 || true) { Wanderer w = Wanderer.of(p); if (++w.stuck > 3) { w.stuck = 0; Slip.through(p, net.minecraft.core.Direction.DOWN); } } } if (e.getSource().is(DamageTypes.FALL) && Levels.of(p.level()) != null && Wanderer.of(p).grace > 0) e.setCanceled(true); } });
        b.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer d && Friends.fall(d, e.getSource())) { e.setCanceled(true); return; } if (e.getEntity() instanceof ServerPlayer p) { Levels l = Levels.of(p.level()); Wanderer w = Wanderer.of(p); w.hiding = null; w.died = l != null && Settings.KEEP.get() ? l.id : null; w.kept = w.died == null ? null : p.getInventory().save(new net.minecraft.nbt.ListTag()); } });
        b.addListener((LivingDropsEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && Wanderer.of(p).died != null) e.setCanceled(true); }); b.addListener((LivingExperienceDropEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && Wanderer.of(p).died != null) e.setCanceled(true); });
        b.addListener((PlayerEvent.Clone e) -> { if (e.isWasDeath() && Wanderer.of(e.getOriginal()).died != null && !e.getEntity().level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) { if (Wanderer.of(e.getOriginal()).kept != null) e.getEntity().getInventory().load(Wanderer.of(e.getOriginal()).kept); e.getEntity().experienceLevel = e.getOriginal().experienceLevel; e.getEntity().experienceProgress = e.getOriginal().experienceProgress; e.getEntity().totalExperience = e.getOriginal().totalExperience; } });
        b.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { Wanderer w = Wanderer.of(p); Levels l = w.died == null ? null : Levels.get(w.died); w.died = null; w.kept = null; if (l != null) Director.later(p.serverLevel(), 1, () -> Transit.wake(p, l)); } });
        b.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { Scenes.joined(p); Wanderer w = Wanderer.of(p); w.calm = 900; Levels l = Levels.of(p.level()); if (l != null && l.id.equals("level_run")) RedHall.enter(p.serverLevel(), p); } });
        b.addListener((FinalizeSpawnEvent e) -> { if (Levels.of(e.getLevel().getLevel()) != null && !(e.getEntity() instanceof Creature) && e.getSpawnType() != net.minecraft.world.entity.MobSpawnType.COMMAND && e.getSpawnType() != net.minecraft.world.entity.MobSpawnType.SPAWN_EGG) { e.setSpawnCancelled(true); e.setCanceled(true); } });
        b.addListener((PlayerInteractEvent.EntityInteract e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getTarget() instanceof ServerPlayer q) Friends.help(p, q); }); b.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Friends.left(p); });
        /* doors and lockers are taller than their block: a click on the wall behind the upper half counts too */
        b.addListener((PlayerInteractEvent.RightClickBlock e) -> { if (e.isCanceled() || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || e.getFace() == null || !e.getFace().getAxis().isHorizontal() || e.getEntity().isSecondaryUseActive() || Wanderer.of(e.getEntity()).down > 0) return; var l = e.getLevel(); if (l.getBlockState(e.getPos()).getBlock() instanceof dev.noclip.content.PropBlock) return; var at = e.getPos().relative(e.getFace()); if (!l.getBlockState(at).isAir()) return; at = at.below(); var s = l.getBlockState(at); if (!(s.getBlock() instanceof dev.noclip.content.PropBlock d) || !d.prop.use && !d.prop.loot || s.getShape(l, at).isEmpty() || s.getShape(l, at).max(net.minecraft.core.Direction.Axis.Y) < e.getHitVec().getLocation().y - at.getY()) return; if (l instanceof net.minecraft.server.level.ServerLevel sl && e.getEntity() instanceof ServerPlayer p) Actions.use(sl, at, s, d, p); e.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide)); e.setCanceled(true); });
        b.addListener((PlayerInteractEvent.RightClickItem e) -> { if (e.getEntity() instanceof ServerPlayer p && Wanderer.of(p).down > 0) e.setCanceled(true); }); b.addListener((PlayerInteractEvent.RightClickBlock e) -> { if (e.getEntity() instanceof ServerPlayer p && Wanderer.of(p).down > 0) e.setCanceled(true); });
        b.addListener(ServerEvents::commands);
    }
    private static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("backrooms").requires(s -> s.hasPermission(2));
        var lv = Commands.literal("level"); for (Levels l : Levels.ALL) lv.then(Commands.literal(l.id.replace("level_", "")).executes(c -> { Transit.start(c.getSource().getPlayerOrException(), l.id, c.getSource().getLevel().random.nextLong(), Net.FADE, 10); return 1; })); root.then(lv);
        root.then(Commands.literal("enter").executes(c -> { Slip.through(c.getSource().getPlayerOrException(), net.minecraft.core.Direction.DOWN); return 1; }).then(Commands.argument("who", EntityArgument.players()).executes(c -> { long s = c.getSource().getLevel().random.nextLong(); var q = EntityArgument.getPlayers(c, "who"); q.forEach(p -> Slip.one(p, s, net.minecraft.core.Direction.DOWN)); return q.size(); })));
        root.then(Commands.literal("sign").executes(c -> { Slip.sign(c.getSource().getPlayerOrException()); return 1; }));
        root.then(Commands.literal("home").executes(c -> { Transit.home(c.getSource().getPlayerOrException(), false); return 1; }));
        root.then(Commands.literal("exit").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); BlockPos x = Actions.exit(p.serverLevel(), p.blockPosition()); if (x == null) return 0; c.getSource().sendSuccess(() -> Component.literal("Closest way out: " + x.getX() + " " + x.getZ()), false); return 1; }));
        root.then(Commands.literal("blackout").executes(c -> { Director.blackout(c.getSource().getLevel(), 600); return 1; })); root.then(Commands.literal("quiet").then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> { Director.quiet = BoolArgumentType.getBool(c, "on"); return 1; })));
        var st = Commands.literal("stalk"); for (Stalk.Act a : Stalk.Act.values()) st.then(Commands.literal(a.name().toLowerCase()).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); return Stalk.visit(p.serverLevel(), p, a) ? 1 : 0; })); st.then(Commands.literal("bold").then(Commands.argument("v", FloatArgumentType.floatArg(0, 1)).executes(c -> { Wanderer w = Wanderer.of(c.getSource().getPlayerOrException()); w.bold = FloatArgumentType.getFloat(c, "v"); w.visit = Math.min(w.visit, 60); return 1; }))); root.then(st);
        root.then(Commands.literal("place").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); BlockPos x = Rooms.nearest(p.serverLevel(), p.blockPosition(), null); if (x == null) return 0; c.getSource().sendSuccess(() -> Component.literal("Closest place: " + x.getX() + " " + x.getZ()), false); return 1; }));
        root.then(Commands.literal("landmark").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); BlockPos x = p.serverLevel().getChunkSource().getGenerator() instanceof dev.noclip.gen.BackroomsGenerator g ? g.mark(p.serverLevel().getChunkSource().randomState(), p.blockPosition()) : null; if (x == null) { c.getSource().sendFailure(Component.literal("This level has no landmark.")); return 0; } int d = (int) Math.hypot(x.getX() - p.getX(), x.getZ() - p.getZ()); c.getSource().sendSuccess(() -> Component.literal("Closest landmark: " + x.getX() + " " + x.getZ() + " (" + d + " blocks away)"), false); return 1; }));
        var en = Commands.literal("ending"); for (String s : Scenes.NAMES) en.then(Commands.literal(s).executes(c -> { Finale.nearly(c.getSource().getPlayerOrException(), s); return 1; })); root.then(en);
        var sp = Commands.literal("summon"); for (Creature.Kind k : Creature.Kind.values()) sp.then(Commands.literal(k.id).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); boolean ok = Director.spawn(p.serverLevel(), p, k) != null; if (ok) c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("Something is here."), false); else c.getSource().sendFailure(net.minecraft.network.chat.Component.literal("No room for it here.")); return ok ? 1 : 0; })); root.then(sp); root.then(Commands.literal("number").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); Wanderer.of(p).digits = Finale.FULL; c.getSource().sendSuccess(() -> Component.literal("The number is " + Finale.number(p.server)), false); return 1; })); root.then(Commands.literal("dinner").executes(c -> { Finale.invite(c.getSource().getPlayerOrException()); return 1; })); e.getDispatcher().register(root);
    }
}
