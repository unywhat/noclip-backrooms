package dev.noclip;

import java.util.UUID;
import net.minecraft.world.entity.Entity;

/** The door to Simple Voice Chat. Nothing happens when it isn't installed. */
public final class Voices {
    public interface Engine { boolean say(UUID who, Entity from, boolean wrong); boolean knows(UUID who); void forget(UUID who); }
    public static volatile Engine engine;
    public static boolean say(UUID who, Entity from, boolean wrong) { Engine e = engine; return e != null && who != null && Settings.VOICES.get() && e.say(who, from, wrong); }
    public static boolean knows(UUID who) { Engine e = engine; return e != null && who != null && e.knows(who); }
}
