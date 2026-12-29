package dev.noclip;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;

/** Pages that belong together, and three ways for it to end. */
public final class Story {
    public static final int PAGES = 10, FIRST = 18, ALL = (1 << PAGES) - 1;
    /** Everybody close by reads along. The pages come in their order. */
    static void page(ServerLevel l, ServerPlayer who) {
        List<ServerPlayer> all = new ArrayList<>(); for (ServerPlayer q : l.players()) if (!q.isSpectator() && q.distanceTo(who) < 24) all.add(q); if (!all.contains(who)) all.add(who); int have = 0; for (ServerPlayer q : all) have |= Wanderer.of(q).pages; int n = Integer.numberOfTrailingZeros(~have); if (n >= PAGES) { Transit.give(who, new ItemStack(Noclip.BATTERY.get(), 2)); Actions.say(who, "found", new ItemStack(Noclip.BATTERY.get()).getHoverName()); return; } have |= 1 << n;
        for (ServerPlayer q : all) { Wanderer.of(q).pages |= have; Actions.say(q, "page", n + 1, PAGES); } ItemStack t = new ItemStack(Noclip.NOTE.get()); t.set(Noclip.CHARGE.get(), FIRST + n); Transit.give(who, t); Net.send(who, new Net.Note(FIRST + n)); l.playSound(null, who.blockPosition(), Noclip.SOUND.get("search").get(), net.minecraft.sounds.SoundSource.PLAYERS, .5F, 1.2F);
    }
    static boolean complete(ServerLevel l, ServerPlayer p) { if ((Wanderer.of(p).pages & ALL) == ALL) return true; for (ServerPlayer q : l.players()) if (q.distanceTo(p) < 30 && (Wanderer.of(q).pages & ALL) == ALL) return true; return false; }
    /** The last hall, for somebody who knows all of it. */
    static void calm(ServerLevel l, ServerPlayer p) { UUID u = p.getUUID(); Director.later(l, 50, () -> { ServerPlayer q = l.getServer().getPlayerList().getPlayer(u); if (q == null || q.level() != l) return; Net.fx(q, Net.CALM, 1, 1); Wanderer.of(q).walk = true; if (companion(l, q) == null) Stalk.visit(l, q, Stalk.Act.HOME); Director.later(l, 70, () -> Actions.say(q, "calm")); }); }
    /** It doesn't get lost on the way. */
    static void tick(ServerLevel l, Levels lv, ServerPlayer p, Wanderer w) { if (!w.walk) return; if (!lv.id.equals("level_run")) { w.walk = false; return; } if (p.tickCount % 60 == 0 && l.getEntitiesOfClass(dev.noclip.entity.Creature.class, p.getBoundingBox().inflate(70), c -> c.act == Stalk.Act.HOME).isEmpty()) Stalk.visit(l, p, Stalk.Act.HOME); }
    static dev.noclip.entity.Creature companion(ServerLevel l, ServerPlayer p) { for (var c : l.getEntitiesOfClass(dev.noclip.entity.Creature.class, p.getBoundingBox().inflate(14), c -> c.act == Stalk.Act.HOME && c.kind == dev.noclip.entity.Creature.Kind.PATIENT)) return c; return null; }
    static void out(ServerPlayer p) { Wanderer w = Wanderer.of(p); boolean with = Levels.of(p.level()) != null && (companion(p.serverLevel(), p) != null || w.together); w.together = false; if (with) { w.free = true; w.pages = 0; w.bold = 0; for (ServerPlayer q : p.serverLevel().players()) if (q.distanceTo(p) < 20) Wanderer.of(q).together = true; } Scenes.start(p, with ? "together" : "home"); }
    /** After the scene. */
    static void leave(ServerPlayer p, String how) { Wanderer w = Wanderer.of(p); w.seen = 0; w.chases = 0; w.beat = 0; w.visit = 20 * 60 * 5; w.bold = Math.min(w.bold, .15F); Transit.home(p, how); }
    static void stay(ServerPlayer p) { Wanderer w = Wanderer.of(p); w.bold = .45F; w.chases = 0; w.seen = 0; w.free = false; w.pages = 0; w.sanity = 40; String u = "stay"; Director.later(p.serverLevel(), 45, () -> Net.send(p, new Net.Title(u))); }
}
