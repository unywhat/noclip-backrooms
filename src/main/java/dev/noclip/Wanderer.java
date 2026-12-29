package dev.noclip;

import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.registries.*;

/** What the mod remembers about a player. */
public class Wanderer implements INBTSerializable<CompoundTag> {
    static final DeferredRegister<AttachmentType<?>> PARTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Noclip.ID);
    static final Supplier<AttachmentType<Wanderer>> TYPE = PARTS.register("wanderer", () -> AttachmentType.serializable(Wanderer::new).copyOnDeath().build());
    public static Wanderer of(Player p) { return p.getData(TYPE); }

    /** What the one that follows knows about somebody. */ public int pages, chases, beat; /** which figures of the number, and how often somebody was polite */ public int digits, courtesy; public BlockPos phone; /** seconds in the place that is too nice, on the wood, and without any reason left */ public int stayed, circle, zero, cake = -9999; public boolean losing; public boolean free; public float bold, looks, runs, hides; public int visit = 20 * 60 * 5; public float sanity = 100; public String home = ""; /** the ending that is being shown */ public String scene = ""; public double hx, hy, hz; public int seen; public boolean kit; public long overworld;
    // not saved
    /** Lying on the floor: ticks until it is over, and how far a friend has got. */ public int down, help, helped, self; public boolean lost, safe, together, walk; /** the big place somebody is in */ public dev.noclip.gen.Wild.Zone zone; public int ring; public dev.noclip.gen.Places.Place lift; public int apart = 20 * 60 * 6; public float yaw; public int inside; public double vx, vz; public BlockPos hiding; public float noise, voice, talk; public int calm = 1300, ambient = 300, grace, still, chased, stuck; public double lx, ly, lz; public float near = 99; public BlockPos entered; public String died; /** What somebody carried when they died. The game empties the pockets before anybody can ask. */ public net.minecraft.nbt.ListTag kept;

    @Override public CompoundTag serializeNBT(HolderLookup.Provider p) { CompoundTag t = new CompoundTag(); t.putFloat("sanity", sanity); t.putString("home", home); t.putDouble("hx", hx); t.putDouble("hy", hy); t.putDouble("hz", hz); t.putInt("seen", seen); t.putBoolean("kit", kit); t.putLong("overworld", overworld); t.putInt("pages", pages); t.putInt("digits", digits); t.putInt("courtesy", courtesy); t.putInt("stayed", stayed); t.putInt("zero", zero); t.putInt("chases", chases); t.putInt("beat", beat); t.putBoolean("free", free); t.putFloat("bold", bold); t.putFloat("looks", looks); t.putFloat("runs", runs); t.putFloat("hides", hides); t.putInt("visit", visit); if (!scene.isEmpty()) t.putString("scene", scene); if (died != null) t.putString("died", died); if (kept != null) t.put("kept", kept); return t; }
    @Override public void deserializeNBT(HolderLookup.Provider p, CompoundTag t) { sanity = t.getFloat("sanity"); home = t.getString("home"); hx = t.getDouble("hx"); hy = t.getDouble("hy"); hz = t.getDouble("hz"); seen = t.getInt("seen"); kit = t.getBoolean("kit"); overworld = t.getLong("overworld"); pages = t.getInt("pages"); digits = t.getInt("digits"); courtesy = t.getInt("courtesy"); stayed = t.getInt("stayed"); zero = t.getInt("zero"); chases = t.getInt("chases"); beat = t.getInt("beat"); free = t.getBoolean("free"); bold = t.getFloat("bold"); looks = t.getFloat("looks"); runs = t.getFloat("runs"); hides = t.getFloat("hides"); if (t.contains("visit")) visit = t.getInt("visit"); scene = t.getString("scene"); if (t.contains("died")) died = t.getString("died"); if (t.contains("kept")) kept = t.getList("kept", 10); }
}
