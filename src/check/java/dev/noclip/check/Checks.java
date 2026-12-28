package dev.noclip.check;

import dev.noclip.*;
import dev.noclip.content.PropBlock;
import dev.noclip.gen.BackroomsGenerator;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.*;

/** Not in the finished jar. Run with: ./gradlew runGameTestServer */
@GameTestHolder(Noclip.ID) @PrefixGameTestTemplate(false)
public class Checks {
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void everyLevelHasAWayOut(GameTestHelper h) {
        List<String> bad = new ArrayList<>(); Random r = new Random(7);
        for (Levels l : Levels.ALL) {
            ServerLevel sl = h.getLevel().getServer().getLevel(l.key); if (sl == null) { bad.add(l.id + ": no dimension"); continue; } var g = (BackroomsGenerator) sl.getChunkSource().getGenerator(); Map<String, Integer> seen = new TreeMap<>(); int places = 4;
            for (int k = 0; k < places; k++) {
                BlockPos s = l.id.equals("level_run") ? new BlockPos(4, 32, r.nextInt(2000) * 64 + 32) : Transit.spot(sl, l, r.nextInt(6000) - 3000, r.nextInt(6000) - 3000), e = g.exit(sl.getChunkSource().randomState(), s); if (!sl.getBlockState(s).isAir() || !sl.getBlockState(s.above()).isAir()) bad.add(l.id + ": no air to stand in at " + s.toShortString());
                Set<String> here = new TreeSet<>(); int R = 14; for (int cx = e.getX() - R >> 4; cx <= e.getX() + R >> 4; cx++) for (int cz = e.getZ() - R >> 4; cz <= e.getZ() + R >> 4; cz++) sl.getChunk(cx, cz);
                for (BlockPos p : BlockPos.betweenClosed(e.getX() - R, 4, e.getZ() - R, e.getX() + R, 110, e.getZ() + R)) { var b = sl.getBlockState(p); if (b.getBlock() instanceof PropBlock pb && b.getValue(PropBlock.LIVE)) here.add(pb.prop.name); }
                if (l.doors.containsKey("pit")) { boolean open = true; for (int y = 5; y < 32; y++) open &= sl.getBlockState(new BlockPos(e.getX(), y, e.getZ())).isAir(); if (open) here.add("pit"); }
                if (here.stream().noneMatch(l.doors::containsKey)) bad.add(l.id + ": nothing leads out near " + e.toShortString() + " " + here); for (String x : here) seen.merge(x, 1, Integer::sum);
            }
            Noclip.LOG.info("CHECK {} {} of {} places, wanted {}", l.id, seen, places, l.doors.keySet());
        }
        if (!bad.isEmpty()) h.fail(String.join("; ", bad)); else h.succeed();
    }
}
