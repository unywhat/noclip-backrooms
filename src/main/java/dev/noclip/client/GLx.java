package dev.noclip.client;

import static org.lwjgl.opengl.GL33C.*;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.BufferUploader;
import dev.noclip.Noclip;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.renderer.GameRenderer;
import java.lang.Math;
import org.joml.*;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;

/** Small helpers around OpenGL: programs, pictures, meshes. */
final class GLx {
    static final int DXT1 = 0x83F0, DXT1A = 0x83F1, DXT5 = 0x83F3;

    static byte[] bytes(String path) throws IOException { try (InputStream in = GLx.class.getResourceAsStream("/assets/noclip/" + path)) { if (in == null) throw new FileNotFoundException(path); return in.readAllBytes(); } }
    static String text(String path) { try { return new String(bytes(path), StandardCharsets.UTF_8); } catch (IOException e) { throw new UncheckedIOException(e); } }

    static final class Prog {
        final int id; private final Map<String, Integer> at = new HashMap<>(); private static final FloatBuffer FB = BufferUtils.createFloatBuffer(16 * 40);
        Prog(String v, String f) {
            id = glCreateProgram(); int a = compile(GL_VERTEX_SHADER, v, text("glsl/" + v)), b = compile(GL_FRAGMENT_SHADER, f, text("glsl/common.glsl") + "\n#line 1\n" + text("glsl/" + f)); glAttachShader(id, a); glAttachShader(id, b); glLinkProgram(id);
            if (glGetProgrami(id, GL_LINK_STATUS) == 0) throw new IllegalStateException(f + ": " + glGetProgramInfoLog(id)); glDeleteShader(a); glDeleteShader(b);
        }
        private static int compile(int t, String n, String s) { int i = glCreateShader(t); glShaderSource(i, s); glCompileShader(i); if (glGetShaderi(i, GL_COMPILE_STATUS) == 0) throw new IllegalStateException(n + ": " + glGetShaderInfoLog(i)); return i; }
        int loc(String n) { return at.computeIfAbsent(n, k -> glGetUniformLocation(id, k)); }
        void use() { glUseProgram(id); }
        void i(String n, int v) { glUniform1i(loc(n), v); } void f(String n, float v) { glUniform1f(loc(n), v); } void f(String n, float x, float y) { glUniform2f(loc(n), x, y); }
        void f(String n, float x, float y, float z) { glUniform3f(loc(n), x, y, z); } void f(String n, float[] c) { glUniform3f(loc(n), c[0], c[1], c[2]); } void f(String n, float x, float y, float z, float w) { glUniform4f(loc(n), x, y, z, w); }
        void v4(String n, float[] v, int count) { if (count > 0) { FloatBuffer b = MemoryUtil.memAllocFloat(count * 4); b.put(v, 0, count * 4).flip(); glUniform4fv(loc(n), b); MemoryUtil.memFree(b); } }
        void m(String n, Matrix4f m) { FB.clear(); m.get(FB); FB.limit(16); glUniformMatrix4fv(loc(n), false, FB); }
        void bones(String n, Matrix4f[] m) { FB.clear(); for (int i = 0; i < m.length; i++) m[i].get(i * 16, FB); FB.limit(m.length * 16); glUniformMatrix4fv(loc(n), false, FB); }
        void tex(String n, int unit, int target, int tex) { glActiveTexture(GL_TEXTURE0 + unit); glBindTexture(target, tex); glUniform1i(loc(n), unit); }
    }

