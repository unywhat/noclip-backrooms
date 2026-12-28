package dev.noclip.content;

import dev.noclip.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Furniture, doors, pipes, writing on walls. LIVE: a door that leads somewhere, a breaker that counts. USED: searched or switched. */
public class PropBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING; public static final BooleanProperty LIVE = BooleanProperty.create("live"), USED = BooleanProperty.create("used");
    public final Props.Prop prop; private final Map<Direction, VoxelShape> shape = new EnumMap<>(Direction.class);
    public PropBlock(Props.Prop p, Properties q) {
        super(q); prop = p; registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH).setValue(LIVE, false).setValue(USED, false));
        for (Direction d : Direction.Plane.HORIZONTAL) { float[] b = p.box; double x0 = b[0], x1 = b[3], z0 = b[2], z1 = b[5]; if (p.wall && z1 - z0 < .04) z1 = z0 + .04; double[] r = switch (d) { case SOUTH -> new double[]{x0, z0, x1, z1}; case NORTH -> new double[]{-x1, -z1, -x0, -z0}; case EAST -> new double[]{z0, -x1, z1, -x0}; default -> new double[]{-z1, x0, -z0, x1}; }; double in = p.wall ? 0 : Math.min(.06, Math.min(r[2] - r[0], r[3] - r[1]) / 5); shape.put(d, Shapes.box(Math.max(-1, r[0] + .5 + in), Math.max(-1, b[1]), Math.max(-1, r[1] + .5 + in), Math.min(2, Math.max(r[2] + .5 - in, r[0] + .53 + in)), Math.min(2.4, Math.max(b[4], b[1] + .02)), Math.min(2, Math.max(r[3] + .5 - in, r[1] + .53 + in)))); }
    }
    public float yaw(BlockState s) { return switch (s.getValue(FACING)) { case EAST -> (float) Math.PI / 2; case NORTH -> (float) Math.PI; case WEST -> (float) -Math.PI / 2; default -> 0; }; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIVE, USED); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { Direction f = c.getClickedFace(); return defaultBlockState().setValue(FACING, prop.wall && f.getAxis().isHorizontal() ? f : c.getHorizontalDirection().getOpposite()); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape.get(s.getValue(FACING)); }
    @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return !prop.solid || c instanceof EntityCollisionContext e && e.getEntity() instanceof dev.noclip.entity.Creature ? Shapes.empty() : shape.get(s.getValue(FACING)); }
    @Override protected VoxelShape getOcclusionShape(BlockState s, BlockGetter l, BlockPos p) { return Shapes.empty(); }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return true; }
    @Override public boolean isLadder(BlockState s, LevelReader l, BlockPos p, net.minecraft.world.entity.LivingEntity e) { return prop.name.equals("ladder"); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) {
        if (!prop.use && !prop.loot) return InteractionResult.PASS; if (l instanceof ServerLevel sl && who instanceof ServerPlayer sp) Actions.use(sl, p, s, this, sp); return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) { super.onRemove(s, l, p, n, m); }
}
