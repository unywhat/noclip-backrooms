package dev.noclip.client;

import static org.lwjgl.opengl.GL33C.*;

import dev.noclip.*;
import dev.noclip.content.*;
import java.nio.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import org.lwjgl.system.MemoryUtil;

/** A box of 96 x 48 x 96 metres around the camera in which the light of all lamps is worked out, with shadows and bounces. Runs on its own thread. */
final class LightVolume {
    static final int W = 96, H = 48, N = W * W * H, SY = W, SZ = W * H; // index = x + y*W + z*W*H
    private static final int OPAQUE = 1, GLOW = 2, WATER = 4;

    private static final class Sec { byte[] mat = new byte[4096], flag = new byte[4096]; float[] lamps = {}, props = {}; }
    static final class Flick { long seed; int cell, x0, y0, z0, x1, y1, z1; int[] idx; float[] rgb; float shown = 1; }
    static final class Result { int ox, oy, oz; ClientLevel level; ByteBuffer vox, amb, dir, dirV; float[] sum; short[] half; Flick[] flick; float[][] props; float[] eyeAmb; byte[] mats; int voxMat(int c) { return mats[c]; } void free() { for (ByteBuffer b : new ByteBuffer[]{vox, amb, dir, dirV}) if (b != null) MemoryUtil.memFree(b); vox = amb = dir = dirV = null; } }

    private static final Map<Long, Sec> CACHE = new ConcurrentHashMap<>(); private static final Set<Long> DIRTY = ConcurrentHashMap.newKeySet();
    private static volatile Result next; static Result now; static int tVox, tAmb, tDir, tDirV;
    private static volatile ClientLevel level; private static volatile double cx, cy, cz; private static volatile long changed; private static Thread worker; private static final Object BELL = new Object(); static volatile float lastMs;

    static void dirty(int sx, int sy, int sz) { long k = SectionPos.asLong(sx, sy, sz); if (level != null) { DIRTY.add(k); changed = System.nanoTime(); synchronized (BELL) { BELL.notify(); } } }
    static void clear() { level = null; CACHE.clear(); DIRTY.clear(); Result r = next; next = null; if (r != null) r.free(); if (now != null) now = null; }

    /** Every frame, on the render thread. */
    static void frame(ClientLevel l, double x, double y, double z) {
        if (level != l) { clear(); level = l; } cx = x; cy = y; cz = z; if (worker == null) { worker = new Thread(LightVolume::run, "noclip-light"); worker.setDaemon(true); worker.setPriority(4); worker.start(); }
        Result r = next; if (r != null && r.level == l) { next = null; upload(r); now = r; }
        if (now != null) flicker(now, l.getGameTime());
    }

