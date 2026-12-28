package dev.noclip.content;

import dev.noclip.Mats;
import net.minecraft.world.level.block.Block;

/** A wall, floor or ceiling. The renderer looks up its real material by number. */
public class MatBlock extends Block { public final Mats.Mat mat; public MatBlock(Mats.Mat m, Properties p) { super(p); mat = m; } }
