package dev.noclip.client;

import dev.noclip.*;
import dev.noclip.content.MatBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import org.lwjgl.openal.*;

/** Echo. Every place sounds as big, and as hard or soft, as it really is. Sounds from behind a wall are dull. */
public final class Audio {
    private static int slot, effect, low; private static boolean bad, active, wet, shownWet; private static long device; private static float size = 4, hard = .5F, open, time = 1, gain = .2F, shownTime = -1, shownGain; static volatile double ex, ey, ez;
    private static boolean ready() {
        if (bad) return false; long c = ALC10.alcGetCurrentContext(); if (c == 0) return false; long d = ALC10.alcGetContextsDevice(c); if (slot != 0 && d == device) return true;
        try { if (!ALC10.alcIsExtensionPresent(d, "ALC_EXT_EFX")) { bad = true; return false; } device = d; AL10.alGetError(); slot = EXTEfx.alGenAuxiliaryEffectSlots(); effect = EXTEfx.alGenEffects(); EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB); low = EXTEfx.alGenFilters(); EXTEfx.alFilteri(low, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS); if (AL10.alGetError() != 0) bad = true; shownTime = -1; } catch (Throwable t) { bad = true; } return !bad;
    }
    private static final int RAYS = 32; private static int next; private static final float[] far = new float[RAYS], soft = new float[RAYS]; private static final boolean[] out = new boolean[RAYS]; private static Levels was;
    /** A few rays per tick, in all directions: how far is the next wall, and is it carpet or tiles? */
    private static void feel(Minecraft mc, int n) {
        Vec3 e = mc.player.getEyePosition(); for (int i = 0; i < n; i++) { int k = next++ % RAYS; double y = 1 - (k + .5) * 2 / RAYS, r = Math.sqrt(1 - y * y), a = k * 2.39996; BlockHitResult h = mc.level.clip(new ClipContext(e, e.add(Math.cos(a) * r * 64, y * 64, Math.sin(a) * r * 64), ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, mc.player)); out[k] = h.getType() == HitResult.Type.MISS; far[k] = (float) h.getLocation().distanceTo(e); var b = mc.level.getBlockState(h.getBlockPos()); String s = b.getBlock() instanceof MatBlock m ? m.mat.sound() : "stone"; soft[k] = switch (s) { case "wool", "grass", "sand" -> .15F; case "wood", "gravel" -> .5F; case "metal" -> 1.15F; default -> 1; }; }
        float d = 0, h = 0, o = 0; for (int i = 0; i < RAYS; i++) { d += far[i]; h += out[i] ? 0 : soft[i]; o += out[i] ? 1 : 0; } size = d / RAYS; open = o / RAYS; hard = h / RAYS;
    }
    static void tick(Minecraft mc) {
        Levels l = Levels.of(mc.level); active = l != null; if (l == null || mc.player == null) { was = null; return; } Vec3 e = mc.player.getEyePosition(); ex = e.x; ey = e.y; ez = e.z; wet = Fx.under; feel(mc, l == was ? 4 : RAYS); boolean jump = l != was; was = l; if (!ready()) return;
        float t = (.25F + size * (.10F + .28F * hard)) * (.7F + .3F * Math.min(2, l.reverbTime / 2)) * (1 - open * .6F), g = Math.min(.62F, (.06F + .30F * hard + Math.min(.22F, size * .011F)) * (1 - open * .8F)); if (wet) { t *= 1.6F; g = .5F; } t = Math.max(.15F, Math.min(11, t)); float q = jump ? 1 : .12F; time += (t - time) * q; gain += (g - gain) * q;
        if (shownTime > 0 && wet == shownWet && Math.abs(time - shownTime) < shownTime * .05F && Math.abs(gain - shownGain) < .02F) return; shownTime = time; shownGain = gain; shownWet = wet; EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, time); EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, gain); EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAINHF, wet ? .1F : .35F + .5F * Math.min(1, hard)); EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DENSITY, 1); EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, Math.min(.28F, size * .0075F)); EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, Math.min(.095F, size * .004F)); EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_GAIN, Math.min(1.2F, .10F + size * .03F)); EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect); AL10.alGetError();
    }
    /** For tests. */ public static String shown() { return "bad=" + bad + " slot=" + slot + " " + String.format("size %.1f hard %.2f open %.2f time %.2f gain %.2f", size, hard, open, time, gain); }
    /** Blocks of wall between the ear and a place, at most 4. Runs on the sound thread and only reads the light picture. */
    private static float walls(float x, float y, float z) {
        LightVolume.Result r = LightVolume.now; if (r == null || r.mats == null) return 0; double dx = x - ex, dy = y - ey, dz = z - ez, d = Math.sqrt(dx * dx + dy * dy + dz * dz); if (d < 1.5 || d > 90) return 0; int n = (int) (d * 2); float w = 0; for (int i = 1; i < n - 1; i++) { double u = i / (double) n; int a = (int) Math.floor(ex + dx * u - r.ox), b = (int) Math.floor(ey + dy * u - r.oy), c = (int) Math.floor(ez + dz * u - r.oz); if (a < 0 || b < 0 || c < 0 || a >= LightVolume.W || b >= LightVolume.H || c >= LightVolume.W) continue; if (r.mats[a + b * LightVolume.SY + c * LightVolume.SZ] != 0) w += .5F; } return Math.min(4, w);
    }
    /** Called by the mixin just before a sound starts, on the sound thread. */
    public static void source(int source) {
        if (!active || !ready()) return; boolean rel = AL10.alGetSourcei(source, AL10.AL_SOURCE_RELATIVE) == 1; AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, rel ? EXTEfx.AL_EFFECTSLOT_NULL : slot, 0, EXTEfx.AL_FILTER_NULL); float w = 0; if (!rel) try { float[] x = new float[1], y = new float[1], z = new float[1]; AL10.alGetSource3f(source, AL10.AL_POSITION, x, y, z); w = walls(x[0], y[0], z[0]); } catch (RuntimeException e) { w = 0; }
        if (!rel && (wet || w > 0)) { EXTEfx.alFilterf(low, EXTEfx.AL_LOWPASS_GAIN, wet ? .8F : 1 - .10F * w); EXTEfx.alFilterf(low, EXTEfx.AL_LOWPASS_GAINHF, wet ? .12F : (float) Math.pow(.42, w)); AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, low); } else AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL); AL10.alGetError();
    }
}
