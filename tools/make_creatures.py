"""Sculpts the creatures (distance fields), unwraps, paints and rigs them. Own designs.  Usage: make_creatures.py <resources> [ids]"""
import sys, os, json, numpy as np, numba as nb, xatlas, meshoptimizer as mo, concurrent.futures as cf
from skimage import measure
from scipy import ndimage as nd
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
RES = sys.argv[1]; OUT = f'{RES}/assets/noclip/mesh'
V = lambda *a: np.array(a, float)
# ------------------------------------------------------------------ noise
@nb.njit(cache=True, fastmath=True)
def _h(i, j, k, s):
    n = (i*374761393+j*668265263+k*1274126177+s*974711) & 0xffffffff; n = ((n ^ (n >> 13))*1274126177) & 0xffffffff; return ((n ^ (n >> 16)) & 0xffffff)/16777215.
@nb.njit(cache=True, parallel=True, fastmath=True)
def noise(P, f, s, oct=4, gain=.5):
    o = np.zeros(len(P))
    for q in nb.prange(len(P)):
        a = 1.; t = 0.; w = 0.; ff = f
        for c in range(oct):
            x, y, z = P[q, 0]*ff, P[q, 1]*ff, P[q, 2]*ff; i, j, k = int(np.floor(x)), int(np.floor(y)), int(np.floor(z)); x -= i; y -= j; z -= k; x = x*x*(3-2*x); y = y*y*(3-2*y); z = z*z*(3-2*z); v = 0.
            for d in range(8): di, dj, dk = d & 1, d >> 1 & 1, d >> 2; v += _h(i+di, j+dj, k+dk, s+c)*(x if di else 1-x)*(y if dj else 1-y)*(z if dk else 1-z)
            t += v*a; w += a; a *= gain; ff *= 2.03
        o[q] = t/w
    return o
# ------------------------------------------------------------------ shapes: type 0 cone capsule, 1 ellipsoid.  row: type, a3, b3, ra, rb, k, bone, mat, cut, m9
@nb.njit(cache=True, fastmath=True)
def dist(r, x, y, z):
    if r[0] == 0:
        px, py, pz = x-r[1], y-r[2], z-r[3]; bx, by, bz = r[4]-r[1], r[5]-r[2], r[6]-r[3]; l = bx*bx+by*by+bz*bz+1e-12; h = min(1., max(0., (px*bx+py*by+pz*bz)/l)); px -= bx*h; py -= by*h; pz -= bz*h; return np.sqrt(px*px+py*py+pz*pz)-(r[7]+(r[8]-r[7])*h)
    px, py, pz = x-r[1], y-r[2], z-r[3]; m = r[13:22]; u = (m[0]*px+m[1]*py+m[2]*pz)/r[4]; v = (m[3]*px+m[4]*py+m[5]*pz)/r[5]; w = (m[6]*px+m[7]*py+m[8]*pz)/r[6]; a = np.sqrt(u*u+v*v+w*w); b = np.sqrt((u/r[4])**2+(v/r[5])**2+(w/r[6])**2)+1e-9; return a*(a-1)/b
@nb.njit(cache=True, fastmath=True)
def field(R, lo, st, n):
    G = np.full((n[0], n[1], n[2]), .25)
    for q in range(len(R)):
        r = R[q]; k = max(r[9], 1e-4); pad = .06+k; e = max(r[7], r[8]) if r[0] == 0 else max(r[4], r[5], r[6]); a = np.empty(3, np.int64); b = np.empty(3, np.int64)
        for c in range(3):
            l = min(r[1+c], r[4+c])-e if r[0] == 0 else r[1+c]-e; h = max(r[1+c], r[4+c])+e if r[0] == 0 else r[1+c]+e; a[c] = max(0, int((l-pad-lo[c])/st)); b[c] = min(n[c], int((h+pad-lo[c])/st)+2)
        for i in range(a[0], b[0]):
            for j in range(a[1], b[1]):
                for l in range(a[2], b[2]):
                    d = dist(r, lo[0]+i*st, lo[1]+j*st, lo[2]+l*st); g = G[i, j, l]
                    if r[12] > 0: d = -d; h = max(k-abs(g-d), 0.)/k; G[i, j, l] = max(g, d)+h*h*k*.25
                    else: h = max(k-abs(g-d), 0.)/k; G[i, j, l] = min(g, d)-h*h*k*.25
    return G
@nb.njit(cache=True, parallel=True, fastmath=True)
def near(R, P, n, col, tau):
    W = np.zeros((len(P), n))
    for q in nb.prange(len(P)):
        m = 9.; D = np.empty(len(R))
        for i in range(len(R)):
            D[i] = abs(dist(R[i], P[q, 0], P[q, 1], P[q, 2])) if R[i, 12] > 0 else dist(R[i], P[q, 0], P[q, 1], P[q, 2])
            if col == 10 and R[i, 12] > 0: D[i] = 9.
            m = min(m, D[i])
        for i in range(len(R)): c = int(R[i, col]); W[q, c] = max(W[q, c], np.exp(-(D[i]-m)/tau))
    return W
def rot(x=0, y=0, z=0):
    x, y, z = np.radians([x, y, z]); cx, sx, cy, sy, cz, sz = np.cos(x), np.sin(x), np.cos(y), np.sin(y), np.cos(z), np.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])@np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])@np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
class Body:
    def __init__(s): s.r = []; s.bones = []; s.mats = []; s.mi = {}
    def mat(s, name, **k): s.mi[name] = len(s.mats); s.mats.append(k); return s
    def bone(s, name, parent, at): s.bones.append((name, -1 if parent is None else s.b(parent), [float(x) for x in at])); return s
    def b(s, n): return [x[0] for x in s.bones].index(n)
    def at(s, n): return np.array(s.bones[s.b(n)][2])
    def cap(s, a, b, ra, rb, bone, mat='skin', k=.03, cut=0): s.r.append([0, *a, *b, ra, rb, k, s.b(bone), s.mi[mat], cut, *np.eye(3).ravel()]); return s
    def ell(s, c, r, bone, mat='skin', k=.03, cut=0, turn=None): s.r.append([1, *c, *r, 0, 0, k, s.b(bone), s.mi[mat], cut, *(np.eye(3) if turn is None else turn.T).ravel()]); return s
    def line(s, pts, ra, rb, bone, mat='skin', k=.015):
        n = len(pts)-1
        for i in range(n): s.cap(pts[i], pts[i+1], ra+(rb-ra)*i/n, ra+(rb-ra)*(i+1)/n, bone if isinstance(bone, str) else bone[i], mat, k)
        return s
    def mirror(s, f):
        for d, n in ((1, 'L'), (-1, 'R')): f(d, n)
        return s
def hand(b, d, n, w, dirn, size, claw, mat='skin', bone=None, thick=.011):  # w wrist, dirn way of the fingers
    dirn = dirn/np.linalg.norm(dirn); side = np.cross(dirn, V(0, 0, 1)); side = side/np.linalg.norm(side)*d; up = np.cross(side, dirn); hb = bone or f'hand{n}'; fb = f'finger{n}' if bone is None else bone; pw = size*.42; c = w+dirn*size*.45; M = np.stack([up, dirn, side], 1); b.ell(c, (size*.32, size*.55, size*.17), hb, mat, .02, turn=M)
    for i in range(4):
        o = (i-1.5)/1.5; p0 = w+dirn*size*.85+up*o*size*.27; l = size*(1.35-.16*abs(o-.2))*claw; sp = up*o*.14; p1 = p0+(dirn+sp)*l*.45; p2 = p1+(dirn+sp*.6-side*.28)*l*.33; p3 = p2+(dirn-side*.55)*l*.30; b.cap(p0, p1, thick, thick*.86, fb, mat, .01).cap(p1, p2, thick*.98, thick*.75, fb, mat, .006).cap(p2, p3, thick*.8, thick*.35, fb, mat, .006); 
        if 'nail' in b.mi and claw > 1.1: b.cap(p2+(p3-p2)*.5, p3+(p3-p2)*.5, thick*.6, thick*.08, fb, 'nail', .003)
    t0 = w+dirn*size*.25+up*size*.28; t1 = t0+(dirn*.7+up*.75)*size*.5*claw**.5; t2 = t1+(dirn-side*.4+up*.1)*size*.4*claw**.5; b.cap(t0, t1, thick*1.25, thick, hb, mat, .015).cap(t1, t2, thick, thick*.4, hb, mat, .006)
