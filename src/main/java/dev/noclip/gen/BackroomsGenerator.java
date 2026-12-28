package dev.noclip.gen;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.noclip.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.*;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;

public class BackroomsGenerator extends ChunkGenerator {
    public static final MapCodec<BackroomsGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource), Codec.STRING.fieldOf("level").forGetter(g -> g.level)).apply(i, BackroomsGenerator::new));
    private final String level; private volatile Builders.Column builder;
    public BackroomsGenerator(BiomeSource b, String level) { super(b); this.level = level; }
    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }
    public Builders.Column builder(RandomState r) { Builders.Column b = builder; if (b == null) builder = b = Builders.of(Levels.get(level), r.getOrCreateRandomFactory(Noclip.id("levels")).at(1, 2, 3).nextLong() >> 8); return b; }
    /** The closest way out, for hints. */
    /** A place that is Kit.FAR blocks away from the closest way out. */
    public int[] far(RandomState r, java.util.Random q) {
        if (!(builder(r) instanceof Kit k)) return new int[]{0, 0}; int[] best = null; double bd = 1e9;
        for (int i = 0; i < 40; i++) { int[] e = k.exitOf(q.nextInt(21) - 10, q.nextInt(21) - 10); double a = q.nextDouble() * 6.2832; int x = e[0] + (int) (Math.cos(a) * Kit.FAR), z = e[1] + (int) (Math.sin(a) * Kit.FAR); int[] n = k.nearest(x, z); double d = Math.abs(Math.hypot(n[0] - x, n[1] - z) - Kit.FAR); if (d < bd) { bd = d; best = new int[]{x, z}; } if (d < 3) break; } return best;
    }
    private void fill(Builders.Column b, int x, int z, Out o) { b.at(x, z, o); if (b instanceof Kit k) { Wild.apply(k, Levels.get(level), x, z, o); Places.apply(k, Levels.get(level), x, z, o); } }
    public Wild.Zone zone(RandomState r, int x, int z) { return builder(r) instanceof Kit k ? Wild.zone(k, Levels.get(level), x, z) : null; }
    /** The closest landmark, or null. */
    public BlockPos mark(RandomState r, BlockPos p) { BlockPos b = null; for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) { Wild.Zone q = zone(r, p.getX() + x * Wild.CELL, p.getZ() + z * Wild.CELL); if (q == null || q.kind() != Wild.Kind.MARK) continue; BlockPos c = new BlockPos(q.x(), p.getY(), q.z()); if (b == null || c.distSqr(p) < b.distSqr(p)) b = c; } return b; }
    /** The small place around p, or null. */
    public Places.Place place(RandomState r, BlockPos p) { if (!(builder(r) instanceof Kit k)) return null; Places.Place q = Places.at(k, Levels.get(level), p.getX(), p.getZ()); return q == null || Math.max(Math.abs(p.getX() - q.x()), Math.abs(p.getZ() - q.z())) > Places.R || Math.abs(p.getY() - Levels.FLOOR) > 3 ? null : q; }
    public Places.Place cell(RandomState r, int x, int z) { return builder(r) instanceof Kit k ? Places.at(k, Levels.get(level), x, z) : null; }
    public BlockPos exit(RandomState r, BlockPos p) { if (!(builder(r) instanceof Kit k)) return null; int[] e = k.door(p.getX(), p.getZ()); return new BlockPos(e[0], p.getY(), e[1]); }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender bl, RandomState r, StructureManager sm, ChunkAccess c) {
        Builders.Column b = builder(r); return CompletableFuture.supplyAsync(() -> {
            Out o = new Out(); int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ(); LevelChunkSection[] s = c.getSections(); Heightmap h1 = c.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG), h2 = c.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG); for (LevelChunkSection q : s) q.acquire();
            try { for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { o.clear(); fill(b, x0 + x, z0 + z, o); for (int y = 0; y < 128; y++) { BlockState t = o.a[y]; if (t == null || t.isAir()) continue; s[y >> 4].setBlockState(x, y & 15, z, t, false); h1.update(x, y, z, t); h2.update(x, y, z, t); } } } finally { for (LevelChunkSection q : s) q.release(); } return c;
        }, net.minecraft.Util.backgroundExecutor());
    }
    @Override public void applyCarvers(WorldGenRegion a, long b, RandomState c, BiomeManager d, StructureManager e, ChunkAccess f, GenerationStep.Carving g) {}
    @Override public void buildSurface(WorldGenRegion a, StructureManager b, RandomState c, ChunkAccess d) {}
    @Override public void applyBiomeDecoration(WorldGenLevel a, ChunkAccess b, StructureManager c) {}
    @Override public void spawnOriginalMobs(WorldGenRegion a) {}
    @Override public int getGenDepth() { return 128; } @Override public int getSeaLevel() { return -64; } @Override public int getMinY() { return 0; }
    @Override public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor l, RandomState r) { return Levels.FLOOR; }
    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor l, RandomState r) { Out o = new Out(); fill(builder(r), x, z, o); for (int i = 0; i < 128; i++) if (o.a[i] == null) o.a[i] = Blocks.AIR.defaultBlockState(); return new NoiseColumn(0, o.a); }
    @Override public void addDebugScreenInfo(List<String> l, RandomState r, BlockPos p) {}
}
