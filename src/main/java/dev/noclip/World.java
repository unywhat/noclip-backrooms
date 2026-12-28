package dev.noclip;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Which breakers are on, how long the quiet rooms were used, which screens and phones are done. */
public class World extends SavedData {
    public final Map<String, Set<Long>> on = new HashMap<>(); public final Map<String, Integer> used = new HashMap<>();
    public static World of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(World::new, World::load, null), "noclip"); }
    static World load(CompoundTag t, HolderLookup.Provider p) { World w = new World(); CompoundTag c = t.getCompound("on"); for (String k : c.getAllKeys()) { Set<Long> s = new HashSet<>(); for (long v : c.getLongArray(k)) s.add(v); w.on.put(k, s); } CompoundTag u = t.getCompound("used"); for (String k : u.getAllKeys()) w.used.put(k, u.getInt(k)); return w; }
    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider p) { CompoundTag c = new CompoundTag(); on.forEach((k, v) -> c.putLongArray(k, new ArrayList<>(v))); t.put("on", c); CompoundTag u = new CompoundTag(); used.forEach(u::putInt); t.put("used", u); return t; }
}