def person(b, h=1.8, hip=.50, sh=.82, neck=.05, thin=1., arm=.36, legw=1., shw=.105, hipw=.052, claw=1., ribs=0, head=.12, foot=.13, belly=1., spine_z=0., mat='skin', matl=None, mathand=None, mathead=None, handsize=.1, hunch=0.):
    """A body of height h. All the rest are parts of h. The arms hang a little away from the body."""
    matl = matl or mat; mathand = mathand or mat; mathead = mathead or mathand; hy, sy = h*hip, h*sh; t = thin; hz = hunch*h
    b.bone('hips', None, V(0, hy, 0)).bone('spine', 'hips', V(0, hy+(sy-hy)*.30, 0)).bone('chest', 'spine', V(0, hy+(sy-hy)*.60, hz*.3)).bone('neck', 'chest', V(0, sy+.01*h, hz*.9)).bone('head', 'neck', V(0, sy+(neck+.02)*h, hz*1.15))
    b.ell(V(0, hy+.02*h, 0), (hipw*h*1.75*t, .062*h, .058*h*t), 'hips', matl, .05).ell(V(0, hy+(sy-hy)*.33, .004*h), (.068*h*t, .085*h, .05*h*t*belly), 'spine', mat, .07).ell(V(0, hy+(sy-hy)*.72, hz*.45), (.092*h*t, .115*h, .062*h*t**.7), 'chest', mat, .07).cap(V(-shw*h*.72, sy-.012*h, hz*.75), V(shw*h*.72, sy-.012*h, hz*.75), .032*h*t, .032*h*t, 'chest', mat, .06)
    b.cap(V(0, sy-.01*h, hz*.8), V(0, sy+(neck+.02)*h, hz*1.15), .028*h*t**.5, .023*h*t**.5, 'neck', mathead, .035)
    if t < .85:
        for i in range(6): y = hy+(sy-hy)*(.12+.13*i); z = -.056*h*t-hz*.05+hz*.6*(i/6)**2; b.ell(V(0, y, z), (.008*h, .014*h, .012*h), ('spine', 'chest')[i > 3], mat, .025)
    for i in range(ribs):
        f = i/(ribs-1); y = sy-.045*h-f*.17*h; w = (.088-.022*abs(f-.45))*h*t; dz = .062*h*t**.7; cz = hz*.55*(1-f*.4)
        for d in (1, -1): b.line([V(d*w*np.sin(a), y-.035*h*(a/2.7)**1.5, cz-dz*np.cos(a)*1.02) for a in np.linspace(.35, 2.75, 7)], .0052*h, .0045*h, 'chest', mat, .014)
    def limb(d, n):
        S0 = V(d*shw*h, sy-.018*h, hz*.75); el = S0+V(d*.33, -.94, -.06)*arm*h*.48; wr = el+V(d*.20, -.97, .15)*arm*h*.52
        b.bone('arm'+n, 'chest', S0).bone('fore'+n, 'arm'+n, el).bone('hand'+n, 'fore'+n, wr).bone('finger'+n, 'hand'+n, wr+V(d*.1, -1, .1)*handsize*h*.8)
        b.ell(S0, (.031*h*t, .033*h*t, .030*h*t), 'arm'+n, mat, .04).cap(S0, el, .025*h*t, .0185*h*t, 'arm'+n, mat, .03).ell(S0*.55+el*.45, (.024*h*t, .055*h, .026*h*t), 'arm'+n, mat, .03, turn=rot(0, 0, d*18)).ell(el, (.020*h*t, .02*h, .021*h*t), 'fore'+n, mat, .02).cap(el, wr, .0205*h*t, .0135*h*t**.6, 'fore'+n, mat, .02)
        hand(b, d, n, wr, wr-el+V(-d*.02, 0, .01), handsize*h, claw, mathand, thick=.0052*h*max(t, .8))
        H = V(d*hipw*h, hy-.01*h, 0); kn = V(d*hipw*h*1.12, hy*.53, .012*h); an = V(d*hipw*h*1.12, .045*h, -.012*h)
        b.bone('leg'+n, 'hips', H).bone('shin'+n, 'leg'+n, kn).bone('foot'+n, 'shin'+n, an)
        b.cap(H, kn, .046*h*t*legw, .027*h*t*legw**.5, 'leg'+n, matl, .03).ell(H*.6+kn*.4+V(0, 0, .004*h), (.040*h*t*legw, .11*h, .045*h*t*legw), 'leg'+n, matl, .04).ell(kn+V(0, 0, .006*h), (.025*h*t**.6, .028*h, .026*h*t**.6), 'shin'+n, matl, .02).cap(kn, an, .026*h*t, .0165*h*t**.6, 'shin'+n, matl, .02).ell(kn*.68+an*.32+V(0, 0, -.016*h*t), (.025*h*t, .065*h, .028*h*t), 'shin'+n, matl, .03)
        return S0, el, wr, H, kn, an
    b.mirror(limb); b.head = V(0, sy+(neck+.02+head*.42)*h, hz*1.15); b.h = h
def feet(b, mat, toes=True, big=1.):
    h = b.h
    def f(d, n):
        a = b.at('foot'+n); b.ell(a+V(0, -.012*h, -.012*h), (.017*h, .022*h, .023*h), 'foot'+n, mat, .02).cap(a+V(0, -.022*h, 0), a+V(d*.006*h, -.033*h, .062*h*big), .0165*h, .0125*h, 'foot'+n, mat, .025)
        if toes:
            for i in range(5): o = (i-2)/2; p = a+V((d*.006+o*.0165)*h, -.034*h, (.063-.007*abs(o+d*.4))*h*big); b.cap(p, p+V(o*.004*h, -.002*h, .027*h*big*(1-.12*abs(o))), .0075*h, .0055*h, 'foot'+n, mat, .008)
    b.mirror(f)
def shoes(b, mat):
    h = b.h; b.mirror(lambda d, n: b.ell(b.at('foot'+n)+V(0, -.022*h, .028*h), (.027*h, .024*h, .075*h), 'foot'+n, mat, .01).ell(b.at('foot'+n)+V(0, -.008*h, -.012*h), (.022*h, .03*h, .03*h), 'foot'+n, mat, .02))

# ------------------------------------------------------------------ the things
def howler():  # no eyes; the whole head is one listening shell
    b = Body(); b.mat('skin', c=(.60, .52, .46), c2=(.36, .25, .22), f=5, r=.5, wr=1., vein=.5).mat('inner', c=(.42, .10, .09), c2=(.20, .035, .035), f=14, r=.22, wr=1.3).mat('nail', c=(.16, .12, .09), c2=(.07, .05, .04), f=30, r=.35, wr=.4)
    person(b, 2.55, hip=.50, sh=.80, neck=.045, thin=.62, arm=.50, claw=1.55, ribs=8, handsize=.085, hunch=.045, shw=.10, belly=.75); feet(b, 'skin', big=1.25); H = b.head+V(0, .04, .05); b.bone('jaw', 'head', H+V(0, -.10, .02))
    M = rot(-6, 0, 0); b.ell(H+V(0, 0, -.06), (.095, .13, .11), 'head', 'skin', .04)
    for i in range(46):  # shell: a spiral of folds that opens to the front
        a = i*.42; q = i/45; r = .035+.155*q**1.15; z = -.02+.13*q; p = H+M@V(np.cos(a)*r*.9, np.sin(a)*r*1.18+.02, z); a2 = a+.42; q2 = (i+1)/45; r2 = .035+.155*q2**1.15; p2 = H+M@V(np.cos(a2)*r2*.9, np.sin(a2)*r2*1.18+.02, -.02+.13*q2); t = .010+.012*q; b.cap(p, p2, t, t, 'head', 'skin' if i % 23 > 5 or i > 30 else 'inner', .020)
    b.ell(H+V(0, .02, .015), (.07, .09, .05), 'head', 'inner', .03).ell(H+V(0, .02, .07), (.028, .034, .07), 'head', 'inner', .025, cut=1)
    b.cap(H+V(-.05, -.155, .045), H+V(.05, -.155, .045), .036, .036, 'jaw', 'skin', .035).ell(H+V(0, -.135, .085), (.055, .016, .05), 'jaw', 'inner', .012, cut=1)
    return b
def smiler():  # a black, narrow thing; its teeth run from the throat to the belly
    b = Body(); b.mat('skin', c=(.030, .030, .034), c2=(.012, .011, .013), f=6, r=.30, wr=1.2).mat('gum', c=(.10, .012, .016), c2=(.05, .006, .008), f=18, r=.12, wr=.8).mat('teeth', c=(.97, .95, .88), c2=(.90, .84, .70), f=9, r=.22, wr=.12).mat('nail', c=(.02, .02, .02), c2=(.01, .01, .01), f=9, r=.2, wr=.3)
    person(b, 2.1, hip=.47, sh=.80, neck=.075, thin=.72, arm=.52, claw=1.75, handsize=.09, shw=.09, hunch=.03, belly=.9, legw=.8); feet(b, 'skin', big=1.1); H = b.head; b.ell(H+V(0, .03, 0), (.066, .145, .082), 'head', 'skin', .04).ell(H+V(0, .0, .075), (.035, .07, .03), 'head', 'skin', .04, cut=1)
    y0, y1 = 1.02, 1.63; Z = lambda y: .125+.045*np.sin((y-y0)/(y1-y0)*np.pi)*1.0+(y-y0)*.06
    for i in range(9): y = y0+(y1-y0)*(i+.5)/9; w = .062*np.sin((i+.5)/9*np.pi)**.6+.012; b.ell(V(0, y, Z(y)-.020), (w+.02, .055, .058), 'chest' if y > 1.32 else 'spine', 'gum', .035)
    for i in range(9): y = y0+(y1-y0)*(i+.5)/9; w = .045*np.sin((i+.5)/9*np.pi)**.6+.006; b.ell(V(0, y, Z(y)+.028), (w, .05, .055), 'chest' if y > 1.32 else 'spine', 'gum', .02, cut=1)
    for d in (1, -1):
        for i in range(17): f = (i+.5)/17; y = y0+(y1-y0)*f; w = .060*np.sin(f*np.pi)**.6+.012; l = .030+.026*np.sin(f*np.pi)+.009*((i*7) % 3-1); z = Z(y)+.024; y2 = y+(.006 if i % 2 else -.006); b.cap(V(d*w, y, z), V(d*(w-l), y2, z+.020), .0125, .0030, 'chest' if y > 1.32 else 'spine', 'teeth', .003)
    return b
