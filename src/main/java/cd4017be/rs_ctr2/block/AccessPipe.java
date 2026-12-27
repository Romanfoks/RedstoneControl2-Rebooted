package cd4017be.rs_ctr2.block;

import net.minecraft.util.RandomSource;

import cd4017be.rs_ctr2.Content;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.server.level.ServerLevel;


/**
 * @author CD4017BE */
public class AccessPipe extends Block {

	public static final EnumProperty<Direction> BACK = EnumProperty.create("back", Direction.class);

	public AccessPipe(Properties p) {
		super(p);
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
		b.add(BACK);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext cont) {
		return defaultBlockState().setValue(BACK, cont.getClickedFace().getOpposite());
	}

	@Override
	public VoxelShape getShape(
		BlockState state, BlockGetter world, BlockPos pos, CollisionContext cont
	) {
		double x0 = .25, y0 = .25, z0 = .25, x1 = .75, y1 = .75, z1 = .75;
		switch(state.getValue(BACK)) {
		case DOWN: y0 = -.25; break;
		case UP: y1 = 1.25; break;
		case NORTH: z0 = -.25; break;
		case SOUTH: z1 = 1.25; break;
		case WEST: x0 = -.25; break;
		default: x1 = 1.25; break;
		}
		return Shapes.box(x0, y0, z0, x1, y1, z1);
	}

	public boolean validSource(BlockState state) {
		Block block = state.getBlock();
		return block == this || block == Content.PIPE_CONTROLLER;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
		return validSource(world.getBlockState(pos.relative(state.getValue(BACK))));
	}

	@Override
	public BlockState updateShape(
		BlockState state, Direction dir, BlockState adj_state,
		LevelAccessor world, BlockPos pos, BlockPos adj_pos
	) {
		if (dir == state.getValue(BACK) && !validSource(adj_state))
			world.scheduleTick(pos, this, 1);
		return state;
	}

	@Override
	public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource rand) {
		if (!canSurvive(state, world, pos)) world.destroyBlock(pos, true);
	}

}