    /** A colour picture to draw into. */
    static final class Target {
        int tex, fbo, w, h; final int fmt; Target(int fmt) { this.fmt = fmt; }
        void size(int w, int h) {
            if (w == this.w && h == this.h) return; free(); this.w = w; this.h = h; tex = glGenTextures(); glBindTexture(GL_TEXTURE_2D, tex); glTexImage2D(GL_TEXTURE_2D, 0, fmt, w, h, 0, GL_RGBA, GL_FLOAT, (ByteBuffer) null); params(GL_TEXTURE_2D, GL_LINEAR, GL_LINEAR, GL_CLAMP_TO_EDGE);
            fbo = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, tex, 0);
        }
        void bind() { glBindFramebuffer(GL_FRAMEBUFFER, fbo); glViewport(0, 0, w, h); }
        void free() { if (tex != 0) { glDeleteTextures(tex); glDeleteFramebuffers(fbo); tex = fbo = 0; } }
    }
    static void params(int t, int min, int mag, int wrap) { glTexParameteri(t, GL_TEXTURE_MIN_FILTER, min); glTexParameteri(t, GL_TEXTURE_MAG_FILTER, mag); glTexParameteri(t, GL_TEXTURE_WRAP_S, wrap); glTexParameteri(t, GL_TEXTURE_WRAP_T, wrap); if (t == GL_TEXTURE_3D) glTexParameteri(t, GL_TEXTURE_WRAP_R, wrap); }

    // ---- pictures are read by helpers in the background and handed to the graphics card a few per frame
    record Pic(int w, int h, ByteBuffer[] mips) { void free() { for (ByteBuffer b : mips) MemoryUtil.memFree(b); } }
    private static final ExecutorService READ = Executors.newFixedThreadPool(3, r -> { Thread t = new Thread(r, "noclip-pictures"); t.setDaemon(true); t.setPriority(3); return t; });
    static final Queue<Runnable> UPLOADS = new ConcurrentLinkedQueue<>();
    private static final Semaphore ROOM = new Semaphore(8);
    static boolean s3tc() { return GL.getCapabilities().GL_EXT_texture_compression_s3tc; }

    /** normal: turns nx ny rough into rough ny - nx, which survives compression better. */
    static Pic read(String path, boolean normal) throws IOException {
        byte[] b = bytes(path); ByteBuffer in = MemoryUtil.memAlloc(b.length); in.put(b).flip(); int[] w = {0}, h = {0}, c = {0}; ByteBuffer px = STBImage.stbi_load_from_memory(in, w, h, c, 4); MemoryUtil.memFree(in); if (px == null) throw new IOException(path + ": " + STBImage.stbi_failure_reason());
        int W = w[0], H = h[0], n = 1; while ((Math.max(W, H) >> n) > 0) n++; ByteBuffer[] m = new ByteBuffer[n]; m[0] = MemoryUtil.memAlloc(W * H * 4); IntBuffer s = px.asIntBuffer(), d = m[0].asIntBuffer();
        if (normal) for (int i = 0; i < W * H; i++) { int v = s.get(i); d.put(i, v >> 16 & 255 | v & 0xFF00 | 0x800000 | (v & 255) << 24); } else MemoryUtil.memCopy(px, m[0]); STBImage.stbi_image_free(px);
        for (int l = 1; l < n; l++) { int pw = Math.max(1, W >> l - 1), ph = Math.max(1, H >> l - 1), q = Math.max(1, W >> l), r = Math.max(1, H >> l); ByteBuffer a = m[l - 1], o = MemoryUtil.memAlloc(q * r * 4); for (int y = 0; y < r; y++) for (int x = 0; x < q; x++) { int x0 = Math.min(x * 2, pw - 1), x1 = Math.min(x * 2 + 1, pw - 1), y0 = Math.min(y * 2, ph - 1) * pw, y1 = Math.min(y * 2 + 1, ph - 1) * pw; for (int k = 0; k < 4; k++) o.put((y * q + x) * 4 + k, (byte) ((a.get((y0 + x0) * 4 + k) & 255) + (a.get((y0 + x1) * 4 + k) & 255) + (a.get((y1 + x0) * 4 + k) & 255) + (a.get((y1 + x1) * 4 + k) & 255) + 2 >> 2)); } m[l] = o; }
        return new Pic(W, H, m);
    }
    static void later(String path, boolean normal, java.util.function.Consumer<Pic> up) {
        READ.execute(() -> { ROOM.acquireUninterruptibly(); try { Pic p = read(path, normal); UPLOADS.add(() -> { try { up.accept(p); } finally { p.free(); ROOM.release(); } }); } catch (Throwable t) { ROOM.release(); Noclip.LOG.error("picture {}", path, t); } });
    }
    /** Called every frame. */
    static void pump(double ms) { if (UPLOADS.isEmpty()) return; long end = System.nanoTime() + (long) (ms * 1e6); int old = glGetInteger(GL_TEXTURE_BINDING_2D); store(); Runnable r; while ((r = UPLOADS.poll()) != null) { r.run(); if (System.nanoTime() > end) break; } glBindTexture(GL_TEXTURE_2D, old); }
    static void store() { glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0); glPixelStorei(GL_UNPACK_ROW_LENGTH, 0); glPixelStorei(GL_UNPACK_SKIP_PIXELS, 0); glPixelStorei(GL_UNPACK_SKIP_ROWS, 0); glPixelStorei(GL_UNPACK_SKIP_IMAGES, 0); glPixelStorei(GL_UNPACK_IMAGE_HEIGHT, 0); glPixelStorei(GL_UNPACK_ALIGNMENT, 4); }
    static void aniso(int t) { if (GL.getCapabilities().GL_EXT_texture_filter_anisotropic) glTexParameterf(t, 0x84FE, 8); }

    static int tex2D(Pic p, boolean normal, boolean alpha) {
        int t = glGenTextures(); glBindTexture(GL_TEXTURE_2D, t); int f = !s3tc() ? GL_RGBA8 : normal || alpha ? DXT5 : DXT1; for (int l = 0; l < p.mips.length; l++) glTexImage2D(GL_TEXTURE_2D, l, f, Math.max(1, p.w >> l), Math.max(1, p.h >> l), 0, GL_RGBA, GL_UNSIGNED_BYTE, p.mips[l]);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, p.mips.length - 1); params(GL_TEXTURE_2D, GL_LINEAR_MIPMAP_LINEAR, GL_LINEAR, GL_REPEAT); aniso(GL_TEXTURE_2D); return t;
    }

    /** Puts everything back the way the game expects it. */
    static void restore() {
        for (int u = 11; u >= 0; u--) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(GL_TEXTURE_3D, 0); glBindTexture(GL_TEXTURE_2D_ARRAY, 0); GlStateManager._activeTexture(GL_TEXTURE0 + u); GlStateManager._bindTexture(1); GlStateManager._bindTexture(0); }
        for (int u = 12; u < 16; u++) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(GL_TEXTURE_3D, 0); glBindTexture(GL_TEXTURE_2D_ARRAY, 0); glBindTexture(GL_TEXTURE_2D, 0); } glActiveTexture(GL_TEXTURE0);
        glBindVertexArray(0); BufferUploader.invalidate(); glUseProgram(0); var s = GameRenderer.getPositionShader(); if (s != null) s.clear();
    }
}
