"""Downloads the CC0 sources: materials from ambientCG, models from Poly Haven. Usage: fetch.py <assets-src folder>"""
import sys,os,json,io,zipfile,urllib.request,concurrent.futures as cf
R=sys.argv[1]
MATS="Wallpaper001C Wallpaper002C Wallpaper002B Wallpaper001A Carpet016 OfficeCeiling001 Concrete036 Concrete031 Concrete046 Concrete042A Concrete032 Concrete034 Rust004 DiamondPlate008C MetalPlates006 Bricks097 Plaster001 Carpet012 Carpet013 Wood066 Tiles133A Tiles132A Tiles107 Tiles012 Rock030 Rock020 Rock035 Ground054 Asphalt025C Grass004 Ground048 WoodSiding007 RoofingTiles013A Facade018A Facade020A Facade006 PaintedPlaster017 Planks037A CorrugatedSteel007A WoodFloor043 Metal046B Fabric030 Ground037 Tiles138".split()
PROPS="metal_office_desk SchoolChair_01 plastic_monobloc_chair_01 drawer_cabinet classic_laptop Television_01 steel_frame_shelves_01 cardboard_box_01 wooden_crate_01 metal_trash_can modular_industrial_pipes_01 modular_pipes industrial_pipe_lamp industrial_caged_sconce mounted_fluorescent_lights caged_hanging_light power_box_01 utility_box_01 portable_generator GothicBed_01 ClassicNightstand_01 Chandelier_01 vintage_grandfather_clock_01 hanging_picture_frame_01 hanging_picture_frame_02 Sofa_01 ArmChair_01 wheelchair_01 covered_car concrete_road_barrier street_lamp_01 fire_hydrant dead_tree_trunk namaqualand_boulder_02 boulder_01 root_cluster_01 old_bed_frame lifebuoy rubber_duck_toy security_camera_01 WetFloorSign_01 potted_plant_01 trashbag old_tyre barrel_03 Barrel_01 vintage_flashlight pastic_torch_6v small_plastic_torch signal_flashlight long_life_food korean_public_payphone_01 garden_gnome plastic_bottle_gallon wooden_picnic_table ceiling_fan modern_ceiling_lamp_01 wooden_bookshelf_worn modular_chainlink_fence modular_airduct_rectangular_01 exterior_aircon_unit electric_stove dining_table dining_chair_02 lightbulb_01 circuit_board medical_box metal_tool_chest vintage_suitcase rollershutter_door large_castle_door mantel_clock_01 korean_fire_extinguisher_01 horse_statue_01 shrub_03 grass_medium_01 modular_electric_cables wine_barrel_01 vintage_video_camera industrial_wall_lamp concrete_cat_statue marble_bust_01 fir_tree_01 modular_fire_escape vintage_day_bed side_table_01 desk_lamp_arm_01 office_notepads portable_searchlight stone_01 namaqualand_rocks_01".split()
def get(u):
    for k in range(4):
        try: return urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'asset-fetch'}),timeout=60).read()
        except Exception as e: err=e
    raise err
def mat(n):
    d=f'{R}/mat/{n}'
    if os.path.isdir(d): return
    z=zipfile.ZipFile(io.BytesIO(get(f'https://ambientcg.com/get?file={n}_1K-JPG.zip'))); os.makedirs(d+'.t',exist_ok=True)
    for i in z.namelist():
        if i.lower().endswith(('.jpg','.png')) and 'NormalDX' not in i and '/' not in i and '..' not in i: open(f'{d}.t/{i}','wb').write(z.read(i))
    os.rename(d+'.t',d)
def prop(n):
    d=f'{R}/prop/{n}'
    if os.path.isdir(d): return
    j=json.loads(get(f'https://api.polyhaven.com/files/{n}'))['gltf']['1k']['gltf']; os.makedirs(d+'.t/textures',exist_ok=True)
    open(f'{d}.t/m.gltf','wb').write(get(j['url']))
    for p,i in j['include'].items():
        assert '..' not in p; f=f'{d}.t/{p}'; os.makedirs(os.path.dirname(f),exist_ok=True); open(f,'wb').write(get(i['url']))
    os.rename(d+'.t',d)
with cf.ThreadPoolExecutor(16) as ex:
    fs={ex.submit(mat,m):m for m in MATS}|{ex.submit(prop,p):p for p in PROPS}
    for f in cf.as_completed(fs):
        if f.exception(): print('FAIL',fs[f],repr(f.exception())[:120])
print('done')
