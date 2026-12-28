import sys, os, numpy as np
sys.path.insert(0, os.path.expanduser('~/Projects/backrooms/tools'))
from preview import View
from PIL import Image
R, out, ids = sys.argv[1], sys.argv[2], sys.argv[3:]
v = View(420); S = Image.new('RGB', (420*3, 420*len(ids)), (70, 74, 80))
for j, i in enumerate(ids):
    d = open(f'{R}/c_{i}.msh', 'rb').read(); _, nv, ni = np.frombuffer(d, '<i4', 3); o = 12+24
    r = np.frombuffer(d, np.dtype([('p', '<f4', 3), ('n', '<f4', 3), ('t', '<f4', 2), ('b', 'u1', 8)]), nv, o); t = np.frombuffer(d, '<i4', ni, o+nv*40).reshape(-1, 3)
    a = np.asarray(Image.open(f'{R}/c_{i}_a.jpg').convert('RGBA'))
    for k, y in enumerate((.0, .7, 2.6)):
        im = v.shot(r['p'].copy(), r['n'].copy(), r['t'].copy(), t, a, yaw=y, pitch=.12); S.paste(im, (420*k, 420*j), im)
S.save(out)
