package dev.noclip.client;

import static org.lwjgl.opengl.GL33C.*;

import dev.noclip.*;
import java.io.IOException;
import java.nio.*;
import java.util.*;
import java.lang.Math;
import org.joml.*;
import org.lwjgl.system.MemoryUtil;

/** All models of the mod, drawn with the same light as the walls. */
final class Meshes {
    static final class Mesh {
        final String name; int vao, vbo, ibo, count, tex, nr; boolean ready, asked; final float[] box = new float[6];
        Mesh(String n) { name = n; }
        void ask() {
            if (asked || Pipeline.broken) return; asked = true;
            try {
                ByteBuffer b = ByteBuffer.wrap(GLx.bytes("mesh/" + name + ".msh")).order(ByteOrder.LITTLE_ENDIAN); b.getInt(); int nv = b.getInt(), ni = b.getInt(); for (int i = 0; i < 6; i++) box[i] = b.getFloat(); ByteBuffer v = MemoryUtil.memAlloc(nv * 40), x = MemoryUtil.memAlloc(ni * 4); v.put(b.slice(36, nv * 40)).flip(); x.put(b.slice(36 + nv * 40, ni * 4)).flip(); count = ni;
                int oldV = glGetInteger(GL_VERTEX_ARRAY_BINDING), oldB = glGetInteger(GL_ARRAY_BUFFER_BINDING); vao = glGenVertexArrays(); glBindVertexArray(vao); vbo = glGenBuffers(); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, v, GL_STATIC_DRAW); ibo = glGenBuffers(); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ibo); glBufferData(GL_ELEMENT_ARRAY_BUFFER, x, GL_STATIC_DRAW); MemoryUtil.memFree(v); MemoryUtil.memFree(x);
                at(0, 3, GL_FLOAT, false, 0); at(1, 3, GL_FLOAT, false, 12); at(2, 2, GL_FLOAT, false, 24); glEnableVertexAttribArray(3); glVertexAttribIPointer(3, 4, GL_UNSIGNED_BYTE, 40, 32); at(4, 4, GL_UNSIGNED_BYTE, true, 36);
                if (inst == 0) { inst = glGenBuffers(); glBindBuffer(GL_ARRAY_BUFFER, inst); glBufferData(GL_ARRAY_BUFFER, 64L * MAX, GL_STREAM_DRAW); } glBindBuffer(GL_ARRAY_BUFFER, inst); for (int k = 0; k < 4; k++) { glEnableVertexAttribArray(5 + k); glVertexAttribPointer(5 + k, 4, GL_FLOAT, false, 64, k * 16L); glVertexAttribDivisor(5 + k, 1); }
                glBindVertexArray(oldV); glBindBuffer(GL_ARRAY_BUFFER, oldB);
            } catch (IOException e) { Noclip.LOG.error("mesh {}", name, e); return; }
            boolean png = GLx.class.getResource("/assets/noclip/mesh/" + name + "_a.png") != null;
            GLx.later("mesh/" + name + (png ? "_a.png" : "_a.jpg"), false, p -> { tex = GLx.tex2D(p, false, png); ready = nr != 0; }); GLx.later("mesh/" + name + "_n.jpg", true, p -> { nr = GLx.tex2D(p, true, false); ready = tex != 0; });
        }
        private static void at(int i, int n, int t, boolean norm, long o) { glEnableVertexAttribArray(i); glVertexAttribPointer(i, n, t, norm, 40, o); }
    }
    static final int MAX = 8192; private static int inst; private static final Map<String, Mesh> ALL = new HashMap<>(); private static final Mesh[] PROP = new Mesh[Props.ALL.size()];
    private static int next;
    /** Loads all models one after the other, already in the menu, so that nothing is missing in the first seconds. */
    static void ahead() { while (next < PROP.length && GLx.UPLOADS.size() < 3) { Mesh m = prop(next++); if (!m.asked) { m.ask(); GLx.restore(); return; } } }
    static Mesh get(String n) { return ALL.computeIfAbsent(n, Mesh::new); }
    static Mesh prop(int id) { Mesh m = PROP[id]; if (m == null) m = PROP[id] = get(Props.ALL.get(id).name); return m; }

    /** One thing that code asked to be drawn this frame. matrix: model to world, without the camera taken off. */
    static final class Draw { Mesh mesh; Matrix4f matrix; double x, y, z; Matrix4f[] bones; float r = 1, g = 1, b = 1, glow, soft, wet; float[] ghost; boolean view; float bump = 1; }
    static final List<Draw> QUEUE = new ArrayList<>();
    static Draw add(String mesh, double x, double y, double z, Matrix4f m) { Draw d = new Draw(); d.mesh = get(mesh); d.mesh.ask(); d.x = x; d.y = y; d.z = z; d.matrix = m; QUEUE.add(d); return d; }

    private static final FloatBuffer BUF = MemoryUtil.memAllocFloat(MAX * 16);
    static void put(FloatBuffer b, Matrix4f m, float x, float y, float z, float r, float g, float bl, float a) { b.put(m.m00()).put(m.m10()).put(m.m20()).put(m.m30() + x).put(m.m01()).put(m.m11()).put(m.m21()).put(m.m31() + y).put(m.m02()).put(m.m12()).put(m.m22()).put(m.m32() + z).put(r).put(g).put(bl).put(a); }
    static void flush(GLx.Prog p, Mesh m, FloatBuffer b, int n) {
        if (n == 0 || !m.ready) return; b.flip(); glBindBuffer(GL_ARRAY_BUFFER, inst); glBufferData(GL_ARRAY_BUFFER, 64L * MAX, GL_STREAM_DRAW); glBufferSubData(GL_ARRAY_BUFFER, 0, b); p.tex("uTex", 12, GL_TEXTURE_2D, m.tex); p.tex("uNr", 13, GL_TEXTURE_2D, m.nr); glBindVertexArray(m.vao); glDrawElementsInstanced(GL_TRIANGLES, m.count, GL_UNSIGNED_INT, 0, n);
    }

    /** The furniture of the level. */
    static void props(GLx.Prog p, LightVolume.Result res, Vector3f cam, FrustumIntersection f, boolean decals) {
        if (res == null) return; Matrix4f m = new Matrix4f(); FloatBuffer b = BUF; p.i("uSkin", 0); p.f("uSoft", 0); p.f("uGhost", 0, 0, 0, 0); p.f("uWetSkin", 0);
        for (int id = 0; id < res.props.length; id++) {
            float[] a = res.props[id]; if (a == null) continue; Props.Prop pr = Props.ALL.get(id); if ((pr.alpha < .1F) != decals) continue; Mesh me = prop(id); me.ask(); if (!me.ready) continue; int n = 0; b.clear(); float rad = Math.max(1, Math.max(pr.box[3] - pr.box[0], Math.max(pr.box[4], pr.box[5] - pr.box[2])));
            for (int i = 0; i < a.length && n < MAX; i += 6) {
                float x = a[i] + .5F, y = a[i + 1], z = a[i + 2] + .5F, dx = x - cam.x, dy = y - cam.y, dz = z - cam.z, d = dx * dx + dy * dy + dz * dz; if (d > pr.far * pr.far || !f.testSphere(dx, dy + pr.box[4] * .5F, dz, rad)) continue; float s = a[i + 4]; m.rotationY(a[i + 3]); if (pr.flat > 1.02F) { m.scale(s, s, 1); y += (1 - s) * .5F; } if (pr.pipe) { int v = Math.round(s); m.scale((v & 1) != 0 ? -1 : 1, (v & 2) != 0 ? -1 : 1, 1); if ((v & 2) != 0) y++; } if (pr.sway) { float k = .85F + .35F * s; m.scale(k, k, k); }
                float r = 1, g = 1, bl = 1; if (pr.variants > 1) { int v = (int) (s * 4.99F); r = v == 0 ? .8F : v == 1 ? .1F : v == 2 ? .12F : .9F; g = v == 0 ? .08F : v == 1 ? .25F : v == 2 ? .6F : v == 3 ? .7F : .3F; bl = v == 0 ? .07F : v == 1 ? .85F : v == 2 ? .2F : v == 3 ? .1F : .6F; }
                put(b, m, x, y, z, r, g, bl, pr.glow * a[i + 5] * Pipeline.power); n++;
            }
            p.f("uAlpha", pr.alpha); p.f("uSway", pr.sway ? 1 : 0); p.f("uBump", 1); flush(p, me, b, n);
        }
        p.f("uSway", 0);
    }
    /** Creatures and things in hands. off: the corner of the light box in the world. */
    static void queued(GLx.Prog p, double ox, double oy, double oz, boolean view) {
        for (Draw d : QUEUE) { if (d.view != view || !d.mesh.ready) continue; BUF.clear(); put(BUF, d.matrix, (float) (d.x - ox), (float) (d.y - oy), (float) (d.z - oz), d.r, d.g, d.b, d.glow); p.f("uAlpha", .4F); p.f("uSoft", d.soft); p.f("uWetSkin", d.wet); p.f("uBump", d.bump); float[] g = d.ghost; p.f("uGhost", g == null ? 0 : g[0], g == null ? 0 : g[1], g == null ? 0 : g[2], g == null ? 0 : g[3]); p.i("uSkin", d.bones == null ? 0 : 1); if (d.bones != null) p.bones("uBones", d.bones); flush(p, d.mesh, BUF, 1); }
    }
}