    private static int tex3(int fmt, int f, int t, boolean lin) { int i = glGenTextures(); glBindTexture(GL_TEXTURE_3D, i); glTexImage3D(GL_TEXTURE_3D, 0, fmt, W, H, W, 0, f, t, (ByteBuffer) null); int q = lin ? GL_LINEAR : GL_NEAREST; GLx.params(GL_TEXTURE_3D, q, q, GL_CLAMP_TO_EDGE); return i; }
    private static void upload(Result r) {
        GLx.store(); glActiveTexture(GL_TEXTURE12); if (tVox == 0) { tVox = tex3(GL_RGBA8UI, GL_RGBA_INTEGER, GL_UNSIGNED_BYTE, false); tAmb = tex3(GL_RGBA16F, GL_RGBA, GL_HALF_FLOAT, true); tDir = tex3(GL_RGBA16F, GL_RGBA, GL_HALF_FLOAT, true); tDirV = tex3(GL_RGBA8, GL_RGBA, GL_UNSIGNED_BYTE, true); }
        glBindTexture(GL_TEXTURE_3D, tVox); glTexSubImage3D(GL_TEXTURE_3D, 0, 0, 0, 0, W, H, W, GL_RGBA_INTEGER, GL_UNSIGNED_BYTE, r.vox); glBindTexture(GL_TEXTURE_3D, tAmb); glTexSubImage3D(GL_TEXTURE_3D, 0, 0, 0, 0, W, H, W, GL_RGBA, GL_HALF_FLOAT, r.amb);
        glBindTexture(GL_TEXTURE_3D, tDir); glTexSubImage3D(GL_TEXTURE_3D, 0, 0, 0, 0, W, H, W, GL_RGBA, GL_HALF_FLOAT, r.dir); glBindTexture(GL_TEXTURE_3D, tDirV); glTexSubImage3D(GL_TEXTURE_3D, 0, 0, 0, 0, W, H, W, GL_RGBA, GL_UNSIGNED_BYTE, r.dirV); r.free();
    }
    /** Only the small part around a flickering lamp is sent again. */
    private static void flicker(Result r, long time) {
        ByteBuffer one = null; int done = 0;
        for (Flick f : r.flick) {
            float v = Lamps.flicker(f.seed, time); if (Math.abs(v - f.shown) < .08F) continue; if (++done > 6) break; float d = v - f.shown; f.shown = v; GLx.store(); glActiveTexture(GL_TEXTURE12);
            for (int i = 0; i < f.idx.length; i++) { int k = f.idx[i] * 3; r.sum[k] += f.rgb[i * 3] * d; r.sum[k + 1] += f.rgb[i * 3 + 1] * d; r.sum[k + 2] += f.rgb[i * 3 + 2] * d; }
            int w = f.x1 - f.x0 + 1, h = f.y1 - f.y0 + 1, e = f.z1 - f.z0 + 1; ByteBuffer b = MemoryUtil.memAlloc(w * h * e * 8); for (int z = f.z0; z <= f.z1; z++) for (int y = f.y0; y <= f.y1; y++) for (int x = f.x0; x <= f.x1; x++) { int i = x + y * SY + z * SZ; for (int k = 0; k < 3; k++) b.putShort(Float.floatToFloat16(Math.max(0, r.sum[i * 3 + k]))); b.putShort(r.half[i]); } b.flip();
            glBindTexture(GL_TEXTURE_3D, tDir); glTexSubImage3D(GL_TEXTURE_3D, 0, f.x0, f.y0, f.z0, w, h, e, GL_RGBA, GL_HALF_FLOAT, b); MemoryUtil.memFree(b);
            if (f.cell >= 0) { if (one == null) one = MemoryUtil.memAlloc(4); int c = f.cell; one.clear(); one.put((byte) r.voxMat(c)).put((byte) (OPAQUE | GLOW)).put((byte) (int) (v * 255)).put((byte) 0).flip(); glBindTexture(GL_TEXTURE_3D, tVox); glTexSubImage3D(GL_TEXTURE_3D, 0, c % W, c / SY % H, c / SZ, 1, 1, 1, GL_RGBA_INTEGER, GL_UNSIGNED_BYTE, one); }
        }
        if (one != null) MemoryUtil.memFree(one);
    }

    // ------------------------------------------------------------------ the thread
    private static void run() {
        int ox = 0, oy = 0, oz = 0; ClientLevel done = null; long seen = 0;
        while (true) {
            try {
                ClientLevel l = level; if (l == null || next != null) { Thread.sleep(15); done = l == null ? null : done; continue; }
                int nx = (int) Math.floor(cx / 8 + .5) * 8 - W / 2, ny = (int) Math.floor(cy / 8 + .5) * 8 - H / 2, nz = (int) Math.floor(cz / 8 + .5) * 8 - W / 2; boolean moved = done != l || Math.abs(cx - W / 2.0 - ox) > 7 || Math.abs(cy - H / 2.0 - oy) > 7 || Math.abs(cz - W / 2.0 - oz) > 7; long c = changed;
                if (!moved && (c == seen || System.nanoTime() - c < 40_000_000L && System.nanoTime() - seen < 400_000_000L)) { synchronized (BELL) { BELL.wait(30); } continue; }
                if (!moved) { nx = ox; ny = oy; nz = oz; } long t = System.nanoTime(); seen = c; Result r = build(l, nx, ny, nz); lastMs = (System.nanoTime() - t) / 1e6F; ox = nx; oy = ny; oz = nz; done = l; if (level == l) next = r; else r.free();
            } catch (InterruptedException e) { return; } catch (Throwable e) { Noclip.LOG.error("light", e); try { Thread.sleep(500); } catch (InterruptedException x) { return; } }
        }
    }

