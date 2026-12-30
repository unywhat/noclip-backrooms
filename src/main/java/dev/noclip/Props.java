package dev.noclip;

import com.google.gson.*;
import java.util.*;

/** What every prop is like. Sizes come from tools/make_props.py. */
public final class Props {
    /** box: x0 y0 z0 x1 y1 z1 in blocks, seen from the middle of the floor of the block. */
    public static final class Prop {
        public final int id; public final String name; public final float[] box; public boolean solid, wall, sway, loot, use, soft; public float[] light; public boolean down; public float[] at = {0, .5F, 0}; /** can be mirrored, see LightVolume.pipes */ public boolean pipe; /** width of something painted on a wall */ public float flat; public float alpha = .5F, glow, far; public int variants = 1;
        Prop(int id, String name, float[] box) { this.id = id; this.name = name; this.box = box; far = Math.min(90, 16 + 26 * Math.max(box[3] - box[0], Math.max(box[4] - box[1], box[5] - box[2]))); }
        Prop solid() { solid = true; return this; } Prop wall() { wall = true; return this; } Prop loot() { loot = true; return this; } Prop use() { use = true; return this; }
        Prop light(double r, double g, double b, double k, double x, double y, double z, boolean down, double glow) { light = new float[]{(float) r, (float) g, (float) b, (float) k}; at = new float[]{(float) x, (float) y, (float) z}; this.down = down; this.glow = (float) glow; return this; }
    }
    public static final List<Prop> ALL = new ArrayList<>();
    private static final Map<String, Prop> BY = new LinkedHashMap<>();
    /** Only shown in the hand, on the floor or by code. */
    public static final Set<String> ITEMS = Set.of("flashlight", "lantern_torch", "battery", "fuse", "key", "glowstick", "video_camera", "pipe_big_e", "pipe_big_v", "pipe_mid_e", "pipe_mid_v", "pipe_bundle_e", "pipe_bundle_v", "cables_e", "cables_v");
    static {
        for (JsonElement e : Mats.json("noclip_props.json")) { JsonObject o = e.getAsJsonObject(); Prop p = new Prop(ALL.size(), o.get("id").getAsString(), Mats.floats(o.get("size"))); ALL.add(p); BY.put(p.name, p); }
        for (Prop p : ALL) if (p.name.startsWith("door_n") || p.name.startsWith("door_hub")) { p.wall = true; p.use = true; p.far = 80; } else if (p.name.startsWith("s_")) { p.wall = true; p.flat = p.box[3] - p.box[0]; p.far = 80; }
        for (String s : "arcade arcade_on cake".split(" ")) get(s).use(); get("arcade_on").light(.45, .75, 1, 2.2, 0, 1.2, .45, false, 2);
        for (String s : "office_desk shelf_cabinet shelves utility_box generator gothic_bed nightstand grandfather_clock sofa armchair wheelchair covered_car barrier street_lamp hydrant boulder bed_frame barrel barrel_red picnic_table bookshelf stove dining_table tool_chest wine_barrel day_bed side_table locker cooler arcade arcade_on stalagmite wooden_crate trash_can roots".split(" ")) get(s).solid();
        for (String s : "ajar_office ajar_hotel ajar_metal ajar_white power_box picture lifebuoy camera payphone aircon door_office door_hotel door_metal door_exit door_white elevator exit_sign cage_lamp arrow arrow_l arrow_u arrow_d tally smile blood handprints mold window_lit window_dark banner poster t_hears t_dontrun t_light t_notme t_exit t_look t_behind t_home t_water shutter ladder castle_door".split(" ")) get(s).wall();
        for (String s : "wooden_crate cardboard_box medical_box tool_chest suitcase shelves nightstand".split(" ")) get(s).loot();
        for (String s : "door_office door_hotel door_metal door_exit door_white elevator castle_door power_box jug rations note payphone television locker".split(" ")) get(s).use();
        for (String s : "ajar_office ajar_hotel ajar_metal ajar_white door_office door_hotel door_metal door_exit door_white elevator castle_door window_lit window_dark".split(" ")) get(s).far = 80;
        for (String s : "smile blood handprints mold arrow arrow_l arrow_u arrow_d tally t_hears t_dontrun t_light t_notme t_exit t_look t_behind t_home t_water".split(" ")) get(s).alpha = .02F;
        for (Prop p : ALL) if (p.wall && (p.alpha < .1F || p.name.startsWith("window") || p.name.equals("banner"))) p.flat = p.box[3] - p.box[0];
        for (Prop p : ALL) if (p.name.startsWith("pipe_") || p.name.startsWith("cables")) { p.pipe = true; p.far = 70; }
        for (String s : "wheat weeds plant".split(" ")) { get(s).alpha = .3F; get(s).sway = true; get(s).far = 46; }
        get("banner").alpha = .3F; get("camp_sign").wall().alpha = .02F; get("camp_board").wall().use(); for (String s : new String[]{"camp_sign", "camp_board"}) get(s).flat = get(s).box[3] - get(s).box[0]; get("generator").use(); get("balloon").variants = 5; get("balloon").sway = true; get("street_lamp").far = 90; get("covered_car").far = 90;
        get("tube_light").light(.86, .95, 1, 7, 0, .62, 0, true, 9); get("cage_lamp").light(1, .72, .4, 2.6, 0, .5, -.22, false, 5); get("chandelier").light(1, .70, .38, 4.2, 0, .3, 0, false, 2.2); get("globe_lamp").light(1, .84, .6, 3.5, 0, .05, 0, false, 3);
        get("desk_lamp").light(1, .75, .45, 1.6, 0, .7, .1, true, 0); get("street_lamp").light(1, .68, .34, 16, 0, 3.55, 0, false, 5); get("window_lit").light(1, .70, .36, 3.0, 0, .5, -.2, false, 2.4); get("exit_sign").light(.12, 1, .40, 1.5, 0, .6, -.25, false, 2.6); get("elevator").light(1, .3, .16, .5, 0, .9, -.2, false, 0);
        get("street_lamp").at[1] = 3.55F;
    }
    public static Prop get(String n) { Prop p = BY.get(n); if (p == null) throw new IllegalArgumentException("no prop " + n); return p; }
}
