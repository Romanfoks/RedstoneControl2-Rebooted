package cd4017be.rs_ctr2.item;

import cd4017be.api.grid.GridPart;
import cd4017be.api.grid.IGridHost;
import cd4017be.api.grid.IPortHolder.Port;
import cd4017be.lib.item.GridItem;
import cd4017be.rs_ctr2.part.Cable;

import static cd4017be.math.Linalg.*;
import static cd4017be.math.MCConv.blockRelVecF;
import static net.minecraft.core.Direction.getNearest;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;

/**@author CD4017BE */
public class CableItem extends GridItem {

	final int type;

	public CableItem(Properties p, int type) {
		super(p);
		this.type = type;
	}

	@Override
	public InteractionResult onInteract(
		IGridHost grid, ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit
	) {
		if (hand == null) return InteractionResult.PASS;
		int pos = IGridHost.target(hit, true);
		if (pos < 0) return InteractionResult.PASS;
		if (player.level().isClientSide) return InteractionResult.CONSUME;
		//position
		Direction d0 = hit.getDirection(), d;
		if (player.isShiftKeyDown()) {
			float[] vec = sca(3, blockRelVecF(hit.getLocation(), hit.getBlockPos()), 4F);
			sub(3, vec, (pos & 3) + .5F, (pos >> 2 & 3) + .5F, (pos >> 4 & 3) + .5F);
			vec[d0.getAxis().ordinal()] = 0;
			if (lenSq(3, vec) < .0625F) d = d0;
			else d = getNearest(vec[0], vec[1], vec[2]);
		} else d = Direction.orderedByNearest(player)[5];
		Cable part = new Cable(pos, d0.getOpposite(), d, type);
		//merge with existing wires:
		Port p0 = grid.findPort(part, part.ports[0]);
		Port p1 = grid.findPort(part, part.ports[1]);
		if (p0 != null) part.merge((GridPart)p0.host);
		if (p1 != null) part.merge((GridPart)p1.host);
		part.addTo(grid);
		if (!player.isCreative()) stack.shrink(1);
		return InteractionResult.SUCCESS;
	}

	@Override
	public GridPart createPart() {
		Cable c = new Cable();
		c.ports[0] = c.ports[1] = (short)(type << 12);
		return c;
	}

}
