package dev.noclip.entity;

import dev.noclip.*;
import dev.noclip.content.LightItem;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Everything that lives in here. One class, because they share their senses; every kind has its own rules. */
public class Creature extends PathfinderMob {
    public enum Kind {
        HOWLER("listener", .8F, 2.7F), SMILER("grin", .7F, 2.1F), HOUND("stray", .95F, 1.2F), SKIN_STEALER("borrower", .6F, 1.8F), FACELING("blank", .6F, 1.8F), CLUMP("knot", 1.2F, 1.2F), WRETCH("thin", .7F, 1.5F), PARTYGOER("guest", .7F, 2.1F), LEVIATHAN("undertow", 3.2F, 2.4F), PATIENT("patient", .6F, 2.35F),
        /* these live in one level only, and every one of them has a rule that nothing else has */ PLASTER("plaster", .9F, 2.0F), SNARE("snare", .6F, .6F), MOTH("moth", .5F, .4F), PANE("pane", 1.1F, 2.1F), HOST("host", .7F, 2.25F), BORER("borer", 1.0F, 2.6F), WATCH("watch", .6F, 3.8F);
        public final String id; public final float width, height; Kind(String id, float w, float h) { this.id = id; width = w; height = h; }
        /** Part of a wall, or of the ground: it never walks. */ public boolean fixed() { return this == PLASTER || this == SNARE || this == PANE || this == BORER || this == WATCH; }
    }
    public enum Mood { CALM, ALERT, CHASE, SPECIAL, FLEE }
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(Creature.class, EntityDataSerializers.INT); private static final EntityDataAccessor<Optional<UUID>> FACE = SynchedEntityData.defineId(Creature.class, EntityDataSerializers.OPTIONAL_UUID); private static final EntityDataAccessor<Boolean> WATCHED = SynchedEntityData.defineId(Creature.class, EntityDataSerializers.BOOLEAN);
    public final Kind kind; public int moodTicks, life = 20 * 150, attackAnim; public UUID prey; private int since, lost, cool, voice, lit, path, talk = 100, stuckFor; private Vec3 goal, last = Vec3.ZERO; public boolean runner; /** 1 stands and watches, 2 comes along behind */ public int witness; /** 4: an actor. Where it looks */ public Vec3 gaze; /** how close it comes while somebody is on the phone */ public float ring = 14; public float lane; private int sawAt; private Vec3 trail, head = Vec3.ZERO; private List<Vec3> spots; private Map<Vec3, BlockPos> boxes; private int searching, pause, onWay; private boolean knows; public Stalk.Act act = Stalk.Act.GLIMPSE; public Vec3 hide, show; public float bold; public int wait; private int seenFor; private boolean wasSeen, still;
    // client only
    public float walkO, walk, moodBlend, moodBlendO, headYaw, headPitch; public final float[] mem = new float[16];

