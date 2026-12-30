package dev.noclip;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.level.Level;

/** Every level: its look, its sound and where its doors lead. */
public final class Levels {
    public static final int FLOOR = 32;
    public final int index; public final String id, number, title, risk; public final ResourceKey<Level> key;
    public boolean outdoor; public float[] sky = {0, 0, 0}, sunColor = {0, 0, 0}, sunDir = {0, 1, 0}, skyTop = {0, 0, 0}, skyLow = {0, 0, 0}, fog = {1, 1, 1}; public int skyMode; public float haze = .012F, dead = .06F, flicker = .05F, exposure = 1, reverb = .3F, reverbTime = 1.5F; public int water = -999; public String hum = "hum_lobby", step = ""; public boolean skirt = true; public int breakers; public boolean key_; public int blackout; // average seconds between blackouts, 0 never
    /** kind of door -> where to */
    public final Map<String, String> doors = new LinkedHashMap<>();
    /** creatures and how much they like it here */
    public final Map<String, Integer> life = new LinkedHashMap<>(); public float danger = 1;

    public static final List<Levels> ALL = new ArrayList<>(); private static final Map<ResourceLocation, Levels> BY = new HashMap<>();
    private Levels(String id, String number, String title, String risk) { index = ALL.size(); this.id = id; this.number = number; this.title = title; this.risk = risk; key = ResourceKey.create(Registries.DIMENSION, Noclip.id(id)); ALL.add(this); BY.put(key.location(), this); }
    private Levels door(String kind, String to) { doors.put(kind, to); return this; }
    private Levels life(Object... a) { for (int i = 0; i < a.length; i += 2) life.put((String) a[i], (Integer) a[i + 1]); return this; }
    private Levels haze(double r, double g, double b, double d) { fog = new float[]{(float) r, (float) g, (float) b}; haze = (float) d; return this; }
    private Levels lamps(double dead, double flicker) { this.dead = (float) dead; this.flicker = (float) flicker; return this; }
    private Levels sound(String hum, double reverb, double time) { this.hum = hum; this.reverb = (float) reverb; reverbTime = (float) time; return this; }
    private static float[] c(double r, double g, double b) { return new float[]{(float) r, (float) g, (float) b}; }

