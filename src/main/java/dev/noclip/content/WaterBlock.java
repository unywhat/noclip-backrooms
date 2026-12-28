package dev.noclip.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.shapes.*;

/** Water that stays where it is. Its surface is drawn by the renderer of the mod. */
public class WaterBlock extends Block {
    public WaterBlock(Properties p) { super(p); }
    @Override protected FluidState getFluidState(BlockState s) { return Fluids.WATER.getSource(false); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
}
