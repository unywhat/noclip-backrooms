package dev.noclip;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Settings {
    private static final ModConfigSpec.Builder S = new ModConfigSpec.Builder(), C = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue FALLING = S.comment("Players in the Overworld can suddenly fall through the floor into Level 0. Suffocating in a block always works.").define("randomNoclip", true);
    public static final ModConfigSpec.IntValue FALL_MINUTES = S.comment("Average number of minutes in the Overworld before that happens to somebody.").defineInRange("randomNoclipMinutes", 150, 5, 100000), LEAD = S.comment("Nobody falls during the first minutes of a player in a world.").defineInRange("randomNoclipFirstMinutes", 30, 0, 100000);
    public static final ModConfigSpec.IntValue FIRST = S.comment("Somebody who has never been in the backrooms falls in after about this many minutes in the Overworld. 0: only the two settings above count.").defineInRange("firstFallMinutes", 10, 0, 100000);
    public static final ModConfigSpec.BooleanValue KEEP = S.comment("Players who die in the backrooms keep their things and wake up in the same level.").define("wakeUpInTheSameLevel", true), VOICES = S.comment("With Simple Voice Chat: creatures hear players talk, and some of them repeat what was said. Kept in memory only.").define("voices", true);
    public static final ModConfigSpec.DoubleValue DANGER = S.comment("How often creatures show up.").defineInRange("danger", 1.0, 0, 4), DAMAGE = S.comment("How hard creatures hit.").defineInRange("damage", 1.0, 0, 10);
    public static final ModConfigSpec.DoubleValue STALKER = S.comment("How often the one that follows you shows itself. 0: never.").defineInRange("stalker", 1.0, 0, 5);
    public static final ModConfigSpec.BooleanValue REVIVE = S.comment("With friends close by, players fall to the ground first and can be helped up.").define("revive", true);
    public static final ModConfigSpec.DoubleValue SPLIT = S.comment("How often a group is pulled apart. 0: never.").defineInRange("splitGroups", 1.0, 0, 5);
    public static final ModConfigSpec.BooleanValue BAD = S.comment("There are ways for it to end badly: back to Level 0, without everything that was found in the backrooms. There is always a warning before.").define("badEndings", true);
    public static final ModConfigSpec COMMON = S.build();
    public static final ModConfigSpec.DoubleValue GRAIN = C.comment("Film grain").defineInRange("grain", 1.0, 0, 2), TAPE = C.comment("Old tape look: bent lines, colour errors").defineInRange("tape", .25, 0, 1), BRIGHT = C.comment("Brightness").defineInRange("brightness", 1.0, .4, 2.5), SCALE = C.comment("Render size of haze and light beams, lower is faster").defineInRange("beamQuality", .5, .2, 1);
    public static final ModConfigSpec.BooleanValue JUMPSCARES = C.comment("Loud sounds and shaking when something gets you").define("jumpscares", true), FLASHES = C.comment("Fewer flickering pictures").define("lessFlashing", false);
    public static final ModConfigSpec CLIENT = C.build();
}