def hound():  # long legs, wrong knees, and it is all eyes where a face should be
    b = Body(); b.mat('skin', c=(.44, .35, .31), c2=(.23, .15, .13), f=6, r=.42, wr=1., vein=.6).mat('inner', c=(.30, .05, .05), c2=(.12, .02, .02), f=12, r=.2, wr=1).mat('eye', c=(.90, .88, .78), c2=(.82, .74, .55), f=30, r=.06, wr=0., pupil=1).mat('teeth', c=(.74, .68, .50), c2=(.5, .40, .25), f=20, r=.3, wr=.2).mat('nail', c=(.10, .08, .07), c2=(.05, .04, .03), f=20, r=.4, wr=.3)
    y = .92; b.bone('hips', None, V(0, y, -.42)).bone('spine', 'hips', V(0, y+.03, -.12)).bone('chest', 'spine', V(0, y+.02, .18)).bone('neck', 'chest', V(0, y+.08, .46)).bone('head', 'neck', V(0, y+.14, .70)).bone('jaw', 'head', V(0, y+.09, .76))
    b.ell(V(0, y, -.42), (.105, .12, .15), 'hips', 'skin', .08).ell(V(0, y-.01, -.10), (.082, .095, .24), 'spine', 'skin', .09).ell(V(0, y-.045, .25), (.125, .17, .25), 'chest', 'skin', .09).cap(V(0, y+.03, .42), V(0, y+.13, .70), .085, .06, 'neck', 'skin', .07)
    for i in range(12): z = -.55+i*.085; b.ell(V(0, y+.105+.025*np.sin(i*.4), z), (.013, .030+.012*(i > 6), .020), 'hips' if z < -.3 else 'spine' if z < .05 else 'chest', 'skin', .03)
    for i in range(8):
        for d in (1, -1): z = .42-i*.062; w = .122-.045*max(0, i-3)/4; b.line([V(d*w*np.sin(a), y-.04+.155*np.cos(a), z-.03*a) for a in np.linspace(.4, 2.5, 6)], .011, .009, 'chest' if z > .1 else 'spine', 'skin', .022)
    Q = V(0, y+.15, .80); b.ell(Q, (.078, .085, .15), 'head', 'skin', .05).ell(Q+V(0, -.025, .16), (.05, .045, .12), 'head', 'skin', .05).cap(V(0, y+.085, .80), V(0, y+.075, 1.05), .034, .022, 'jaw', 'skin', .02)
    for i in range(9):
        for d in (1, -1): z = .86+i*.023; w = .046-.0022*i; b.cap(V(d*w, y+.112, z), V(d*w*.96, y+.080-.008*(i % 3), z+.004), .0068, .0015, 'head', 'teeth', .003).cap(V(d*w*.62, y+.082, z), V(d*w*.62, y+.110+.006*(i % 2), z), .0058, .0015, 'jaw', 'teeth', .003)
    g = np.random.default_rng(5); n = 0
    for i in range(60):
        a = g.uniform(-1.35, 1.35); z = g.uniform(-.09, .19); s = np.sqrt(max(0, 1-(z/.2)**2)); p = Q+V(np.sin(a)*(.080*s+.006), np.cos(a)*(.085*s)-.01, z); r = g.uniform(.011, .024)
        if any(np.linalg.norm(p-q) < r+s2+.004 for q, s2 in getattr(b, 'e', [])): continue
        b.e = getattr(b, 'e', [])+[(p, r)]; b.ell(p, (r*1.25,)*3, 'head', 'skin', .010); b.ell(p+(p-Q)*V(.12, .12, .03), (r, r, r), 'head', 'eye', .002)
    def leg(d, n):
        s = V(d*.105, y-.05, .36); e = V(d*.135, y-.40, .20); w = V(d*.125, .20, .38); p = V(d*.125, .035, .42); b.bone('arm'+n, 'chest', s).bone('fore'+n, 'arm'+n, e).bone('hand'+n, 'fore'+n, w); b.ell(s, (.055, .12, .085), 'arm'+n, 'skin', .05).cap(s, e, .052, .032, 'arm'+n, 'skin', .03).cap(e, w, .032, .021, 'fore'+n, 'skin', .02).cap(w, p, .021, .026, 'hand'+n, 'skin', .02)
        for i in range(4): o = (i-1.5)*.022; q = p+V(o, -.012, .03); b.cap(q, q+V(o*.7, -.002, .075), .0125, .0095, 'hand'+n, 'skin', .01).cap(q+V(o*.7, .0, .07), q+V(o*.9, -.016, .115), .008, .0015, 'hand'+n, 'nail', .004)
        s = V(d*.10, y-.03, -.44); e = V(d*.135, y-.34, -.26); w = V(d*.125, .33, -.68); p = V(d*.125, .035, -.56); b.bone('leg'+n, 'hips', s).bone('shin'+n, 'leg'+n, e).bone('foot'+n, 'shin'+n, w); b.ell(s*.75+e*.25, (.062, .15, .10), 'leg'+n, 'skin', .06, turn=rot(-28)).cap(s, e, .065, .034, 'leg'+n, 'skin', .03).cap(e, w, .036, .019, 'shin'+n, 'skin', .02).cap(w, p, .021, .024, 'foot'+n, 'skin', .02)
        for i in range(4): o = (i-1.5)*.022; q = p+V(o, -.012, .03); b.cap(q, q+V(o*.7, -.002, .075), .0125, .0095, 'foot'+n, 'skin', .01).cap(q+V(o*.7, 0, .07), q+V(o*.9, -.016, .11), .008, .0015, 'foot'+n, 'nail', .004)
    b.mirror(leg); b.bone('tail', 'hips', V(0, y+.04, -.56)).bone('tail2', 'tail', V(0, y-.12, -.82)); b.line([V(0, y+.05, -.54), V(0, y+.0, -.70), V(0, y-.12, -.83), V(0, y-.28, -.92), V(0, y-.42, -.94)], .026, .006, ['tail', 'tail', 'tail2', 'tail2'], 'skin', .03); return b
def skin_stealer():  # what is left when the borrowed face is let go: too long, with the old skin hanging off
    b = Body(); b.mat('skin', c=(.52, .16, .13), c2=(.26, .05, .05), f=9, r=.24, wr=1.3, vein=.9, fibre=1).mat('old', c=(.74, .60, .50), c2=(.52, .38, .31), f=6, r=.55, wr=.8).mat('dark', c=(.03, .012, .012), c2=(.015, .005, .005), f=9, r=.2, wr=.3).mat('teeth', c=(.80, .74, .58), c2=(.55, .45, .30), f=20, r=.25, wr=.2).mat('eye', c=(.92, .90, .84), c2=(.85, .75, .65), f=20, r=.05, wr=0, pupil=1).mat('nail', c=(.55, .48, .40), c2=(.3, .2, .15), f=20, r=.3, wr=.3)
    person(b, 1.95, hip=.49, sh=.80, neck=.09, thin=.74, arm=.44, claw=1.35, handsize=.088, ribs=7, hunch=.03, shw=.10); feet(b, 'skin'); H = b.head; b.bone('jaw', 'head', H+V(0, -.045, .0))
    b.ell(H+V(0, .045, -.008), (.076, .108, .096), 'head', 'skin', .04).ell(H+V(0, -.03, .035), (.055, .06, .055), 'head', 'skin', .04).cap(H+V(-.030, -.165, .040), H+V(.030, -.165, .040), .024, .024, 'jaw', 'skin', .025).mirror(lambda d, n: b.cap(H+V(d*.058, -.02, .0), H+V(d*.036, -.165, .035), .015, .017, 'jaw', 'skin', .02))
    b.ell(H+V(0, -.095, .065), (.036, .070, .055), 'head', 'dark', .010, cut=1).mirror(lambda d, n: b.ell(H+V(d*.033, .030, .083), (.022, .019, .030), 'head', 'dark', .012, cut=1).ell(H+V(d*.033, .030, .066), (.0165,)*3, 'head', 'eye', .002))
    for i in range(9): x = (i-4)*.0085; z = .092-.35*x*x*10; b.cap(H+V(x, -.030, z), H+V(x, -.052-.004*(i % 2), z), .0052, .0028, 'head', 'teeth', .002).cap(H+V(x*.95, -.150, z-.022), H+V(x*.95, -.126, z-.020), .0050, .0026, 'jaw', 'teeth', .002)
    g = np.random.default_rng(2); C = b.at('chest'); hy = b.at('hips')[1]  # rags of the old skin
    for i in range(18): a = i/18*6.28+.1; r0 = V(np.sin(a)*.098, 0, np.cos(a)*.075); y = hy+.13+.04*np.sin(i*2.3); l = g.uniform(.12, .34)*(.35 if abs(np.sin(a)) < .55 and np.cos(a) > 0 else 1); b.line([V(r0[0], y, r0[2]), V(r0[0]*1.18, y-l*.5, r0[2]*1.25), V(r0[0]*1.12, y-l, r0[2]*1.2)], .017, .005, ['spine', 'hips'], 'old', .022)
    for i in range(12): a = i/12*6.28; p = V(np.sin(a)*.064, b.at('neck')[1]+.03, b.at('neck')[2]+np.cos(a)*.062); l = g.uniform(.07, .2); b.line([p, p+V(np.sin(a)*.045, -l*.45, np.cos(a)*.045), p+V(np.sin(a)*.05, -l, np.cos(a)*.06)], .014, .004, 'chest', 'old', .02)
    for d, n in ((1, 'L'), (-1, 'R')):
        e, w = b.at('fore'+n), b.at('hand'+n)
        for i in range(7): f = .1+i*.11; p = e*(1-f)+w*f; l = g.uniform(.05, .15); b.cap(p, p+V(0, -l, -.012), .012, .004, 'fore'+n, 'old', .014)
    return b
def faceling():  # an employee; nobody ever finished its face
    b = Body(); b.mat('shirt', c=(.66, .65, .60), c2=(.50, .47, .40), f=4, r=.85, wr=.5, cloth=1, stain=.7).mat('pants', c=(.085, .085, .10), c2=(.05, .05, .055), f=5, r=.88, wr=.5, cloth=1).mat('skin', c=(.70, .57, .49), c2=(.60, .45, .38), f=6, r=.46, wr=.45, vein=.12).mat('tie', c=(.20, .045, .05), c2=(.12, .02, .025), f=9, r=.6, wr=.3, cloth=1).mat('shoe', c=(.035, .028, .025), c2=(.06, .05, .045), f=9, r=.3, wr=.2).mat('hair', c=(.10, .075, .055), c2=(.05, .035, .025), f=22, r=.5, wr=1.1, fibre=1)
    person(b, 1.80, hip=.50, sh=.815, neck=.045, thin=1.06, arm=.35, handsize=.075, mat='shirt', matl='pants', mathand='skin', legw=1.05); shoes(b, 'shoe'); H = b.head
    b.ell(H+V(0, .02, -.012), (.076, .098, .092), 'head', 'skin', .03).ell(H+V(0, -.045, .018), (.058, .062, .066), 'head', 'skin', .04).ell(H+V(0, .0, .105), (.040, .070, .026), 'head', 'skin', .05, cut=1).ell(H+V(0, .055, -.030), (.080, .075, .088), 'head', 'hair', .012).mirror(lambda d, n: b.ell(H+V(d*.078, -.005, -.018), (.010, .030, .018), 'head', 'skin', .008))
    c = b.at('neck')[1]; b.line([V(np.sin(a)*.060, c+.006, np.cos(a)*.056) for a in np.linspace(0, 6.28, 13)], .013, .013, 'chest', 'shirt', .008).line([V(0, c-.005, .070), V(0, c-.09, .108), V(.004, c-.22, .114), V(.002, c-.36, .098)], .014, .024, ['chest', 'chest', 'spine'], 'tie', .006).ell(V(0, c-.0, .070), (.018, .017, .013), 'chest', 'tie', .004)
    hy = b.at('hips')[1]; b.line([V(np.sin(a)*.128, hy+.085, np.cos(a)*.092) for a in np.linspace(0, 6.28, 17)], .012, .012, 'hips', 'pants', .012); return b
