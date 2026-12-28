"""Quick checks that need no game. Usage: check.py [--base <git ref>]: with a base, nothing that worlds depend on may have moved since then."""
import json, os, re, subprocess, sys
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')); bad = []
LV, MA, PR, SC = 'src/main/java/dev/noclip/Levels.java', 'src/main/resources/noclip_materials.json', 'src/main/resources/noclip_props.json', 'src/main/resources/SOUND_CREDITS.txt'
levels = lambda s: re.findall(r'\bl\("(level_\w+)"', s); ids = lambda s: [x['id'] for x in json.loads(s)]; read = lambda f: open(f, encoding='utf-8').read()
if len(levels(read(LV))) > 32: bad.append('more than 32 levels: Wanderer.seen has only 32 bits')
v = [re.search(p, read(f), re.M)[1] for f, p in (('build.gradle', r"^version = '(.*)'"), ('src/main/resources/META-INF/neoforge.mods.toml', r'^version="(.*)"'))]
if v[0] != v[1]: bad.append(f'build.gradle says {v[0]}, neoforge.mods.toml says {v[1]}')
c = read(SC)
for i in sorted(set(re.findall(r'clip\((\d+)', read('tools/make_sounds.py')))):
    if i not in c: bad.append(f'sound {i} is not in SOUND_CREDITS.txt')
if '--base' in sys.argv:
    b = sys.argv[sys.argv.index('--base')+1]; old = lambda f: subprocess.run(['git', 'show', f'{b}:{f}'], capture_output=True, encoding='utf-8', check=True).stdout
    for f, g in ((LV, levels), (MA, ids), (PR, ids)):
        a, n = g(old(f)), g(read(f))
        if n[:len(a)] != a: bad.append(f'{f}: old entries were moved or removed. New ones go to the end, or existing worlds break')
print('\n'.join('PROBLEM: '+x for x in bad) or f'checks fine, version {v[0]}'); sys.exit(bool(bad))
