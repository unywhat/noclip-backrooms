import moderngl, numpy as np
from PIL import Image
class View:
    def __init__(s, w=360):
        s.c = moderngl.create_standalone_context(backend='egl'); s.w = w; s.f = s.c.framebuffer([s.c.renderbuffer((w*2, w*2), 4)], s.c.depth_renderbuffer((w*2, w*2)))
        s.p = s.c.program(vertex_shader='''#version 330
in vec3 p;in vec3 n;in vec2 t;uniform mat4 m;out vec3 N;out vec2 T;out vec3 P;void main(){gl_Position=m*vec4(p,1);N=n;T=t;P=p;}''', fragment_shader='''#version 330
in vec3 N;in vec2 T;in vec3 P;uniform sampler2D x;uniform vec3 L;uniform float cut;out vec4 o;void main(){vec4 a=texture(x,T);if(a.a<cut)discard;vec3 n=normalize(N);if(!gl_FrontFacing)n=-n;float d=max(dot(n,L),0.)*.9+.25+.2*max(dot(n,vec3(-.7,.2,-.5)),0.);o=vec4(pow(pow(a.rgb,vec3(2.2))*d*1.6,vec3(1/2.2)),1);}''')
    def shot(s, p, n, t, tri, tex, yaw=.7, pitch=.35, bg=(0, 0, 0, 0), cut=.3, fit=None, center=None):
        c = s.c; lo, hi = p.min(0), p.max(0); ce = (lo+hi)/2 if center is None else np.array(center); r = np.linalg.norm(hi-lo)/2 if fit is None else fit
        cy, sy, cp, sp = np.cos(yaw), np.sin(yaw), np.cos(pitch), np.sin(pitch)
        z = np.array([sy*cp, sp, cy*cp]); x = np.array([cy, 0, -sy]); y = np.cross(z, x); R = np.stack([x, y, z]); M = np.eye(4); M[:3, :3] = R/r*np.array([[1], [1], [-.4]]); M[:3, 3] = -M[:3, :3]@ce
        im = tex if tex.dtype == np.uint8 else (tex*255).astype('u1'); T = c.texture((im.shape[1], im.shape[0]), im.shape[2], im.tobytes()); T.build_mipmaps(); T.use(0)
        vb = c.buffer(np.hstack([p, n, t]).astype('f4').tobytes()); ib = c.buffer(tri.astype('i4').tobytes()); va = c.vertex_array(s.p, [(vb, '3f 3f 2f', 'p', 'n', 't')], ib)
        s.f.use(); s.f.clear(*bg); c.enable(moderngl.DEPTH_TEST); s.p['m'].write(M.T.astype('f4').tobytes()); q = z*.6+y*.6-x*.5; s.p['L'].value = tuple(q/np.linalg.norm(q)); 
        if 'cut' in s.p: s.p['cut'].value = cut
        va.render(); o = Image.frombytes('RGBA', (s.w*2, s.w*2), s.f.read(components=4)).transpose(Image.FLIP_TOP_BOTTOM).resize((s.w, s.w), Image.LANCZOS)
        for b in (vb, ib, va, T): b.release()
        return o