def wretch():  # starved, and it hides its eyes
    b = Body(); b.mat('skin', c=(.60, .58, .52), c2=(.37, .33, .30), f=7, r=.5, wr=1.1, vein=.7).mat('dark', c=(.05, .03, .03), c2=(.02, .012, .012), f=9, r=.25, wr=.4).mat('teeth', c=(.60, .52, .36), c2=(.35, .27, .17), f=20, r=.35, wr=.3).mat('rag', c=(.22, .19, .15), c2=(.12, .10, .08), f=8, r=.9, wr=1, cloth=1).mat('hair', c=(.12, .10, .085), c2=(.05, .04, .035), f=25, r=.6, wr=1, fibre=1)
    person(b, 1.68, hip=.50, sh=.80, neck=.05, thin=.60, arm=.41, claw=1.2, handsize=.088, ribs=8, hunch=.055, shw=.098, belly=.62); feet(b, 'skin'); H = b.head; b.bone('jaw', 'head', H+V(0, -.04, .01))
    b.ell(H+V(0, .035, -.01), (.070, .088, .090), 'head', 'skin', .035).ell(H+V(0, -.025, .03), (.050, .055, .052), 'head', 'skin', .035).cap(H+V(-.024, -.095, .050), H+V(.024, -.095, .050), .020, .020, 'jaw', 'skin', .025).mirror(lambda d, n: b.cap(H+V(d*.05, -.03, .0), H+V(d*.03, -.093, .043), .013, .014, 'jaw', 'skin', .02).ell(H+V(d*.029, .012, .080), (.021, .018, .026), 'head', 'dark', .012, cut=1).ell(H+V(d*.052, -.022, .045), (.02, .025, .03), 'head', 'skin', .03, cut=1))
    b.ell(H+V(0, -.062, .075), (.028, .024, .04), 'head', 'dark', .010, cut=1)
    for i in range(6): x = (i-2.5)*.0095; b.cap(H+V(x, -.040, .083), H+V(x, -.056-.005*(i % 2), .084), .0045, .002, 'head', 'teeth', .002)
    g = np.random.default_rng(4)
    for i in range(26): a = g.uniform(.9, 5.4); p = H+V(np.sin(a)*.066, .055+g.uniform(-.02, .04), np.cos(a)*.085-.01); l = g.uniform(.08, .26); b.line([p, p+V(np.sin(a)*.022, -l*.5, np.cos(a)*.02), p+V(np.sin(a)*.018, -l, np.cos(a)*.022-.01)], .0065, .002, 'head', 'hair', .006)
    hy = b.at('hips')[1]
    for i in range(20): a = i/20*6.28; p = V(np.sin(a)*.100, hy+.045, np.cos(a)*.066); l = g.uniform(.12, .30); b.line([p, p+V(np.sin(a)*.03, -l*.5, np.cos(a)*.035), p+V(np.sin(a)*.03, -l, np.cos(a)*.04)], .021, .009, 'hips', 'rag', .025)
    return b
def partygoer():  # an old suit, a paper hat and a painted papier-mache head that somebody dropped
    b = Body(); b.mat('suit', c=(.15, .085, .12), c2=(.08, .045, .07), f=5, r=.9, wr=.5, cloth=1, stain=.4).mat('shirt', c=(.60, .55, .45), c2=(.42, .33, .24), f=5, r=.85, wr=.4, cloth=1, stain=1).mat('paper', c=(.78, .72, .60), c2=(.60, .50, .38), f=7, r=.72, wr=.7, crack=1).mat('rose', c=(.62, .22, .18), c2=(.45, .13, .11), f=9, r=.7, wr=.5, crack=1).mat('ink', c=(.030, .026, .025), c2=(.05, .04, .035), f=12, r=.65, wr=.3).mat('hat', c=(.16, .33, .38), c2=(.50, .42, .25), f=1.2, r=.55, wr=.4, stripe=1).mat('hole', c=(.008, .006, .006), c2=(.004, .003, .003), f=9, r=.9, wr=.1).mat('glove', c=(.66, .62, .54), c2=(.45, .36, .28), f=6, r=.85, wr=.5, cloth=1, stain=1).mat('shoe', c=(.05, .03, .03), c2=(.03, .02, .02), f=9, r=.25, wr=.2)
    person(b, 1.78, hip=.52, sh=.81, neck=.03, thin=.94, arm=.43, claw=1.25, handsize=.092, mat='suit', matl='suit', mathand='glove', mathead='shirt', legw=.85); shoes(b, 'shoe'); H = b.head+V(0, .10, .01); b.ell(H, (.150, .172, .150), 'head', 'paper', .02)
    b.mirror(lambda d, n: b.ell(H+V(d*.078, -.045, .118), (.034, .030, .022), 'head', 'rose', .02).line([H+V(d*x, .035-9*(x-.056)**2, .139-1.6*(x-.02)**2) for x in np.linspace(.026, .086, 6)], .0055, .0055, 'head', 'ink', .003).line([H+V(d*x, .088-3*(x-.05)**2, .128-1.4*x*x) for x in np.linspace(.025, .085, 5)], .0045, .003, 'head', 'ink', .003).ell(H+V(d*.150, 0, 0), (.016, .036, .024), 'head', 'paper', .012))
    b.ell(H+V(0, -.012, .148), (.017, .020, .020), 'head', 'paper', .02).ell(H+V(0, -.085, .125), (.030, .036, .07), 'head', 'hole', .008, cut=1).ell(H+V(.105, .115, .06), (.028, .040, .05), 'head', 'hole', .006, cut=1)
    T = H+V(.02, .125, -.01); b.cap(T, T+V(.045, .26, -.02), .078, .006, 'head', 'hat', .006).ell(T+V(.046, .268, -.02), (.024, .024, .024), 'head', 'rose', .006).line([T+V(np.sin(a)*.090, .020, np.cos(a)*.090) for a in np.linspace(0, 6.28, 13)], .012, .012, 'head', 'glove', .012)
    c = b.at('neck')[1]; b.ell(V(0, c-.10, .062), (.040, .115, .040), 'chest', 'shirt', .012).mirror(lambda d, n: b.ell(V(d*.034, c-.018, .092), (.036, .022, .016), 'chest', 'rose', .006, turn=rot(0, 0, d*12)).cap(V(d*.028, c-.03, .088), V(d*.050, c-.26, .096), .016, .012, 'chest', 'suit', .010)).ell(V(0, c-.018, .098), (.013, .014, .013), 'chest', 'rose', .004)
    for i in range(3): b.ell(V(0, c-.24-.075*i, .100), (.010, .010, .006), 'spine', 'ink', .002)
    return b
def clump():  # arms, only arms
    b = Body(); b.mat('skin', c=(.62, .50, .43), c2=(.40, .22, .19), f=6, r=.45, wr=1., vein=.8).mat('inner', c=(.36, .07, .06), c2=(.16, .03, .03), f=12, r=.2, wr=1.2).mat('nail', c=(.50, .42, .33), c2=(.3, .2, .15), f=20, r=.3, wr=.3)
    C = V(0, .60, 0); b.bone('core', None, C); b.ell(C, (.21, .20, .21), 'core', 'inner', .06); g = np.random.default_rng(9); N = 12
    for i in range(16): d = g.normal(size=3); d /= np.linalg.norm(d); u = np.cross(d, g.normal(size=3)); u /= np.linalg.norm(u); w = np.cross(d, u); r = .20; b.line([C+(d*np.cos(a)*.0+u*np.cos(a)+w*np.sin(a))*r+d*.05*np.sin(i) for a in np.linspace(0, 2.6, 6)], .045, .032, 'core', 'skin' if i % 4 else 'inner', .022)
    for i in range(N):
        y = 1-2*(i+.5)/N; a = i*2.39996; d = V(np.cos(a)*np.sqrt(1-y*y), y, np.sin(a)*np.sqrt(1-y*y)); t = np.cross(d, V(.3, 1, .2)); t /= np.linalg.norm(t); s = C+d*.17; e = C+d*.40+t*.06; w = e+d*.10+t*.27*(1 if i % 2 else -1)+V(0, -.05, 0); b.bone(f'a{i}', 'core', s).bone(f'b{i}', f'a{i}', e); b.ell(s, (.055, .055, .055), 'core', 'skin', .05).cap(s, e, .047, .034, f'a{i}', 'skin', .03).ell(e, (.036, .036, .036), f'b{i}', 'skin', .015).cap(e, w, .036, .023, f'b{i}', 'skin', .015); hand(b, 1 if i % 2 else -1, '', w, w-e, .125, 1.15, 'skin', f'b{i}', .0115)
    return b
