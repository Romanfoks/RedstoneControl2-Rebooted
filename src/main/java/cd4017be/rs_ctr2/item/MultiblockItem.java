package cd4017be.rs_ctr2.item;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import cd4017be.api.grid.IGridHost;
import cd4017be.lib.item.GridItem;
import cd4017be.rs_ctr2.part.MultiBlock;

import java.util.function.IntFunction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.core.*;
import net.minecraft.world.phys.BlockHitResult;

/**
 * @author CD4017BE */
public class MultiblockItem<T extends MultiBlock<T>> extends GridItem {

	private final IntFunction<T> factory;

	public MultiblockItem(Properties p, IntFunction<T> factory) {
		super(p);
		this.factory = factory;
	}

	@Override
	public T createPart() {
		return factory.apply(-1);
	}

	@Override
	public InteractionResult onInteract(
		IGridHost grid, ItemStack stack, Player player,
		InteractionHand hand, BlockHitResult hit
	) {
		if (hand == null) return InteractionResult.PASS;
		int pos = IGridHost.target(hit, true);
		if (pos < 0) return InteractionResult.PASS;
		if (player.level().isClientSide) return InteractionResult.CONSUME;
		
		T part = factory.apply(pos);
		T other = part.findAdjacent(grid, part.bounds);
		if (!(other != null ? other.addVoxel(pos) : grid.addPart(part)))
			return InteractionResult.FAIL;
		if (!player.isCreative()) stack.shrink(1);
		return InteractionResult.SUCCESS;
	}

}
