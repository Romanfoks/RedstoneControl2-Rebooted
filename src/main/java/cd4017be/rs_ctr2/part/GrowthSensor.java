package cd4017be.rs_ctr2.part;

import static cd4017be.rs_ctr2.Content.growth_sensor;

import org.apache.commons.lang3.tuple.ImmutablePair;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;


/**
 * @author CD4017BE */
public class GrowthSensor extends Sensor {

	@Override
	protected int measure(ImmutablePair<BlockPos, ServerLevel> src) {
		if (src == null) return 0;
		BlockState state = src.right.getBlockState(src.left);
		Block block = state.getBlock();
		if (block instanceof BonemealableBlock)
			return ((BonemealableBlock)block).isValidBonemealTarget(
				src.right, src.left, state
			) ? 1 : 2;
		// isRandomlyTicking is protected, skip this check
		return 0;
	}

	@Override
	public Item item() {
		return growth_sensor;
	}

}