def leviathan():  # a throat with a body behind it
    b = Body(); b.mat('skin', c=(.16, .19, .20), c2=(.07, .085, .10), f=1.2, r=.22, wr=1.6, vein=.3).mat('belly', c=(.50, .50, .45), c2=(.33, .30, .28), f=1.6, r=.25, wr=1.2, vein=.6).mat('inner', c=(.34, .055, .06), c2=(.12, .015, .02), f=2.5, r=.12, wr=1.4).mat('teeth', c=(.80, .76, .62), c2=(.52, .42, .28), f=4, r=.25, wr=.4).mat('eye', c=(.88, .86, .70), c2=(.70, .62, .40), f=3, r=.04, wr=0, pupil=1).mat('fin', c=(.13, .11, .12), c2=(.26, .10, .10), f=2, r=.3, wr=1, fibre=1)
    n = 13; Z = lambda i: 2.2-i*1.02; R = lambda i: [1.02, 1.10, 1.02, .93, .84, .76, .68, .59, .50, .41, .31, .22, .13, .06][i]
    for i in range(n): b.bone(f's{i}', None if i == 0 else f's{i-1}', V(0, 0, Z(i)))
    b.bone('jaw', 's0', V(0, -.45, 2.0))
    for i in range(n): b.cap(V(0, 0, Z(i)), V(0, 0, Z(i+1)), R(i), R(i+1), f's{i}', 'skin', .25).cap(V(0, -R(i)*.30, Z(i)), V(0, -R(i+1)*.30, Z(i+1)), R(i)*.80, R(i+1)*.80, f's{i}', 'belly', .1)
    b.cap(V(0, .25, 2.2), V(0, .32, 3.4), .95, .52, 's0', 'skin', .3).cap(V(0, -.62, 2.1), V(0, -.85, 3.35), .66, .40, 'jaw', 'belly', .18).cap(V(0, -.18, 2.3), V(0, -.28, 4.3), .50, .72, 's0', 'inner', .10, cut=1).ell(V(0, -.15, 1.8), (.55, .5, .7), 's0', 'inner', .1, cut=1)
    for ring in range(3):
        m = 24-ring*4
        for i in range(m):
            a = i/m*6.28+ring*.13; up = np.sin(a) > -.12; r = .66-ring*.10; z = 3.45-ring*.42-(.25*np.cos(a)**2); p = V(np.cos(a)*r*.92, np.sin(a)*r*.92-.23, z); q = V(np.cos(a)*r*.50, np.sin(a)*r*.50-.23, z+.16-.10*ring); b.cap(p, p+(q-p)*(1.0+.35*((i*5) % 3-1)), .052, .007, 's0' if up else 'jaw', 'teeth', .012)
    g = np.random.default_rng(6)
    for d in (1, -1):
        for i in range(5): p = V(d*(.60+.09*i-.02*i*i), .72-.13*(i % 3)-.03*i, 3.05-.30*i); r = [.11, .075, .10, .06, .08][i]; b.ell(p, (r*1.5,)*3, 's0', 'skin', .09).ell(p+V(d*.02, .03, .045), (r*.95,)*3, 's0', 'eye', .008)
        for i in range(5): z = 1.55-i*.17; b.line([V(d*1.03*np.cos(a), 1.05*np.sin(a)-.05, z-.08*np.cos(a*1.2)) for a in np.linspace(-.9, .7, 6)], .035, .035, 's0' if i < 4 else 's1', 'inner', .05)
        for i in range(9): f = i/8; b.line([V(d*.85, -.25, .8-f*.55), V(d*(1.35+.25*np.sin(f*3)), -.45-.15*f, .35-f*.95), V(d*(1.75-.25*f), -.65-.2*f, -.25-f*1.05)], .045, .010, 's1', 'fin', .09)
    for i in range(46): f = i/45; k = min(n-1, int(f*12.5)); z = 1.3-f*11.7; r = np.interp(z, [Z(j) for j in range(n, -1, -1)], [R(j) for j in range(n, -1, -1)]); h = .55*np.sin(np.pi*min(1, f*1.3+.08))**.6+.14; b.cap(V(0, r*.9, z), V(0, r+h*(.85+.25*np.sin(i*1.7)), z-.38), .045, .010, f's{k}', 'fin', .10)
    return b

def patient():  # a coat that is too long, a face that is too long, and all the time in the world
    b = Body(); b.mat('coat', c=(.052, .047, .043), c2=(.020, .018, .017), f=5, r=.88, wr=1.0, cloth=1, stain=.35).mat('skin', c=(.42, .385, .34), c2=(.24, .205, .18), f=6, r=.40, wr=1.0, vein=.65).mat('dark', c=(.010, .008, .008), c2=(.005, .004, .004), f=9, r=.16, wr=.3).mat('eye', c=(.95, .93, .84), c2=(.85, .82, .70), f=9, r=.06, wr=.05).mat('nail', c=(.20, .17, .13), c2=(.10, .08, .06), f=30, r=.35, wr=.4).mat('shoe', c=(.026, .021, .018), c2=(.05, .04, .034), f=9, r=.35, wr=.3)
    person(b, 2.32, hip=.52, sh=.80, neck=.085, thin=.87, arm=.50, claw=1.75, handsize=.080, hunch=.050, shw=.098, belly=.85, mat='coat', matl='coat', mathand='skin'); H = b.head+V(0, .015, 0); h = b.h; g = np.random.default_rng(9)
    b.mirror(lambda d, n: b.ell(b.at('foot'+n)+V(0, -.055, .045), (.045, .040, .115), 'foot'+n, 'shoe', .02))
    b.ell(H+V(0, .070, -.022), (.084, .120, .104), 'head', 'skin', .04).ell(H+V(0, -.055, .018), (.056, .130, .062), 'head', 'skin', .05).ell(H+V(0, -.165, .036), (.034, .034, .034), 'head', 'skin', .04)
    b.mirror(lambda d, n: b.ell(H+V(d*.034, .038, .090), (.026, .034, .040), 'head', 'dark', .012, cut=1).ell(H+V(d*.034, .036, .056), (.022, .026, .012), 'head', 'dark', .003).ell(H+V(d*.032, .034, .0675), (.0050, .0050, .0045), 'head', 'eye', .001).ell(H+V(d*.060, -.045, .046), (.022, .075, .032), 'head', 'skin', .035, cut=1).cap(H+V(d*.010, .078, .084), H+V(d*.055, .070, .060), .011, .009, 'head', 'skin', .016).ell(H+V(d*.084, .010, -.020), (.008, .040, .022), 'head', 'skin', .010))
    b.cap(H+V(0, .030, .082), H+V(0, -.022, .088), .008, .010, 'head', 'skin', .016).ell(H+V(0, -.105, .083), (.0125, .046, .026), 'head', 'dark', .008, cut=1).ell(H+V(0, -.105, .056), (.015, .048, .012), 'head', 'dark', .003)
    for d in (1, -1): b.cap(b.at('neck')+V(d*.030, -.03, .03), H+V(d*.040, -.10, -.02), .010, .008, 'neck', 'skin', .018)
    c = b.at('neck')[1]; z = b.at('neck')[2]; b.line([V(np.sin(a)*.090, c+.050-.045*np.cos(a), z*.8+np.cos(a)*.080) for a in np.linspace(.42, 5.86, 13)], .024, .024, 'chest', 'coat', .018)
    for d in (1, -1): b.line([V(d*.055, c+.0, z+.075), V(d*.085, c-.10, z+.080), V(d*.030, c-.30, z*.6+.085)], .020, .014, 'chest', 'coat', .012)
    hy = b.at('hips')[1]; ch = b.at('chest')[1]
    for d, n in ((1, 'L'), (-1, 'R')): w = b.at('hand'+n); e = b.at('fore'+n); b.cap(e+(w-e)*.35, e+(w-e)*.93, .046, .062, 'fore'+n, 'coat', .03)
    for i in range(34):  # the coat hangs from the ribs and swings with the legs
        a = i/34*6.283; d = 'L' if np.sin(a) > 0 else 'R'; f = 1+.10*np.sin(a*9+1)+g.uniform(-.03, .03); q = 'hips' if abs(np.sin(a)) < .35 else 'leg'+d; P = [V(np.sin(a)*.125, ch-.02, np.cos(a)*.090+.01), V(np.sin(a)*.140, hy+.03, np.cos(a)*.108), V(np.sin(a)*.185*f, hy*.58, np.cos(a)*.150*f), V(np.sin(a)*.225*f, .20+g.uniform(-.04, .05), np.cos(a)*.190*f-.01)]
        if abs(a-6.283) < .1 or a < .1: P[2][0] += .03; P[3][0] += .07
        b.cap(P[0], P[1], .030, .030, 'spine', 'coat', .04).cap(P[1], P[2], .030, .024, q, 'coat', .035).cap(P[2], P[3], .024, .012, q if q == 'hips' else 'shin'+d, 'coat', .028)
    return b

# ------------------------------------------------------------------ the ones that belong to one level only
def plaster():  # level 1: half a man made of wall, reaching out of it
    b = Body(); b.mat('wall', c=(.36, .36, .35), c2=(.22, .22, .21), f=5, r=.9, wr=1.5, crack=1).mat('raw', c=(.50, .47, .43), c2=(.30, .27, .25), f=9, r=.8, wr=1.8, crack=1).mat('dark', c=(.012, .011, .010), c2=(.006, .005, .005), f=9, r=.5, wr=.3)
    b.bone('chest', None, V(0, 1.15, 0)).bone('head', 'chest', V(0, 1.55, .10)); b.ell(V(0, 1.05, -.02), (.30, .44, .20), 'chest', 'wall', .10).ell(V(0, 1.38, .02), (.27, .13, .14), 'chest', 'wall', .10).ell(V(0, .62, -.10), (.36, .30, .16), 'chest', 'raw', .12)
    H = V(0, 1.70, .16); b.cap(V(0, 1.42, .04), H, .085, .075, 'head', 'wall', .06).ell(H, (.105, .150, .110), 'head', 'wall', .05).mirror(lambda d, n: b.ell(H+V(d*.042, .015, .098), (.030, .020, .04), 'head', 'dark', .018, cut=1)).ell(H+V(0, -.085, .090), (.045, .060, .05), 'head', 'dark', .02, cut=1)
    g = np.random.default_rng(3)
    for i in range(16): a = i/16*6.28; p = V(np.sin(a)*(.33+.04*np.sin(i*2.1)), .98+np.cos(a)*.56, -.13); b.ell(p, (.15, .17, .05+.03*g.random()), 'chest', 'raw', .09)
    def arm(d, n):
        S = V(d*.27, 1.36, .02); e = S+V(d*.13, -.16, .36); w = e+V(-d*.03, .10, .42); b.bone('arm'+n, 'chest', S).bone('fore'+n, 'arm'+n, e).bone('hand'+n, 'fore'+n, w).bone('finger'+n, 'hand'+n, w+V(0, 0, .1)); b.ell(S, (.10, .09, .10), 'arm'+n, 'wall', .06).cap(S, e, .070, .052, 'arm'+n, 'wall', .04).cap(e, w, .052, .036, 'fore'+n, 'wall', .03); hand(b, d, n, w, V(-d*.05, .06, 1), .17, 1.25, 'raw', thick=.019)
    b.mirror(arm); return b
