"""Builds the props: CC0 Poly Haven models (reduced) and own small models. Usage: make_props.py <assets-src> <resources> [only...]"""
import sys, os, json, io, math, numpy as np, concurrent.futures as cf
from PIL import Image, ImageDraw, ImageFont, ImageFilter
SRC, RES, ONLY = sys.argv[1], sys.argv[2], sys.argv[3:]
OUT = f'{RES}/assets/noclip/mesh'; os.makedirs(OUT, exist_ok=True); F = '/usr/share/fonts/liberation/LiberationSans-Bold.ttf'
def write(id, P, N, T, tri, col, nr, bones=None):  # col RGBA, nr RGB = normal xy + roughness
    lo, hi = P.min(0), P.max(0); nv = len(P); B = np.zeros((nv, 8), 'u1') if bones is None else bones
    if bones is None: B[:, 4] = 255
    rec = np.zeros(nv, dtype=[('p', '<f4', 3), ('n', '<f4', 3), ('t', '<f4', 2), ('b', 'u1', 8)]); rec['p'], rec['n'], rec['t'], rec['b'] = P, N, T, B
    with open(f'{OUT}/{id}.msh', 'wb') as f: f.write(np.array([0x4D53484E, nv, tri.size], '<i4').tobytes()+np.r_[lo, hi].astype('<f4').tobytes()+rec.tobytes()+tri.astype('<i4').tobytes())
    col = Image.fromarray(col) if isinstance(col, np.ndarray) else col
    al = np.asarray(col.convert('RGBA'))[..., 3]
    for e in ('jpg', 'png'):
        if os.path.exists(f'{OUT}/{id}_a.{e}'): os.remove(f'{OUT}/{id}_a.{e}')
    if al.min() < 250: col.save(f'{OUT}/{id}_a.png', optimize=True)
    else: col.convert('RGB').save(f'{OUT}/{id}_a.jpg', quality=88)
    (Image.fromarray(nr) if isinstance(nr, np.ndarray) else nr).convert('RGB').save(f'{OUT}/{id}_n.jpg', quality=86, subsampling=0)
    return dict(id=id, tris=tri.size//3, size=[round(float(x), 2) for x in np.r_[lo, hi]])
# ---------------------------------------------------------------- Poly Haven
# id: (source, triangles, texture size, options)  options: x/z=(lo,hi) part of the box to keep, s=scale, r=turn in degrees, on='floor|wall|ceil', c=False keeps the middle
PH = dict(
 office_desk=('metal_office_desk', 3000, 1024, {}), school_chair=('SchoolChair_01', 1800, 512, {}), mono_chair=('plastic_monobloc_chair_01', 2200, 512, {}), shelf_cabinet=('drawer_cabinet', 4000, 1024, {}), laptop=('classic_laptop', 3500, 1024, {}),
 television=('Television_01', 1600, 512, {}), shelves=('steel_frame_shelves_01', 3000, 512, dict(s=.1)), cardboard_box=('cardboard_box_01', 1500, 512, {}), wooden_crate=('wooden_crate_01', 2500, 512, {}), trash_can=('metal_trash_can', 3000, 512, dict(x=(0, .5))),
 pipes=('modular_industrial_pipes_01', 6000, 1024, {}), power_box=('power_box_01', 3000, 512, dict(on='wall')), utility_box=('utility_box_01', 2500, 512, {}), generator=('portable_generator', 7000, 1024, {}), gothic_bed=('GothicBed_01', 6000, 1024, {}),
 nightstand=('ClassicNightstand_01', 2000, 512, {}), chandelier=('Chandelier_01', 7000, 512, dict(on='ceil')), grandfather_clock=('vintage_grandfather_clock_01', 5000, 1024, {}), picture=('hanging_picture_frame_02', 2000, 512, dict(on='wall')),
 sofa=('Sofa_01', 3500, 1024, {}), armchair=('ArmChair_01', 3500, 512, {}), wheelchair=('wheelchair_01', 7000, 512, {}), covered_car=('covered_car', 7000, 1024, {}), barrier=('concrete_road_barrier', 1500, 512, {}), street_lamp=('street_lamp_01', 3500, 512, {}),
 hydrant=('fire_hydrant', 3500, 512, dict(x=(0, .5))), dead_trunk=('dead_tree_trunk', 2500, 512, {}), boulder=('namaqualand_boulder_02', 3000, 512, {}), rock=('boulder_01', 2500, 512, {}), roots=('root_cluster_01', 8000, 1024, {}), bed_frame=('old_bed_frame', 6000, 512, {}),
 lifebuoy=('lifebuoy', 1800, 512, dict(on='wall')), duck=('rubber_duck_toy', 1500, 512, {}), camera=('security_camera_01', 2000, 512, dict(on='wall')), wet_floor=('WetFloorSign_01', 700, 512, {}), plant=('potted_plant_01', 9000, 1024, {}), trashbag=('trashbag', 1800, 512, {}),
 tyre=('old_tyre', 1500, 512, {}), barrel=('barrel_03', 1500, 512, {}), barrel_red=('Barrel_01', 1800, 512, {}), flashlight=('small_plastic_torch', 4000, 512, dict(c=False)), lantern_torch=('pastic_torch_6v', 3500, 512, dict(c=False)), rations=('long_life_food', 3000, 512, {}),
 payphone=('korean_public_payphone_01', 5000, 512, dict(on='wall')), gnome=('garden_gnome', 3000, 512, {}), jug=('plastic_bottle_gallon', 2500, 512, {}), picnic_table=('wooden_picnic_table', 3500, 512, {}), ceiling_fan=('ceiling_fan', 3000, 512, dict(on='ceil')), globe_lamp=('modern_ceiling_lamp_01', 2500, 512, dict(on='ceil')),
 bookshelf=('wooden_bookshelf_worn', 2500, 512, {}), aircon=('exterior_aircon_unit', 3500, 512, dict(x=(0, .5), on='wall')), stove=('electric_stove', 4000, 1024, {}), dining_table=('dining_table', 1500, 512, {}), dining_chair=('dining_chair_02', 2500, 512, {}),
 medical_box=('medical_box', 2000, 512, {}), tool_chest=('metal_tool_chest', 4000, 512, {}), suitcase=('vintage_suitcase', 2500, 512, dict(x=(0, .5))), castle_door=('large_castle_door', 4000, 1024, {}), extinguisher=('korean_fire_extinguisher_01', 3000, 512, {}), bust=('marble_bust_01', 3000, 512, {}),
 video_camera=('vintage_video_camera', 4000, 512, {}), day_bed=('vintage_day_bed', 2000, 512, {}), side_table=('side_table_01', 1000, 512, {}), desk_lamp=('desk_lamp_arm_01', 3000, 512, {}), horse=('horse_statue_01', 4000, 512, {}), cat=('concrete_cat_statue', 2500, 512, {}), wine_barrel=('wine_barrel_01', 2500, 512, {}))
def ph(id):
    import trimesh, meshoptimizer as mo
    src, tris, ts, o = PH[id]; g = [m for m in trimesh.load(f'{SRC}/prop/{src}/m.gltf', process=False).dump() if hasattr(m, 'faces')]
    if 'x' in o:
        lo = min(m.vertices[:, 0].min() for m in g); hi = max(m.vertices[:, 0].max() for m in g); a, b = lo+(hi-lo)*o['x'][0], lo+(hi-lo)*o['x'][1]; q = []
        for m in g:
            c = m.triangles_center[:, 0]; k = (c >= a)&(c <= b)
            if k.any(): m2 = m.copy(); m2.update_faces(k); m2.remove_unreferenced_vertices(); q.append(m2)
        g = q
    mats = {}
    for m in g: mt = m.visual.material; mats.setdefault((mt.name or '').split('.')[0], mt)
    keys = list(mats); n = len(keys); cols = 1 if n == 1 else 2 if n <= 4 else 3; rows = -(-n//cols); cw, ch = ts//cols if n > 1 else ts, ts//cols if n > 1 else ts
    C = Image.new('RGBA', (cw*cols, ch*rows)); NR = Image.new('RGB', C.size, (128, 128, 200)); P, N, T, I = [], [], [], []; off = 0
    for i, k in enumerate(keys):
        m = mats[k]; x, y = i%cols*cw, i//cols*ch; bc = m.baseColorTexture; f = m.baseColorFactor
        c = bc.convert('RGBA').resize((cw, ch), Image.LANCZOS) if bc is not None else Image.new('RGBA', (cw, ch), tuple(int(v) for v in (f if f is not None else (200, 200, 200, 255))))
        if m.alphaMode in (None, 'OPAQUE'): c.putalpha(255)
        if id == 'flashlight':  # black metal instead of yellow plastic
            z = np.asarray(c).astype(float); sat = (z[..., :3].max(-1)-z[..., :3].min(-1))/(z[..., :3].max(-1)+1); l = z[..., :3].mean(-1, keepdims=True); k = np.clip(sat*4-.6, 0, 1)[..., None]; z[..., :3] = z[..., :3]*(1-k)+(l*.20+6)*np.array([1, 1.01, 1.05])*k; c = Image.fromarray(np.clip(z, 0, 255).astype('u1'))
        C.paste(c, (x, y)); nt = m.normalTexture; mr = m.metallicRoughnessTexture; q = np.full((ch, cw, 3), 128, 'u1'); q[..., 2] = 160
        if nt is not None: q[..., :2] = np.asarray(nt.convert('RGB').resize((cw, ch), Image.LANCZOS))[..., :2]
        if mr is not None: q[..., 2] = np.asarray(mr.convert('RGB').resize((cw, ch), Image.LANCZOS))[..., 1]
        NR.paste(Image.fromarray(q), (x, y))
    for m in g:
        i = keys.index((m.visual.material.name or '').split('.')[0]); uv = m.visual.uv*[1, -1]+[0, 1]; uv = uv-np.floor(np.median(uv, 0))
        if n > 1: uv = (np.clip(uv, .002, .998)+[i%cols, i//cols])/[cols, rows]
        P.append(np.asarray(m.vertices)); N.append(np.asarray(m.vertex_normals)); T.append(uv); I.append(np.asarray(m.faces)+off); off += len(m.vertices)
    P, N, T, I = np.vstack(P)*o.get('s', 1), np.vstack(N), np.vstack(T), np.vstack(I)
    if len(I) > tris:
        P4 = np.ascontiguousarray(P, 'f4'); d = np.zeros(I.size, 'u4'); err = .02
        for opt, err in ((0, .03), (0, .1), (0, .3)):
            k = mo.simplify(d, I.astype('u4').ravel(), P4, target_index_count=tris*3, target_error=err)
            if k <= tris*4.5: break
        I = d[:k].reshape(-1, 3).astype(int)
    u, inv = np.unique(I, return_inverse=True); P, N, T, I = P[u], N[u], T[u], inv.reshape(-1, 3)
    if o.get('r'): a = math.radians(o['r']); R = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]]); P, N = P@R.T, N@R.T
    lo, hi = P.min(0), P.max(0)
    if o.get('c', True):
        on = o.get('on', 'floor'); mv = np.array([-(lo[0]+hi[0])/2, -lo[1], -(lo[2]+hi[2])/2])
        if on == 'ceil': mv[1] = 1-hi[1]           # hangs below the top of its block
        if on == 'wall': mv[1] = .5-(lo[1]+hi[1])/2; mv[2] = -.5-lo[2]  # its back touches the wall at -z
        P = P+mv
    else: P = P-(lo+hi)/2
    return write(id, P, N, T, I, C, NR)
# ---------------------------------------------------------------- own models
class B:  # collects boxes, tubes and turned shapes, all in one picture
    def __init__(s, size=512): s.v = []; s.n = []; s.t = []; s.i = []; s.k = 0; s.im = Image.new('RGBA', (size, size), (128, 128, 128, 255)); s.d = ImageDraw.Draw(s.im); s.rgh = Image.new('L', (size, size), 180); s.dr = ImageDraw.Draw(s.rgh); s.h = Image.new('L', (size, size), 128); s.dh = ImageDraw.Draw(s.h); s.z = size
    def add(s, P, N, T, I): s.v.append(np.asarray(P, float)); s.n.append(np.asarray(N, float)); s.t.append(np.asarray(T, float)); s.i.append(np.asarray(I)+s.k); s.k += len(P)
    def quad(s, a, b, c, d, r):  # a top left, b top right, c bottom right, d bottom left; r = rectangle 0..1
        a, b, c, d = map(np.array, (a, b, c, d)); n = np.cross(d-a, b-a); n = n/np.linalg.norm(n); s.add([a, b, c, d], [n]*4, [(r[0], r[1]), (r[2], r[1]), (r[2], r[3]), (r[0], r[3])], [[0, 2, 1], [0, 3, 2]])
    def box(s, x0, y0, z0, x1, y1, z1, r, front=None, faces='xXyYzZ'):
        f = front or r
        if 'Z' in faces: s.quad((x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1), f)
        if 'z' in faces: s.quad((x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0), f if front else r)
        if 'X' in faces: s.quad((x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1), r)
        if 'x' in faces: s.quad((x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0), r)
        if 'Y' in faces: s.quad((x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1), r)
        if 'y' in faces: s.quad((x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0), r)
    def lathe(s, prof, r, axis=1, at=(0, 0, 0), n=16, jit=0, seed=0):  # prof: (radius, height) list
        rng = np.random.default_rng(seed); prof = np.array(prof, float); m = len(prof); a = np.linspace(0, 2*np.pi, n+1); d = np.gradient(prof, axis=0); P, N, T = [], [], []; j = 1+jit*(rng.random((m, n+1))-.5); j[:, -1] = j[:, 0]; L = np.r_[0, np.cumsum(np.linalg.norm(np.diff(prof, axis=0), axis=1))]; L /= L[-1]
        for i in range(m):
            for k in range(n+1):
                c, q = math.cos(a[k]), math.sin(a[k]); rr = prof[i, 0]*j[i, k]; P.append((c*rr, prof[i, 1], q*rr)); nn = np.array([c*d[i, 1], -d[i, 0], q*d[i, 1]]); nn = nn/(np.linalg.norm(nn)+1e-9); N.append(nn); T.append((r[2]-(r[2]-r[0])*k/n, r[3]+(r[1]-r[3])*L[i]))
        I = [t for i in range(m-1) for k in range(n) for t in ((i*(n+1)+k, (i+1)*(n+1)+k, i*(n+1)+k+1), ((i+1)*(n+1)+k, (i+1)*(n+1)+k+1, i*(n+1)+k+1))]
        P, N = np.array(P), np.array(N)
        if axis == 0: P, N = P[:, [1, 0, 2]]*[1, -1, 1], N[:, [1, 0, 2]]*[1, -1, 1]
        if axis == 2: P, N = P[:, [0, 2, 1]]*[1, -1, 1], N[:, [0, 2, 1]]*[1, -1, 1]
        s.add(P+np.array(at), N, T, I)
    def tube(s, pts, rad, r, n=10):
        pts = np.array(pts, float); 
        for a, b in zip(pts[:-1], pts[1:]):
            d = b-a; L = np.linalg.norm(d); d /= L; u = np.cross(d, [0, 1, 0] if abs(d[1]) < .9 else [1, 0, 0]); u /= np.linalg.norm(u); w = np.cross(d, u); P, N, T = [], [], []
            for e in (0, 1):
                for k in range(n+1): q = 2*np.pi*k/n; nn = u*math.cos(q)+w*math.sin(q); P.append(a+d*L*e+nn*rad); N.append(nn); T.append((r[0]+(r[2]-r[0])*k/n, r[1]+(r[3]-r[1])*e))
            s.add(P, N, T, [t for k in range(n) for t in ((k, k+1, n+1+k), (k+1, n+2+k, n+1+k))])
    def rect(s, r, col, rough=.6, noise=8, seed=1, src=None):  # paints an area; src: a material to take
        z = s.z; x0, y0, x1, y1 = [int(q*z) for q in r]; w, h = x1-x0, y1-y0
        if src: 
            im = Image.open(f'{RES}/assets/noclip/mat/{src}_a.jpg').resize((w, h), Image.LANCZOS); a = np.asarray(im, float); 
            if col: a = a*(np.array(col)/a.reshape(-1, 3).mean(0))
        else: a = np.ones((h, w, 3))*np.array(col)
        rng = np.random.default_rng(seed); g = np.asarray(Image.fromarray((rng.random((9, 9))*255).astype('u1')).resize((w, h), Image.BICUBIC), float)/255-.5; a = a*(1+g[..., None]*.35)+rng.normal(0, noise, (h, w))[..., None]
        s.im.paste(Image.fromarray(np.clip(a, 0, 255).astype('u1')), (x0, y0)); s.dr.rectangle([x0, y0, x1, y1], fill=int(rough*255))
    def text(s, xy, t, size, col, anchor='mm', font=F): s.d.text((xy[0]*s.z, xy[1]*s.z), t, font=ImageFont.truetype(font, int(size*s.z)), fill=col, anchor=anchor)
    def groove(s, r, depth=60, w=.008): z = s.z; q = [int(v*z) for v in r]; s.dh.rectangle(q, outline=128-depth, width=int(w*z)); s.d.rectangle(q, outline=(30, 28, 26, 255), width=max(1, int(w*z*.4)))
    def done(s, id):
        h = np.asarray(s.h.filter(ImageFilter.GaussianBlur(1.2)), float); l = np.asarray(s.im.convert('L').filter(ImageFilter.GaussianBlur(.7)), float); h = h+l*.18; nx = np.clip(128+(np.roll(h, 1, 1)-np.roll(h, -1, 1))*2, 0, 255); ny = np.clip(128+(np.roll(h, -1, 0)-np.roll(h, 1, 0))*2, 0, 255)
        return write(id, np.vstack(s.v), np.vstack(s.n), np.vstack(s.t), np.vstack(s.i), s.im, np.dstack([nx, ny, np.asarray(s.rgh)]).astype('u1'))
OWN = {}
def own(f): OWN[f.__name__] = f; return f
def door(id, body, src, frame, sign=None, signcol=None, window=False, panels=0, bar=False, num=None, ajar=False, numsize=.05):  # stands against the wall at -z, 1 wide 2 high
    b = B(1024); b.rect((0, 0, .5, 1), body, .5, 3, src=src); b.rect((.5, 0, .75, 1), frame, .5, 3); b.rect((.75, 0, 1, .5), (170, 165, 150), .25, 2); b.rect((.75, .5, 1, 1), (20, 22, 24), .15, 1)
    if panels:
        for k in range(panels):
            y0 = .06+k*.9/panels; b.groove((.06, y0, .44, y0+.9/panels-.05)); b.groove((.09, y0+.03, .41, y0+.9/panels-.08), 40)
    if window: b.d.rectangle([.15*1024, .12*1024, .35*1024, .42*1024], fill=(18, 20, 22, 255)); b.dr.rectangle([.15*1024, .12*1024, .35*1024, .42*1024], fill=30); b.groove((.14, .11, .36, .43), 50, .01)
    if sign: b.d.rectangle([.08*1024, .30*1024, .42*1024, .40*1024], fill=signcol); b.text((.25, .35), sign, .05, 'white')
    if num: b.text((.25, .17 if numsize < .1 else .24), num, numsize, (214, 180, 96, 255))
    z = -.5
    if not ajar: b.box(-.44, 0, z, .44, 1.94, z+.07, (.02, .02, .03, .9), front=(0, 0, .5, 1), faces='XxYZ')
    for x0, x1, y0, y1 in ((-.5, -.44, 0, 2), (.44, .5, 0, 2), (-.5, .5, 1.94, 2)): b.box(x0, y0, z, x1, y1, z+.12, (.55, .05, .7, .95), faces='xXyYZ')
    if ajar:  # a black gap, and the leaf swung out into the room
        b.box(-.44, 0, z, .44, 1.94, z+.012, (.76, .51, .99, .99), faces='Z'); k = len(b.v); b.box(-.44, 0, z+.02, .44, 1.94, z+.07, (.02, .02, .03, .9), front=(0, 0, .5, 1), faces='XxYZz'); a = math.radians(-62); c, q = math.cos(a), math.sin(a)
        for j in range(k, len(b.v)): v = b.v[j] = np.array(b.v[j], float); n = b.n[j] = np.array(b.n[j], float); X, Z = v[:, 0]+.44, v[:, 2]-z-.045; v[:, 0], v[:, 2] = X*c+Z*q-.44, -X*q+Z*c+z+.045; X, Z = n[:, 0].copy(), n[:, 2].copy(); n[:, 0], n[:, 2] = X*c+Z*q, -X*q+Z*c
        return b.done(id)
    if bar: b.box(-.34, .92, z+.1, .34, 1.0, z+.15, (.78, .05, .95, .2)); b.box(-.36, .88, z+.06, -.28, 1.04, z+.12, (.78, .05, .95, .2)); b.box(.28, .88, z+.06, .36, 1.04, z+.12, (.78, .05, .95, .2))
    else: b.lathe([(0, .16), (.035, .155), (.045, .13), (.03, .11), (.012, .09), (.012, .07), (.05, .07)], (.78, .05, .95, .45), axis=2, at=(.34, .98, z), n=14)
    return b.done(id)
@own
def door_office(i): return door(i, (150, 132, 104), 'hotel_wood', (92, 90, 86), window=True)
@own
def door_hotel(i): return door(i, (92, 50, 28), 'hotel_wood', (60, 32, 18), panels=3, num='514')
@own
def door_metal(i): return door(i, (96, 104, 104), 'dark_metal', (70, 74, 74), sign='MAINTENANCE', signcol=(150, 40, 30, 255))
@own
def door_exit(i): return door(i, (126, 34, 28), 'dark_metal', (60, 60, 60), bar=True, sign='EXIT', signcol=(24, 110, 60, 255))
@own
def door_white(i): return door(i, (196, 192, 180), 'office_wall', (180, 176, 164), panels=2)
@own
def ajar_office(i): return door(i, (150, 132, 104), 'hotel_wood', (92, 90, 86), window=True, ajar=True)
@own
def ajar_hotel(i): return door(i, (92, 50, 28), 'hotel_wood', (60, 32, 18), panels=3, num='514', ajar=True)
@own
def ajar_metal(i): return door(i, (96, 104, 104), 'dark_metal', (70, 74, 74), sign='MAINTENANCE', signcol=(150, 40, 30, 255), ajar=True)
@own
def ajar_white(i): return door(i, (196, 192, 180), 'office_wall', (180, 176, 164), panels=2, ajar=True)
@own
def elevator(i):
    b = B(1024); b.rect((0, 0, .5, 1), (150, 152, 154), .28, 2, src='dark_metal'); b.rect((.5, 0, .75, 1), (96, 96, 98), .35, 2); b.rect((.75, 0, 1, 1), (18, 18, 18), .4, 1); b.text((.875, .2), '4', .12, (255, 70, 40, 255)); z = -.5
    for x0 in (-.94, .01): b.box(x0, 0, z, x0+.93, 2.3, z+.06, (0, 0, .5, 1), faces='xXYZ')
    for x0, x1, y0, y1 in ((-1.1, -.95, 0, 2.5), (.95, 1.1, 0, 2.5), (-1.1, 1.1, 2.32, 2.5)): b.box(x0, y0, z, x1, y1, z+.14, (.55, .05, .7, .95), faces='xXyYZ')
    b.box(-.2, 2.55, z, .2, 2.8, z+.05, (.8, .6, .95, .9), front=(.77, .08, .98, .32)); b.box(1.2, 1.0, z, 1.34, 1.3, z+.03, (.55, .05, .7, .3)); return b.done(i)
@own
def exit_sign(i):
    b = B(512); b.rect((0, 0, 1, .5), (16, 168, 78), .4, 2); b.text((.5, .26), 'EXIT', .36, (235, 255, 240, 255)); b.rect((0, .5, 1, 1), (60, 60, 60), .5, 3); b.box(-.32, .5, -.5, .32, .82, -.42, (.1, .55, .9, .95), front=(0, 0, 1, .5)); return b.done(i)
@own
def tube_light(i):  # hangs under the ceiling
    b = B(512); b.rect((0, 0, 1, .5), (150, 150, 146), .5, 4); b.rect((0, .5, 1, 1), (255, 255, 255), .3, 0); b.box(-.7, .80, -.12, .7, .86, .12, (.05, .05, .95, .45)); b.box(-.7, .74, -.05, .7, .80, .05, (.05, .05, .95, .45))
    for z in (-.07, .07): b.lathe([(.001, -.66), (.02, -.66), (.02, .66), (.001, .66)], (.1, .6, .9, .9), axis=0, at=(0, .765, z), n=10)
    for x in (-.5, .5): b.tube([(x, .86, 0), (x, 1, 0)], .008, (.05, .05, .1, .1), 6)
    return b.done(i)
@own
def cage_lamp(i):  # wall lamp
    b = B(256); b.rect((0, 0, 1, .5), (70, 66, 60), .5, 6); b.rect((0, .5, 1, 1), (255, 252, 240), .3, 0); b.lathe([(.001, .02), (.13, .02), (.13, .07), (.10, .09), (.001, .09)], (.05, .05, .95, .45), axis=2, at=(0, .5, -.52), n=18); b.lathe([(.001, .26), (.05, .25), (.075, .2), (.075, .08)], (.1, .6, .9, .9), axis=2, at=(0, .5, -.52), n=14)
    for k in range(6): a = math.pi*k/3; c, s = math.cos(a)*.095, math.sin(a)*.095; b.tube([(c, .5+s, -.45), (c, .5+s, -.28), (0, .5, -.22)], .008, (.05, .05, .2, .2), 5)
    return b.done(i)
def pipe(i, r, axis, col, src, flange=True):
    b = B(512); b.rect((0, 0, 1, 1), col, .5, 5, src=src); L = [(r, -.5), (r, .5)]; b.lathe(L, (0, 0, 1, 1), axis=axis, at=(0, .5, 0), n=22)
    if flange: b.lathe([(r, -.06), (r*1.28, -.055), (r*1.28, .055), (r, .06)], (0, .1, 1, .3), axis=axis, at=(0, .5, 0), n=22)
    return b.done(i)
@own
def pipe_big(i): return pipe(i, .30, 0, None, 'rust')
@own
def pipe_mid(i): return pipe(i, .16, 0, (120, 118, 110), 'concrete_paint')
@own
def pipe_up(i): return pipe(i, .16, 1, None, 'rust')
@own
def pipe_bundle(i):
    b = B(512); b.rect((0, 0, .5, 1), None, .5, 5, src='rust'); b.rect((.5, 0, 1, 1), (150, 146, 132), .5, 5, src='concrete_paint')
    for y, z, r, u in ((.86, -.3, .07, 0), (.84, -.1, .1, .5), (.88, .1, .05, 0), (.85, .28, .08, .5), (.7, -.32, .06, .5)): b.lathe([(r, -.5), (r, -.05), (r*1.2, -.045), (r*1.2, .045), (r, .05), (r, .5)], (u, 0, u+.5, 1), axis=0, at=(0, y, z), n=14)
    b.box(-.03, .95, -.4, .03, 1, .4, (0, 0, .1, .1)); return b.done(i)
def bend(x, y, a, n=7):  # from the wall side to x, then up through the ceiling
    return [(-.5, y), (x-a, y)]+[(x-a+a*math.sin(k/n*math.pi/2), y+a-a*math.cos(k/n*math.pi/2)) for k in range(1, n+1)]+[(x, 1)]
def bent(b, y, z, r, a, uv, n=16):
    q = bend(.3, y, a); b.tube([(x, yy, z) for x, yy in q], r, uv, n); b.lathe([(r, .93), (r*1.28, .935), (r*1.28, .999), (r, 1)], uv, axis=1, at=(.3, 0, z), n=n)
def pipe_e(i, r, a, col, src): b = B(512); b.rect((0, 0, 1, 1), col, .5, 5, src=src); bent(b, .5, 0, r, a, (0, 0, 1, 1), 22); return b.done(i)
def pipe_v(i, r, col, src): b = B(512); b.rect((0, 0, 1, 1), col, .5, 5, src=src); b.lathe([(r, 0), (r, 1)], (0, 0, 1, 1), axis=1, at=(.3, 0, 0), n=22); return b.done(i)
BUNDLE = ((.86, -.3, .07, 0), (.84, -.1, .1, .5), (.88, .1, .05, 0), (.85, .28, .08, .5), (.7, -.32, .06, .5))
def bundle(): b = B(512); b.rect((0, 0, .5, 1), None, .5, 5, src='rust'); b.rect((.5, 0, 1, 1), (150, 146, 132), .5, 5, src='concrete_paint'); return b
def strands(): rng = np.random.default_rng(4); return [(-.2+k*.08, (.05+.12*rng.random())*0+.94, .012+.008*rng.random()) for k in range(6)]
@own
def pipe_big_e(i): return pipe_e(i, .30, .4, None, 'rust')
@own
def pipe_big_v(i): return pipe_v(i, .30, None, 'rust')
@own
def pipe_mid_e(i): return pipe_e(i, .16, .3, (120, 118, 110), 'concrete_paint')
@own
def pipe_mid_v(i): return pipe_v(i, .16, (120, 118, 110), 'concrete_paint')
@own
def pipe_bundle_e(i):
    b = bundle()
    for k, (y, z, r, u) in enumerate(BUNDLE): x = .3-(.14 if k == 4 else 0); q = bend(x, y, min(.11, .98-y)); b.tube([(a, yy, z) for a, yy in q], r, (u, 0, u+.5, 1), 14)
    return b.done(i)
@own
def pipe_bundle_v(i):
    b = bundle()
    for k, (y, z, r, u) in enumerate(BUNDLE): b.lathe([(r, 0), (r, 1)], (u, 0, u+.5, 1), axis=1, at=(.3-(.14 if k == 4 else 0), 0, z), n=14)
    return b.done(i)
@own
def cables_e(i):
    b = B(256); b.rect((0, 0, 1, 1), (22, 22, 24), .5, 4)
    for z, y, r in strands(): b.tube([(x, yy, z) for x, yy in bend(.3+z*.3, y, .05, 4)], r, (0, 0, 1, 1), 6)
    return b.done(i)
@own
def cables_v(i):
    b = B(256); b.rect((0, 0, 1, 1), (22, 22, 24), .5, 4)
    for z, y, r in strands(): b.tube([(.3+z*.3, 0, z), (.3+z*.3, 1, z)], r, (0, 0, 1, 1), 6)
    return b.done(i)
@own
def cables(i):
    b = B(256); b.rect((0, 0, 1, 1), (22, 22, 24), .5, 4); rng = np.random.default_rng(4)
    for k in range(6): z = -.2+k*.08; sag = .05+.12*rng.random(); x = np.linspace(-.5, .5, 9); b.tube([(q, .94-sag*(1-(2*q)**2)*(1 if k % 2 else .5), z+.02*math.sin(q*6.28)) for q in x], .012+.008*rng.random(), (0, 0, 1, 1), 6)
    return b.done(i)
@own
def locker(i):
    b = B(512); b.rect((0, 0, .7, 1), (86, 104, 110), .4, 4, src='dark_metal'); b.rect((.7, 0, 1, 1), (60, 72, 76), .4, 4, src='dark_metal'); b.groove((.03, .02, .67, .98))
    for k in range(5): y = .1+k*.03; b.d.rectangle([.2*512, y*512, .5*512, y*512+5], fill=(12, 14, 14, 255)); b.dh.rectangle([.2*512, y*512, .5*512, y*512+5], fill=60)
    b.box(-.3, 0, -.48, .3, 1.9, .02, (.72, .05, .98, .95), front=(0, 0, .7, 1)); b.box(.16, .95, .02, .2, 1.1, .05, (.72, .05, .8, .1)); return b.done(i)
@own
def cooler(i):
    b = B(512); b.rect((0, 0, .5, 1), (214, 212, 204), .4, 3); b.rect((.5, 0, 1, 1), (120, 170, 200), .08, 2); b.d.rectangle([.1*512, .15*512, .4*512, .35*512], fill=(40, 40, 42, 255)); b.d.rectangle([.16*512, .18*512, .2*512, .24*512], fill=(200, 40, 40, 255)); b.d.rectangle([.3*512, .18*512, .34*512, .24*512], fill=(40, 80, 200, 255)); b.box(-.17, 0, -.45, .17, .98, -.1, (.05, .5, .45, .95), front=(0, 0, .5, 1)); b.lathe([(.05, .96), (.13, 1.04), (.14, 1.1), (.135, 1.2), (.14, 1.3), (.13, 1.36), (.001, 1.38)], (.5, 0, 1, 1), at=(0, 0, -.27), n=20); return b.done(i)
@own
def stalagmite(i):
    b = B(512); b.rect((0, 0, 1, 1), None, .35, 3, src='cave_wall'); b.lathe([(.34, 0), (.24, .12), (.17, .4), (.11, .75), (.06, 1.1), (.001, 1.35)], (0, 0, 1, 1), jit=.35, seed=2, n=12); b.lathe([(.16, 0), (.1, .2), (.05, .5), (.001, .65)], (0, 0, 1, 1), at=(.3, 0, .2), jit=.4, seed=3, n=9); return b.done(i)
@own
def stalactite(i):
    b = B(512); b.rect((0, 0, 1, 1), None, .35, 3, src='cave_wall')
    for k, (x, z, r, l) in enumerate(((0, 0, .26, 1.3), (.3, .15, .12, .7), (-.25, .28, .1, .5), (-.2, -.3, .14, .9))): b.lathe([(.001, 1-l), (r*.25, 1-l*.75), (r*.45, 1-l*.4), (r*.7, 1-l*.12), (r, 1)], (0, 0, 1, 1), at=(x, 0, z), jit=.35, seed=k, n=10)
    return b.done(i)
def blades(i, n, hgt, cols, lean, head):
    """Drawn twice as large, back to front, every stem round: light from the upper left, dark at the roots."""
    N, K = 1024, 2; W = N*K; A = np.zeros((W, W, 4), 'f4'); A[..., :3] = np.array(cols[1]); rng = np.random.default_rng(7); Y, X = np.mgrid[0:W, 0:W].astype('f4')
    def dab(cx, cy, rx, ry, ang, c, side=.5):  # a grain: an ellipse with a soft light on one side
        R = int(max(rx, ry))+3; x0, x1, y0, y1 = max(0, int(cx)-R), min(W, int(cx)+R), max(0, int(cy)-R), min(W, int(cy)+R)
        if x1 <= x0 or y1 <= y0: return
        x, y = X[y0:y1, x0:x1]-cx, Y[y0:y1, x0:x1]-cy; u, v = (x*math.cos(ang)+y*math.sin(ang))/rx, (-x*math.sin(ang)+y*math.cos(ang))/ry; q = u*u+v*v; m = q < 1; z = np.sqrt(np.clip(1-q, 0, 1)); l = np.clip(.34+.55*z-.30*u-.16*v, .12, 1.15)*(1-.16*(np.abs(u) < .10)); A[y0:y1, x0:x1][m] = np.dstack([l*c[0], l*c[1], l*c[2], np.full_like(l, 255)])[m]
    def stem(P, w0, w1, c):  # a smooth line, thinner to the tip
        L = max(2, int(np.hypot(*np.diff(P, axis=0).T).sum()/2)); t = np.linspace(0, 1, L); q = np.array(P, float); pts = (1-t)[:, None]**2*q[0]+2*((1-t)*t)[:, None]*q[1]+(t**2)[:, None]*q[2]
        for (px, py), k in zip(pts, t):
            w = w0+(w1-w0)*k; yy = int(py); x0, x1 = max(0, int(px-w)), min(W, int(px+w)+1)
            if x1 <= x0 or yy < 0: continue
            u = np.clip((np.arange(x0, x1)-px)/w, -1, 1); l = .42+.62*np.sqrt(1-u*u)-.22*u; root = .38+.62*min(1, (W-yy)/(W*.42)); y2 = min(W, yy+3); A[yy:y2, x0:x1] = np.concatenate([l[:, None]*np.array(c)*root, np.full((x1-x0, 1), 255)], 1)
    for k in range(n):
        f = k/n; far = .62+.38*f; c = np.array(cols[k % len(cols)])*(.80+.35*rng.random())*far; x = rng.random()*W*.94+W*.03; t = x+rng.normal(0, lean)*K*2; y = W*(1-((.50 if head else .56)+(.34 if head else .40)*rng.random())); mid = ((x+t)/2+rng.normal(0, 12)*K, (W+y)/2)
        stem([(x, W-1), mid, (t, y)], (3.4 if head else 6.0)*K, (2.2 if head else .8)*K, c*(.92 if head else 1))
        if head and rng.random() < .5: sx = 1 if rng.random() < .5 else -1; h0 = W-(W-y)*(.35+.3*rng.random()); stem([(x+(t-x)*.4, h0), (x+(t-x)*.4+sx*42*K, h0-46*K), (x+(t-x)*.4+sx*92*K, h0+rng.normal(20, 26)*K)], 4.2*K, .8*K, c*.82)
        if head:
            a = math.atan2(t-mid[0], mid[1]-y); m = 11; dx, dy = math.sin(a), -math.cos(a)
            for q in range(m):
                bx, by = t+dx*(q-2)*10*K, y+dy*(q-2)*10*K; g = c*(.92+.25*rng.random()); r = (1-.45*abs(q-m*.4)/m*1.6)
                for sd in (-1, 1): stem([(bx+sd*4*K, by), (bx+sd*9*K+dx*26*K, by+dy*26*K), (bx+sd*(15+rng.random()*7)*K+dx*62*K, by+dy*62*K)], 1.0*K, .55*K, g*1.02)
                for sd in ((-1, 1) if q % 2 else (1, -1)): dab(bx+sd*6.2*K, by, 5.4*K*r, 10.5*K*r, a+sd*.32, g)
                dab(bx, by-2*K, 4.6*K*r, 9.5*K*r, a, g*1.06)
    cov = A[..., 3:4]/255; pm = np.dstack([A[..., :3]*cov, A[..., 3:4]]).reshape(N, K, N, K, 4).mean((1, 3)); al = pm[..., 3:4]/255; rgb = np.where(al > .02, pm[..., :3]/np.maximum(al, .02), np.array(cols[1])*.7)
    im = Image.fromarray(np.clip(np.dstack([rgb, np.clip(al*1.25, 0, 1)*255]), 0, 255).astype('u1'), 'RGBA'); d = None
    b = B(512); b.rgh.paste(230, (0, 0, 512, 512))
    for a in (0, 60, 120):
        c, s = math.cos(math.radians(a))*.72, math.sin(math.radians(a))*.72; b.quad((-c, hgt, -s), (c, hgt, s), (c, 0, s), (-c, 0, -s), (0, 0, 1, 1))
    b.n = [np.tile([0, 1., 0], (len(q), 1)) for q in b.n]; b.done_h = 0; b.h = Image.new('L', (512, 512), 128); return write(i, np.vstack(b.v), np.vstack(b.n), np.vstack(b.t), np.vstack(b.i), im, np.full((64, 64, 3), (128, 128, 225), 'u1'))
@own
def wheat(i): return blades(i, 54, 1.35, [(158, 128, 78), (136, 108, 62), (172, 144, 92), (146, 122, 80)], 26, True)
@own
def weeds(i): return blades(i, 90, .6, [(62, 74, 38), (80, 86, 46), (102, 94, 60)], 40, False)
@own
def balloon(i):
    b = B(256); b.rect((0, 0, 1, .9), (235, 235, 235), .15, 1); b.rect((0, .9, 1, 1), (240, 240, 240), .8, 1); b.lathe([(.001, 1.55), (.03, 1.56), (.02, 1.6), (.12, 1.7), (.18, 1.85), (.19, 1.97), (.15, 2.1), (.07, 2.18), (.001, 2.2)], (0, 0, 1, .88), n=20); b.tube([(0, 1.56, 0), (.02, 1.2, .02), (-.03, .8, 0), (.02, .4, -.02), (0, .0, 0)], .004, (0, .92, 1, .99), 5); return b.done(i)
@own
def cake(i):
    b = B(512); b.rect((0, 0, 1, .5), (240, 214, 226), .5, 3); b.rect((0, .5, .5, 1), (190, 186, 178), .3, 3); b.rect((.5, .5, .75, 1), (230, 60, 50), .5, 2); b.rect((.75, .5, 1, 1), (255, 230, 120), .5, 0)
    for k in range(16): b.d.ellipse([k*32+4, 6, k*32+28, 40], fill=(250, 250, 250, 255))
    b.lathe([(.001, 0), (.3, 0), (.32, .02), (.001, .021)], (0, .5, .5, 1), n=24); b.lathe([(.24, .02), (.24, .16), (.23, .175), (.001, .18)], (0, 0, 1, .5), n=24); b.lathe([(.15, .18), (.15, .29), (.14, .3), (.001, .305)], (0, 0, 1, .5), n=24)
    for k in range(5): a = k*1.256; c, s = math.cos(a)*.09, math.sin(a)*.09; b.lathe([(.008, .3), (.008, .39), (.001, .39)], (.5, .5, .75, 1), at=(c, 0, s), n=6); b.lathe([(.001, .39), (.012, .41), (.001, .45)], (.8, .6, .95, .9), at=(c, 0, s), n=6)
    return b.done(i)
@own
def glowstick(i): b = B(128); b.rect((0, 0, 1, .8), (150, 255, 170), .2, 0); b.rect((0, .8, 1, 1), (40, 44, 42), .5, 2); b.lathe([(.001, -.09), (.014, -.088), (.016, -.08), (.016, .08), (.001, .09)], (0, 0, 1, .78), axis=0, at=(0, .017, 0), n=10); b.lathe([(.018, .08), (.018, .105), (.001, .106)], (0, .82, 1, 1), axis=0, at=(0, .017, 0), n=10); return b.done(i)
@own
def battery(i): b = B(256); b.rect((0, 0, 1, .7), (28, 28, 30), .3, 2); b.rect((0, .7, 1, 1), (196, 128, 52), .3, 2); b.text((.3, .35), 'D  1.5V', .13, (235, 200, 90, 255)); b.lathe([(.001, 0), (.034, 0), (.034, .12), (.001, .12)], (0, 0, 1, 1), n=18); b.lathe([(.012, .12), (.012, .128), (.001, .128)], (0, .75, 1, .9), n=10); return b.done(i)
@own
def fuse(i): b = B(256); b.rect((0, 0, 1, .3), (180, 150, 80), .3, 2); b.rect((0, .3, 1, .7), (214, 206, 190), .4, 3); b.rect((0, .7, 1, 1), (180, 150, 80), .3, 2); b.text((.5, .5), '60A', .16, (150, 30, 24, 255)); b.lathe([(.001, 0), (.03, 0), (.03, .16), (.001, .16)], (0, 0, 1, 1), n=16); return b.done(i)
@own
def key(i): b = B(128); b.rect((0, 0, 1, 1), (190, 150, 70), .25, 6); b.lathe([(.02, -.004), (.028, 0), (.02, .004), (.012, 0), (.02, -.004)], (0, 0, 1, 1), axis=2, n=18, at=(0, .1, 0)); b.box(-.004, .0, -.003, .004, .075, .003, (0, 0, 1, 1)); b.box(.004, .005, -.003, .018, .012, .003, (0, 0, 1, 1)); b.box(.004, .02, -.003, .015, .027, .003, (0, 0, 1, 1)); return b.done(i)
@own
def note(i):
    b = B(512); b.rect((0, 0, 1, 1), (216, 206, 180), .9, 5); rng = np.random.default_rng(3)
    for k in range(13):
        x = 50; y = 60+k*32; w = 460-rng.random()*150
        while x < w: l = 14+rng.random()*46; pts = [(x+q*4, y+rng.normal(0, 5)) for q in range(int(l//4))]; b.d.line(pts, fill=(38, 36, 60, 255), width=3) if len(pts) > 1 else 0; x += l+12
    b.quad((-.13, .02, -.18), (.13, .02, -.18), (.13, .012, .18), (-.13, .012, .18), (0, 0, 1, 1)); b.quad((.13, .02, -.18), (-.13, .02, -.18), (-.13, .012, .18), (.13, .012, .18), (0, 0, 1, 1)); return b.done(i)
@own
def ladder(i):
    b = B(256); b.rect((0, 0, 1, 1), (190, 196, 200), .12, 2)
    for x in (-.24, .24): b.tube([(x, 0, -.36), (x, 1, -.36)], .025, (0, 0, 1, 1), 10)
    for y in (.12, .45, .79): b.tube([(-.24, y, -.36), (.24, y, -.36)], .02, (0, 0, 1, 1), 8)
    return b.done(i)
@own
def shutter(i):  # shut roller door, 1 wide 1 high
    b = B(512); b.rect((0, 0, 1, 1), (112, 116, 112), .45, 4, src='dark_metal')
    for k in range(10): b.d.line([(0, k*51), (512, k*51)], fill=(24, 24, 24, 255), width=5); b.dh.line([(0, k*51), (512, k*51)], fill=40, width=8)
    b.box(-.5, 0, -.5, .5, 1, -.42, (0, 0, 1, 1), faces='XxYyZ'); return b.done(i)
def decal(i, w, hgt, draw, size=512, y=.5):
    im = Image.new('RGBA', (size, int(size*hgt/w)), (0, 0, 0, 0)); draw(im, ImageDraw.Draw(im)); a = np.asarray(im).copy(); m = a[..., 3] > 0
    if m.any() and (~m).any(): a[~m, :3] = a[m][:, :3].mean(0).astype('u1')
    b = B(64); z = -.468; b.quad((-w/2, y+hgt/2, z), (w/2, y+hgt/2, z), (w/2, y-hgt/2, z), (-w/2, y-hgt/2, z), (0, 0, 1, 1)); return write(i, np.vstack(b.v), np.vstack(b.n), np.vstack(b.t), np.vstack(b.i), Image.fromarray(a), np.full((16, 16, 3), (128, 128, 150), 'u1'))
def rough_edge(im, seed, lo=.25):  # makes paint look worn
    a = np.asarray(im).copy(); h, w = a.shape[:2]; r = np.random.default_rng(seed); g = sum(np.asarray(Image.fromarray((r.random((k, k))*255).astype('u1')).resize((w, h), Image.BICUBIC), float)/255*q for k, q in ((8, .4), (40, .35), (160, .25))); a[..., 3] = (a[..., 3]*np.clip((g-lo)*4, 0, 1)).astype('u1'); im.paste(Image.fromarray(a))
def hand(d, pts, col, w, rng, j=3):  # shaky line
    q = []
    for (x0, y0), (x1, y1) in zip(pts[:-1], pts[1:]):
        n = max(2, int(math.hypot(x1-x0, y1-y0)/8)); q += [(x0+(x1-x0)*k/n+rng.normal(0, j), y0+(y1-y0)*k/n+rng.normal(0, j)) for k in range(n+1)]
    for x, y in q: r = w/2*(.8+.4*rng.random()); d.ellipse([x-r, y-r, x+r, y+r], fill=col)
G = dict(A=[[(0,1),(.5,0),(1,1)],[(.2,.6),(.8,.6)]],B=[[(0,0),(0,1),(.8,.9),(.8,.55),(0,.5),(.7,.4),(.7,.05),(0,0)]],C=[[(1,.1),(.4,0),(0,.4),(.1,.9),(1,.95)]],D=[[(0,0),(0,1),(.8,.8),(.9,.3),(0,0)]],E=[[(1,0),(0,0),(0,1),(1,1)],[(0,.5),(.7,.5)]],F=[[(1,0),(0,0),(0,1)],[(0,.5),(.7,.5)]],G=[[(1,.1),(.4,0),(0,.4),(.1,.9),(.9,.95),(.95,.55),(.55,.55)]],H=[[(0,0),(0,1)],[(1,0),(1,1)],[(0,.5),(1,.5)]],I=[[(.5,0),(.5,1)]],K=[[(0,0),(0,1)],[(.9,0),(0,.5),(1,1)]],L=[[(0,0),(0,1),(.9,1)]],M=[[(0,1),(.1,0),(.5,.6),(.9,0),(1,1)]],N=[[(0,1),(0,0),(1,1),(1,0)]],O=[[(.5,0),(0,.4),(.2,.95),(.8,.95),(1,.4),(.5,0)]],P=[[(0,1),(0,0),(.9,.1),(.8,.5),(0,.55)]],R=[[(0,1),(0,0),(.9,.1),(.8,.45),(0,.5),(1,1)]],S=[[(1,.05),(.2,.05),(.1,.45),(.9,.55),(.85,.95),(0,.95)]],T=[[(0,0),(1,0)],[(.5,0),(.5,1)]],U=[[(0,0),(.1,.9),(.8,.95),(1,0)]],V=[[(0,0),(.5,1),(1,0)]],W=[[(0,0),(.25,1),(.5,.4),(.75,1),(1,0)]],X=[[(0,0),(1,1)],[(1,0),(0,1)]],Y=[[(0,0),(.5,.5),(1,0)],[(.5,.5),(.5,1)]])
def scrawl(lines, col, seed, w=16):
    def f(im, d):
        rng = np.random.default_rng(seed); W, H = im.size; lh = H/len(lines)
        for r, t in enumerate(lines):
            cw = min(W/(len(t)+.6), lh*.8); x0 = (W-cw*len(t))/2
            for k, c in enumerate(t):
                for st in G.get(c, []): hand(d, [(x0+k*cw+px*cw*.68+rng.normal(0, 2), r*lh+lh*.15+py*lh*.66+rng.normal(0, 3)) for px, py in st], col, w, rng, 1.6)
        rough_edge(im, seed)
    return f
BLACK, RED, WHT = (18, 16, 14, 235), (96, 10, 8, 240), (220, 216, 204, 220)
def arrow(im, d): rng = np.random.default_rng(1); W, H = im.size; hand(d, [(W*.08, H*.5), (W*.9, H*.5)], BLACK, 26, rng, 2); hand(d, [(W*.66, H*.16), (W*.92, H*.5), (W*.66, H*.86)], BLACK, 26, rng, 2); rough_edge(im, 2)
def tally(im, d):
    rng = np.random.default_rng(8); W, H = im.size
    for g in range(9):
        x, y = 20+(g % 3)*W/3, 20+(g//3)*H/3
        for k in range(4): hand(d, [(x+k*24, y), (x+k*24+rng.normal(0, 4), y+H/4.4)], BLACK, 7, rng, 1)
        hand(d, [(x-10, y+H/5), (x+90, y+20)], BLACK, 7, rng, 1)
    rough_edge(im, 4)
def smile(im, d): rng = np.random.default_rng(1); W, H = im.size; hand(d, [(W*.18, H*.35), (W*.38, H*.35)], RED, 24, rng); hand(d, [(W*.18, H*.6), (W*.38, H*.6)], RED, 24, rng); hand(d, [(W*.55, H*.1), (W*.74, H*.25), (W*.8, H*.5), (W*.74, H*.75), (W*.55, H*.9)], RED, 24, rng); [hand(d, [(x, H*.6), (x, H*(.75+.2*rng.random()))], RED, 9, rng, 1) for x in (W*.24, W*.33, W*.79)]; rough_edge(im, 3)
def blood(im, d):
    rng = np.random.default_rng(6); W, H = im.size
    for k in range(60): r = abs(rng.normal(0, 26))+4; x, y = W/2+rng.normal(0, W*.13), H*.35+rng.normal(0, H*.1); d.ellipse([x-r, y-r, x+r, y+r], fill=(70, 7, 6, 235))
    for k in range(14): x = W/2+rng.normal(0, W*.14); hand(d, [(x, H*.35), (x+rng.normal(0, 4), H*(.5+.45*rng.random()))], (62, 6, 5, 235), 9, rng, 1)
    for k in range(90): r = rng.random()*5+1; x, y = rng.random()*W, rng.random()*H*.8; d.ellipse([x-r, y-r, x+r, y+r], fill=(70, 8, 6, 220))
    rough_edge(im, 5, .1)
def handprints(im, d):
    rng = np.random.default_rng(9); W, H = im.size
    for k in range(6):
        x, y, a, s = W*(.18+.64*rng.random()), H*(.2+.5*rng.random()), rng.normal(0, .5), W*.075; c = (74, 9, 7, 215); d.ellipse([x-s*.75, y-s*.75, x+s*.75, y+s*.8], fill=c)
        for f in range(5): q = a+(-.75+f*.37)-math.pi/2; L = s*(1.9 if 0 < f < 4 else 1.5); hand(d, [(x+math.cos(q)*s*.7, y+math.sin(q)*s*.7), (x+math.cos(q)*L, y+math.sin(q)*L)], c, s*.34, rng, .6)
        hand(d, [(x, y+s*.6), (x+rng.normal(0, 8), y+s*(2+2*rng.random()))], (66, 8, 6, 170), s*.5, rng, 1)
    rough_edge(im, 7, .12)
def mold(im, d):
    rng = np.random.default_rng(2); W, H = im.size; a = np.zeros((H, W, 4), 'u1'); y, x = np.mgrid[0:H, 0:W]; g = sum(np.asarray(Image.fromarray((rng.random((k, k))*255).astype('u1')).resize((W, H), Image.BICUBIC), float)/255*q for k, q in ((6, .5), (20, .3), (80, .2))); r = np.hypot(x-W/2, y-H/2)/(W/2); v = np.clip((g*1.5-r*1.0)*2.2, 0, 1); a[..., :3] = (26, 24, 14); a[..., 3] = v*225; im.paste(Image.fromarray(a))
def window(im, d):
    W, H = im.size; a = np.zeros((H, W, 4), 'u1'); y, x = np.mgrid[0:H, 0:W]; g = 1-.55*(y/H)+.12*np.sin(x/W*60); a[..., 0], a[..., 1], a[..., 2], a[..., 3] = np.clip(255*g, 0, 255), np.clip(205*g, 0, 255), np.clip(120*g, 0, 255), 255; im.paste(Image.fromarray(a)); f = (46, 44, 42, 255); w = W//18
    for r in ((0, 0, W, w), (0, H-w, W, H), (0, 0, w, H), (W-w, 0, W, H), (W//2-w//2, 0, W//2+w//2, H), (0, H//2-w//2, W, H//2+w//2)): d.rectangle(r, fill=f)
def darkwin(im, d): W, H = im.size; d.rectangle([0, 0, W, H], fill=(14, 17, 20, 255)); w = W//18; f = (66, 64, 60, 255); [d.rectangle(r, fill=f) for r in ((0, 0, W, w), (0, H-w, W, H), (0, 0, w, H), (W-w, 0, W, H), (W//2-w//2, 0, W//2+w//2, H), (0, H//2-w//2, W, H//2+w//2))]
def banner(im, d):
    W, H = im.size; cols = ((214, 60, 54), (60, 120, 206), (80, 176, 90), (232, 140, 190), (240, 200, 70)); n = 11
    for k in range(n): x = k*W/n; yy = 20+40*math.sin((k+.5)/n*math.pi); d.polygon([(x+4, yy), (x+W/n-4, yy), (x+W/n/2, yy+W/n*1.3)], fill=(*cols[k % 5], 255))
def poster(im, d): W, H = im.size; d.rectangle([0, 0, W, H], fill=(206, 198, 176, 255)); f = ImageFont.truetype(F, W//9); d.text((W/2, H*.12), 'HAVE YOU', font=f, fill=(150, 30, 24, 255), anchor='mm'); d.text((W/2, H*.22), 'SEEN ME?', font=f, fill=(150, 30, 24, 255), anchor='mm'); d.rectangle([W*.2, H*.3, W*.8, H*.75], fill=(60, 58, 54, 255)); d.ellipse([W*.36, H*.36, W*.64, H*.6], fill=(120, 116, 108, 255)); d.pieslice([W*.28, H*.6, W*.72, H*.95], 180, 360, fill=(100, 96, 90, 255)); d.rectangle([0, H*.75, W, H], fill=(206, 198, 176, 255)); d.text((W/2, H*.84), 'LAST SEEN: HERE', font=ImageFont.truetype(F, W//14), fill=(40, 38, 36, 255), anchor='mm'); rough_edge(im, 11, .02)
def arrow_l(im, d): arrow(im, d); im.paste(im.transpose(Image.FLIP_LEFT_RIGHT))
def arrow_u(im, d): a = Image.new("RGBA", (512, 256), (0, 0, 0, 0)); arrow(a, ImageDraw.Draw(a)); im.paste(a.transpose(Image.ROTATE_90).resize(im.size, Image.LANCZOS))
def arrow_d(im, d): arrow_u(im, d); im.paste(im.transpose(Image.FLIP_TOP_BOTTOM))
def shop(t, bg, fg):
    def f(im, d): W, H = im.size; d.rectangle([0, 0, W, H], fill=(*bg, 255)); d.rectangle([W*.015, H*.06, W*.985, H*.94], outline=(*fg, 255), width=max(3, W//160)); d.text((W/2, H*.5), t, font=ImageFont.truetype(F, int(min(H*.62, W*1.32/len(t)))), fill=(*fg, 255), anchor='mm'); rough_edge(im, 5, .012)
    return f
SHOPS = dict(s_shoes=('SHOE WORLD', (40, 62, 120), (240, 236, 220)), s_music=('RECORDS & TAPES', (120, 30, 36), (246, 214, 120)), s_food=('FOOD COURT', (30, 92, 74), (250, 240, 210)), s_toys=('TOYS TOYS TOYS', (214, 160, 32), (120, 24, 30)), s_photo=('ONE HOUR PHOTO', (232, 228, 214), (32, 46, 84)), s_sale=('EVERYTHING MUST GO', (238, 232, 214), (176, 28, 28)), s_closed=('CLOSED FOREVER', (24, 24, 26), (206, 200, 186)))
@own
def arcade(i): return cabinet(i, False)
@own
def arcade_on(i): return cabinet(i, True)
def cabinet(i, on):
    b = B(1024); b.rect((0, 0, .5, .55), (26, 24, 34), .5, 4); b.rect((.5, 0, 1, .4), (18, 20, 26) if not on else (20, 60, 90), .08 if not on else .5, 2); b.rect((0, .55, .5, .75), (60, 30, 40) if not on else (255, 190, 60), .5, 3); b.rect((.5, .4, 1, .7), (34, 34, 38), .5, 4); b.rect((0, .75, 1, 1), (20, 20, 22), .5, 4)
    for k, c in enumerate(((190, 40, 80), (40, 150, 180), (220, 170, 50))): b.d.polygon([(40+k*50, 540), (100+k*50, 540), (330+k*50, 20), (270+k*50, 20)], fill=(*(int(v*(.8 if on else .55)) for v in c), 255))
    b.text((.25, .65), 'INSERT COIN' if on else 'OUT OF ORDER', .055, (60, 16, 20, 255) if on else (150, 140, 130, 255))
    if on:
        g = np.random.default_rng(3)
        for k in range(60): x, y = 522+g.random()*490, 10+g.random()*380; b.d.rectangle([x, y, x+3, y+3], fill=(220, 240, 255, 255))
        for r in range(3):
            for c in range(6): x, y = 570+c*70, 60+r*56; b.d.polygon([(x, y+26), (x+18, y), (x+36, y+26), (x+27, y+34), (x+9, y+34)], fill=[(120, 255, 150, 255), (255, 120, 190, 255), (255, 220, 90, 255)][r])
        b.d.polygon([(740, 350), (768, 306), (796, 350)], fill=(255, 255, 255, 255))
    else:
        for k in range(7): b.d.line([(760, 200), (760+260*math.cos(k*.9), 200+190*math.sin(k*.9))], fill=(70, 74, 84, 255), width=3)
    for k, c in enumerate(((210, 40, 40), (230, 200, 60), (60, 120, 220), (60, 190, 90))): b.d.ellipse([660+k*70, 500, 700+k*70, 540], fill=(*c, 255))
    b.d.ellipse([560, 470, 620, 530], fill=(200, 40, 40, 255)); b.d.rectangle([700, 640, 840, 700], fill=(90, 88, 84, 255)); b.d.rectangle([740, 650, 750, 690], fill=(8, 8, 8, 255)); b.d.rectangle([790, 650, 800, 690], fill=(8, 8, 8, 255))
    for x0, x1 in ((-.36, -.33), (.33, .36)):
        for y0, y1, z0, z1 in ((0, .95, -.45, .22), (.95, 1.45, -.45, .05), (1.45, 1.82, -.45, .16)): b.box(x0, y0, z0, x1, y1, z1, (.02, .02, .48, .53))
    b.box(-.33, .08, -.45, .33, .86, .14, (.05, .8, .9, .95), front=(.6, .6, .9, .7)); b.quad((-.33, .98, .02), (.33, .98, .02), (.33, .88, .22), (-.33, .88, .22), (.5, .4, 1, .55)); b.quad((-.33, 1.44, -.16), (.33, 1.44, -.16), (.33, .98, .0), (-.33, .98, .0), (.5, 0, 1, .4)); b.box(-.33, 1.48, -.45, .33, 1.80, .12, (.05, .8, .9, .95), front=(0, .55, .5, .75)); b.box(-.33, 1.80, -.45, .33, 1.83, .14, (.05, .8, .9, .95)); b.box(-.33, .1, -.45, .33, 1.8, -.42, (.05, .8, .9, .95), faces='z')
    return b.done(i)
NUM = (0, 5, 9, 10, 11, 12, 13, 14, 19, 22, 24, 25, 33, 37, 188)
for q in NUM: OWN[f'door_n{q}'] = (lambda q: lambda i: door(i, (112, 74, 44), 'hotel_wood', (58, 40, 28), panels=2, num=str(q), numsize=.11))(q)
def door_hub(i):  # steel, with a sign that is not in any language
    n = int(i[-1]); b = B(1024); b.rect((0, 0, .5, 1), (104, 100, 92), .55, 4, src='concrete_smooth'); b.rect((.5, 0, .75, 1), (62, 60, 56), .5, 3, src='dark_metal'); b.rect((.75, 0, 1, .5), (150, 144, 130), .3, 2); b.rect((.75, .5, 1, 1), (12, 12, 12), .3, 1); b.groove((.035, .03, .465, .97), 70, .012)
    for y in (.52, .74): b.groove((.07, y, .43, y+.17), 45)
    g = np.random.default_rng(77+n); X, Y, C = 256, 270, (206, 120, 44, 255); pt = [(X+math.cos(a)*r, Y+math.sin(a)*r) for a, r in zip(np.arange(7)*.8976+n, g.uniform(40, 125, 7))]; b.d.ellipse([X-140, Y-140, X+140, Y+140], outline=C, width=12)
    for k in range(5): b.d.line([pt[k], pt[(k*(n+2)+3) % 7]], fill=C, width=15)
    for k in range(2+n % 2): b.d.ellipse([pt[k+3][0]-20, pt[k+3][1]-20, pt[k+3][0]+20, pt[k+3][1]+20], fill=C)
    z = -.5; b.box(-.42, 0, z, .42, 1.92, z+.09, (.02, .02, .03, .9), front=(0, 0, .5, 1), faces='XxYZ')
    for x0, x1, y0, y1 in ((-.5, -.42, 0, 2), (.42, .5, 0, 2), (-.5, .5, 1.92, 2)): b.box(x0, y0, z, x1, y1, z+.16, (.55, .05, .7, .95), faces='xXyYZ')
    b.box(.24, .92, z+.09, .34, 1.12, z+.115, (.78, .05, .95, .3)); b.box(.28, .98, z+.115, .30, 1.04, z+.118, (.8, .6, .95, .9)); return b.done(i)
for q in range(4): OWN[f'door_hub{q}'] = door_hub
def camp_sign(im, d):  # sprayed through a piece of cardboard
    W, H = im.size; f = ImageFont.truetype(F if os.path.exists(F) else 'arialbd.ttf', int(H*.42)); c = (226, 214, 184, 255); d.text((W/2, H*.30), 'M.E.G.', font=f, fill=c, anchor='mm'); d.text((W/2, H*.74), 'OUTPOST', font=ImageFont.truetype(f.path, int(H*.26)), fill=c, anchor='mm'); d.rectangle([W*.03, H*.04, W*.97, H*.96], outline=c, width=W//50); rough_edge(im, 31, .2)
def camp_board(im, d):  # cork, papers, and a map that somebody has drawn while walking
    W, H = im.size; g = np.random.default_rng(12); a = np.ones((H, W, 3))*(150, 104, 62)+g.normal(0, 16, (H, W, 1)); im.paste(Image.fromarray(np.clip(a, 0, 255).astype('u1')).convert('RGBA')); d.rectangle([0, 0, W-1, H-1], outline=(84, 58, 36, 255), width=W//40)
    x0, y0, x1, y1 = W*.07, H*.10, W*.60, H*.90; d.rectangle([x0, y0, x1, y1], fill=(222, 212, 186, 255)); q = (60, 54, 50, 255)
    for k in range(26): x, y = x0+24+(x1-x0-60)*g.random(), y0+24+(y1-y0-60)*g.random(); v = g.random() < .5; n = 20+g.random()*54; d.line([(x, y), (min(x1-8, x+n) if v else x, y if v else min(y1-8, y+n))], fill=q, width=3)
    p = [(x0+40, y1-44), (x0+92, y1-60), (x0+110, y0+120), (x0+180, y0+104), (x1-46, y0+48)]; d.line(p, fill=(190, 34, 28, 255), width=6, joint='curve'); d.ellipse([x1-64, y0+30, x1-28, y0+66], outline=(190, 34, 28, 255), width=6)
    for k, (x, y, w, h) in enumerate(((.65, .12, .28, .30), (.67, .48, .13, .20), (.83, .46, .12, .24), (.66, .74, .29, .16))):
        d.rectangle([W*x, H*y, W*(x+w), H*(y+h)], fill=((232, 224, 160), (214, 206, 188), (196, 210, 214), (222, 212, 186))[k]+(255,))
        for j in range(int(h*H/13)-1): d.line([(W*x+6, H*y+12+j*13), (W*(x+w)-8-g.random()*18, H*y+12+j*13)], fill=(96, 90, 84, 255), width=2)
        d.ellipse([W*(x+w/2)-4, H*y-2, W*(x+w/2)+4, H*y+6], fill=(190, 34, 28, 255))
D = dict(camp_sign=(1.5, .8, camp_sign), camp_board=(1.8, 1.1, camp_board), arrow_u=(.5, 1.0, arrow_u), arrow_d=(.5, 1.0, arrow_d), arrow=(1.0, .5, arrow), arrow_l=(1.0, .5, arrow_l), tally=(.9, .7, tally), smile=(.9, .9, smile), blood=(1.6, 1.6, blood), handprints=(1.3, 1.2, handprints), mold=(1.8, 1.6, mold), window_lit=(1.1, 1.3, window), window_dark=(1.1, 1.3, darkwin), banner=(3, .6, banner), poster=(.5, .7, poster),
 t_hears=(1.7, .7, scrawl(['IT HEARS', 'YOU'], BLACK, 3)), t_dontrun=(1.5, .8, scrawl(['DONT', 'RUN'], RED, 4)), t_light=(1.9, .8, scrawl(['LIGHTS OFF', 'IF IT SMILES'], BLACK, 5, 12)), t_notme=(1.8, .8, scrawl(['THAT WAS', 'NOT HIM'], BLACK, 6)), t_exit=(1.6, .5, scrawl(['NO EXIT'], WHT, 7)), t_look=(1.6, .8, scrawl(['DONT LOOK', 'AWAY'], RED, 8)), t_behind=(1.6, .8, scrawl(['BEHIND', 'YOU'], BLACK, 9)), t_home=(1.8, .8, scrawl(['I WANT TO', 'GO HOME'], BLACK, 10)), t_water=(1.8, .8, scrawl(['DONT SWIM', 'DEEP'], BLACK, 12)))
for k, a in SHOPS.items(): D[k] = (3.2, .7, shop(*a))
for k, (w, h, f) in D.items(): OWN[k] = (lambda w, h, f: lambda i: decal(i, w, h, f))(w, h, f)
def run(a): 
    try: return (PH_run if a in PH else OWN[a])(a)
    except Exception as e: import traceback; return dict(id=a, error=traceback.format_exc()[-400:])
PH_run = ph
if __name__ == '__main__':
    ids = ONLY or list(PH)+list(OWN)
    with cf.ProcessPoolExecutor(8) as ex: J = list(ex.map(run, ids))
    for j in J:
        if 'error' in j: print(j['id'], j['error'])
    f = f'{RES}/noclip_props.json'; old = {j['id']: j for j in json.load(open(f))} if os.path.exists(f) else {}; old.update({j['id']: j for j in J if 'error' not in j}); json.dump(list(old.values()), open(f, 'w')); print(len(J), 'props', sum(j.get('tris', 0) for j in J)//1000, 'k triangles')