    /** The lamps of the quiet rooms always work. This kind of lamp is used nowhere else in these levels. */
    private static boolean quiet(String m, Levels l) { return m.equals("lamp_warm"); }
    private static final float[] TV = {.55F, .75F, 1, 2.6F};
    private static Sec scan(ClientLevel l, int sx, int sy, int sz) {
        LevelChunk c = l.getChunkSource().getChunk(sx, sz, ChunkStatusFull(), false); if (c == null) return null; int i = l.getSectionIndexFromSectionY(sy); if (i < 0 || i >= c.getSectionsCount()) return null; LevelChunkSection s = c.getSection(i); Sec o = new Sec(); if (s.hasOnlyAir()) return o; float[] lamps = new float[64], props = new float[64]; int nl = 0, np = 0; Levels lv = Levels.of(l);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            BlockState b; try { b = s.getBlockState(x, y, z); } catch (RuntimeException e) { continue; } if (b.isAir()) continue; int k = x + (y << 4) + (z << 8); int wx = sx * 16 + x, wy = sy * 16 + y, wz = sz * 16 + z;
            if (b.getBlock() instanceof MatBlock m) { o.mat[k] = (byte) m.mat.id(); o.flag[k] = OPAQUE; float[] q = m.mat.light(); if (q != null) { o.flag[k] |= GLOW; if (nl + 11 > lamps.length) lamps = Arrays.copyOf(lamps, nl * 2 + 11); nl = lamp(lamps, nl, wx + .5F, wy - .02F, wz + .5F, q[0] * q[3], q[1] * q[3], q[2] * q[3], 1, lv == null ? 1 : quiet(m.mat.name(), lv) && !Lamps.out(wx, wz) ? 1 : Lamps.kind(p.set(wx, wy, wz), lv), k); } }
            else if (b.getBlock() instanceof PropBlock pb) {
                float yaw = pb.yaw(b); float h = Lamps.hash(p.set(wx, wy, wz).asLong(), 9); float[] q = pb.prop.light; boolean tv = pb.prop.name.equals("television") && b.getValue(PropBlock.USED); if (tv) q = TV; int kind = 1; if (q != null) { kind = tv ? 2 : pb.prop.name.equals("exit_sign") || lv == null ? 1 : Lamps.kind(p, lv); float cs = (float) Math.cos(yaw), sn = (float) Math.sin(yaw), ax = pb.prop.at[0], az = pb.prop.at[2]; if (nl + 11 > lamps.length) lamps = Arrays.copyOf(lamps, nl * 2 + 11); nl = lamp(lamps, nl, wx + .5F + ax * cs + az * sn, wy + pb.prop.at[1], wz + .5F - ax * sn + az * cs, q[0] * q[3], q[1] * q[3], q[2] * q[3], pb.prop.down ? 1 : 0, kind, -1); }
                if (np + 6 > props.length) props = Arrays.copyOf(props, np * 2 + 6); props[np++] = Float.intBitsToFloat(pb.prop.id << 12 | k); props[np++] = 0; props[np++] = 0; props[np++] = yaw; props[np++] = h; props[np++] = kind == 0 ? 0 : 1;
            } else {
                if (b.getBlock() instanceof WaterBlock || !b.getFluidState().isEmpty()) o.flag[k] = WATER; else if (b.canOcclude() && b.isSolidRender(l, p.set(wx, wy, wz))) o.flag[k] = OPAQUE; int e = b.getLightEmission(l, p.set(wx, wy, wz)); if (e > 0) { if (nl + 11 > lamps.length) lamps = Arrays.copyOf(lamps, nl * 2 + 11); float g = e / 15F * 3.2F; nl = lamp(lamps, nl, wx + .5F, wy + .6F, wz + .5F, g, g * .62F, g * .3F, 0, 1, -1); }
            }
        }
        o.lamps = Arrays.copyOf(lamps, nl); o.props = Arrays.copyOf(props, np); return o;
    }
    private static net.minecraft.world.level.chunk.status.ChunkStatus ChunkStatusFull() { return net.minecraft.world.level.chunk.status.ChunkStatus.FULL; }
    private static int lamp(float[] a, int n, float x, float y, float z, float r, float g, float b, int down, int kind, int cell) { a[n] = x; a[n + 1] = y; a[n + 2] = z; a[n + 3] = r; a[n + 4] = g; a[n + 5] = b; a[n + 6] = down; a[n + 7] = kind; a[n + 8] = cell; return n + 11; }

    private static float[] amb = new float[N * 3], tmp = new float[N * 3], dv = new float[N * 3], inj = new float[N * 3];
    private static Result build(ClientLevel l, int ox, int oy, int oz) {
        byte[] mat = new byte[N], flag = new byte[N], str = new byte[N]; List<float[]> lamps = new ArrayList<>(); int[] cnt = new int[Props.ALL.size()]; List<Sec> secs = new ArrayList<>(); List<int[]> at = new ArrayList<>(); Set<Long> used = new HashSet<>(); Levels lv = Levels.of(l); boolean open = lv != null && lv.outdoor; 
        for (int sz = oz >> 4; sz <= oz + W - 1 >> 4; sz++) for (int sx = ox >> 4; sx <= ox + W - 1 >> 4; sx++) for (int sy = oy + H - 1 >> 4; sy >= oy >> 4; sy--) {
            long k = SectionPos.asLong(sx, sy, sz); used.add(k); if (DIRTY.remove(k)) CACHE.remove(k); Sec s = CACHE.get(k); if (s == null) { s = scan(l, sx, sy, sz); if (s == null) continue; if (level == l) CACHE.put(k, s); } int bx = sx * 16 - ox, by = sy * 16 - oy, bz = sz * 16 - oz;
            for (int z = Math.max(0, -bz); z < 16 && bz + z < W; z++) for (int y = Math.max(0, -by); y < 16 && by + y < H; y++) for (int x = Math.max(0, -bx); x < 16 && bx + x < W; x++) { int a = x + (y << 4) + (z << 8), i = bx + x + (by + y) * SY + (bz + z) * SZ; mat[i] = s.mat[a]; flag[i] = s.flag[a]; }
            for (int i = 0; i < s.lamps.length; i += 11) { float[] q = Arrays.copyOfRange(s.lamps, i, i + 9); q[0] -= ox; q[1] -= oy; q[2] -= oz; if (q[0] > 0 && q[1] > 0 && q[2] > 0 && q[0] < W && q[1] < H && q[2] < W) lamps.add(q); }
            for (int i = 0; i < s.props.length; i += 6) cnt[Float.floatToRawIntBits(s.props[i]) >> 12]++; if (s.props.length > 0) { secs.add(s); at.add(new int[]{sx, sy, sz}); }
        }
        if (CACHE.size() > 1200) CACHE.keySet().retainAll(used);
        Result r = new Result(); r.ox = ox; r.oy = oy; r.oz = oz; r.level = l; r.props = new float[cnt.length][]; for (int i = 0; i < cnt.length; i++) if (cnt[i] > 0) { r.props[i] = new float[cnt[i] * 6]; cnt[i] = 0; }
        Set<Integer> taken = new HashSet<>(); for (int q = 0; q < secs.size(); q++) { float[] a = secs.get(q).props; int[] c = at.get(q); for (int i = 0; i < a.length; i += 6) { int v = Float.floatToRawIntBits(a[i]); if (Props.ALL.get(v >> 12).flat > 0) taken.add(c[0] * 16 - ox + (v & 15) + (c[1] * 16 - oy + (v >> 4 & 15)) * 1000 + (c[2] * 16 - oz + (v >> 8 & 15)) * 1000000); } }
        for (int q = 0; q < secs.size(); q++) { float[] a = secs.get(q).props; int[] c = at.get(q); for (int i = 0; i < a.length; i += 6) { int v = Float.floatToRawIntBits(a[i]), id = v >> 12; float[] o = r.props[id]; int n = cnt[id]++ * 6; o[n] = c[0] * 16 - ox + (v & 15); o[n + 1] = c[1] * 16 - oy + (v >> 4 & 15); o[n + 2] = c[2] * 16 - oz + (v >> 8 & 15); o[n + 3] = a[i + 3]; o[n + 4] = a[i + 4]; o[n + 5] = a[i + 5]; if (Props.ALL.get(id).flat > 1.02F) fit(flag, taken, Props.ALL.get(id).flat, o, n); } }
        pipes(flag, r);
        // --- direct light
        float[] sum = new float[N * 3], dv = LightVolume.dv; Arrays.fill(dv, 0); List<Flick> fl = new ArrayList<>(); int many = lamps.size(); float cap = many > 1400 ? 8.5F : many > 700 ? 10.5F : 14;
        for (float[] q : lamps) {
            int lx = (int) q[0], ly = (int) q[1], lz = (int) q[2], kind = (int) q[7]; int cell = q[8] >= 0 ? lx + Math.min(H - 1, (int) Math.floor(q[1] + .5F)) * SY + lz * SZ : -1; if (cell >= 0) str[cell] = (byte) (kind == 0 ? 0 : 255); if (kind == 0) continue; float pw = Math.max(q[3], Math.max(q[4], q[5])); int R = (int) Math.min(pw > 10 ? 20 : cap, 5 + pw * 1.6F); boolean down = q[6] > 0;
            Flick f = null; int[] fi = null; float[] fc = null; int fn = 0; if (kind == 2) { f = new Flick(); f.seed = Lamps.hashSeed(lx + ox, ly + oy, lz + oz); f.cell = cell; fi = new int[1024]; fc = new float[3072]; f.x0 = f.y0 = f.z0 = 999; f.x1 = f.y1 = f.z1 = -1; }
            for (int z = Math.max(0, lz - R); z <= Math.min(W - 1, lz + R); z++) for (int x = Math.max(0, lx - R); x <= Math.min(W - 1, lx + R); x++) { float dx = q[0] - x - .5F, dz = q[2] - z - .5F, h2 = dx * dx + dz * dz; if (h2 > R * R) continue; for (int y = Math.max(0, ly - R); y <= Math.min(H - 1, down ? ly : ly + R); y++) {
                int i = x + y * SY + z * SZ; if ((flag[i] & OPAQUE) != 0) continue; float dy = q[1] - y - .5F, d2 = h2 + dy * dy; if (d2 > R * R) continue; float d = (float) Math.sqrt(d2), fade = 1 - d / R, co = down ? Math.max(0, dy / Math.max(d, .01F)) * .9F + .1F : 1, e = co / (d2 * .55F + .8F) * Math.min(1, fade * 2.2F); if (e < .0012F || !sees(flag, x + .5F, y + .5F, z + .5F, q[0], q[1] - (down ? .05F : 0), q[2], d)) continue;
                float a = q[3] * e, b = q[4] * e, c = q[5] * e, w = (a + b + c) / Math.max(d, .3F); sum[i * 3] += a; sum[i * 3 + 1] += b; sum[i * 3 + 2] += c; dv[i * 3] += dx * w; dv[i * 3 + 1] += dy * w; dv[i * 3 + 2] += dz * w;
                if (f != null) { if (fn == fi.length) { fi = Arrays.copyOf(fi, fn * 2); fc = Arrays.copyOf(fc, fn * 6); } fi[fn] = i; fc[fn * 3] = a; fc[fn * 3 + 1] = b; fc[fn * 3 + 2] = c; fn++; f.x0 = Math.min(f.x0, x); f.y0 = Math.min(f.y0, y); f.z0 = Math.min(f.z0, z); f.x1 = Math.max(f.x1, x); f.y1 = Math.max(f.y1, y); f.z1 = Math.max(f.z1, z); }
            } }
            if (f != null && fn > 0) { f.idx = Arrays.copyOf(fi, fn); f.rgb = Arrays.copyOf(fc, fn * 3); fl.add(f); }
        }
        // --- bounced light: every air cell mixes with its neighbours, walls give back their colour
        int[] air = new int[N]; int na = 0; boolean[] sky = open ? new boolean[N] : null; float[] so = lv == null ? new float[3] : lv.sky; Arrays.fill(inj, 0);
        if (open) for (int z = 0; z < W; z++) for (int x = 0; x < W; x++) for (int y = H - 1; y >= 0; y--) { int i = x + y * SY + z * SZ; if ((flag[i] & OPAQUE) != 0) break; sky[i] = true; }
        int[] off = {1, -1, SY, -SY, SZ, -SZ}; float[] al = new float[(Mats.ALL.size() + 1) * 3]; Arrays.fill(al, .3F); for (Mats.Mat m : Mats.ALL) for (int k = 0; k < 3; k++) al[m.id() * 3 + k] = Math.min(.85F, m.avg()[k] * 1.15F);
        float[] amb = LightVolume.amb, tmp = LightVolume.tmp;
        for (int z = 0; z < W; z++) for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int i = x + y * SY + z * SZ; if ((flag[i] & OPAQUE) != 0) continue; air[na++] = i; for (int k = 0; k < 6; k++) { if (edge(x, y, z, k)) continue; int j = i + off[k]; if ((flag[j] & OPAQUE) != 0) { int m = (mat[j] & 255) * 3; for (int c = 0; c < 3; c++) inj[i * 3 + c] += al[m + c] * sum[i * 3 + c] * .30F; } } for (int c = 0; c < 3; c++) { amb[i * 3 + c] = sky != null && sky[i] ? so[c] : inj[i * 3 + c]; } }
        int rounds = na > 260000 ? 8 : na > 120000 ? 14 : 24;
        for (int t = 0; t < rounds; t++) {
            for (int n = 0; n < na; n++) { int i = air[n], x = i % W, y = i / SY % H, z = i / SZ; if (sky != null && sky[i]) { for (int c = 0; c < 3; c++) tmp[i * 3 + c] = so[c]; continue; } float a = 0, b = 0, g = 0; for (int k = 0; k < 6; k++) { if (edge(x, y, z, k)) { a += amb[i * 3] * .8F; b += amb[i * 3 + 1] * .8F; g += amb[i * 3 + 2] * .8F; continue; } int j = i + off[k]; if ((flag[j] & OPAQUE) != 0) { int m = (mat[j] & 255) * 3; a += amb[i * 3] * al[m]; b += amb[i * 3 + 1] * al[m + 1]; g += amb[i * 3 + 2] * al[m + 2]; } else { a += amb[j * 3]; b += amb[j * 3 + 1]; g += amb[j * 3 + 2]; } }
                tmp[i * 3] = inj[i * 3] + a * .161F; tmp[i * 3 + 1] = inj[i * 3 + 1] + b * .161F; tmp[i * 3 + 2] = inj[i * 3 + 2] + g * .161F; }
            float[] s = amb; amb = tmp; tmp = s;
        }
        LightVolume.amb = amb; LightVolume.tmp = tmp;
        // --- pack
        r.vox = MemoryUtil.memAlloc(N * 4); r.amb = MemoryUtil.memAlloc(N * 8); r.dir = MemoryUtil.memAlloc(N * 8); r.dirV = MemoryUtil.memAlloc(N * 4); r.half = new short[N]; r.mats = mat; short one = Float.floatToFloat16(1); ShortBuffer A = r.amb.asShortBuffer(), D = r.dir.asShortBuffer();
        for (int i = 0; i < N; i++) {
            r.vox.put(i * 4, mat[i]).put(i * 4 + 1, flag[i]).put(i * 4 + 2, str[i]).put(i * 4 + 3, (byte) 0); if ((flag[i] & OPAQUE) != 0) { A.put(i * 4, (short) 0).put(i * 4 + 1, (short) 0).put(i * 4 + 2, (short) 0).put(i * 4 + 3, (short) 0); D.put(i * 4, (short) 0).put(i * 4 + 1, (short) 0).put(i * 4 + 2, (short) 0).put(i * 4 + 3, (short) 0); r.dirV.putInt(i * 4, 0x80808080); continue; }
            int k = i * 3; A.put(i * 4, Float.floatToFloat16(amb[k])).put(i * 4 + 1, Float.floatToFloat16(amb[k + 1])).put(i * 4 + 2, Float.floatToFloat16(amb[k + 2])).put(i * 4 + 3, one); D.put(i * 4, Float.floatToFloat16(sum[k])).put(i * 4 + 1, Float.floatToFloat16(sum[k + 1])).put(i * 4 + 2, Float.floatToFloat16(sum[k + 2])).put(i * 4 + 3, one); r.half[i] = one;
            float w = sum[k] + sum[k + 1] + sum[k + 2]; w = w > 1e-5F ? 127 / w : 0; r.dirV.put(i * 4, (byte) (int) (128 + dv[k] * w)).put(i * 4 + 1, (byte) (int) (128 + dv[k + 1] * w)).put(i * 4 + 2, (byte) (int) (128 + dv[k + 2] * w)).put(i * 4 + 3, (byte) 0);
        }
        r.sum = sum; r.flick = fl.toArray(new Flick[0]); r.eyeAmb = new float[N]; for (int n = 0; n < na; n++) { int i = air[n], k = i * 3; r.eyeAmb[i] = amb[k] * .3F + amb[k + 1] * .59F + amb[k + 2] * .11F + (sum[k] * .3F + sum[k + 1] * .59F + sum[k + 2] * .11F) * .6F; } return r;
    }
    static volatile int bridged, bent, loose; private static final String[] PIPES = {"pipe_big", "pipe_mid", "pipe_bundle", "cables"};
    private static int cell(int x, int y, int z) { return x + y * 1000 + z * 1000000; }
    private static void add(Map<Integer, List<float[]>> m, int id, int x, int y, int z, float yaw, int mirror) { m.computeIfAbsent(id, k -> new ArrayList<>()).add(new float[]{x, y, z, yaw, mirror, 1}); }
    /** No pipe ends in the air: small gaps are closed, and every other end turns into the ceiling or the floor. Single pieces are left out. */
    private static void pipes(byte[] flag, Result r) {
        Map<Integer, Integer> at = new HashMap<>(); Map<Integer, List<float[]>> out = new HashMap<>(); int nb = 0, ne = 0, nl = 0; for (int k = 0; k < PIPES.length; k++) { float[] a = r.props[Props.get(PIPES[k]).id]; if (a != null) for (int i = 0; i < a.length; i += 6) at.put(cell((int) a[i], (int) a[i + 1], (int) a[i + 2]), k * 2 + (Math.abs(Math.cos(a[i + 3])) > .5 ? 0 : 1)); }
        for (int axis = 0; axis < 2; axis++) for (var e : List.copyOf(at.entrySet())) {
            int v = e.getValue(), c = e.getKey(), x = c % 1000, y = c / 1000 % 1000, z = c / 1000000; if (v < 0 || v % 2 != axis) continue; int id = Props.get(PIPES[v / 2]).id, end = 0, open = 0; float yaw = axis == 0 ? 0 : (float) Math.PI / 2;
            for (int d = 1; d >= -1; d -= 2) { int sx = axis == 0 ? d : 0, sz = axis == 0 ? 0 : -d; boolean ok = false; int gap = 0; for (int n = 1; n <= 6 && !ok; n++) { int X = x + sx * n, Z = z + sz * n; if (X < 0 || Z < 0 || X >= W || Z >= W) ok = true; else if (solid(flag, X, y, Z)) { ok = n == 1; break; } else { Integer o = at.get(cell(X, y, Z)); if (o != null && (o == v || o == -1 - v)) { ok = true; gap = n - 1; } else if (o != null && (o >= 0 ? o / 2 : (-1 - o) / 2) != 3) break; } }
                if (!ok) { open++; end = d; } else for (int n = 1; n <= gap; n++) { int X = x + sx * n, Z = z + sz * n; if (at.putIfAbsent(cell(X, y, Z), -1 - v) == null) { add(out, id, X, y, Z, yaw, 0); nb++; } } }
            if (open == 0) { add(out, id, x, y, z, yaw, 0); continue; } if (open == 2) continue;
            int up = 1, dn = 1; while (up < 50 && y + up < H && !solid(flag, x, y + up, z)) up++; while (dn < 50 && y - dn >= 0 && !solid(flag, x, y - dn, z)) dn++; boolean roof = y + up < H && up < 50, base = v / 2 < 2 && y - dn >= 0 && dn < 50; if (!roof && !base) { add(out, id, x, y, z, yaw, 0); nl++; continue; }
            boolean down = !roof || base && dn < up; int m = (end < 0 ? 1 : 0) | (down ? 2 : 0); add(out, Props.get(PIPES[v / 2] + "_e").id, x, y, z, yaw, m); ne++; for (int n = 1; n < (down ? dn : up); n++) add(out, Props.get(PIPES[v / 2] + "_v").id, x, down ? y - n : y + n, z, yaw, m & 1);
        }
        int uid = Props.get("pipe_up").id; float[] a = r.props[uid]; if (a != null) { Set<Integer> have = new HashSet<>(); for (int i = 0; i < a.length; i += 6) { int x = (int) a[i], z = (int) a[i + 2]; for (int s = -1; s <= 1; s += 2) for (int y = (int) a[i + 1] + (s < 0 ? 0 : 1); y >= 0 && y < H && !solid(flag, x, y, z); y += s) if (have.add(cell(x, y, z))) add(out, uid, x, y, z, 0, 0); } }
        for (String s : PIPES) r.props[Props.get(s).id] = null; for (var e : out.entrySet()) { float[] f = new float[e.getValue().size() * 6]; int n = 0; for (float[] q : e.getValue()) { System.arraycopy(q, 0, f, n, 6); n += 6; } r.props[e.getKey()] = f; } bridged = nb; bent = ne; loose = nl;
    }
    /** Things painted on a wall are moved, or made smaller, until all of them is on the wall. */
    private static void fit(byte[] flag, Set<Integer> taken, float w, float[] o, int n) {
        int x = (int) o[n], y = (int) o[n + 1], z = (int) o[n + 2]; float c = (float) Math.cos(o[n + 3]), s = (float) Math.sin(o[n + 3]); int rx = Math.round(c), rz = Math.round(-s), bx = Math.round(-s), bz = Math.round(-c); float hi = .5F, lo = -.5F; for (int i = 1; i <= 2 && !taken.contains(x + rx * i + y * 1000 + (z + rz * i) * 1000000) && wall(flag, x + rx * i, y, z + rz * i, bx, bz); i++) hi++; for (int i = 1; i <= 2 && !taken.contains(x - rx * i + y * 1000 + (z - rz * i) * 1000000) && wall(flag, x - rx * i, y, z - rz * i, bx, bz); i++) lo--;
        float k = Math.min(1, (hi - lo) / w), m = Math.max(lo + w * k / 2, Math.min(hi - w * k / 2, 0)); o[n] += rx * m; o[n + 2] += rz * m; o[n + 4] = k;
    }
    private static boolean wall(byte[] flag, int x, int y, int z, int bx, int bz) { return !solid(flag, x, y, z) && solid(flag, x + bx, y, z + bz); }
    private static boolean solid(byte[] flag, int x, int y, int z) { return x >= 0 && y >= 0 && z >= 0 && x < W && y < H && z < W && (flag[x + y * SY + z * SZ] & OPAQUE) != 0; }
    private static boolean edge(int x, int y, int z, int k) { return switch (k) { case 0 -> x == W - 1; case 1 -> x == 0; case 2 -> y == H - 1; case 3 -> y == 0; case 4 -> z == W - 1; default -> z == 0; }; }
    private static boolean sees(byte[] flag, float ax, float ay, float az, float bx, float by, float bz, float L) {
        float dx = (bx - ax) / L, dy = (by - ay) / L, dz = (bz - az) / L; int x = (int) ax, y = (int) ay, z = (int) az, sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1; float ix = 1 / Math.max(Math.abs(dx), 1e-5F), iy = 1 / Math.max(Math.abs(dy), 1e-5F), iz = 1 / Math.max(Math.abs(dz), 1e-5F), tx = .5F * ix, ty = .5F * iy, tz = .5F * iz;
        for (int i = 0; i < 60; i++) { if (tx < ty && tx < tz) { if (tx > L) return true; x += sx; tx += ix; } else if (ty < tz) { if (ty > L) return true; y += sy; ty += iy; } else { if (tz > L) return true; z += sz; tz += iz; } if (x < 0 || y < 0 || z < 0 || x >= W || y >= H || z >= W) return true; if ((flag[x + y * SY + z * SZ] & OPAQUE) != 0) return false; } return true;
    }
    /** How bright it is at a place, 0 when nobody knows. */
    static float brightness(double x, double y, double z) { Result r = now; if (r == null) return 0; int a = (int) Math.floor(x - r.ox), b = (int) Math.floor(y - r.oy), c = (int) Math.floor(z - r.oz); return a < 0 || b < 0 || c < 0 || a >= W || b >= H || c >= W ? 0 : r.eyeAmb[a + b * SY + c * SZ]; }
}