def snare():  # level 2: a knot of old cable with a mouth in it, and one long line
    b = Body(); b.mat('cable', c=(.045, .042, .040), c2=(.10, .085, .070), f=5, r=.42, wr=.9).mat('copper', c=(.55, .24, .10), c2=(.30, .13, .06), f=12, r=.25, wr=.8, fibre=1).mat('inner', c=(.36, .06, .05), c2=(.14, .02, .02), f=10, r=.15, wr=1.3).mat('teeth', c=(.70, .66, .55), c2=(.40, .33, .22), f=16, r=.22, wr=.3)
    C = V(0, 0, 0); b.bone('core', None, C).bone('jaw', 'core', V(0, -.05, .1)); b.ell(C, (.22, .22, .19), 'core', 'inner', .05).ell(C+V(0, 0, .17), (.11, .12, .11), 'core', 'inner', .04, cut=1); g = np.random.default_rng(12)
    for i in range(26):
        d = g.normal(size=3); d /= np.linalg.norm(d); u = np.cross(d, g.normal(size=3)); u /= np.linalg.norm(u); w = np.cross(d, u); r = .235+.05*g.random(); a0 = g.uniform(0, 6.28); t = .016+.020*g.random(); P = [C+(u*np.cos(a)+w*np.sin(a))*r*V(1, 1, .85) for a in np.linspace(a0, a0+4.4, 9)]; P = [q for q in P if not (q[2] > .13 and np.hypot(q[0], q[1]) < .15)]
        if len(P) > 1: b.line(P, t, t, 'core', 'cable' if i % 6 else 'copper', .012)
    for i in range(16): a = i/16*6.28; p = V(np.cos(a)*.135, np.sin(a)*.145, .185); b.cap(p, p*V(.45, .45, 1)+V(0, 0, .02), .017, .003, 'core', 'teeth', .006)
    for k in range(6): a = k/6*6.28+.3; b.bone(f't{k}', 'core', V(np.cos(a)*.2, np.sin(a)*.2, -.05)); b.line([V(np.cos(a)*.2, np.sin(a)*.2, -.05), V(np.cos(a)*.42, np.sin(a)*.42+.05, -.12), V(np.cos(a+.3)*.62, np.sin(a+.3)*.62, -.17), V(np.cos(a+.5)*.85, np.sin(a+.5)*.85, -.16)], .026, .012, f't{k}', 'cable', .015)
    for i in range(12): b.bone(f'l{i}', None if i == 0 else 'core', V(0, 0, 3+i)); b.line([V(.022*np.cos(q*1.6+i*6.28), .022*np.sin(q*1.6), 3+i-.50+q/8*1.0) for q in range(9)], .024, .024, f'l{i}', 'cable', .01).line([V(-.022*np.cos(q*1.6), -.022*np.sin(q*1.6), 3+i-.50+q/8*1.0) for q in range(9)], .017, .017, f'l{i}', 'copper', .01)
    return b
def moth():  # level 3: as big as a dog, soft, and it wants the lamp
    b = Body(); b.mat('fur', c=(.36, .31, .25), c2=(.17, .14, .11), f=9, r=.95, wr=1.7, fibre=1).mat('wing', c=(.42, .37, .29), c2=(.13, .105, .085), f=3.2, r=.85, wr=.9, vein=.9).mat('mark', c=(.72, .68, .56), c2=(.50, .43, .30), f=8, r=.8, wr=.5).mat('eye', c=(.012, .010, .010), c2=(.03, .02, .015), f=30, r=.05, wr=.05).mat('leg', c=(.07, .055, .045), c2=(.03, .025, .02), f=12, r=.4, wr=.5)
    b.bone('hips', None, V(0, 0, 0)).bone('head', 'hips', V(0, .02, .16)).bone('tail', 'hips', V(0, -.01, -.12)); b.ell(V(0, 0, .02), (.090, .085, .13), 'hips', 'fur', .05).ell(V(0, -.02, -.22), (.075, .070, .20), 'tail', 'fur', .06).ell(V(0, .02, .20), (.060, .055, .055), 'head', 'fur', .04).mirror(lambda d, n: b.ell(V(d*.045, .025, .225), (.030, .034, .030), 'head', 'eye', .006))
    for i in range(5): b.line([V(np.cos(a)*(.078-.007*i), -.02+np.sin(a)*(.073-.007*i), -.12-i*.055) for a in np.linspace(0, 6.28, 11)], .010, .010, 'tail', 'mark' if i % 2 else 'fur', .012)
    def side(d, n):
        b.line([V(d*.02, .06, .24), V(d*.09, .13, .33), V(d*.17, .15, .37)], .007, .003, 'head', 'leg', .004)
        for i in range(9): f = .25+i*.08; p = V(d*(.02+.15*f), .06+.10*f, .24+.14*f); b.cap(p, p+V(d*.030, -.035, .030)*(1.15-f), .0035, .0015, 'head', 'leg', .002); b.cap(p, p+V(-d*.01, .045, .012)*(1.15-f), .0035, .0015, 'head', 'leg', .002)
        b.bone('wing'+n, 'hips', V(d*.06, .05, .05)).bone('tip'+n, 'wing'+n, V(d*.42, .07, .10)).bone('back'+n, 'hips', V(d*.06, .04, -.06)); R = V(d*.06, .05, .06)
        for i in range(17):  # fore wing: a fan of flat ribs
            f = i/16; a = np.radians(28-78*f); l = .74*(1-.38*f**1.6)*(1+.03*np.sin(i*2.3)); e = R+V(d*np.cos(a)*l, .03, np.sin(a)*l); m = R*.45+e*.55; b.cap(R, m, .014, .013, 'wing'+n, 'wing', .030).cap(m, e, .013, .008, 'tip'+n, 'wing' if i % 4 else 'mark', .030)
        for i in range(9): f = i/8; a = np.radians(22-66*f); l = .60*(1-.34*f**1.6); M = rot(0, 0, 0); u = V(d*np.cos(a), 0, np.sin(a)); b.ell(R+u*l*.55+V(0, .018, 0), (l*.46, .011, .075), 'wing'+n if i % 2 else 'tip'+n, 'wing', .02, turn=np.stack([u, V(0, 1, 0), np.cross(u, V(0, 1, 0))], 1))
        for i in range(11): f = i/10; a = np.radians(-38-62*f); l = .46*(1-.22*f)*(1+.04*np.sin(i*1.9)); q = V(d*.06, .035, -.05); b.cap(q, q+V(d*np.cos(a)*l, -.01, np.sin(a)*l), .013, .008, 'back'+n, 'wing' if i % 3 else 'mark', .032)
        b.ell(R+V(d*.44, .032, .06), (.058, .014, .058), 'tip'+n, 'mark', .008).ell(R+V(d*.44, .040, .06), (.026, .014, .026), 'tip'+n, 'eye', .004)
        for i in range(3): z = .10-i*.07; b.line([V(d*.05, -.05, z), V(d*.15, -.10, z+.04), V(d*.19, -.24, z+.01), V(d*.20, -.30, z+.05)], .010, .004, 'hips', 'leg', .006)
    b.mirror(side); return b
def pane():  # level 4: the one behind the glass. Only the upper half was ever needed
    b = Body(); b.mat('frame', c=(.40, .39, .36), c2=(.27, .26, .24), f=5, r=.6, wr=.4).mat('glass', c=(.95, .78, .46), c2=(.88, .66, .34), f=1.4, r=.10, wr=.05).mat('shade', c=(.020, .016, .014), c2=(.008, .007, .007), f=6, r=.9, wr=.4)
    b.bone('hips', None, V(0, 1.3, 0)).bone('chest', 'hips', V(0, 1.0, .02)).bone('head', 'chest', V(0, 1.50, .03)); b.ell(V(0, 1.42, -.045), (.60, .66, .020), 'hips', 'glass', .004)
    for a, c in ((V(-.60, .80, 0), V(-.60, 2.05, 0)), (V(.60, .80, 0), V(.60, 2.05, 0)), (V(-.60, .80, 0), V(.60, .80, 0)), (V(-.60, 2.05, 0), V(.60, 2.05, 0)), (V(0, .80, .045), V(0, 2.05, .045))): b.cap(a, c, .040, .040, 'hips', 'frame', .004)
    for y in np.linspace(.86, 2.0, 12): b.cap(V(-.55, y, -.05), V(.55, y, -.05), .050, .050, 'hips', 'glass', .01)
    b.ell(V(0, 1.02, .005), (.20, .26, .022), 'chest', 'shade', .03).ell(V(0, 1.27, .005), (.235, .075, .022), 'chest', 'shade', .05).ell(V(0, 1.55, .008), (.088, .130, .020), 'head', 'shade', .02).cap(V(0, 1.36, .005), V(0, 1.46, .005), .036, .034, 'head', 'shade', .02)
    def arm(d, n):
        S = V(d*.215, 1.27, .010); e = S+V(d*.12, -.17, .004); w = e+V(-d*.02, .29, .004); b.bone('arm'+n, 'chest', S).bone('fore'+n, 'arm'+n, e).bone('hand'+n, 'fore'+n, w); b.cap(S, e, .034, .028, 'arm'+n, 'shade', .02).cap(e, w, .028, .020, 'fore'+n, 'shade', .015).ell(w+V(0, .045, 0), (.036, .046, .014), 'hand'+n, 'shade', .01)
        for i in range(5): o = (i-2)/2; b.cap(w+V(o*.028, .06, 0), w+V(o*.068, .145-.022*abs(o), .002), .0105, .0070, 'hand'+n, 'shade', .006)
    b.mirror(arm); return b
