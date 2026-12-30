"""Builds the material layers from the ambientCG sources plus painted patterns. Usage: make_materials.py <assets-src> <resources>"""
import math, sys, os, json, glob, numpy as np, concurrent.futures as cf
from PIL import Image, ImageDraw, ImageFilter
SRC, RES = sys.argv[1], sys.argv[2]; N = 1024
OUT = f'{RES}/assets/noclip/mat'; TEX = f'{RES}/assets/noclip/textures/block'
for d in (OUT, TEX): os.makedirs(d, exist_ok=True)
def load(n, kind, mode='RGB'):
    f = [x for x in glob.glob(f'{SRC}/mat/{n}/*') if x.rsplit('.')[-2].endswith('_'+kind)]
    return np.asarray(Image.open(f[0]).convert(mode).resize((N, N), Image.LANCZOS), float)/255 if f else None
def src(n):
    c = load(n, 'Color'); nr = load(n, 'NormalGL'); r = load(n, 'Roughness', 'L'); ao = load(n, 'AmbientOcclusion', 'L')
    if ao is not None: c = c*(.35+.65*ao[..., None])
    return c, (nr if nr is not None else np.dstack([np.full((N, N), .5)]*2+[np.ones((N, N))])), (r if r is not None else np.full((N, N), .8))
def noise(rng, k0, oct=5, pers=.5):  # tiles
    a = np.zeros((N, N))
    for o in range(oct):
        k = k0*2**o
        if k > N//2: break
        g = rng.random((k, k)); g = np.pad(g, 3, mode='wrap'); s = N//k; im = Image.fromarray((g*255).astype('u1')).resize(((k+6)*s,)*2, Image.BICUBIC)
        a += np.asarray(im, float)[3*s:3*s+N, 3*s:3*s+N]/255*pers**o
    return (a-a.min())/(a.max()-a.min())
def lum(c): return c@np.array([.3, .59, .11])
def tint(c, rgb, keep=.0):  # keeps the structure, changes the colour
    l = lum(c)[..., None]; l = l/l.mean(); return np.clip(l*np.array(rgb)*(1-keep)+c*keep, 0, 1)
def mix(a, b, m): m = m[..., None] if np.ndim(m) == 2 else m; return a*(1-m)+b*m
def hbump(nr, h, k):  # adds the slope of a height picture
    dx = (np.roll(h, 1, 1)-np.roll(h, -1, 1))*k; dy = (np.roll(h, -1, 0)-np.roll(h, 1, 0))*k; o = nr.copy(); o[..., 0] = np.clip(o[..., 0]+dx, 0, 1); o[..., 1] = np.clip(o[..., 1]+dy, 0, 1); return o
def pic(draw, S=2):
    im = Image.new('L', (N*S, N*S), 0); draw(ImageDraw.Draw(im), N*S); return np.asarray(im.resize((N, N), Image.LANCZOS), float)/255
def blur(a, r): b = Image.fromarray((np.clip(np.pad(a, 64, mode='wrap'), 0, 1)*255).astype('u1')).filter(ImageFilter.GaussianBlur(r)); return np.asarray(b, float)[64:-64, 64:-64]/255
def h(s): return tuple((int(s[i:i+2], 16)/255) for i in (0, 2, 4))

