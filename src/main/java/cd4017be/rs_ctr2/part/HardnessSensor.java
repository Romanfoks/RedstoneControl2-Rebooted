package cd4017be.rs_ctr2.part;

import static cd4017be.rs_ctr2.Content.hardness_sensor;

import org.apache.commons.lang3.tuple.ImmutablePair;

import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;


/**
 * @author CD4017BE */
public class HardnessSensor extends Sensor {

	@Override
	public Item item() {
		return hardness_sensor;
	}

	@Override
	protected int measure(ImmutablePair<BlockPos, ServerLevel> block) {
		if (block == null) return -1;
		BlockPos pos = block.left;
		ServerLevel world = block.right;
		float h = world.getBlockState(pos).getDestroySpeed(world, pos);
		return h < 0 ? Integer.MAX_VALUE : (int)(100F * h);
	}

}