def host():  # level 5: impeccable manners, evening dress, and something from the sea where a head should be
    b = Body(); b.mat('suit', c=(.028, .026, .030), c2=(.014, .013, .016), f=5, r=.72, wr=.5, cloth=1).mat('shirt', c=(.72, .69, .62), c2=(.58, .53, .45), f=5, r=.8, wr=.3, cloth=1).mat('flesh', c=(.44, .16, .17), c2=(.20, .06, .085), f=6, r=.13, wr=1.1, vein=.6).mat('cup', c=(.76, .58, .50), c2=(.55, .34, .30), f=14, r=.16, wr=.5).mat('eye', c=(.86, .70, .30), c2=(.70, .48, .14), f=12, r=.04, wr=0, pupil=1).mat('glove', c=(.80, .78, .73), c2=(.62, .59, .53), f=6, r=.8, wr=.4, cloth=1).mat('red', c=(.42, .030, .035), c2=(.25, .015, .02), f=8, r=.5, wr=.3, cloth=1).mat('gold', c=(.70, .47, .16), c2=(.45, .28, .08), f=12, r=.18, wr=.2).mat('shoe', c=(.012, .011, .011), c2=(.02, .018, .017), f=9, r=.10, wr=.1)
    person(b, 2.18, hip=.51, sh=.815, neck=.055, thin=1.0, arm=.40, claw=1.12, handsize=.078, shw=.112, mat='suit', matl='suit', mathand='glove', mathead='shirt', legw=.92); shoes(b, 'shoe'); H = b.head+V(0, .06, -.01); c = b.at('neck')[1]
    b.ell(H+V(0, .10, -.05), (.125, .165, .150), 'head', 'flesh', .06).ell(H+V(0, -.01, .02), (.110, .085, .105), 'head', 'flesh', .06).mirror(lambda d, n: b.ell(H+V(d*.088, .015, .055), (.044, .036, .044), 'head', 'flesh', .02).ell(H+V(d*.096, .017, .070), (.030,)*3, 'head', 'eye', .003))
    for i in range(8):  # a beard that is not a beard
        a = -1.25+2.5*i/7; n = f'arm{i}x'; p = H+V(np.sin(a)*.085, -.055, .035+np.cos(a)*.065); b.bone(n, 'head', p).bone(n+'2', n, p+V(np.sin(a)*.03, -.17, .035*np.cos(a))); l = .36+.10*np.sin(i*2.4); q = [p+V(np.sin(a)*(.02+.05*f)+.022*np.sin(f*5+i), -l*f, .045*np.cos(a)*np.sin(f*2.4)) for f in np.linspace(0, 1, 9)]; b.line(q, .032, .007, [n]*4+[n+'2']*4, 'flesh', .014)
        for k in range(1, 8): b.ell(q[k]+V(np.sin(a)*.004, 0, .020-.0016*k), (.0098-.0008*k,)*3, n if k < 4 else n+'2', 'cup', .003)
    b.ell(V(0, c-.12, .070), (.052, .150, .046), 'chest', 'shirt', .012).mirror(lambda d, n: b.ell(V(d*.036, c-.012, .098), (.034, .021, .015), 'chest', 'red', .005, turn=rot(0, 0, d*10)).cap(V(d*.040, c-.02, .085), V(d*.030, c-.34, .108), .022, .013, 'chest', 'suit', .010)).ell(V(0, c-.012, .104), (.013,)*3, 'chest', 'red', .004)
    for i in range(3): b.ell(V(0, c-.09-.07*i, .118), (.007,)*3, 'chest', 'gold', .002)
    hy = b.at('hips')[1]
    for d, n in ((1, 'L'), (-1, 'R')):
        for i in range(5): x = d*(.02+.024*i); b.cap(V(x, hy+.10, -.095), V(x*1.25, hy-.50+.03*i, -.135), .030, .016, 'hips', 'suit', .03)
        w = b.at('hand'+n); e = b.at('fore'+n); q = e*.10+w*.90; b.cap(q, w*.98+e*.02, .036, .036, 'fore'+n, 'shirt', .006)
    return b
def borer():  # level 8: longer than the cave it lives in, and it smiles
    b = Body(); b.mat('skin', c=(.33, .33, .32), c2=(.17, .165, .16), f=2.4, r=.20, wr=1.7, vein=.4).mat('face', c=(.56, .53, .48), c2=(.38, .34, .30), f=4, r=.30, wr=1.0, vein=.5).mat('teeth', c=(.84, .80, .66), c2=(.58, .48, .30), f=9, r=.2, wr=.2).mat('dark', c=(.015, .010, .010), c2=(.006, .004, .004), f=6, r=.3, wr=.3).mat('eye', c=(.97, .96, .90), c2=(.92, .90, .80), f=6, r=.05, wr=0)
    n = 9; Y = lambda i: i*.52; W = [.44, .45, .45, .44, .43, .42, .40, .38, .34]
    for i in range(n): b.bone(f's{i}', None if i == 0 else f's{i-1}', V(0, Y(i), 0))
    for i in range(n): b.cap(V(0, Y(i)-.05, 0), V(0, Y(i)+.52, 0), W[i], W[min(i+1, 8)], f's{i}', 'skin', .12)
    for i in range(38): y = i*.122; k = min(8, int(y/.52)); r = W[k]+.018; b.line([V(np.cos(a)*r, y+.030*np.sin(a*2+i), np.sin(a)*r) for a in np.linspace(0, 6.283, 15)], .036, .036, f's{k}', 'skin', .035)
    H = V(0, 4.72, .10); b.bone('head', 's8', V(0, 4.45, 0)).bone('jaw', 'head', H+V(0, -.14, .05)); b.ell(H, (.37, .46, .36), 'head', 'face', .12).ell(H+V(0, -.30, .10), (.27, .15, .26), 'jaw', 'face', .10)
    b.mirror(lambda d, q: b.ell(H+V(d*.135, .12, .31), (.088, .100, .11), 'head', 'dark', .03, cut=1).ell(H+V(d*.135, .12, .235), (.024,)*3, 'head', 'eye', .003))
    b.line([V(np.sin(a)*.315, H[1]-.13+.17*abs(a/1.15)**1.7, H[2]+np.cos(a)*.345) for a in np.linspace(-1.15, 1.15, 13)], .062, .062, 'head', 'dark', .02)
    for i in range(23): a = -1.12+2.24*i/22; p = V(np.sin(a)*.372, H[1]-.13+.17*abs(a/1.15)**1.7, H[2]+np.cos(a)*.402); b.cap(p+V(0, .050, 0), p+V(0, -.012, .012), .021, .014, 'head', 'teeth', .003).cap(p+V(0, -.060, 0), p+V(0, -.006, .008), .019, .012, 'jaw', 'teeth', .003)
    return b
def watch():  # level 9: a street lamp that turns its head
    b = Body(); b.mat('iron', c=(.060, .064, .060), c2=(.030, .032, .030), f=4, r=.42, wr=.9, stain=.3).mat('skin', c=(.115, .110, .100), c2=(.055, .050, .046), f=5, r=.5, wr=1.2, vein=.7).mat('glass', c=(1., .92, .74), c2=(.96, .84, .60), f=3, r=.06, wr=.05).mat('dark', c=(.008, .007, .006), c2=(.004, .004, .003), f=6, r=.2, wr=.2)
    b.bone('hips', None, V(0, 1.75, 0)).bone('spine', 'hips', V(0, 2.35, 0)).bone('chest', 'spine', V(0, 2.9, 0)).bone('neck', 'chest', V(0, 3.15, 0)).bone('head', 'neck', V(0, 3.62, .16)); b.cap(V(0, 1.72, 0), V(0, 2.4, 0), .085, .060, 'hips', 'iron', .03).cap(V(0, 2.4, 0), V(0, 3.1, 0), .062, .072, 'spine', 'skin', .04).ell(V(0, 2.95, 0), (.13, .19, .085), 'chest', 'skin', .07)
    b.line([V(0, 3.12, 0), V(0, 3.45, -.04), V(0, 3.68, .04), V(0, 3.70, .20)], .046, .040, 'neck', 'iron', .02)
    for i in range(5): b.line([V(np.cos(a)*(.105-.008*i), 2.86+.045*i, np.sin(a)*(.072-.004*i)) for a in np.linspace(0, 6.28, 11)], .011, .011, 'chest', 'skin', .014)
    H = V(0, 3.56, .30); b.ell(H+V(0, .10, 0), (.23, .10, .23), 'head', 'iron', .03).cap(H+V(0, .10, 0), H+V(0, .22, 0), .06, .025, 'head', 'iron', .03).ell(H+V(0, -.035, .02), (.150, .145, .150), 'head', 'glass', .006).ell(H+V(0, -.03, .165), (.034, .050, .012), 'head', 'dark', .003)
    for i in range(6): a = i/6*6.28+.52; b.line([H+V(np.cos(a)*.19, .08, np.sin(a)*.19), H+V(np.cos(a)*.185, -.08, np.sin(a)*.185), H+V(np.cos(a)*.07, -.19, np.sin(a)*.07)], .012, .010, 'head', 'iron', .006)
    def limb(d, n):
        S = V(d*.12, 3.02, 0); e = V(d*.24, 2.25, -.03); w = V(d*.21, 1.45, .06); b.bone('arm'+n, 'chest', S).bone('fore'+n, 'arm'+n, e).bone('hand'+n, 'fore'+n, w).bone('finger'+n, 'hand'+n, w+V(0, -.12, 0)); b.cap(S, e, .034, .024, 'arm'+n, 'skin', .03).cap(e, w, .025, .017, 'fore'+n, 'skin', .015); hand(b, d, n, w, V(0, -1, .08), .15, 1.6, 'skin', thick=.0115)
        H0 = V(d*.07, 1.75, 0); k = V(d*.10, .92, .05); a = V(d*.10, .08, -.02); b.bone('leg'+n, 'hips', H0).bone('shin'+n, 'leg'+n, k).bone('foot'+n, 'shin'+n, a); b.cap(H0, k, .055, .034, 'leg'+n, 'iron', .03).cap(k, a, .036, .030, 'shin'+n, 'iron', .02).ell(a+V(0, -.03, .04), (.075, .045, .13), 'foot'+n, 'iron', .02)
    b.mirror(limb); return b