def lobby_pattern(d, s):
    w = s//8
    for i in range(8):
        x = i*w+w//2
        if i % 2 == 0:
            for k in range(16):
                y = k*s//16
                d.line([(x-w*.30, y+s*.034), (x, y+s*.006), (x+w*.30, y+s*.034)], fill=255, width=s//230)
                d.line([(x-w*.30, y+s*.044), (x, y+s*.016), (x+w*.30, y+s*.044)], fill=150, width=s//400)
        else:
            for q in (-.2, .2): d.line([(x+q*w, 0), (x+q*w, s)], fill=210, width=s//300)
            for k in range(32): d.ellipse([x-s*.003, k*s/32+s*.012, x+s*.003, k*s/32+s*.018], fill=230)
def damask(d, s):
    q = s//4
    for r in range(4):
        for c in range(4):
            cx, cy = c*q+q//2, (r*q+q//2+(q//2 if c % 2 else 0))
            for oy in (0, -s, s):
                y = cy+oy
                for k, (a, b) in enumerate(((.10, .42), (.055, .30))): d.polygon([(cx, y-b*q), (cx+a*q*2.2, y-b*q*.2), (cx+a*q, y+b*q*.35), (cx, y+b*q), (cx-a*q, y+b*q*.35), (cx-a*q*2.2, y-b*q*.2)], fill=255 if k == 0 else 0)
                for sx in (-1, 1):
                    for t in range(3): e = .07+.03*t; px = cx+sx*q*(.27+.06*t); py = y-q*(.22-.2*t); d.ellipse([px-e*q, py-e*q*1.5, px+e*q, py+e*q*1.5], fill=255); d.ellipse([px-e*q*.5, py-e*q*.8, px+e*q*.5, py+e*q*.8], fill=0)
                d.ellipse([cx-.045*q, y-.07*q, cx+.045*q, y+.07*q], fill=255)
def sprig_carpet(d, s):  # own pattern: rows of leaning sprigs between thin wavy lines
    for r in range(-1, 5):
        for c in range(-1, 5):
            x = (c+.5+(r % 2)*.5)*s/4; y = (r+.5)*s/4; f = 1 if r % 2 else -1; q = s/4
            d.line([(x-f*q*.10, y+q*.36), (x, y), (x+f*q*.14, y-q*.34)], fill=255, width=max(2, int(s/150)))
            for i in range(5):
                t = i/4; px = x+f*q*(-.08+.20*t); py = y+q*(.28-.56*t); w = q*(.17-.07*t)
                for g in (1, -1): d.polygon([(px, py), (px+g*w*.55, py-w*.75), (px+g*w*1.25, py-w*.55), (px+g*w*.75, py-w*.05)], fill=255 if g*f > 0 else 150)
    for r in range(-1, 6): d.line([(x, r*s/4+math.sin(x/s*8*math.pi+r*math.pi)*s/40) for x in range(-8, int(s)+9, 4)], fill=150, width=max(2, int(s/110)))
def party(d, s):
    rng = np.random.default_rng(5)
    for i in range(26):
        x, y, r = rng.random()*s, rng.random()*s, s*(.022+.02*rng.random()); g = int(90+165*rng.random())
        for ox in (-s, 0, s):
            for oy in (-s, 0, s): d.ellipse([x+ox-r, y+oy-r*1.2, x+ox+r, y+oy+r*1.2], fill=g); d.line([(x+ox, y+oy+r*1.2), (x+ox+r*.3, y+oy+r*3)], fill=g, width=s//500)
M = {}
def mat(id, **p):
    def w(f): M[id] = (f, p); return f
    return w
def simple(id, name, rgb=None, keep=0., gain=1., **p):
    def f(rng):
        c, n, r = src(name); c = tint(c, h(rgb), keep) if rgb else c; return np.clip(c*gain, 0, 1), n, r
    M[id] = (f, p)

@mat('wallpaper', tile=2, skirt='e6dcae', nrm=.8, sound='wood')
def _(rng):
    c, n, r = src('Wallpaper001A'); p = pic(lobby_pattern); base = np.ones((N, N, 3))*h('cdb354'); base = mix(base, np.ones(3)*h('a98f3a'), p*.62)
    c = base*(lum(c)[..., None]/lum(c).mean())**.8; a = noise(rng, 4, 5); c = mix(c, c*np.array([.80, .74, .58]), np.clip(a*1.6-.55, 0, 1)*.6); return c, hbump(n, blur(p, 1.2), .22), np.clip(r*.9+.05-.12*p, 0, 1)
@mat('wallpaper_stained', tile=2, skirt='c9bd8c', nrm=1.0, sound='wood')
def _(rng):
    c, n, r = M['wallpaper'][0](np.random.default_rng(1)); s, n2, r2 = src('Wallpaper002C'); m = np.clip((1-lum(s)/lum(s).max())*2.2, 0, 1); drip = blur(np.repeat(rng.random((1, N)), N, 0)**5, 5)*np.linspace(1, .1, N)[:, None]
    m = np.clip(m+drip*1.3*noise(rng, 2, 4), 0, 1); return mix(c, c*np.array([.42, .33, .2]), m*.62), (n+n2)/2, np.clip(r-.25*m, 0, 1)
simple('carpet', 'Carpet016', 'a5905a', .1, .92, tile=1.5, nrm=1.7, wet=.35, sound='wool')
simple('ceiling', 'OfficeCeiling001', 'd8cfa8', .2, 1., tile=3, nrm=1, sound='wood')
simple('ceiling_white', 'OfficeCeiling001', None, 0, .88, tile=3, nrm=1, sound='wood')
def lamp(col, kind):
    def f(rng):
        yy, xx = np.mgrid[0:N, 0:N]/N; e = np.minimum(np.minimum(xx, 1-xx), np.minimum(yy, 1-yy)); fr = (e < .035).astype(float); t = np.zeros((N, N))
        for q in (.27, .73): t += np.exp(-((xx-q)/.10)**2)
        pr = .93+.07*np.sin(xx*np.pi*64)*np.sin(yy*np.pi*64); g = (.80+.2*np.clip(t, 0, 1))*pr*(.94+.06*noise(rng, 4, 3)); g *= np.clip((e-.03)/.05, .55, 1)
        bugs = np.zeros((N, N))
        for _ in range(9): x, y, r = rng.random()*.8+.1, rng.random()*.8+.1, .003+.004*rng.random(); bugs = np.maximum(bugs, ((xx-x)**2+((yy-y)*1.6)**2 < r*r))
        g *= 1-.6*blur(bugs, 1); c = np.ones((N, N, 3))*np.array(h(col))*g[..., None]; c = mix(c, np.ones(3)*.23, fr); n = np.dstack([np.full((N, N), .5)]*2+[np.ones((N, N))]); return c, hbump(n, blur(1-fr, 2), .5), np.full((N, N), .35)
    return f
M['lamp'] = (lamp('fff3cf', 0), dict(tile=1, nrm=.5, light=[1.0, .87, .58, 7.0], sound='glass'))
M['lamp_cool'] = (lamp('f1f7ff', 0), dict(tile=1, nrm=.5, light=[.80, .93, 1.0, 7.5], sound='glass'))
M['lamp_red'] = (lamp('ff5a48', 0), dict(tile=1, nrm=.5, light=[1.0, .07, .04, 6.5], sound='glass'))
M['lamp_dim'] = (lamp('ffe0a8', 0), dict(tile=1, nrm=.5, light=[1.0, .66, .32, 3.0], sound='glass'))
M['lamp_warm'] = (lamp('ffe0a8', 0), dict(tile=1, nrm=.5, light=[1.0, .76, .45, 5.5], sound='glass'))
simple('concrete_wall', 'Concrete036', None, 0, .72, tile=4, nrm=1.2, skirt='', sound='stone')
simple('concrete_floor', 'Concrete042A', None, 0, .60, tile=4, nrm=1., wet=1., sound='stone')
simple('concrete_ceiling', 'Concrete031', None, 0, .62, tile=3, nrm=1., sound='stone')
simple('concrete_dark', 'Concrete032', None, 0, .42, tile=3, nrm=1.2, wet=.5, sound='stone')
simple('concrete_paint', 'Concrete046', None, 0, .75, tile=4, nrm=1, sound='stone')
simple('concrete_smooth', 'Concrete034', None, 0, .72, tile=4, nrm=1, sound='stone')
def stripe(base, rgb, hz):
    def f(rng):
        c, n, r = src(base); yy, xx = np.mgrid[0:N, 0:N]/N; m = ((xx > .42)&(xx < .58)) if not hz else (((xx*4+yy*4) % 1) < .5); m = m*np.clip(noise(rng, 8, 5)*3.2-.55, 0, 1); return mix(c*.6, np.ones(3)*h(rgb), m*.85), n, np.clip(r-.1*m, 0, 1)
    return f
M['parking_line'] = (stripe('Concrete042A', 'd8b52c', 0), dict(tile=1, nrm=1, wet=.7, sound='stone'))
M['hazard'] = (stripe('Metal046B', 'c79a1c', 1), dict(tile=1, nrm=1, sound='metal'))
simple('rust', 'Rust004', None, 0, .8, tile=2, nrm=1.3, sound='metal')
simple('diamond_plate', 'DiamondPlate008C', None, 0, .85, tile=1, nrm=1.2, sound='metal')
simple('metal_plates', 'MetalPlates006', None, 0, .8, tile=2, nrm=1, sound='metal')
simple('bricks', 'Bricks097', None, 0, .75, tile=2, nrm=1.2, sound='stone')
simple('office_wall', 'Plaster001', 'c9c4b4', 0, .92, tile=2, nrm=.8, skirt='3a3a3c', sound='wood')
simple('office_carpet', 'Carpet012', '3b4552', .3, 1, tile=1.5, nrm=1.4, sound='wool')
@mat('hotel_wall', tile=2, nrm=.9, skirt='4a2412', sound='wood')
def _(rng):
    c, n, r = src('Wallpaper001A'); p = pic(damask); b = mix(np.ones((N, N, 3))*h('6d1f1c'), np.ones(3)*h('a87d3c'), p*.75); a = noise(rng, 4, 5); return mix(b*(lum(c)[..., None]/lum(c).mean()), b*.45, np.clip(a*1.7-.8, 0, 1)*.7), hbump(n, blur(p, 1.5), .3), np.clip(.75-.35*p+.1*a, 0, 1)
@mat('hotel_carpet', tile=2, nrm=1.4, sound='wool')
def _(rng):
    c, n, r = src('Carpet013'); p = pic(sprig_carpet); l = (lum(c)/lum(c).mean())[..., None]; b = mix(np.ones((N, N, 3))*h('1d2f2b'), np.ones(3)*h('a3936a'), (p > .8)*.9); b = mix(b, np.ones(3)*h('47584a'), ((p > .4)&(p < .8))*.95); return np.clip(b*l**.6*mix(np.ones((N, N, 1)), np.array([.6]), np.clip(noise(rng, 4, 5)*1.6-.8, 0, 1)), 0, 1), n, np.full((N, N), .95)
simple('hotel_wood', 'Wood066', None, 0, .55, tile=1.5, nrm=1, sound='wood')
simple('hotel_ceiling', 'PaintedPlaster017', 'b9a98a', .2, .8, tile=2, nrm=1, sound='wood')
simple('pool_tile', 'Tiles133A', None, 0, .92, tile=1.5, nrm=.7, gloss=1, sound='stone')
simple('pool_tile_blue', 'Tiles132A', '7fc0c8', .5, .9, tile=1.5, nrm=.7, gloss=1, sound='stone')
simple('white_tile', 'Tiles107', None, 0, .85, tile=2, nrm=.6, gloss=1, sound='stone')
simple('checker', 'Tiles012', None, 0, .8, tile=2, nrm=.6, gloss=1, sound='stone')
simple('cave_wall', 'Rock030', None, 0, .62, tile=4, nrm=1.6, wet=.4, sound='stone')
simple('cave_floor', 'Rock020', None, 0, .55, tile=4, nrm=1.5, wet=.8, sound='stone')
simple('cave_dark', 'Rock035', None, 0, .8, tile=4, nrm=1.6, wet=.4, sound='stone')
simple('sand', 'Ground054', None, 0, .6, tile=3, nrm=1.3, sound='sand')
simple('asphalt', 'Asphalt025C', None, 0, .8, tile=3, nrm=1.2, wet=1., sound='stone')
M['asphalt_line'] = (stripe('Asphalt025C', 'c9c7bd', 0), dict(tile=1, nrm=1.2, wet=.6, sound='stone'))
simple('grass', 'Grass004', None, 0, .55, tile=3, nrm=1.5, sound='grass')
simple('dirt', 'Ground048', None, 0, .7, tile=3, nrm=1.5, sound='gravel')
simple('siding', 'WoodSiding007', None, .0, .85, tile=2, nrm=1.2, sound='wood')
simple('roof', 'RoofingTiles013A', None, 0, .6, tile=3, nrm=1.3, sound='stone')
simple('facade_a', 'Facade018A', None, 0, .85, tile=12, nrm=1, gloss=1, sound='stone')
simple('facade_b', 'Facade020A', None, 0, .85, tile=12, nrm=1, gloss=1, sound='stone')
simple('facade_c', 'Facade006', None, 0, .85, tile=12, nrm=1, gloss=1, sound='stone')
simple('planks', 'Planks037A', None, 0, .7, tile=2, nrm=1.3, sound='wood')
simple('corrugated', 'CorrugatedSteel007A', '7d8184', .15, .8, tile=2, nrm=1.4, sound='metal')
simple('wood_floor', 'WoodFloor043', None, 0, .6, tile=2, nrm=1, sound='wood')
simple('dark_metal', 'Metal046B', None, 0, .9, tile=2, nrm=1, sound='metal')
simple('slab_tile', 'Tiles138', None, 0, .8, tile=2, nrm=1, gloss=1, sound='stone')
@mat('party_wall', tile=2, nrm=.7, skirt='f2efe6', sound='wood')
def _(rng):
    c, n, r = src('Wallpaper001A'); p = pic(party); l = (lum(c)/lum(c).mean())[..., None]; b = np.ones((N, N, 3))*h('e7c94e'); cols = [h(x) for x in ('d8433c', '3d7fd0', '4faf56', 'e88ac0', 'f4f0e2')]
    for i, k in enumerate(cols): lo = .35+i*.13; m = ((p > lo)&(p <= lo+.13)).astype(float); b = mix(b, np.ones(3)*k, blur(m, .8))
    a = noise(rng, 4, 5); return mix(b*l, b*np.array([.5, .38, .25]), np.clip(a*1.8-1., 0, 1)*.8), n, r
@mat('hospital_wall', tile=3, nrm=.9, skirt='5b6a66', sound='wood')
def _(rng):
    c, n, r = src('PaintedPlaster017'); yy = np.mgrid[0:N, 0:N][0]/N; b = np.ones((N, N, 3))*h('b9bbaf'); b = mix(b, np.ones(3)*h('6f8a80'), (yy > .62).astype(float)); b = mix(b, np.ones(3)*h('3f4c48'), ((yy > .61)&(yy < .625)).astype(float)); a = noise(rng, 4, 5); return mix(b*(lum(c)/lum(c).mean())[..., None], b*np.array([.4, .33, .25]), np.clip(a*2-1.1, 0, 1)*.8), n, np.clip(r*.7, 0, 1)
@mat('void', tile=2, nrm=0, sound='stone')
def _(rng): return np.full((N, N, 3), .012), np.dstack([np.full((N, N), .5)]*2+[np.ones((N, N))]), np.ones((N, N))
# ---- 2.0: the levels off the main road. New ones always go to the end, the number of a material is its place
simple('white_void', 'Plaster001', 'f4f4f2', 0, 1., tile=4, nrm=.15, sound='stone')
simple('grass_red', 'Grass004', '8a2018', .05, .62, tile=3, nrm=1.5, sound='grass')
simple('bark', 'Wood066', '3a2a20', .2, .8, tile=1.5, nrm=1.6, sound='wood')
simple('moon', 'Ground054', '8d8f94', 0, .72, tile=5, nrm=1.5, sound='sand')
simple('insulation', 'Carpet016', 'd58a92', 0, .9, tile=2, nrm=2.2, sound='wool')
@mat('glow_board', tile=2, nrm=1, light=[1.0, .42, .10, 2.4], sound='wood')
def _(rng):
    c, n, r = src('WoodFloor043'); l = (lum(c)/lum(c).mean())[..., None]; return np.clip(np.ones((N, N, 3))*h('ff9a3c')*l**.8*(.75+.35*noise(rng, 4, 4)[..., None]), 0, 1), n, np.full((N, N), .5)
@mat('arcade_carpet', tile=3, nrm=1.4, sound='wool')
def _(rng):
    c, n, r = src('Carpet013'); l = (lum(c)/lum(c).mean())[..., None]; b = np.ones((N, N, 3))*h('15131f'); cols = [h(x) for x in ('d8377f', '2fa7c9', 'e0b13a', '7a4bd0')]
    def shapes(q):
        def f(d, s):
            g = np.random.default_rng(40+q)
            for i in range(9):
                x, y, a, k = g.random()*s, g.random()*s, g.random()*6.28, s*(.02+.035*g.random()); t = (i+q) % 3
                for ox in (-s, 0, s):
                    for oy in (-s, 0, s):
                        if t == 0: d.line([(x+ox+math.cos(a)*k*(j-3)*.9-math.sin(a)*k*(.5 if j % 2 else -.5), y+oy+math.sin(a)*k*(j-3)*.9+math.cos(a)*k*(.5 if j % 2 else -.5)) for j in range(7)], fill=255, width=s//130)
                        elif t == 1: d.ellipse([x+ox-k, y+oy-k, x+ox+k, y+oy+k], outline=255, width=s//140)
                        else: d.polygon([(x+ox+math.cos(a+j*2.094)*k, y+oy+math.sin(a+j*2.094)*k) for j in range(3)], outline=255, width=s//150)
        return f
    for q, k in enumerate(cols): b = mix(b, np.ones(3)*np.array(k), pic(shapes(q))*.85)
    return np.clip(b*l**.7*mix(np.ones((N, N, 1)), np.array([.55]), np.clip(noise(rng, 4, 5)*1.6-.8, 0, 1)), 0, 1), n, np.full((N, N), .95)
simple('arcade_wall', 'PaintedPlaster017', '5a1a22', .1, .85, tile=3, nrm=1, skirt='1a1416', sound='wood')
simple('beige_wall', 'Plaster001', 'c4ae88', 0, .85, tile=2, nrm=.9, skirt='6b5338', sound='wood')
simple('lino', 'Tiles138', '9a8f78', .2, .8, tile=2, nrm=.4, gloss=1, wet=.3, sound='stone')
simple('courtyard', 'Concrete046', 'dcdcd8', .2, .95, tile=4, nrm=.8, sound='stone')
M['lamp_orange'] = (lamp('ffb45a', 0), dict(tile=1, nrm=.5, light=[1.0, .52, .19, 7.0], sound='glass'))
ORDER = list(M)
def build(i):
    k = ORDER[i]; f, p = M[k]; c, n, r = f(np.random.default_rng(100+i)); c = np.clip(c, 0, 1)
    Image.fromarray((c*255).astype('u1')).save(f'{OUT}/{k}_a.jpg', quality=88)
    Image.fromarray((np.clip(np.dstack([n[..., 0], n[..., 1], r]), 0, 1)*255).astype('u1')).save(f'{OUT}/{k}_n.jpg', quality=88, subsampling=0)
    t = p['tile']; m = min(N, max(64, int(N/t))) if t > 1 else N; Image.fromarray((c[:m, :m]*255).astype('u1')).resize((64, 64), Image.LANCZOS).save(f'{TEX}/{k}.png')
    lin = c**2.2; return dict(id=k, avg=[round(float(x), 4) for x in lin.reshape(-1, 3).mean(0)], rough=round(float(r.mean()), 3), **p)
if __name__ == '__main__':
    with cf.ProcessPoolExecutor(8) as ex: J = list(ex.map(build, range(len(ORDER))))
    json.dump(J, open(f'{RES}/noclip_materials.json', 'w'), indent=0); print(len(J), 'materials')
