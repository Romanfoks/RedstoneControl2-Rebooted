package cd4017be.rs_ctr2.item;

import cd4017be.api.grid.GridPart;
import cd4017be.api.grid.IGridHost;
import cd4017be.api.grid.IGridItem;
import cd4017be.lib.item.DocumentedItem;
import cd4017be.lib.tileentity.Grid;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;

/**Tool for rotating the targeted microblock / grid part by 90 degrees.
 * @author CD4017BE */
public class ScrewdriverItem extends DocumentedItem implements IGridItem {

	public ScrewdriverItem(Properties p) {
		super(p);
	}

	@Override
	public GridPart createPart() {
		return null;
	}

	@Override
	public boolean doesSneakBypassUse(
		ItemStack stack, LevelReader world, BlockPos pos, Player player
	) {
		return world.getBlockEntity(pos) instanceof IGridHost;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		BlockEntity te = context.getLevel().getBlockEntity(context.getClickedPos());
		return te instanceof IGridHost ? InteractionResult.PASS : super.useOn(context);
	}

	@Override
	public InteractionResult onInteract(
		IGridHost grid, ItemStack stack, Player player,
		InteractionHand hand, BlockHitResult hit
	) {
		if (hand == null) return InteractionResult.PASS;
		int pos = IGridHost.target(hit, false);
		if (pos < 0) return InteractionResult.PASS;
		GridPart part = grid.getPart(pos, GridPart.L_OUTER);
		if (part == null) part = grid.getPart(pos, GridPart.L_INNER);
		if (part == null || !part.canRotate()) return InteractionResult.PASS;
		if (player.level().isClientSide) return InteractionResult.CONSUME;

		int steps = player.isShiftKeyDown() ? 3 : 1;
		boolean bend = cd4017be.lib.tick.ServerBendState.isBend(player.getUUID());
		boolean done;
		if (bend) {
			// sprinting + screwdriver: bend the part in place (horizontal rotate around own center),
			// voxel(s) stay where they are, only port directions change
			done = grid instanceof Grid g ? g.rotatePartInPlace(part, steps) : false;
		} else {
			net.minecraft.core.Direction axis = hit.getDirection();
			done = grid instanceof Grid g
				? g.rotatePart(part, steps, axis)
				: genericRotate(grid, part, steps, axis);
		}
		if (!done) return InteractionResult.FAIL;
		player.level().playSound(null, hit.getBlockPos(), SoundEvents.LEVER_CLICK,
			SoundSource.BLOCKS, 0.4F, 1.2F);
		return InteractionResult.SUCCESS;
	}

	private static boolean genericRotate(IGridHost grid, GridPart part, int steps,
		net.minecraft.core.Direction axis) {
		grid.removePart(part);
		part.rotateInPlace(steps, axis);
		if (!grid.addPart(part)) return false;
		grid.onPartChange();
		grid.updateDisplay();
		return true;
	}

}
