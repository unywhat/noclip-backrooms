"""Writes the json files of blocks, items, dimensions and sounds. Usage: make_data.py <resources>"""
import sys, os, json, re
R = sys.argv[1]; A = f'{R}/assets/noclip'; D = f'{R}/data/noclip'
def w(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), separators=(',', ':'))
mats = [m['id'] for m in json.load(open(f'{R}/noclip_materials.json'))]; props = [p['id'] for p in json.load(open(f'{R}/noclip_props.json'))]; hand = {'flashlight', 'lantern_torch', 'battery', 'fuse', 'key', 'glowstick', 'video_camera', 'pipe_big_e', 'pipe_big_v', 'pipe_mid_e', 'pipe_mid_v', 'pipe_bundle_e', 'pipe_bundle_v', 'cables_e', 'cables_v'}
lang = json.load(open(f'{os.path.dirname(os.path.abspath(__file__))}/lang.json')); nice = lambda s: ' '.join(x.capitalize() for x in s.split('_'))
for m in mats: w(f'{A}/blockstates/{m}.json', {'variants': {'': {'model': f'noclip:block/{m}'}}}); w(f'{A}/models/block/{m}.json', {'parent': 'block/cube_all', 'textures': {'all': f'noclip:block/{m}'}}); w(f'{A}/models/item/{m}.json', {'parent': f'noclip:block/{m}'}); lang.setdefault(f'block.noclip.{m}', nice(m))
w(f'{A}/models/block/empty.json', {'textures': {'particle': 'noclip:block/concrete_wall'}})
for p in props+['pool_water']:
    if p in hand and p != 'glowstick': continue
    w(f'{A}/blockstates/{p}.json', {'variants': {'': {'model': 'noclip:block/empty'}}}); lang.setdefault(f'block.noclip.{p}', nice(p))
    if p != 'pool_water': w(f'{A}/models/item/{p}.json', {'parent': 'item/generated', 'textures': {'layer0': f'noclip:item/{p}'}})
for i in ('flashlight', 'lantern_torch', 'camcorder', 'battery', 'room_key', 'torn_note', 'almond_water', 'medkit', 'canned_food', 'glowstick', 'quarter', 'level_key'): w(f'{A}/models/item/{i}.json', {'parent': 'item/generated', 'textures': {'layer0': f'noclip:item/{i}'}})
src = open(f'{R}/../java/dev/noclip/Levels.java').read(); lv = re.findall(r'l\("(level_\w+)"', src); out = set(('level_9', 'level_10', 'level_11'))
w(f'{D}/dimension_type/backrooms.json', {'ultrawarm': False, 'natural': False, 'piglin_safe': True, 'respawn_anchor_works': False, 'bed_works': False, 'has_raids': False, 'has_skylight': False, 'has_ceiling': True, 'coordinate_scale': 1, 'ambient_light': 0, 'logical_height': 128, 'effects': 'noclip:backrooms', 'infiniburn': '#minecraft:infiniburn_overworld', 'min_y': 0, 'height': 128, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0, 'fixed_time': 18000})
w(f'{D}/worldgen/biome/backrooms.json', {'has_precipitation': False, 'temperature': .5, 'downfall': 0, 'effects': {'fog_color': 0, 'sky_color': 0, 'water_color': 4159204, 'water_fog_color': 329011}, 'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': []})
for l in lv: w(f'{D}/dimension/{l}.json', {'type': 'noclip:backrooms', 'generator': {'type': 'noclip:backrooms', 'level': l, 'biome_source': {'type': 'minecraft:fixed', 'biome': 'noclip:backrooms'}}})
w(f'{D}/damage_type/taken.json', {'message_id': 'noclip.taken', 'exhaustion': 0, 'scaling': 'never'}); T = f'{R}/data/minecraft/tags/damage_type'
for t in ('bypasses_armor', 'bypasses_shield', 'no_knockback', 'bypasses_enchantments'): w(f'{T}/{t}.json', {'values': ['noclip:taken']})
S = re.search(r'ALL = \((.*?)\)\.split', open(f'{R}/../java/dev/noclip/Sounds.java').read(), re.S)[1]; names = ' '.join(re.findall(r'"([^"]*)"', S)).split(); snd = {}
for n in names:
    fs = sorted(f[:-4] for f in os.listdir(f'{A}/sounds') if re.fullmatch(re.escape(n)+r'(_\d)?\.ogg', f)) if os.path.isdir(f'{A}/sounds') else []; loop = n.startswith('hum_') or n.endswith('_loop'); far = 48 if n in ('howler_scream', 'distant_howl', 'leviathan_call', 'smiler_attack', 'bang', 'breaker', 'hound_bark') else 26
    if not fs: print('no sound', n)
    snd[n] = {'sounds': [dict(name=f'noclip:{f}', stream=loop, attenuation_distance=far) for f in fs]}
w(f'{A}/sounds.json', snd); w(f'{A}/lang/en_us.json', lang); print(len(lv), 'levels', len(names), 'sounds')
def recipe(n, out, count, rows, **k): w(f'{D}/recipe/{n}.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': rows, 'key': {c: ({'tag': v[1:]} if v[0] == '#' else {'item': v}) for c, v in k.items()}, 'result': {'id': f'noclip:{out}', 'count': count}})
recipe('battery', 'battery', 2, ['C', 'R', 'I'], C='minecraft:copper_ingot', R='minecraft:redstone', I='minecraft:iron_ingot')
recipe('flashlight', 'flashlight', 1, ['GIB'], G='minecraft:glass_pane', I='minecraft:iron_ingot', B='noclip:battery')
recipe('lantern_torch', 'lantern_torch', 1, ['III', 'GBG', 'III'], G='minecraft:glass_pane', I='minecraft:iron_ingot', B='noclip:battery')
recipe('camcorder', 'camcorder', 1, ['III', 'GRB', 'III'], G='minecraft:glass_pane', I='minecraft:iron_ingot', B='noclip:battery', R='minecraft:redstone_block')
recipe('glowstick', 'glowstick', 4, ['G', 'D', 'G'], G='minecraft:glass_pane', D='minecraft:glow_ink_sac')
