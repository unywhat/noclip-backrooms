"""Pictures of the items, taken from the models. Usage: make_icons.py <resources>"""
import sys, os, json, math, numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); from preview import View; from PIL import Image, ImageFilter, ImageEnhance
R = sys.argv[1]; M = f'{R}/assets/noclip/mesh/'; O = f'{R}/assets/noclip/textures/item/'; os.makedirs(O, exist_ok=True); os.makedirs(f'{R}/assets/noclip/textures/gui', exist_ok=True)
def load(n):
    b = open(M+n+'.msh', 'rb').read(); _, nv, ni = np.frombuffer(b, '<i4', 3); r = np.frombuffer(b, np.dtype([('p', '<f4', 3), ('n', '<f4', 3), ('t', '<f4', 2), ('b', 'u1', 8)]), nv, 36); t = np.frombuffer(b, '<i4', ni, 36+nv*40).reshape(-1, 3); f = M+n+'_a.'+('png' if os.path.exists(M+n+'_a.png') else 'jpg'); return r['p'], r['n'], r['t'], t, np.asarray(Image.open(f).convert('RGBA'))
v = View(384); own = dict(flashlight=('flashlight', 2.2), lantern_torch=('lantern_torch', 2.4), camcorder=('video_camera', .7), battery=('battery', .5), room_key=('key', .25), torn_note=('note', .2), almond_water=('jug', .5), medkit=('medical_box', .5), canned_food=('rations', .4), glowstick=('glowstick', .5))
todo = {p['id']: (p['id'], .6) for p in json.load(open(f'{R}/noclip_props.json'))}; todo.update(own, level_key=('key', .25)); only = sys.argv[2:]; todo = {k: x for k, x in todo.items() if not only or k in only}
for k, (m, y) in todo.items():
    im = v.shot(*load(m), yaw=y).convert('RGBA'); b = im.getbbox()
    if not b: print('empty', k); continue
    im = im.crop(b); s = 118/max(im.size); im = im.resize((max(2, round(im.width*s)), max(2, round(im.height*s))), Image.LANCZOS); a = np.asarray(im).copy(); a[..., 3] = np.where(a[..., 3] > 110, 255, 0); im = Image.fromarray(a)
    if k in ('almond_water',): im = Image.merge('RGBA', [c if i == 3 else c.point(lambda x, i=i: min(255, int(x*(1.0, .93, .80)[i]))) for i, c in enumerate(im.split())])
    if k == 'level_key': im = Image.merge('RGBA', [c if i == 3 else c.point(lambda x, i=i: min(255, int(x*(1.25, .62, .28)[i]))) for i, c in enumerate(im.split())])
    c = Image.new('RGBA', (128, 128)); c.paste(im, ((128-im.width)//2, (128-im.height)//2)); c.save(O+k+'.png', optimize=True)
if only: sys.exit()
from PIL import ImageDraw, ImageFont  # the coin is only a picture
c = Image.new('RGBA', (512, 512)); d = ImageDraw.Draw(c); d.ellipse([40, 40, 472, 472], fill=(116, 118, 122, 255)); d.ellipse([52, 48, 466, 462], fill=(176, 178, 182, 255)); d.ellipse([84, 80, 434, 430], outline=(120, 122, 126, 255), width=8); f = ImageFont.truetype('/usr/share/fonts/liberation/LiberationSans-Bold.ttf', 170); d.text((263, 263), '25', font=f, fill=(208, 210, 214, 255), anchor='mm'); d.text((258, 256), '25', font=f, fill=(92, 94, 98, 255), anchor='mm')
for i in range(120): q = i*math.pi/60; d.line([(256+math.cos(q)*204, 256+math.sin(q)*204), (256+math.cos(q)*215, 256+math.sin(q)*215)], fill=(90, 92, 96, 255), width=4)
c.resize((128, 128), Image.LANCZOS).save(O+'quarter.png')
g = np.random.default_rng(1); w, h = 512, 620; y, x = np.mgrid[:h, :w]; n = sum(np.asarray(Image.fromarray((g.random((h//s+2, w//s+2))*255).astype('u1')).resize((w, h), Image.BICUBIC)).astype(float)/255*a for s, a in ((90, .5), (30, .25), (9, .15), (2, .10))); e = np.minimum(np.minimum(x, w-1-x), np.minimum(y, h-1-y))+(n-.5)*26; C = np.array([222, 210, 178])*(.72+.38*n[..., None]); C *= (1-.35*np.exp(-np.maximum(e, 0)/26))[..., None]; fold = 1-.10*np.exp(-((y-h/2+(n-.5)*8)/3)**2); C *= fold[..., None]
Image.fromarray(np.dstack([np.clip(C, 0, 255), np.where(e > 5, 255, 0)]).astype('u1')).save(f'{R}/assets/noclip/textures/gui/paper.png'); print(len(todo), 'icons')