    static {
        l("level_0", "LEVEL 0", "The Lobby", "CLASS 1").haze(1, .93, .72, .010).lamps(.07, .05).sound("hum_lobby", .16, .7).door("door_metal", "level_1").door("door_white", "level_fun").life("listener", 5, "borrower", 3, "blank", 1).danger = .8F;
        Levels a = l("level_1", "LEVEL 1", "The Garage", "CLASS 1").haze(.85, .93, 1, .020).lamps(.16, .08).sound("hum_garage", .5, 3.2).door("door_metal", "level_2").door("elevator", "level_4").door("door_office", "level_22").door("door_white", "level_19").door("door_hub0", "level_hub").life("listener", 3, "stray", 4, "grin", 3, "blank", 2, "plaster", 5); a.blackout = 200;
        a = l("level_2", "LEVEL 2", "The Pipe Tunnels", "CLASS 2").haze(1, .82, .62, .034).lamps(.22, .12).sound("hum_pipes", .4, 1.8).door("door_metal", "level_3").life("listener", 4, "knot", 4, "grin", 3, "borrower", 2, "snare", 5);
        a = l("level_3", "LEVEL 3", "The Switch House", "CLASS 4").haze(1, .86, .7, .026).lamps(.2, .16).sound("hum_electric", .35, 1.4).door("elevator", "level_4").life("stray", 5, "listener", 3, "grin", 3, "knot", 2, "moth", 5); a.breakers = 3; a.danger = 1.2F;
        a = l("level_4", "LEVEL 4", "The Empty Office", "CLASS 1").haze(.93, .97, 1, .008).lamps(.18, .06).sound("hum_office", .18, .8).door("elevator", "level_5").door("door_white", "level_fun").door("door_office", "level_25").life("blank", 4, "borrower", 5, "stray", 1, "pane", 5); a.danger = .7F;
        a = l("level_5", "LEVEL 5", "No Guests", "CLASS 3").haze(1, .78, .55, .015).lamps(.12, .1).sound("hum_hotel", .22, 1.1).door("door_exit", "level_6").door("elevator", "level_37").door("door_hotel", "level_13").life("borrower", 5, "blank", 3, "knot", 3, "grin", 2, "host", 7); a.key_ = true;
        a = l("level_6", "LEVEL 6", "No Lamps", "CLASS 4").haze(.7, .8, 1, .03).lamps(1, 0).sound("hum_dark", .4, 2.2).door("pit", "level_7").life("grin", 6, "listener", 3); a.danger = 1.3F; a.skirt = false;
        a = l("level_7", "LEVEL 7", "Open Water", "CLASS 4").haze(.6, .85, 1, .012).lamps(0, .1).sound("hum_ocean", .5, 4.5).door("door_metal", "level_8").life("undertow", 6); a.water = 80; a.skirt = false;
        a = l("level_8", "LEVEL 8", "Below", "CLASS 5").haze(.8, .9, 1, .022).lamps(.1, .2).sound("hum_cave", .6, 3.8).door("castle_door", "level_9").life("knot", 4, "thin", 5, "grin", 2, "listener", 2, "borer", 5); a.skirt = false; a.danger = 1.2F;
        a = l("level_9", "LEVEL 9", "The Suburbs", "CLASS 5").haze(.55, .66, .9, .013).lamps(.12, .1).sound("hum_suburbs", .12, 1.2).door("door_white", "level_10").life("blank", 4, "stray", 4, "borrower", 4, "listener", 1, "watch", 6); a.outdoor = true; a.skyMode = 1; a.sky = c(.012, .017, .032); a.sunColor = c(.035, .045, .075); a.sunDir = c(.42, .62, .66); a.skyTop = c(.002, .003, .008); a.skyLow = c(.009, .013, .026); a.skirt = false;
        a = l("level_10", "LEVEL 10", "The Wheat", "CLASS 1").haze(.95, .8, .62, .012).lamps(.1, .1).sound("hum_field", .06, 1).door("castle_door", "level_11").life("thin", 3, "stray", 3, "listener", 3); a.outdoor = true; a.skyMode = 2; a.sky = c(.22, .20, .185); a.sunColor = c(.16, .10, .05); a.sunDir = c(-.8, .30, .52); a.skyTop = c(.17, .175, .20); a.skyLow = c(.50, .37, .25); a.skirt = false; a.danger = .8F;
        a = l("level_11", "LEVEL 11", "The City", "CLASS 2").haze(.9, .95, 1, .011).lamps(.1, .05).sound("hum_city", .3, 3).door("door_exit", "level_run").door("door_office", "level_33").life("blank", 5, "borrower", 4, "stray", 2); a.outdoor = true; a.skyMode = 3; a.sky = c(.42, .46, .51); a.skyTop = c(.42, .47, .54); a.skyLow = c(.64, .68, .72); a.skirt = false; a.danger = .8F;
        a = l("level_37", "LEVEL 37", "The Pools", "CLASS 1").haze(.86, .97, 1, .010).lamps(.05, .02).sound("hum_pool", .75, 5).door("door_white", "level_9").life("thin", 1, "blank", 1); a.water = 32; a.skirt = false; a.danger = .35F;
        a = l("level_fun", "LEVEL FUN", "The Party", "CLASS 5").haze(1, .9, .7, .010).lamps(.05, .1).sound("hum_party", .2, 1).door("door_exit", "level_1").life("guest", 8); a.danger = 1.6F;
        a = l("level_run", "LEVEL !", "The Red Hall", "CLASS 5").haze(1, .35, .28, .020).lamps(.1, .25).sound("hum_alarm", .4, 2).door("door_exit", "home").door("door_white", "stay");
        // beside the main road. New ones always go to the end: players remember them by their place. "a|b": the place of the door decides
        a = l("level_12", "LEVEL 12", "The Matrix", "CLASS 1").haze(1, 1, 1, .016).lamps(0, 0).sound("hum_white", .02, .4).door("door_white", "level_1|level_4|level_10|level_19|level_25").door("door_office", "level_13").life("blank", 1); a.outdoor = true; a.skyMode = 4; a.sky = c(.74, .74, .75); a.skyTop = c(.86, .86, .87); a.skyLow = c(.86, .86, .87); a.skirt = false; a.danger = .25F;
        l("level_13", "LEVEL 13", "The Boiling Frogs", "CLASS 2").haze(1, .88, .7, .013).lamps(.14, .08).sound("hum_flats", .2, .9).door("elevator", "level_21").door("door_exit", "level_0").door("door_office", "level_12").life("borrower", 4, "blank", 4, "knot", 2, "stray", 1).danger = .8F;
        a = l("level_14", "LEVEL 14", "Paradise", "CLASS 1").haze(.5, .62, .85, .012).lamps(0, .05).sound("hum_night", .05, 1).door("castle_door", "level_10").life("blank", 1); a.outdoor = true; a.skyMode = 1; a.sky = c(.042, .054, .086); a.sunColor = c(.10, .125, .19); a.sunDir = c(.42, .72, .50); a.skyTop = c(.003, .005, .014); a.skyLow = c(.016, .024, .046); a.water = 32; a.skirt = false; a.danger = .25F;
        a = l("level_19", "LEVEL 19", "The Attic", "CLASS 3").haze(1, .78, .55, .026).lamps(.16, .12).sound("hum_attic", .12, .6).door("pit", "level_5|level_12|level_13").life("grin", 4, "borrower", 3, "knot", 3, "stray", 2); a.skirt = false;
        l("level_21", "LEVEL 21", "Numbered Doors", "CLASS 1").haze(1, .95, .85, .009).lamps(.10, .05).sound("hum_office", .35, 1.6).life("blank", 3, "borrower", 3, "listener", 2).danger = .6F;
        a = l("level_22", "LEVEL 22", "What Is Left", "CLASS 3").haze(.8, .86, .95, .024).lamps(.28, .15).sound("hum_ruin", .55, 3.4).door("pit", "level_33").life("stray", 5, "listener", 3, "grin", 3, "knot", 2); a.skirt = false; a.danger = 1.1F;
        a = l("level_24", "LEVEL 24", "The Moon", "CLASS 2").haze(.7, .75, .9, .0035).lamps(.1, .05).sound("hum_moon", .02, .4).door("castle_door", "level_10").life("thin", 3, "blank", 1); a.outdoor = true; a.skyMode = 1; a.sky = c(.060, .064, .075); a.sunColor = c(.34, .34, .36); a.sunDir = c(-.62, .44, .65); a.skyTop = c(.001, .001, .002); a.skyLow = c(.002, .002, .004); a.skirt = false; a.danger = .5F;
        l("level_25", "LEVEL 25", "The Arcade", "CLASS 2").haze(1, .6, .7, .016).lamps(.22, .10).sound("hum_arcade", .2, .9).door("arcade_on", "level_0|level_5|level_9|level_10|level_11|level_19|level_24|level_37|level_188").life("blank", 3, "borrower", 4, "grin", 3, "stray", 2);
        a = l("level_33", "LEVEL 33", "The Mall", "CLASS 2").haze(.88, .95, 1, .010).lamps(.30, .08).sound("hum_mall", .6, 3.6).door("door_exit", "level_11").door("door_metal", "level_22").life("blank", 5, "borrower", 3, "stray", 3, "listener", 2); a.water = 32; a.skirt = false;
        a = l("level_188", "LEVEL 188", "The Courtyard", "CLASS 3").haze(1, 1, 1, .006).lamps(.05, .03).sound("hum_court", .5, 4).door("door_exit", "level_11").life("pane", 8, "blank", 1); a.outdoor = true; a.skyMode = 4; a.sky = c(.15, .155, .165); a.skyTop = c(.34, .35, .37); a.skyLow = c(.34, .35, .37); a.skirt = false; a.danger = .6F;
        a = l("level_hub", "THE HUB", "Every Door", "CLASS 1").haze(1, .66, .36, .013).lamps(.12, .06).sound("hum_garage", .6, 4.5).door("door_exit", "level_11").door("door_metal", "level_1").life("blank", 1); a.water = 32; a.skirt = false; a.danger = .25F;
    }
    private static Levels l(String id, String n, String t, String r) { return new Levels(id, n, t, r); }
    public static Levels of(Level l) { return l == null ? null : BY.get(l.dimension().location()); }
    /** Where a door leads, or null. Doors with a number lead there, others with more than one place always to the same one of them. */
    public String way(String kind, long at) { if (kind.startsWith("door_n")) return "level_" + kind.substring(6); String t = doors.get(kind); if (t == null || t.indexOf('|') < 0) return t; String[] a = t.split("\\|"); return a[(int) (Lamps.hash(at, 91) * a.length)]; }
    public static Levels get(String id) { return BY.get(Noclip.id(id)); }
}