SPEC = dict(plaster=(plaster, .0088, 9000), snare=(snare, .0062, 15000), moth=(moth, .0058, 11000), pane=(pane, .0070, 7000), host=(host, .0074, 15000), borer=(borer, .017, 13000), watch=(watch, .0095, 11000), patient=(patient, .0072, 14000), listener=(howler, .0095, 13000), grin=(smiler, .0075, 13000), stray=(hound, .0068, 14000), borrower=(skin_stealer, .0072, 14000), blank=(faceling, .0078, 9000), thin=(wretch, .0066, 14000), guest=(partygoer, .0078, 10000), knot=(clump, .0070, 14000), undertow=(leviathan, .042, 13000))
def paint(b, P, N, G, lo, st, scale):
    R = np.array(b.r); W = near(R, P, len(b.mats), 11, .0018*scale); W /= W.sum(1, keepdims=True); col = np.zeros((len(P), 3)); ro = np.zeros(len(P)); hg = np.zeros(len(P)); n1 = noise(P, 60/scale, 11, 4); n2 = noise(P, 220/scale, 12, 3); big = noise(P, 9/scale, 13, 4)
    ridge = 1-np.abs(2*noise(P, 16/scale, 14, 4)-1); wrinkle = 1-np.abs(2*noise(P*V(1, 2.6, 1), 34/scale, 15, 3)-1); vein = np.clip((1-np.abs(2*noise(P, 7/scale, 16, 3)-1)-.93)/.07, 0, 1)
    for i, m in enumerate(b.mats):
        w = W[:, i]
        if w.max() < .01: continue
        t = np.clip((noise(P, m['f']/scale, 20+i, 5)-.32)/.36, 0, 1); c = np.array(m['c'])[None]*(1-t[:, None])+np.array(m['c2'])[None]*t[:, None]; c = c*(.80+.40*n1[:, None]); r = np.full(len(P), m['r'])+(n1-.5)*.25; h = (wrinkle*.0011+n1*.0010+n2*.00045)*m['wr']
        if m.get('vein'): c = c*(1-vein[:, None]*m['vein']*np.array([.35, .6, .45])); h += vein*.0011*m['vein']
        if m.get('fibre'): q = noise(P*V(1, .10, 1), 150/scale, 40, 3); c *= (.62+.76*q)[:, None]; h += q*.0026
        if m.get('cloth'): q = noise(P, 700/scale, 41, 1); c *= (.86+.28*q)[:, None]; h = h*.7+q*.0004+np.clip(noise(P*V(1, .55, 1), 13/scale, 42, 3)-.5, -.3, .3)*.020
        if m.get('stain'): q = np.clip((noise(P, 5/scale, 43, 5)-.52)/.12, 0, 1)*m['stain']; c = c*(1-q[:, None]*np.array([.45, .60, .72]))
        if m.get('crack'): q = np.clip((1-np.abs(2*noise(P, 15/scale, 44, 3)-1)-.955)/.045, 0, 1); c = c*(1-.80*q[:, None]); h -= q*.0035; q = np.clip((big-.60)/.06, 0, 1); c = c*(1-.35*q[:, None]); h -= q*.0012
        if m.get('stripe'): q = (np.sin(P[:, 1]*95+P[:, 0]*70) > .2)[:, None]; c = np.where(q, np.array(m['c2']), np.array(m['c']))*(.7+.5*n1[:, None])
        if m.get('pupil'):
            e = np.array([x for x in b.r if x[11] == i]); d = np.full(len(P), 9.); 
            for x in e: v = (P-x[1:4])/x[4]; l = np.linalg.norm(v, axis=1); f = V(0, .10, 1.) if scale < 3 else V(np.sign(x[1])*.7, .1, .7); f = f/np.linalg.norm(f) if b.name != 'stray' else (lambda z: z/np.linalg.norm(z))(x[1:4]-V(0, .98, .72)); a = np.arccos(np.clip((v@f)/(l+1e-9), -1, 1)); d = np.where(l < 1.35, np.minimum(d, a), d)
            c = np.where((d < .30)[:, None], V(.01, .008, .008), np.where((d < .62)[:, None], V(.42, .33, .18)*(.5+n2[:, None]), c*(1-.45*vein[:, None]*V(0, 1, 1)))); r[:] = .05; h[:] = 0
        col += c*w[:, None]; ro += r*w; hg += h*w
    ao = np.ones(len(P))
    for d in (.015, .04, .09): q = ((P+N*d*scale-lo)/st).T; ao = np.minimum(ao, np.clip(nd.map_coordinates(G, q, order=1, mode='nearest')/(d*scale)*1.15+.12, 0, 1)*.5+.5*ao)
    col *= (.30+.70*ao**1.3)[:, None]; return np.clip(col, 0, 1), np.clip(ro, .04, 1), hg*scale
def make(id):
    fn, st, tris = SPEC[id]; b = fn(); b.name = id; R = np.array(b.r); scale = 6. if id == 'undertow' else 2.4 if id == 'borer' else 1.; e = np.where(R[:, 0:1] == 0, np.maximum(R[:, 7:8], R[:, 8:9]), R[:, 4:7].max(1, keepdims=True)); A = np.minimum(R[:, 1:4], np.where(R[:, 0:1] == 0, R[:, 4:7], R[:, 1:4])); B = np.maximum(R[:, 1:4], np.where(R[:, 0:1] == 0, R[:, 4:7], R[:, 1:4])); lo = (A-e).min(0)-st*5; hi = (B+e).max(0)+st*5; n = np.ceil((hi-lo)/st).astype(int)
    G = field(R, lo, st, n); P, F, _, _ = measure.marching_cubes(G, 0, spacing=(st,)*3); P += lo; F = F[:, ::-1].copy()
    # keep the big pieces only
    from scipy.sparse import coo_matrix; from scipy.sparse.csgraph import connected_components
    k, lab = connected_components(coo_matrix((np.ones(len(F)), (F[:, 0], F[:, 1])), (len(P), len(P))), directed=False); keep = np.bincount(lab) > 60; F = F[keep[lab[F[:, 0]]]]
    P = P.astype('f4'); idx = F.astype('u4').ravel(); out = np.zeros_like(idx); c = mo.simplify(out, idx, P, target_index_count=tris*3, target_error=.02); F = out[:c].reshape(-1, 3); u, inv = np.unique(F, return_inverse=True); P = P[u]; F = inv.reshape(-1, 3).astype('u4')
    def grad(p):
        q = ((p-lo)/st); g = np.zeros((len(p), 3))
        for a in range(3): d = np.zeros(3); d[a] = .75; g[:, a] = nd.map_coordinates(G, (q+d).T, order=1, mode='nearest')-nd.map_coordinates(G, (q-d).T, order=1, mode='nearest')
        return g/(np.linalg.norm(g, axis=1, keepdims=True)+1e-12)
    if np.einsum('ij,ij->i', np.cross(P[F[:, 1]]-P[F[:, 0]], P[F[:, 2]]-P[F[:, 0]]), grad(P[F].mean(1))).mean() < 0: F = F[:, ::-1].copy()
    vm, F2, uv = xatlas.parametrize(P, F.astype('u4')); P2 = P[vm].astype(float); N2 = grad(P2); F2 = F2.astype(int); S = 1024
    pos, fid = raster(uv*S, F2, P2, S); m = fid >= 0; Q = pos[m]; Nq = grad(Q); col, ro, hg = paint(b, Q, Nq, G, lo, st, scale)
    C = np.zeros((S, S, 3)); C[m] = col; O = np.zeros((S, S)); O[m] = ro; H = np.zeros((S, S)); H[m] = hg; ix = nd.distance_transform_edt(~m, return_distances=False, return_indices=True); C = C[ix[0], ix[1]]; O = O[ix[0], ix[1]]; H = H[ix[0], ix[1]]
    a3 = np.linalg.norm(np.cross(P2[F2[:, 1]]-P2[F2[:, 0]], P2[F2[:, 2]]-P2[F2[:, 0]]), axis=1).sum(); t = uv[F2]*S; e1, e2 = t[:, 1]-t[:, 0], t[:, 2]-t[:, 0]; a2 = np.abs(e1[:, 0]*e2[:, 1]-e1[:, 1]*e2[:, 0]).sum(); px = np.sqrt(a3/a2); gx = nd.sobel(H, 1)/8/px; gy = nd.sobel(H, 0)/8/px; q = np.clip(np.stack([-gx, gy], -1)*1.0, -.85, .85); nr = np.dstack([q*.5+.5, O]); W = near(R, P2, len(b.bones), 10, .012*scale); s = np.argsort(-W, 1)[:, :4]; w = np.take_along_axis(W, s, 1); w[w < .05] = 0; w /= w.sum(1, keepdims=True); w8 = np.round(w*255).astype(int); w8[:, 0] += 255-w8.sum(1); bn = np.concatenate([s, w8], 1).astype('u1')
    img = lambda x: (np.clip(x, 0, 1)*255+.5).astype('u1'); srgb = lambda x: np.where(x < .0031, x*12.92, 1.055*np.clip(x, 1e-6, 1)**(1/2.4)-.055)
    import importlib.util as iu; argv = sys.argv; sys.argv = ['x', 'none', RES]; mp = iu.spec_from_file_location('mp', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'make_props.py')); M = iu.module_from_spec(mp); mp.loader.exec_module(M); sys.argv = argv
    M.write('c_'+id, P2.astype('f4'), N2.astype('f4'), uv.astype('f4'), F2.astype('u4')[:, :], img(np.dstack([srgb(C), np.ones((S, S))])), img(nr), bn); json.dump([dict(n=x[0], p=x[1], a=[round(v, 4) for v in x[2]]) for x in b.bones], open(f'{OUT}/c_{id}.json', 'w')); return id, len(P2), len(F2), len(b.bones)
@nb.njit(cache=True)
def raster(uv, F, P, S):
    pos = np.zeros((S, S, 3)); fid = np.full((S, S), -1)
    for f in range(len(F)):
        a, b, c = uv[F[f, 0]], uv[F[f, 1]], uv[F[f, 2]]; d = (b[0]-a[0])*(c[1]-a[1])-(c[0]-a[0])*(b[1]-a[1])
        if abs(d) < 1e-9: continue
        for y in range(max(0, int(min(a[1], b[1], c[1]))-1), min(S, int(max(a[1], b[1], c[1]))+2)):
            for x in range(max(0, int(min(a[0], b[0], c[0]))-1), min(S, int(max(a[0], b[0], c[0]))+2)):
                px, py = x+.5, y+.5; v = ((px-a[0])*(c[1]-a[1])-(c[0]-a[0])*(py-a[1]))/d; w = ((b[0]-a[0])*(py-a[1])-(px-a[0])*(b[1]-a[1]))/d; u = 1-v-w
                if u > -.02 and v > -.02 and w > -.02: pos[y, x] = P[F[f, 0]]*u+P[F[f, 1]]*v+P[F[f, 2]]*w; fid[y, x] = f
    return pos, fid
if __name__ == '__main__':
    ids = sys.argv[2:] or list(SPEC); make(ids[0]) if len(ids) == 1 else None
    if len(ids) == 1: print('ok', ids)
    else:
        with cf.ProcessPoolExecutor(3) as ex:
            for r in ex.map(make, ids): print(*r)
