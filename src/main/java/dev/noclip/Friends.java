package dev.noclip;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

/** Things that only happen to people who are not alone. */
public final class Friends {
    static final int TIME = 20 * 45, HELP = 60; static void clear() {}
    private static List<ServerPlayer> others(ServerPlayer p, double r) { List<ServerPlayer> o = new ArrayList<>(); for (ServerPlayer q : p.serverLevel().players()) if (q != p && q.isAlive() && !q.isSpectator() && Wanderer.of(q).down <= 0 && q.distanceTo(p) < r) o.add(q); return o; }

    /** True: not dead yet, somebody can still help. */
    static boolean fall(ServerPlayer p, DamageSource s) {
        Wanderer w = Wanderer.of(p); Levels l = Levels.of(p.level()); if (l == null || w.lost || w.down > 0 || l.id.equals("level_run") || Finale.dining(p) || !Settings.REVIVE.get() || s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || others(p, 70).isEmpty() && !kit(p)) return false;
        p.setHealth(1); w.down = TIME; w.help = 0; w.hiding = null; w.chased = 0; p.setForcedPose(Pose.SWIMMING); p.setDeltaMovement(Vec3.ZERO); tell(p); for (ServerPlayer q : others(p, 200)) q.displayClientMessage(net.minecraft.network.chat.Component.translatable("noclip.down", p.getDisplayName()), true); return true;
    }
    /** With a first aid kit somebody can get up alone. */ static boolean kit(ServerPlayer p) { return p.getInventory().countItem(Noclip.MEDKIT.get()) > 0; }
    static void alone(ServerPlayer p) { Wanderer w = Wanderer.of(p); if (w.down > 0 && kit(p)) w.self = 8; }
    private static void tell(ServerPlayer p) { Wanderer w = Wanderer.of(p); for (ServerPlayer q : p.serverLevel().players()) Net.send(q, new Net.Down(p.getId(), w.down, w.help / (float) HELP)); }
    private static void up(ServerPlayer p) { Wanderer w = Wanderer.of(p); w.down = 0; w.help = 0; p.setForcedPose(null); tell(p); }
    static void help(ServerPlayer p, ServerPlayer q) { Wanderer w = Wanderer.of(q); if (w.down > 0 && Wanderer.of(p).down <= 0 && p.distanceTo(q) < 4) w.helped = 8; }
    /** Nobody can log out of it. */
    static void left(ServerPlayer p) { Wanderer w = Wanderer.of(p); if (w.down > 0) { up(p); w.lost = true; p.kill(); w.lost = false; } }

    static void tick(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Wanderer w = Wanderer.of(p); if (w.down <= 0) continue; if (Levels.of(p.level()) == null || !p.isAlive() || p.isCreative()) { up(p); continue; } p.setDeltaMovement(0, Math.min(0, p.getDeltaMovement().y), 0); w.near = 99;
            if (w.self > 0 && !kit(p)) w.self = 0; if (w.helped > 0 || w.self > 0) { boolean own = w.helped <= 0; if (w.helped > 0) w.helped--; if (w.self > 0) w.self--; if (++w.help >= HELP) { up(p); w.self = w.helped = 0; if (own) for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Noclip.MEDKIT.get())) { p.getInventory().getItem(i).shrink(1); break; } p.setHealth(own ? 14 : 9); w.grace = 60; w.sanity = Math.max(30, w.sanity - 15); p.playNotifySound(Noclip.SOUND.get("breath").get(), SoundSource.PLAYERS, 1, 1); continue; } } else { w.help = Math.max(0, w.help - 1); w.down--; }
            if (w.down % 5 == 0) tell(p); if (w.down <= 0 || others(p, 200).isEmpty() && !kit(p)) { up(p); w.lost = true; p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE); if (p.isAlive()) p.kill(); w.lost = false; }
        }
    }
    /** Now and then somebody is suddenly somewhere else. Not far, but alone. */
    static void tick(ServerLevel l, Levels lv, ServerPlayer p, Wanderer w) {
        if (Settings.SPLIT.get() <= 0 || w.down > 0 || w.chased > 0 || w.safe || w.hiding != null || Transit.travelling(p) || lv.outdoor || lv.water > 40 || lv.id.equals("level_run") || Director.quiet) return; List<ServerPlayer> o = others(p, 14); if (o.isEmpty() || --w.apart > 0) return; split(l, lv, p, o);
    }
    static boolean split(ServerLevel l, Levels lv, ServerPlayer p, List<ServerPlayer> o) {
        for (ServerPlayer q : o) Wanderer.of(q).apart = Math.max(Wanderer.of(q).apart, pause(l)); Wanderer.of(p).apart = pause(l); double a = l.random.nextDouble() * 6.28; BlockPos b = Transit.spot(l, lv, p.getBlockX() + (int) (Math.cos(a) * 46), p.getBlockZ() + (int) (Math.sin(a) * 46)); if (b.distSqr(p.blockPosition()) > 90 * 90) return false; UUID u = p.getUUID(); Vec3 at = p.position(); Stalk.lamps(l, at, 13, 90); for (ServerPlayer q : l.players()) if (q.position().distanceTo(at) < 20) { Net.fx(q, Net.GLITCH, 34, .8F); q.playNotifySound(Noclip.SOUND.get("glitch").get(), SoundSource.AMBIENT, 1, .8F); }
        Director.later(l, 26, () -> { ServerPlayer q = l.getServer().getPlayerList().getPlayer(u); if (q == null || q.level() != l || !q.isAlive()) return; q.teleportTo(l, b.getX() + .5, b.getY() + .02, b.getZ() + .5, q.getYRot() + 140, 0); Wanderer.of(q).grace = 60; }); return true;
    }
    private static int pause(ServerLevel l) { return (int) (20 * 60 * (8 + l.random.nextFloat() * 7) / Math.max(.05, Settings.SPLIT.get())); }
}