    public Creature(EntityType<? extends PathfinderMob> t, Level l, Kind k) { super(t, l); kind = k; setPersistenceRequired(); noCulling = k == Kind.LEVIATHAN; if (k == Kind.LEVIATHAN) { noPhysics = true; setNoGravity(true); } if (k == Kind.CLUMP || k == Kind.MOTH || k.fixed() && k != Kind.WATCH) setNoGravity(true); if (k == Kind.PLASTER || k == Kind.SNARE || k == Kind.PANE || k == Kind.BORER) { noPhysics = true; noCulling = true; } setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0); }
    public static AttributeSupplier.Builder attributes(EntityType<?> t) { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.FOLLOW_RANGE, 56).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 1); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(MOOD, 0); b.define(FACE, Optional.empty()); b.define(WATCHED, false); }
    public Mood mood() { return Mood.values()[entityData.get(MOOD)]; } public UUID face() { return entityData.get(FACE).orElse(null); } public void face(UUID u) { entityData.set(FACE, Optional.ofNullable(u)); } public boolean watched() { return entityData.get(WATCHED); }
    public void mood(Mood m) { if (mood() != m) { entityData.set(MOOD, m.ordinal()); moodTicks = 0; } }

    // ------------------------------------------------------------------ senses
    static Vec3 look(LivingEntity e) { return e.getViewVector(1); }
    boolean free(ServerPlayer p) { return p.isAlive() && !p.isCreative() && !p.isSpectator() && Wanderer.of(p).hiding == null && Wanderer.of(p).grace <= 0 && Wanderer.of(p).down <= 0 && !Rooms.safe(p); }
    /** Only one person can see it. */ public UUID only; @Override public boolean broadcastToPlayer(ServerPlayer p) { return only == null || only.equals(p.getUUID()); }
    List<ServerPlayer> people(double r) { List<ServerPlayer> o = new ArrayList<>(); for (Player p : level().players()) if (p instanceof ServerPlayer s && s.distanceToSqr(this) < r * r && free(s)) o.add(s); /* the loudest first, then the closest */ o.sort(Comparator.comparingDouble(p -> distanceTo(p) - Wanderer.of(p).noise * ears(p))); return o; }
    boolean sees(LivingEntity p) { return clear(getEyePosition(), p.getEyePosition()) || clear(getEyePosition(), p.position().add(0, .4, 0)); }
    boolean clear(Vec3 a, Vec3 b) { return level().clip(new ClipContext(a, b, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS || a.distanceTo(b) < 1; }
    boolean looking(ServerPlayer p, double cos) { Vec3 d = position().add(0, kind.height * .6, 0).subtract(p.getEyePosition()); return look(p).dot(d.normalize()) > cos && clear(p.getEyePosition(), position().add(0, kind.height * .75, 0)); }
    boolean beam(ServerPlayer p) { return !LightItem.lit(p).isEmpty() && distanceTo(p) < 22 && looking(p, .93); }
    void snd(String s, float v, float pitch) { level().playSound(null, getX(), getEyeY(), getZ(), Noclip.SOUND.get(s).get(), SoundSource.HOSTILE, v, pitch); }
    void idle(String s, int every, float v) { if (--voice <= 0) { voice = every + random.nextInt(every); snd(s, v, .9F + random.nextFloat() * .2F); } }
    /** metres per second */
    void go(Vec3 to, double ms) { double sp = Math.sqrt(ms / 44); getNavigation().setSpeedModifier(sp); if (--path <= 0 || getNavigation().isDone()) { path = 6 + random.nextInt(4); boolean ok = getNavigation().moveTo(to.x, to.y, to.z, 1, sp); if (!ok || getNavigation().isDone()) { Vec3 d = to.subtract(position()); if (d.horizontalDistanceSqr() > .3) getMoveControl().setWantedPosition(to.x, to.y, to.z, sp); } } }
    /** Arm's length is near enough. */
    boolean close(ServerPlayer p) { return position().subtract(p.position()).horizontalDistance() < kind.width * .5 + .75 && Math.abs(getY() - p.getY()) < 1.5; }
    void halt() { getNavigation().stop(); getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0); setZza(0); setSpeed(0); setDeltaMovement(getDeltaMovement().multiply(.4, 1, .4)); }
    void face(Vec3 at, float turn) { Vec3 d = at.subtract(getEyePosition()); setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(d.z, d.x) * 57.2958) - 90, turn)); setYHeadRot(getYRot()); yBodyRot = getYRot(); getLookControl().setLookAt(at.x, at.y, at.z, 60, 60); }
    void roam(double ms, double r) { if (goal == null || position().distanceToSqr(goal) < 3 || ++stuckFor > 200) { stuckFor = 0; goal = null; ServerPlayer p = near(); Vec3 c = p != null && random.nextFloat() < .55F ? p.position() : position(); for (int i = 0; i < 8 && goal == null; i++) { BlockPos b = BlockPos.containing(c.x + (random.nextDouble() - .5) * r * 2, getY(), c.z + (random.nextDouble() - .5) * r * 2); BlockPos f = Director.ground((ServerLevel) level(), b, 4); if (f != null) goal = Vec3.atBottomCenterOf(f); } if (goal == null) return; } go(goal, ms); }
    ServerPlayer near() { return level().players().stream().filter(q -> q instanceof ServerPlayer s && !s.isSpectator()).map(q -> (ServerPlayer) q).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null); }
    ServerPlayer prey() { return prey == null ? null : level().getPlayerByUUID(prey) instanceof ServerPlayer s && free(s) && s.level() == level() ? s : null; }

    boolean strike(ServerPlayer p, double reach, float dmg, String sound) {
        if (cool > 0 || distanceTo(p) > reach + kind.width * .5 || kind != Kind.LEVIATHAN && !sees(p)) return false; cool = 24; level().broadcastEntityEvent(this, (byte) 60); snd(sound, 1.4F, .95F + random.nextFloat() * .1F); boolean ok = p.hurt(new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, Noclip.id("taken"))), this), dmg * Settings.DAMAGE.get().floatValue());
        Wanderer w = Wanderer.of(p); w.sanity = Math.max(0, w.sanity - 12); Net.send(p, new Net.Fx(p.isDeadOrDying() ? Net.SCARE : Net.HIT, p.isDeadOrDying() ? 40 : 14, 1, getId() + "")); if (!p.isDeadOrDying()) { Vec3 k = p.position().subtract(position()).multiply(1, 0, 1).normalize().scale(.45); p.push(k.x, .15, k.z); p.hurtMarked = true; } return ok;
    }

    // ------------------------------------------------------------------ life
    @Override protected void registerGoals() {}
    @Override protected void customServerAiStep() {
        moodTicks++; since++; if (cool > 0) cool--; if (tickCount % 5 == 0) entityData.set(WATCHED, watching(.80)); boolean seen = watched(); ServerPlayer n = near(); if (n == null || distanceTo(n) > 84) { discard(); return; } if (--life <= 0 && !seen && mood() != Mood.CHASE && distanceTo(n) > 14) { discard(); return; } if (life < -20 * 60 && mood() != Mood.CHASE && !seen) { discard(); return; }
        if (position().distanceToSqr(last) < 1e-4 && !getNavigation().isDone()) { if (++stuckFor > 40) { stuckFor = 0; path = 0; goal = null; jumpFromGround(); } } last = position(); for (ServerPlayer p : people(30)) { Wanderer w = Wanderer.of(p); boolean other = mood() != Mood.CALM && prey != null && !prey.equals(p.getUUID()) && prey() != null && distanceTo(p) > 5; if (!other && (kind != Kind.PATIENT || mood() == Mood.CHASE) && (kind.ordinal() <= Kind.PATIENT.ordinal() || mood().ordinal() >= 2)) w.near = Math.min(w.near, distanceTo(p)); if (mood() == Mood.CHASE && p.getUUID().equals(prey)) w.chased = 20; }
        if (kind != Kind.PATIENT && kind != Kind.HOST && !kind.fixed() && (tickCount + getId()) % 90 == 0 && !seen && onGround() && Stalk.door((ServerLevel) level(), blockPosition())) voice = 60;
        if (runner) chaser(); else if (witness > 0) witness(); else if (!lured() && !search()) switch (kind) { case PATIENT -> patient(); case HOWLER -> howler(); case SMILER -> smiler(); case HOUND -> hound(); case SKIN_STEALER -> stealer(); case FACELING -> faceling(); case CLUMP -> clump(); case WRETCH -> wretch(); case PARTYGOER -> party(); case LEVIATHAN -> leviathan(); case PLASTER -> plaster(); case SNARE -> snare(); case MOTH -> moth(); case PANE -> pane(); case HOST -> host(); case BORER -> borer(); case WATCH -> watch(); }
        float st = (float) position().subtract(xo, getY(), zo).horizontalDistance(); mem[0] += st; float len = switch (kind) { case HOWLER -> 1.5F; case HOUND -> 1.1F; case WRETCH, PARTYGOER -> .9F; case PATIENT -> 1.15F; case HOST -> 1.0F; default -> 99; }; if (mem[0] > len) { mem[0] = 0; snd(switch (kind) { case HOWLER -> "howler_step"; case HOUND -> "hound_step"; case WRETCH -> "wretch_step"; case PATIENT -> "patient_step"; case HOST -> "host_step"; default -> "party_step"; }, mood() == Mood.CHASE ? 1.1F : .45F, .9F + random.nextFloat() * .2F); }
    }
    private boolean watching(double cos) { for (Player q : level().players()) if (q instanceof ServerPlayer p && !p.isSpectator() && distanceTo(p) < 48 && looking(p, cos)) return true; return false; }
    private void hunt(ServerPlayer p, double ms, double reach, float dmg, String sound) { boolean s = sees(p); lost = s ? 0 : lost + 1; if (s || distanceTo(p) < 7) goal = s ? ahead(p) : p.position(); if (s && close(p)) { halt(); face(p.getEyePosition(), 40); } else go(goal == null ? p.position() : goal, ms * (runner ? Mth.clamp(.72 + distanceTo(p) * .03, .8, 1.35) : 1)); if (distanceTo(p) < 3 && !close(p)) getMoveControl().setWantedPosition(p.getX(), p.getY(), p.getZ(), Math.sqrt(ms / 44)); face(p.getEyePosition(), 24); strike(p, reach, dmg, sound); }

    /** Runs to where somebody is going to be. When another one is closer already, this one cuts the way off. */
    private Vec3 ahead(ServerPlayer p) {
        Wanderer w = Wanderer.of(p); double v = Math.hypot(w.vx, w.vz), d = distanceTo(p); if (runner || v < .12 || d < 8) return p.position(); boolean other = !level().getEntitiesOfClass(Creature.class, getBoundingBox().inflate(30), c -> c != this && c.mood() == Mood.CHASE && p.getUUID().equals(c.prey) && c.distanceTo(p) < d).isEmpty(); double t = Math.min(other ? 45 : 22, d * (other ? 2.4 : 1.2)); Vec3 a = p.position().add(w.vx * t, 0, w.vz * t); return clear(p.getEyePosition(), a.add(0, 1.5, 0)) && Director.ground((ServerLevel) level(), BlockPos.containing(a), 2) != null ? a : p.position();
    }

    // ------------------------------------------------------------------ the last hall
    /** Never gives up. Faster when far behind, a little slower than a sprint when close. */
    private void chaser() {
        if (getY() < 20) { discard(); return; } ServerPlayer p = null; double best = 1e9; for (ServerPlayer q : people(84)) { double d = distanceTo(q); if (d < best) { best = d; p = q; } } if (p == null) { halt(); return; } prey = p.getUUID(); mood(Mood.CHASE); Wanderer.of(p).chased = 25;
        double sp = Mth.clamp(5.15 + (best - 5) * .14, 4.9, 9); if (close(p)) { halt(); face(p.getEyePosition(), 40); } else if (best > 9) go(RedHall.way(getX() + Math.signum(p.getX() - getX()) * Math.min(9, Math.abs(p.getX() - getX())), getZ(), lane), sp); else go(p.position(), sp); if (best < 9) face(p.getEyePosition(), 24);
        if (strike(p, 1.6, 5, switch (kind) { case HOWLER -> "howler_scream"; case HOUND -> "hound_bark"; default -> "wretch_scream"; })) for (Creature c : level().getEntitiesOfClass(Creature.class, getBoundingBox().inflate(12), c -> c.runner)) c.cool = Math.max(c.cool, 26);
    }
    /** Means no harm any more. */
    private void witness() {
        if (witness == 4) { halt(); life = 600; mood(Mood.CALM); if (gaze != null) face(gaze, 9); return; }
        ServerPlayer p = near(); if (p == null || getY() < 20) { discard(); return; } double d = distanceTo(p); life = 600; mood(Mood.CALM); if (witness == 3) { if (d > ring && !watching(.9)) go(p.position(), 1.3); else halt(); face(p.getEyePosition(), 7); return; } if (witness == 2 && !watched() && d > 6 + Math.abs(getId() % 5) && getX() < p.getX()) go(d > 12 ? RedHall.way(getX() + 8, getZ(), getId() % 5 - 2) : p.position(), d > 17 ? 7.5 : d > 11 ? 5.6 : 4.4); else halt(); face(p.getEyePosition(), 7);
    }

    // ------------------------------------------------------------------ a noise somewhere else
    private Vec3 lure; private int lureFor, sniff;
    /** Something fell to the floor. Everything that hunts by ear goes to look, but nothing that is attacking somebody. */
    public static void lure(ServerLevel l, Vec3 at) {
        for (Creature c : l.getEntitiesOfClass(Creature.class, new AABB(at, at).inflate(50), c -> !c.runner && (c.kind == Kind.HOWLER || c.kind == Kind.HOUND || c.kind == Kind.WRETCH))) { boolean looks = c.spots != null; if (c.mood() == Mood.CHASE || c.mood() == Mood.FLEE || c.kind == Kind.HOWLER && c.mood() == Mood.SPECIAL || c.kind == Kind.WRETCH && c.mood() == Mood.ALERT && !looks) continue; ServerPlayer n = c.near(); if (c.position().distanceTo(at) > (n == null ? 34 : ears(n))) continue;
            c.lure = at; c.lureFor = 20 * 16; c.sniff = 0; c.prey = null; c.spots = null; c.trail = null; c.goal = null; c.path = 0; c.lit = 0; c.mood(Mood.CALM); c.snd(switch (c.kind) { case HOWLER -> "howler_idle"; case HOUND -> "hound_growl"; default -> "wretch_moan"; }, 1.2F, .85F); }
    }
    public boolean isLured() { return lure != null; }
    private boolean lured() {
        if (lure == null) return false; boolean off = mood() == Mood.CHASE || --lureFor <= 0; for (ServerPlayer p : people(24)) { float n = Wanderer.of(p).noise; double d = distanceTo(p); if (d < 2 || n > .3F && d < n * 14) off = true; } if (off) { lure = null; goal = null; path = 0; return false; }
        idle(switch (kind) { case HOWLER -> "howler_idle"; case HOUND -> "hound_growl"; default -> "wretch_moan"; }, 70, .9F); if (sniff == 0 && position().subtract(lure).horizontalDistance() > 1.5) { go(lure, kind == Kind.HOUND ? 4.4 : 3.2); return true; }
        halt(); if (sniff++ == 0) lureFor = Math.min(lureFor, 110); setYRot(getYRot() + (float) Math.sin(sniff * .16) * 7); setYHeadRot(getYRot()); yBodyRot = getYRot(); return true;
    }

    // ------------------------------------------------------------------ looking for somebody who got away
    /** True while it searches. It goes where it saw or heard somebody last, on in the same direction, and to the lockers close by. */
    private boolean search() {
        if (runner || kind != Kind.HOWLER && kind != Kind.HOUND && kind != Kind.SKIN_STEALER && kind != Kind.WRETCH) return false; ServerPlayer q = prey == null ? null : level().getPlayerByUUID(prey) instanceof ServerPlayer s && s.isAlive() && !s.isCreative() && !s.isSpectator() ? s : null;
        if (mood() == Mood.CHASE && q != null) {
            Wanderer w = Wanderer.of(q); boolean in = w.hiding != null; if (trail == null || moodTicks < 2 && !in) { trail = q.position(); sawAt = in ? tickCount - 40 : tickCount; } if (!in && (kind == Kind.HOWLER ? w.noise > .1F || distanceTo(q) < 2.5 : sees(q))) { sawAt = tickCount; trail = q.position(); head = new Vec3(w.vx, 0, w.vz); } int ago = tickCount - sawAt; if (trail != null && (in || ago > 55)) { begin(in && ago < 14 && distanceTo(q) < 22); return true; } return false;
        }
        if (spots == null) return false; if (--searching <= 0 || spots.isEmpty()) { spots = null; trail = null; prey = null; goal = null; since = 0; mood(Mood.CALM); return true; }
        for (ServerPlayer p : people(26)) { float n = Wanderer.of(p).noise, d = distanceTo(p); if (kind == Kind.HOWLER ? n > .12F && d < n * 30 || d < 1.7F : sees(p) && (d < 15 || n > .3F)) { spots = null; prey = p.getUUID(); sawAt = tickCount; trail = p.position(); mood(Mood.CHASE); return true; } }
        Vec3 to = spots.get(0); BlockPos box = boxes.get(to); idle(switch (kind) { case HOWLER -> "howler_idle"; case HOUND -> "hound_growl"; case WRETCH -> "wretch_moan"; default -> "stealer_breath"; }, 60, 1); if (position().subtract(to).horizontalDistance() > 1.2 && ++onWay < 130) { go(to, 3); pause = 0; return true; }
        halt(); pause++; if (box == null) { setYRot(getYRot() + (float) Math.sin(pause * .16) * 7); setYHeadRot(getYRot()); yBodyRot = getYRot(); if (pause > 26) next(); return true; }
        face(Vec3.atCenterOf(box).add(0, .5, 0), 14); if (pause == 12) snd("locker", .5F, .7F); if (pause > 20) for (ServerPlayer p : level().getEntitiesOfClass(ServerPlayer.class, new AABB(box).inflate(1.2))) if (box.equals(Wanderer.of(p).hiding) && (knows || Wanderer.of(p).noise > .15F)) { drag(p); return true; } if (pause > 62) next(); return true;
    }
    private void next() { spots.remove(0); pause = onWay = 0; knows = false; }
    private void drag(ServerPlayer p) { spots = null; Actions.unhide(p); snd("bang", 1.4F, .8F); Net.fx(p, Net.SHAKE, 16, .9F); prey = p.getUUID(); sawAt = tickCount; trail = p.position(); mood(Mood.CHASE); cool = 14; }
    private void begin(boolean saw) {
        ServerLevel l = (ServerLevel) level(); spots = new ArrayList<>(); boxes = new HashMap<>(); knows = saw; searching = 20 * (22 + random.nextInt(14)); pause = onWay = 0; mood(Mood.ALERT); List<BlockPos> b = new ArrayList<>(); BlockPos c = BlockPos.containing(trail); for (BlockPos q : BlockPos.betweenClosed(c.offset(-13, -1, -13), c.offset(13, 1, 13))) if (l.getBlockState(q).getBlock() instanceof dev.noclip.content.PropBlock x && x.prop.name.equals("locker")) b.add(q.immutable()); b.sort(Comparator.comparingDouble(q -> q.distToCenterSqr(trail)));
        List<Vec3> f = new ArrayList<>(); for (BlockPos q : b.subList(0, Math.min(3, b.size()))) { Vec3 v = Vec3.atBottomCenterOf(q.relative(l.getBlockState(q).getValue(dev.noclip.content.PropBlock.FACING))); boxes.put(v, q); f.add(v); } if (saw && !f.isEmpty()) spots.add(f.remove(0)); spots.add(trail); if (head.horizontalDistance() > .08) for (int d = 9; d > 3; d -= 3) { BlockPos g = Director.ground(l, BlockPos.containing(trail.add(head.normalize().scale(d))), 2); if (g != null) { spots.add(Vec3.atBottomCenterOf(g)); break; } } spots.addAll(f); for (int i = 0; i < 12 && spots.size() < 7; i++) { BlockPos g = Director.ground(l, c.offset(random.nextInt(25) - 12, 0, random.nextInt(25) - 12), 3); if (g != null) spots.add(Vec3.atBottomCenterOf(g)); }
    }

    // ------------------------------------------------------------------ the one that follows
    private void gone(ServerPlayer p, boolean close) { if (close && p != null) { Net.fx(p, Net.GLITCH, 9, .55F); snd("patient_gone", 1.1F, 1); Stalk.lamps((ServerLevel) level(), position(), 5, 20 * 9); Wanderer w = Wanderer.of(p); w.sanity = Math.max(0, w.sanity - 7); } discard(); }
    private void patient() {
        if (prey == null || !(level().getPlayerByUUID(prey) instanceof ServerPlayer p) || !p.isAlive()) { discard(); return; } Wanderer w = Wanderer.of(p); boolean on = watching(.60); double d = distanceTo(p); if (on) { seenFor++; wasSeen = true; } if (act != Stalk.Act.CHASE && w.chased > 0) { if (!on) discard(); return; }
        switch (act) {
            case GLIMPSE -> { halt(); face(p.getEyePosition(), 6); if (wasSeen && !on || !on && moodTicks > 20 * 35) gone(p, false); else if (d < 9 || seenFor > 20 * (6 + bold * 10)) gone(p, true); }
            case PEEK -> {
                if (!still) { if (position().subtract(show).horizontalDistance() > .25 && moodTicks < 90) { getMoveControl().setWantedPosition(show.x, show.y, show.z, .19); face(p.getEyePosition(), 12); } else { still = true; moodTicks = 0; } } else if (seenFor < 14 + bold * 45 && moodTicks < 20 * 18 && d > 9) { halt(); face(p.getEyePosition(), 6); } else { getMoveControl().setWantedPosition(hide.x, hide.y, hide.z, .25); if (!on || moodTicks > 20 * 30) gone(p, moodTicks > 20 * 30 && on); } }
            case FOLLOW -> {
                if (on) { halt(); face(p.getEyePosition(), 8); if (d < 7 || seenFor > 20 * 9) gone(p, true); return; } if (seenFor > 6 && bold < .4F || moodTicks > 20 * (35 + bold * 45)) { gone(p, false); return; }
                double keep = 11 - bold * 6; if (w.still > 9 && d < 24 && sees(p) || d < keep) { halt(); face(p.getEyePosition(), 10); if (d < keep + 1 && w.still > 90 && bold > .42F) { act = Stalk.Act.BEHIND; moodTicks = seenFor = 0; } } else go(p.position(), d > 18 ? 4.6 : w.noise > .7F ? 5.4 : 3.5); }
            case BEHIND -> { if (on || moodTicks > 20 * 9 || d > 9) { gone(p, on); return; } if (d > 2.4) go(p.position(), 2); else halt(); face(p.getEyePosition(), 30); if (moodTicks % 70 == 12) snd("patient_breath", 1, 1); }
            case LOCKER -> {
                if (w.hiding == null) { if (on && d < 8) gone(p, true); else if (!on) discard(); return; } BlockState s = level().getBlockState(w.hiding); Vec3 f = s.hasProperty(dev.noclip.content.PropBlock.FACING) ? Vec3.atBottomCenterOf(w.hiding.relative(s.getValue(dev.noclip.content.PropBlock.FACING))) : p.position();
                if (!still) { if (position().subtract(f).horizontalDistance() > .7 && moodTicks < 20 * 22) go(f, 1.7); else { still = true; moodTicks = 0; } } else if (moodTicks < 130) { halt(); face(p.getEyePosition(), 9); if (moodTicks == 30) snd("patient_breath", 1, .95F); if (moodTicks == 128 && bold > .5F && w.hides > 5 && random.nextFloat() < .5F) { Actions.unhide(p); snd("patient_rush", 1.6F, 1); strike(p, 4, 6, "bang"); w.hides = 1; act = Stalk.Act.CHASE; mood(Mood.CHASE); lost = 0; } }
                else { Vec3 a = hide; go(a, 1.5); if (moodTicks > 20 * 14 || position().distanceTo(a) < 2) discard(); } }
            case CROSS -> { if (position().subtract(show).horizontalDistance() < 1.6 || moodTicks > 20 * 25) { if (!on || moodTicks > 20 * 30) gone(p, on); else halt(); return; } if (d < 10) { gone(p, true); return; } go(show, 1.9); if (seenFor > 60 && bold > .4F && seenFor % 90 < 30) { halt(); face(p.getEyePosition(), 7); } }
            case HOME -> {
                if (d > 40) { Vec3 b = p.position().subtract(look(p).multiply(1, 0, 1).normalize().scale(9)); BlockPos g = Director.ground((ServerLevel) level(), BlockPos.containing(b), 2); if (g != null && !on) moveTo(g.getX() + .5, g.getY(), g.getZ() + .5); } if (d > 3.2) go(p.position(), d > 9 ? 4.3 : 2.6); else halt(); face(p.getEyePosition(), 9); life = 600; if (moodTicks % 260 == 90) snd("patient_breath", .5F, 1.1F); }
            case CHASE -> {
                if (wait > 0) { wait--; halt(); face(p.getEyePosition(), 10); if (wait == 0) { snd("patient_rush", 2.4F, 1); mood(Mood.CHASE); w.bold = Math.max(.3F, w.bold - .28F); } return; } if (!free(p)) { if (!on) discard(); else halt(); return; } hunt(p, 5.75, 1.7, 9, "patient_rush"); if (moodTicks % 26 == 5) Stalk.lamps((ServerLevel) level(), position(), 4.5F, 60); if (cool == 23) { gone(p, true); return; } if (lost > 50 || moodTicks > 20 * 24) { if (!on || moodTicks > 20 * 30) gone(p, on); } }
        }
    }

    /** A noise goes further in a big hall. */ private static float ears(ServerPlayer p) { var z = Wanderer.of(p).zone; return z != null && z.h() >= 14 ? 50 : 34; }
    /** Blind. Comes to every noise, and voices are noise. Keep still or sneak and it walks past. */
    private void howler() {
        ServerPlayer p = prey(); double sp = runner ? 6.1 : 6.0;
        switch (mood()) {
            case CALM, FLEE -> { roam(1.5, 26); idle("howler_idle", 110, .8F); if (moodTicks > 30) for (ServerPlayer q : people(40)) { float n = Wanderer.of(q).noise, d = distanceTo(q); if (n > .12F && d < n * ears(q)) { goal = q.position(); prey = q.getUUID(); mood(Mood.ALERT); snd("howler_idle", 1.2F, .8F); break; } if (d < 1.7F) { prey = q.getUUID(); mood(Mood.SPECIAL); } } }
            case ALERT -> { if (goal != null) go(goal, 3.4); for (ServerPlayer q : people(26)) { float n = Wanderer.of(q).noise, d = distanceTo(q); if (n > .12F && d < n * ears(q)) { goal = q.position(); if (moodTicks > 25 && d < 4 + n * 13) { prey = q.getUUID(); mood(Mood.SPECIAL); return; } } } if (goal == null || position().distanceToSqr(goal) < 3 && moodTicks > 60 || moodTicks > 240) { mood(Mood.CALM); goal = null; } }
            case SPECIAL -> { halt(); if (p != null) face(p.getEyePosition(), 30); if (moodTicks == 3) { snd("howler_scream", 2.6F, 1); if (p != null) Net.fx(p, Net.SHAKE, 26, .8F); } if (moodTicks > 26) mood(Mood.CHASE); }
            case CHASE -> { if (p == null) { mood(Mood.CALM); return; } float n = Wanderer.of(p).noise; if (n > .1F || distanceTo(p) < 2.5) { goal = p.position(); lost = 0; } else lost++; if (close(p)) halt(); else if (goal != null) go(goal, sp); if (distanceTo(p) < 3 && n > .03F) face(p.getEyePosition(), 30); strike(p, 1.9, 8, "howler_scream"); if (!runner && (lost > 90 || moodTicks > 20 * 26)) { mood(Mood.CALM); goal = null; since = 0; } }
        }
    }

    /** Lives where it is dark. A light in its face makes it angry; look at it in the dark and it goes away. */
    private void smiler() {
        ServerPlayer p = prey(); if (p == null) { List<ServerPlayer> q = people(36); if (!q.isEmpty()) prey = q.get(0).getUUID(); p = prey(); } if (p == null) { halt(); return; } boolean b = false; for (ServerPlayer q : people(22)) if (beam(q)) { b = true; p = q; prey = q.getUUID(); } lit = b ? lit + 1 : Math.max(0, lit - 1); boolean seen = looking(p, .82); idle("smiler_idle", 90, .7F);
        switch (mood()) {
            case CALM, ALERT -> { face(p.getEyePosition(), 14); if (lit > 24) { snd("smiler_attack", 2, 1); mood(Mood.CHASE); prey = p.getUUID(); return; } double d = distanceTo(p); if (seen) { halt(); if (lit == 0 && moodTicks > 20 * 6) { mood(Mood.FLEE); } if (d < 3.2 && Wanderer.of(p).noise > .3F) { mood(Mood.CHASE); snd("smiler_attack", 2, 1); } } else { if (d > 3) go(p.position(), 1.5); else if (moodTicks > 60) { snd("smiler_attack", 2, 1); mood(Mood.CHASE); } } }
            case CHASE, SPECIAL -> { hunt(p, 6.3, 1.7, 9, "smiler_attack"); if (lost > 70 || moodTicks > 20 * 14 || cool == 23) mood(Mood.FLEE); }
            case FLEE -> { Vec3 away = position().add(position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(12)); go(away, 3.5); if (moodTicks > 50) discard(); }
        }
    }

    /** Follows, and waits for somebody to run. Stand your ground and look at it. */
    private void hound() {
        ServerPlayer p = prey(); if (p == null) { mood(Mood.CALM); List<ServerPlayer> q = people(34); for (ServerPlayer s : q) if (sees(s) && distanceTo(s) < 26 || distanceTo(s) < Wanderer.of(s).noise * 24) { prey = s.getUUID(); mood(Mood.ALERT); snd("hound_growl", 1.2F, 1); break; } if (prey() == null) { roam(2.2, 22); idle("hound_growl", 160, .5F); } return; }
        double d = distanceTo(p); boolean seen = looking(p, .86), runs = Wanderer.of(p).noise > .75F;
        switch (mood()) {
            case CALM, ALERT, SPECIAL -> { idle("hound_growl", 70, 1); if (runs && d < 24 && moodTicks > 15 || moodTicks > 20 * 28 || d < 2.4 && !seen) { snd("hound_bark", 2, 1); mood(Mood.CHASE); return; } if (seen && d < 11) { face(p.getEyePosition(), 16); if (since % 40 < 24) halt(); else { Vec3 b = position().add(position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(4)); go(b, 1.3); } lit++; if (lit > 20 * 9) { lit = 0; mood(Mood.FLEE); } } else if (d > 7) go(p.position(), d > 16 ? 4.2 : 2.0); else { halt(); face(p.getEyePosition(), 16); } }
            case CHASE -> { hunt(p, 7.0, 1.8, 6, "hound_bark"); if (beam(p) && d < 6 && moodTicks > 20 && ++lit > 22) { lit = 0; snd("hound_growl", 1.6F, 1.3F); mood(Mood.FLEE); } if (!runner && (lost > 80 || moodTicks > 20 * 17)) { mood(Mood.FLEE); } }
            case FLEE -> { Vec3 away = position().add(position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(14)); go(away, 5); if (moodTicks > 90) { prey = null; mood(Mood.CALM); if (random.nextFloat() < .5F) life = 0; } }
        }
    }

    /** Looks like one of you and says what you said. */
    private void stealer() {
        ServerPlayer p = prey(); if (p == null) { List<ServerPlayer> q = people(44); if (q.isEmpty()) { roam(1.4, 20); return; } p = q.get(random.nextInt(q.size())); prey = p.getUUID(); if (face() == null) { UUID f = null; for (Player o : level().players()) if (o != p && o.distanceTo(p) > 14 && random.nextBoolean()) f = o.getUUID(); face(f == null ? level().players().size() > 1 ? level().players().get(random.nextInt(level().players().size())).getUUID() : UUID.randomUUID() : f); } }
        double d = distanceTo(p); boolean seen = looking(p, .8);
        switch (mood()) {
            case CALM, ALERT, FLEE -> {
                if (--talk <= 0) { talk = 150 + random.nextInt(220); if (!Voices.say(face(), this, d < 9)) snd(new String[]{"voice_hey", "voice_help", "voice_wait", "voice_here", "voice_who", "voice_come"}[random.nextInt(6)], 1.1F, .96F + random.nextFloat() * .08F); }
                if (d > 9 || !sees(p)) go(p.position(), d > 20 ? 4.3 : 2.6); else if (d > 3.4) { if (seen && since % 110 < 60) { halt(); face(p.getEyePosition(), 9); } else go(p.position(), 1.7); } else { halt(); face(p.getEyePosition(), 12); lit++; }
                if (lit > 45 || d < 2 && !seen || moodTicks > 20 * 55 && d < 10) { lit = 0; mood(Mood.SPECIAL); } }
            case SPECIAL -> { halt(); face(p.getEyePosition(), 30); if (moodTicks == 2) { snd("stealer_reveal", 2, 1); for (ServerPlayer q : people(16)) Net.fx(q, Net.GLITCH, 18, .6F); } if (moodTicks > 24) mood(Mood.CHASE); }
            case CHASE -> { hunt(p, 6.2, 1.7, 7, "stealer_attack"); idle("stealer_breath", 40, 1); if (lost > 100 || moodTicks > 20 * 22) { discard(); } }
        }
    }

    /** No face. Harmless until somebody stares, pushes or shines. */
    private void faceling() {
        ServerPlayer c = null; for (ServerPlayer q : people(9)) if (looking(q, .93)) c = q; ServerPlayer p = prey();
        switch (mood()) {
            case CALM -> { if (c != null) { halt(); face(c.getEyePosition(), 3); lit += distanceTo(c) < 4.5 ? 2 : 1; if (beam(c)) lit++; if (lit > 420) { prey = c.getUUID(); mood(Mood.ALERT); snd("faceling_hum", 1.3F, .7F); } } else { lit = Math.max(0, lit - 2); if (since % 500 < 280) roam(1.1, 16); else halt(); idle("faceling_hum", 260, .5F); } for (ServerPlayer q : people(.9)) { prey = q.getUUID(); lit += 12; if (lit > 80) mood(Mood.ALERT); } }
            case ALERT -> { halt(); if (p == null) { mood(Mood.CALM); return; } face(p.getEyePosition(), 14); if (moodTicks > 50) { if (looking(p, .9) || distanceTo(p) < 2.2) { snd("faceling_attack", 1.8F, 1); mood(Mood.CHASE); } else { lit = 0; mood(Mood.CALM); } } }
            default -> { if (p == null || lost > 60 || moodTicks > 20 * 10) { lit = 0; mood(Mood.CALM); return; } hunt(p, 5.2, 1.5, 5, "faceling_attack"); }
        }
    }

    /** Hangs from the ceiling. Sneak below it. */
    private void clump() {
        ServerPlayer p = prey();
        switch (mood()) {
            case CALM, ALERT -> { setNoGravity(true); setDeltaMovement(Vec3.ZERO); idle("clump_idle", 130, .8F); BlockPos u = BlockPos.containing(getX(), getY() + kind.height + .1, getZ()); if (level().getBlockState(u).getCollisionShape(level(), u).isEmpty()) { if (since < 200) setPos(getX(), getY() + .12, getZ()); else mood(Mood.CHASE); return; } for (ServerPlayer q : people(9)) { double h = q.position().subtract(position()).horizontalDistance(); float n = Wanderer.of(q).noise; if (h < 2.6 && n > .2F || h < 6 && n > .8F) { prey = q.getUUID(); setNoGravity(false); snd("clump_drop", 2, 1); mood(Mood.SPECIAL); for (ServerPlayer s : people(9)) Net.fx(s, Net.SHAKE, 14, .6F); return; } } }
            case SPECIAL -> { setNoGravity(false); if (p != null) { face(p.getEyePosition(), 30); if (moodTicks < 14 && distanceTo(p) < 1.6) strike(p, 1.6, 7, "clump_drop"); } if (moodTicks > 16) mood(Mood.CHASE); }
            default -> { setNoGravity(false); if (p == null || moodTicks > 20 * 11 || lost > 70) { if (!watched() || moodTicks > 20 * 25) { life = 0; if (moodTicks > 20 * 12) discard(); } if (p == null) roam(3, 14); return; } hunt(p, 5.4, 1.6, 6, "clump_idle"); idle("clump_roll", 22, 1); }
        }
    }

    /** Was a person once. Can't stand light. */
    private void wretch() {
        ServerPlayer p = prey(); if (p == null) { List<ServerPlayer> q = people(28); for (ServerPlayer s : q) if (sees(s) || Wanderer.of(s).noise * 20 > distanceTo(s)) { prey = s.getUUID(); break; } if (prey() == null) { mood(Mood.CALM); roam(1, 18); idle("wretch_moan", 140, .8F); } else { mood(Mood.ALERT); snd("wretch_moan", 1.3F, 1.1F); } return; }
        boolean b = false; for (ServerPlayer q : people(13)) b |= beam(q); if (b && mood() != Mood.FLEE && ++lit > 7) { lit = 0; snd("wretch_moan", 1.4F, 1.35F); mood(Mood.FLEE); }
        switch (mood()) { case FLEE -> { if (moodTicks < 16) { halt(); face(p.getEyePosition(), 10); } else { Vec3 a = position().add(position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(9)); go(a, 3); } if (moodTicks > 75 && !b) mood(Mood.ALERT); } case CHASE -> { hunt(p, 5.8, 1.6, 6, "wretch_scream"); if (moodTicks > 20 * 5) mood(Mood.ALERT); if (lost > 90) { prey = null; } } default -> { hunt(p, 1.7, 1.5, 5, "wretch_scream"); idle("wretch_moan", 80, 1); if (moodTicks > 50 && distanceTo(p) < 10 && random.nextInt(30) == 0) { snd("wretch_scream", 1.8F, 1); mood(Mood.CHASE); } if (lost > 160) prey = null; } }
    }

    /** Only moves while nobody looks. =) */
    private void party() {
        ServerPlayer p = prey(); if (p == null) { List<ServerPlayer> q = people(60); if (q.isEmpty()) { halt(); return; } prey = q.get(random.nextInt(q.size())).getUUID(); p = prey(); } if (p == null) return; boolean seen = watching(.62);
        if (seen) { halt(); getNavigation().stop(); setDeltaMovement(0, getDeltaMovement().y, 0); mood(Mood.ALERT); path = 0; lit++; return; } if (mood() != Mood.CHASE) mood(Mood.CHASE); idle("party_laugh", 120, 1); double d = distanceTo(p); if (close(p)) halt(); else go(p.position(), d > 14 ? 5.5 : 4.4); face(p.getEyePosition(), 60); if (strike(p, 1.4, 10, "party_attack")) { if (random.nextFloat() < .5F) discard(); }
    }

    /** Too big for the room it lives in. Leaves people alone who stay out of the deep. */
    private void leviathan() {
        ServerPlayer p = prey(); if (p == null || !p.isInWater()) { p = null; for (ServerPlayer q : people(80)) if (q.isInWater()) p = q; prey = p == null ? null : p.getUUID(); if (p == null && mood() == Mood.CHASE) mood(Mood.CALM); } double y = p == null ? 58 : 56; idle("leviathan_call", 260, 3); Vec3 c = p != null ? p.position() : near().position(); double a = tickCount * .012; Vec3 to = new Vec3(c.x + Math.cos(a) * 24, y + Math.sin(a * 1.7) * 4, c.z + Math.sin(a) * 24); double v = .32;
        if (p != null) { float depth = (float) (80 - p.getY()); lit += depth > 4 ? 2 : 1; if (Wanderer.of(p).noise > .6F) lit++; if (mood() == Mood.CALM && lit > 20 * 26 && moodTicks > 20 * 9) { mood(Mood.ALERT); snd("leviathan_call", 4, .7F); for (ServerPlayer q : people(60)) Net.fx(q, Net.SHAKE, 40, .4F); } if (mood() == Mood.ALERT && moodTicks > 60) mood(Mood.CHASE); if (mood() == Mood.CHASE) { to = p.position(); v = .62; if (strike(p, 2.6, 9, "leviathan_attack")) { p.setDeltaMovement(p.getDeltaMovement().add(0, -.9, 0)); p.hurtMarked = true; lit = 0; mood(Mood.CALM); } if (moodTicks > 20 * 8) { lit = 20 * 8; mood(Mood.CALM); } } } else lit = Math.max(0, lit - 2);
        Vec3 d = to.subtract(position()); if (d.length() > .1) { Vec3 w = d.normalize().scale(v); Vec3 m = getDeltaMovement().add(w.subtract(getDeltaMovement()).scale(mood() == Mood.CHASE ? .09 : .04)); if (getY() > 77 && m.y > 0) m = new Vec3(m.x, 0, m.z); setDeltaMovement(m); setYRot((float) (Mth.atan2(m.z, m.x) * 57.2958) - 90); yBodyRot = getYRot(); setYHeadRot(getYRot()); setXRot((float) (-Mth.atan2(m.y, m.horizontalDistance()) * 57.2958)); }
    }
    // ------------------------------------------------------------------ the ones that belong to one level
    /** How far it has come out of the wall or the ground. Client only. */ public float out, outO; private int count, grip; private Vec3 spot; private int hurts;
    private float rise() { return switch (kind) { case PLASTER -> switch (mood()) { case ALERT -> .42F; case CHASE, SPECIAL -> 1; default -> 0; }; case BORER -> mood() == Mood.SPECIAL ? 1 : mood() == Mood.ALERT ? .10F : 0; default -> 1; }; }
    private ServerPlayer first(double r) { ServerPlayer b = null; for (ServerPlayer q : people(r)) if (b == null || distanceTo(q) < distanceTo(b)) b = q; return b; }
    private static boolean wall(ServerLevel l, BlockPos b) { return l.getBlockState(b).getBlock() instanceof dev.noclip.content.MatBlock; }
    /** Sits in a wall close to c, but not where somebody is looking. wide: the wall has to go on to both sides. */
    public boolean seat(ServerLevel l, Vec3 c, double lo, double hi, boolean wide, double up) {
        BlockPos m = BlockPos.containing(c); int R = (int) Math.ceil(hi); List<Object[]> all = new ArrayList<>(); for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { double d = Math.hypot(x, z); if (d < lo || d > hi) continue; BlockPos b = m.offset(x, 0, z); if (!l.isLoaded(b) || !l.getBlockState(b).isAir() || !l.getBlockState(b.above()).isAir() || !wall(l, b.below())) continue;
            for (var o : net.minecraft.core.Direction.Plane.HORIZONTAL) { boolean ok = true; for (int i = wide ? -1 : 0; i <= (wide ? 1 : 0) && ok; i++) { BlockPos q = b.relative(o.getClockWise(), i); for (int y = 0; y < 3 && ok; y++) ok = wall(l, q.above(y).relative(o)) && !wall(l, q.above(y)) && !(l.getBlockState(q.above(y)).getBlock() instanceof dev.noclip.content.PropBlock); } if (ok) all.add(new Object[]{b, o}); } }
        /* a cable needs room: the best places look down a corridor */ if (kind == Kind.SNARE) { Collections.shuffle(all, new Random(random.nextLong())); if (all.size() > 60) all = new ArrayList<>(all.subList(0, 60)); all.sort(Comparator.comparingInt(a -> { int n = 0; while (n < 12 && l.getBlockState(((BlockPos) a[0]).above().relative((net.minecraft.core.Direction) a[1], -n)).isAir()) n++; return -n; })); }
        for (int i = 0; i < 24 && !all.isEmpty(); i++) { Object[] a = all.remove(kind == Kind.SNARE ? 0 : random.nextInt(all.size())); BlockPos b = (BlockPos) a[0]; var o = (net.minecraft.core.Direction) a[1]; Vec3 at = Vec3.atBottomCenterOf(b).add(o.getStepX() * .47, up, o.getStepZ() * .47); boolean seen = false; for (Player q : l.players()) if (!q.isSpectator() && q.distanceToSqr(at) < 48 * 48) { Vec3 d = at.add(0, 1, 0).subtract(q.getEyePosition()); if (look(q).dot(d.normalize()) > .55 && clear(q.getEyePosition(), at.add(-o.getStepX() * .3, 1, -o.getStepZ() * .3))) seen = true; } if (seen && kind != Kind.PLASTER) continue; float y = o.getOpposite().toYRot(); moveTo(at.x, at.y, at.z, y, 0); turn(y); return true; } return false;
    }
    private void turn(float y) { setYRot(y); setYHeadRot(y); yBodyRot = y; }
    private double off(ServerPlayer p) { return p.position().subtract(position()).horizontalDistance(); }
    private void pull(ServerPlayer p, Vec3 to, double k, double max) { Vec3 d = to.subtract(p.position()), v = d.normalize().scale(Math.min(max, d.length() * k)); p.setDeltaMovement(p.getDeltaMovement().multiply(.5, 1, .5).add(v.x, 0, v.z)); p.hurtMarked = true; }
    /** Everything else doesn't care about fists. */
    private void hit(ServerPlayer p) {
        switch (kind) {
            case PLASTER -> { if (mood() == Mood.SPECIAL && ++hurts >= 3) { snd("plaster_break", 1.8F, 1); mood(Mood.FLEE); } else snd("plaster_scrape", 1, 1.3F); }
            case SNARE -> { if (mood() == Mood.SPECIAL) snap(); }
            case MOTH -> { snd("moth_wing", 1, 1.4F); discard(); }
            case HOST -> { if (mood() == Mood.CALM || mood() == Mood.ALERT) offend(p); }
            default -> {}
        }
    }

    /** Level 1. It is in the walls. It only gets people who walk along them. */
    private void plaster() {
        setDeltaMovement(Vec3.ZERO); ServerLevel l = (ServerLevel) level(); ServerPlayer p = prey();
        switch (mood()) {
            case CALM -> {
                ServerPlayer q = first(30); if (q == null) return; idle("plaster_scrape", 130, .55F); if (off(q) < 2.0 && Math.abs(getY() - q.getY()) < 1.5) { prey = q.getUUID(); mood(Mood.ALERT); snd("plaster_scrape", 1.3F, .8F); return; }
                if (since % 24 == 0 && !watched()) { Wanderer w = Wanderer.of(q); Vec3 a = q.position().add(w.vx * 26, 0, w.vz * 26); seat(l, clear(q.getEyePosition(), a.add(0, 1.5, 0)) ? a : q.position(), 0, 3.2, false, 0); } }
            case ALERT -> { if (p == null || off(p) > 2.6) { if (moodTicks > 24) mood(Mood.CALM); return; } if (moodTicks > 15 && off(p) < 2.1) { hurts = 0; cool = 10; grip = 0; mood(Mood.SPECIAL); snd("plaster_break", 1.5F, 1.25F); Net.fx(p, Net.SHAKE, 14, .8F); Actions.tell(p, "held"); } }
            case SPECIAL -> { if (p == null || ++grip > 100 || off(p) > 3.4) { mood(Mood.FLEE); return; } Vec3 f = Vec3.directionFromRotation(0, getYRot()); pull(p, position().add(f.scale(.75)), .55, .34); strike(p, 2.2, 4, "plaster_scrape"); }
            default -> { if (moodTicks > 18) { if (++count >= 3) discard(); else { mood(Mood.CALM); since = 1; } } }
        }
    }

    /** Level 2. A line that goes out to somebody and comes back. It has to be straight. */
    private void snare() {
        setDeltaMovement(Vec3.ZERO); ServerPlayer p = prey(); Vec3 f = Vec3.directionFromRotation(0, getYRot());
        switch (mood()) {
            case CALM -> { idle("snare_rattle", 220, .35F); if (moodTicks < 40) return; for (ServerPlayer q : people(12)) { Vec3 d = q.position().add(0, 1, 0).subtract(position()); if (off(q) > 1.9 && d.normalize().dot(f) > .08 && line(q)) { prey = q.getUUID(); mood(Mood.ALERT); snd("snare_rattle", 1.6F, 1); return; } } }
            case ALERT -> { if (p == null || !line(p) || off(p) > 13.5) { if (moodTicks > 20) mood(Mood.CALM); return; } if (moodTicks > 26) { face(p.getUUID()); grip = 0; hurts = 0; cool = 0; mood(Mood.SPECIAL); snd("snare_hook", 1.8F, 1); Net.fx(p, Net.SHAKE, 12, .8F); Actions.tell(p, "hooked"); } }
            case SPECIAL -> { if (p == null) { snap(); return; } lost = line(p) ? 0 : lost + 1; if (lost > 3 || ++grip > 20 * 14) { snap(); return; } double d = off(p); if (d > 1.7) pull(p, position().add(f.scale(1.0)), .5, p.isShiftKeyDown() ? .105 : .125); if (grip % 30 == 0) snd("snare_rattle", .9F, .7F); if (d < 2.6 && strike(p, 3.0, 6, "snare_hook") && ++hurts >= 2) snap(); }
            default -> { if (moodTicks > 20 * 9) { if (++count >= 3) discard(); else mood(Mood.CALM); } }
        }
    }
    private boolean line(ServerPlayer p) { Vec3 f = Vec3.directionFromRotation(0, getYRot()); return clear(position().add(f.scale(.45)).add(0, .3, 0), p.position().add(0, 1.1, 0)); }
    private void snap() { snd("snare_snap", 2, 1); face(null); prey = null; lost = 0; mood(Mood.FLEE); }

    /** Level 3. Only wants the light, and drinks it. */
    private void moth() {
        ServerPlayer n = near(); if (n == null) return; double a = tickCount * .16 + getId() * 2.1; Vec3 to = null; ServerPlayer from = null; double best = 44; ServerLevel l = (ServerLevel) level();
        if (since % 20 == 1) { spot = null; double bd = 15 * 15; for (BlockPos b : BlockPos.betweenClosed(blockPosition().offset(-13, -4, -13), blockPosition().offset(13, 3, 13))) if (b.distToCenterSqr(position()) < bd && l.getBlockState(b).getBlock() instanceof dev.noclip.content.PropBlock x && x.prop.name.equals("glowstick")) { bd = b.distToCenterSqr(position()); spot = Vec3.atBottomCenterOf(b).add(0, .5, 0); } }
        if (spot != null) to = spot; else for (Player q : level().players()) if (q instanceof ServerPlayer s && free(s) && !LightItem.lit(s).isEmpty() && s.distanceTo(this) < best) { best = s.distanceTo(this); from = s; to = s.getEyePosition().add(look(s).scale(1.15)); }
        boolean at = to != null && position().distanceTo(to) < 1.7; if (to != null && !at && !clear(position().add(0, .2, 0), to)) { ServerPlayer q = from; if (q != null) { /* round the corner on foot, so to say */ var path = getNavigation().createPath(q, 1); if (path != null && path.getNodeCount() > 1) { int i = Math.min(path.getNodeCount() - 1, 2); to = Vec3.atBottomCenterOf(path.getNodePos(i)).add(0, 1.3, 0); } } }
        if (at) { lost = 0; if (mood() != Mood.SPECIAL) mood(Mood.SPECIAL); if (from != null) { var s = LightItem.lit(from); int c = s.getOrDefault(Noclip.CHARGE.get(), 0); s.set(Noclip.CHARGE.get(), Math.max(0, c - (since % 2 == 0 ? 1 : 0))); Wanderer w = Wanderer.of(from); w.noise = Math.max(w.noise, .32F); if (since % 40 == 0) Actions.tell(from, "moth"); if (c <= 1) { s.set(Noclip.ON.get(), false); snd("click", .8F, .7F); life = 0; mood(Mood.FLEE); } } }
        else { if (mood() != Mood.CALM && (mood() != Mood.FLEE || moodTicks > 60)) mood(Mood.CALM); if (to == null && ++lost > 20 * 14) { if (!watched() || lost > 20 * 30) { discard(); return; } } }
        if (to == null || mood() == Mood.FLEE) { if (goal == null || since % 50 == 0) { Vec3 c = position().add((random.nextDouble() - .5) * 12, 0, (random.nextDouble() - .5) * 12); goal = new Vec3(c.x, n.getY() + 1 + random.nextDouble() * 1.1, c.z); } to = goal; }
        to = to.add(Math.cos(a) * .45, Math.sin(a * 1.7) * .28, Math.sin(a) * .45); Vec3 d = to.subtract(position()); double v = Math.min(at ? .20 : .26, d.length() * .3); Vec3 m = getDeltaMovement().scale(.72).add(d.normalize().scale(v * .30)).add((random.nextDouble() - .5) * .05, (random.nextDouble() - .5) * .06, (random.nextDouble() - .5) * .05); if (horizontalCollision) m = m.add(0, .05, 0); setDeltaMovement(m); if (m.horizontalDistanceSqr() > 1e-4) turn(Mth.rotLerp(.25F, getYRot(), (float) (Mth.atan2(m.z, m.x) * 57.2958) - 90)); idle("moth_wing", 26, at ? 1 : .8F);
    }

    /** Level 4. A window, in a building that has nothing outside. */
    private void pane() {
        setDeltaMovement(Vec3.ZERO); ServerLevel l = (ServerLevel) level(); ServerPlayer p = first(40); if (p == null) { if (mood() != Mood.SPECIAL) return; mood(Mood.FLEE); }
        switch (mood()) {
            case CALM, ALERT -> {
                double d = off(p); boolean on = watched(); if (on) { lit++; if (mood() == Mood.CALM && lit > 24) mood(Mood.ALERT); } if (mood() == Mood.ALERT && moodTicks % 74 == 30 && d < 15) snd("pane_tap", 1.1F, .95F + random.nextFloat() * .1F);
                if (d < 2.0 && Math.abs(getY() - p.getY()) < 2 && Vec3.directionFromRotation(0, getYRot()).dot(p.position().subtract(position()).normalize()) > .1) { prey = p.getUUID(); mood(Mood.SPECIAL); snd("pane_take", 2, 1); Net.fx(p, Net.SHAKE, 20, 1); return; }
                if (!on && since % 30 == 0 && (d > 13 || lit > 0 && d > 7)) { Wanderer w = Wanderer.of(p); Vec3 a = p.position().add(w.vx * 45, 0, w.vz * 45); if (seat(l, clear(p.getEyePosition(), a.add(0, 1.5, 0)) ? a : p.position(), 3.2, 9, true, 0)) { lit = 0; mood(Mood.CALM); if (++count > 7) discard(); } } }
            case SPECIAL -> {
                ServerPlayer q = prey(); if (q == null) { mood(Mood.FLEE); return; } pull(q, position(), .6, .4); if (moodTicks == 9) { Net.fx(q, Net.FALL, 40, 1); Wanderer w = Wanderer.of(q); w.sanity = Math.max(5, w.sanity - 22); }
                if (moodTicks >= 24) { double t = random.nextDouble() * 6.28; Levels lv = Levels.of(l); BlockPos b = lv == null ? q.blockPosition() : Transit.spot(l, lv, q.getBlockX() + (int) (Math.cos(t) * 62), q.getBlockZ() + (int) (Math.sin(t) * 62)); q.teleportTo(l, b.getX() + .5, b.getY() + .05, b.getZ() + .5, random.nextFloat() * 360, 0); q.setDeltaMovement(Vec3.ZERO); q.hurtMarked = true; Wanderer.of(q).grace = 60; Net.fx(q, Net.FADE, 12, 1); q.playNotifySound(Noclip.SOUND.get("pane_tap").get(), SoundSource.HOSTILE, 1, .7F); Actions.tell(q, "through"); discard(); } }
            default -> { if (moodTicks > 20) discard(); }
        }
    }

    /** Level 5. It minds its manners, and it minds yours. */
    private void offend(ServerPlayer p) { prey = p.getUUID(); Wanderer.of(p).courtesy = 0; lost = lit = 0; cool = 20; snd("host_offend", 2, 1); Actions.tell(p, "rude"); mood(Mood.CHASE); }
    private void host() {
        ServerPlayer p = prey(); if (p == null) { if (mood() == Mood.CHASE && !watched()) { discard(); return; } p = first(50); if (p == null) { halt(); return; } prey = p.getUUID(); } double d = distanceTo(p); Wanderer w = Wanderer.of(p); boolean sees = sees(p);
        switch (mood()) {
            case CALM -> {
                if (moodTicks == 20) { snd("host_bell", 2.4F, 1); Actions.tell(p, "bell"); } if (sees && d < 13) { if (w.noise > .85F && w.voice < .5F && ++hurts > 14) { offend(p); return; } if (beam(p) && d < 9 && ++lit > 40) { offend(p); return; } } if (d > 3.7 || !sees) go(p.position(), d > 20 ? 3.4 : 2.1); else { halt(); face(p.getEyePosition(), 12); if (looking(p, .5) || moodTicks > 20 * 25) { lit = grip = 0; mood(Mood.ALERT); snd("host_bell", 1.2F, 1.2F); Actions.tell(p, "bow"); } } if (moodTicks > 20 * 90) discard(); }
            case ALERT -> { /* it bows. So does everybody with an upbringing */
                halt(); face(p.getEyePosition(), 12); if (moodTicks > 12 && p.isShiftKeyDown() && looking(p, .5)) { if (++grip > 9) { mood(Mood.FLEE); count = 1; w.courtesy++; w.calm = Math.max(w.calm, 900); snd("host_bell", 1.4F, 1); if (w.courtesy >= 3) { Actions.tell(p, "invited"); UUID u = p.getUUID(); Director.later((ServerLevel) level(), 50, () -> { ServerPlayer q = level().getServer().getPlayerList().getPlayer(u); if (q != null && q.level() == level() && q.isAlive()) Finale.invite(q); }); } else { Transit.give(p, new net.minecraft.world.item.ItemStack(w.courtesy == 2 ? Noclip.ROOM_KEY.get() : Noclip.MEDKIT.get())); Actions.tell(p, "polite"); } return; } }
                if (moodTicks > 130 || d > 9) offend(p); }
            case CHASE -> { /* never runs. It doesn't have to */
                Wanderer.of(p).chased = Math.max(w.chased, 20); if (p.isShiftKeyDown() && looking(p, .6) && d < 9) { halt(); face(p.getEyePosition(), 20); if (++grip > 34) { count = 0; mood(Mood.FLEE); Actions.tell(p, "forgiven"); snd("host_bell", 1.2F, .9F); } return; } grip = 0; hunt(p, 3.3, 1.9, 9, "host_offend"); if (cool == 23) { count = 0; mood(Mood.FLEE); return; } boolean on = watched(); if (!on && d > 9 && ++lit > 34) { lit = 0; Vec3 v = new Vec3(w.vx, 0, w.vz); v = v.length() > .05 ? v.normalize() : look(p).multiply(1, 0, 1).normalize(); for (int i = 0; i < 26; i++) { double t = (random.nextDouble() - .5) * 1.5, r = 8 + random.nextDouble() * 9; Vec3 q = p.position().add(v.yRot((float) t).scale(r)); BlockPos b = Director.ground((ServerLevel) level(), BlockPos.containing(q), 2); if (b == null || clear(p.getEyePosition(), Vec3.atBottomCenterOf(b).add(0, 1.9, 0))) continue; Vec3 was = position(); moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, getYRot(), 0); var path = getNavigation().createPath(p, 1); if (path == null || !path.canReach()) { moveTo(was.x, was.y, was.z, getYRot(), 0); continue; } getNavigation().stop(); goal = null; snd("door_open", 1.2F, .8F); break; } } if (moodTicks > 20 * 45) { count = 0; mood(Mood.FLEE); } }
            default -> { if (moodTicks < 26) { halt(); face(p.getEyePosition(), 12); } else { Vec3 a = position().add(position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(9)); go(a, 2.2); if (!watched() || moodTicks > 20 * 14) discard(); } }
        }
    }

    /** Level 8. Feels where somebody stands, and comes up right there. */
    private void borer() {
        setDeltaMovement(Vec3.ZERO); ServerLevel l = (ServerLevel) level();
        switch (mood()) {
            case CALM -> { ServerPlayer p = first(46); if (p == null) return; prey = p.getUUID(); Wanderer w = Wanderer.of(p); lit += w.still > 24 ? 4 : p.isShiftKeyDown() ? 2 : 1; if (since % 70 == 0 && lit > 160) { snd("borer_rumble", 1.1F, .8F); Net.fx(p, Net.SHAKE, 20, .16F); } if (tickCount % 10 == 0) setPos(p.getX(), getY(), p.getZ()); if (lit < 420) return; BlockPos b = Director.ground(l, p.blockPosition(), 3); if (b == null || w.chased > 0) { lit = 330; return; } lit = 0; moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, p.getYRot() + 180, 0); turn(p.getYRot() + 180); mood(Mood.ALERT); snd("borer_rumble", 3, 1); for (ServerPlayer q : people(16)) Net.fx(q, Net.SHAKE, 36, .7F); Actions.tell(p, "below"); }
            case ALERT -> { if (moodTicks > 32) { mood(Mood.SPECIAL); snd("borer_burst", 3, 1); hurts = 0; for (ServerPlayer q : people(20)) { Net.fx(q, Net.SHAKE, 22, 1.2F); if (off(q) < 1.9 && Math.abs(q.getY() - getY()) < 3) { cool = 0; if (strike(q, 9, 11, "borer_burst")) { Vec3 k = q.position().subtract(position()).multiply(1, 0, 1).normalize().scale(.7); q.setDeltaMovement(k.x, .75, k.z); q.hurtMarked = true; } } } } }
            case SPECIAL -> { ServerPlayer p = first(30); if (p != null) turn(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * 57.2958) - 90, 5)); for (ServerPlayer q : people(3)) if (off(q) < 1.0) pull(q, q.position().add(q.position().subtract(position()).multiply(1, 0, 1).normalize()), .3, .2); if (moodTicks > 58) { mood(Mood.FLEE); snd("borer_rumble", 2, .9F); } }
            default -> { if (moodTicks > 30) { if (++count >= 3) { discard(); return; } lit = 200 + random.nextInt(120); mood(Mood.CALM); } }
        }
    }

    /** Level 9. One lamp too many in the street. It doesn't do anything. It tells the others. */
    public Vec3 lamp() { Vec3 f = Vec3.directionFromRotation(0, yHeadRot); return position().add(f.x * .34, 3.5, f.z * .34); }
    public Vec3 shine() { return Vec3.directionFromRotation(24, yHeadRot); }
    private void watch() {
        halt(); ServerPlayer p = null; double best = 24; for (ServerPlayer q : people(24)) { Vec3 d = q.position().add(0, 1, 0).subtract(lamp()); if (d.normalize().dot(shine()) > .90 && distanceTo(q) < best && clear(lamp().add(shine().scale(.4)), q.position().add(0, 1.2, 0))) { best = distanceTo(q); p = q; } } if (p != null) prey = p.getUUID(); ServerPlayer h = prey();
        switch (mood()) {
            case CALM -> { setYHeadRot(yBodyRot + (float) Math.sin(tickCount * .017 + getId()) * 80); if (since % 150 == 0) snd("watch_turn", .8F, .8F); lit = p != null ? lit + 1 : Math.max(0, lit - 1); if (lit > 14) { lit = 0; lost = 0; mood(Mood.ALERT); snd("watch_turn", 1.6F, 1); if (p != null) Actions.tell(p, "seen"); } }
            case ALERT -> { if (h == null || distanceTo(h) > 26 || !clear(lamp(), h.position().add(0, 1.2, 0))) { if (++lost > 34) { lit = 0; mood(Mood.CALM); } return; } lost = 0; aim(h, 5); if (p != null && ++lit > 46) { lit = 0; mood(Mood.SPECIAL); snd("watch_siren", 4, 1); alarm(h); } }
            case SPECIAL -> { if (h != null) aim(h, 7); if (h != null && moodTicks % 60 == 30) alarm(h); if (moodTicks > 20 * 9) { lit = 0; mood(Mood.FLEE); } }
            default -> { setYHeadRot(yBodyRot); if (moodTicks > 20 * 25) { if (!watched()) discard(); else mood(Mood.CALM); } }
        }
    }
    private void aim(ServerPlayer h, float v) { setYHeadRot(Mth.approachDegrees(yHeadRot, (float) (Mth.atan2(h.getZ() - getZ(), h.getX() - getX()) * 57.2958) - 90, v)); }
    /** Everybody in the street knows where somebody is now. */
    private void alarm(ServerPlayer h) {
        ServerLevel l = (ServerLevel) level(); for (Creature c : l.getEntitiesOfClass(Creature.class, getBoundingBox().inflate(70), c -> c != this && (c.kind == Kind.HOUND || c.kind == Kind.HOWLER || c.kind == Kind.SKIN_STEALER) && c.mood() != Mood.CHASE)) { c.prey = h.getUUID(); c.trail = h.position(); c.sawAt = c.tickCount; c.goal = h.position(); c.spots = null; c.lure = null; c.path = 0; if (c.kind == Kind.SKIN_STEALER) c.mood(Mood.SPECIAL); else c.mood(Mood.CHASE); }
        if (count++ == 0) for (int i = 0; i < 2; i++) { Creature c = Director.spawn(l, h, Kind.HOUND); if (c != null) { c.prey = h.getUUID(); c.mood(Mood.CHASE); c.trail = h.position(); c.sawAt = c.tickCount; } }
    }
    @Override public void travel(Vec3 v) { if (kind == Kind.LEVIATHAN || kind == Kind.MOTH) { if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement()); return; } if (kind.fixed() && kind != Kind.WATCH) return; super.travel(v); }

    @Override public boolean hurt(DamageSource s, float a) {
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(s, a); if (level().isClientSide || kind == Kind.LEVIATHAN) return false; if (s.getEntity() instanceof ServerPlayer p && !p.isCreative() && kind.ordinal() > Kind.PATIENT.ordinal()) { hit(p); return false; } if (s.getEntity() instanceof ServerPlayer p && !p.isCreative()) { if (kind == Kind.FACELING && mood() == Mood.CALM) { prey = p.getUUID(); mood(Mood.ALERT); } else if (kind == Kind.SKIN_STEALER && mood().ordinal() < 2) { prey = p.getUUID(); mood(Mood.SPECIAL); } else if (cool < 10 && a > 2) { cool = 16; Vec3 k = position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.5); setDeltaMovement(k.x, .2, k.z); } hurtMarked = true; } else if (s.getEntity() instanceof ServerPlayer p && p.isCreative()) { discard(); } return false;
    }
    @Override public void handleEntityEvent(byte b) { if (b == 60) attackAnim = 14; else super.handleEntityEvent(b); }
    @Override public void tick() {
        super.tick(); if (level().isClientSide) { if (attackAnim > 0) attackAnim--; moodTicks++; walkO = walk; walk += (float) Math.hypot(getX() - xo, getZ() - zo); moodBlendO = moodBlend; outO = out; out += (rise() - out) * (kind == Kind.BORER ? .34F : .22F); moodBlend += ((mood() == Mood.CHASE || mood() == Mood.SPECIAL ? 1 : 0) - moodBlend) * .16F; }
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> k) { super.onSyncedDataUpdated(k); if (MOOD.equals(k) && level() != null && level().isClientSide) moodTicks = 0; }
    @Override public boolean isPushable() { return false; } @Override protected void doPush(Entity e) {} @Override public boolean causeFallDamage(float a, float b, DamageSource c) { return false; } @Override protected void playStepSound(BlockPos p, BlockState s) {} @Override public boolean removeWhenFarAway(double d) { return false; } @Override protected int decreaseAirSupply(int a) { return a; } @Override protected float getJumpPower() { return .42F; } @Override public int getMaxHeadYRot() { return 80; } @Override public boolean canBeLeashed() { return false; } @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 110 * 110; }
    @Override public boolean shouldBeSaved() { return false; }
}
