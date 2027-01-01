package cd4017be.rs_ctr2.part;

import static cd4017be.lib.util.ItemFluidUtil.placeFluid;
import static cd4017be.rs_ctr2.Content.fluid_io;
import static net.neoforged.neoforge.fluids.FluidType.BUCKET_VOLUME;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;
import java.util.function.*;

import org.apache.commons.lang3.tuple.ImmutablePair;

import cd4017be.api.grid.port.IBlockSupplier;
import cd4017be.api.grid.port.IFluidAccess;
import cd4017be.lib.network.Sync;
import cd4017be.lib.util.ItemFluidUtil;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.item.Item;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**@author CD4017BE */
public class FluidIO extends CapabilityIO<IFluidHandler>
implements IFluidAccess, IProbeInfo {

	@Sync public FluidStack remainder = FluidStack.EMPTY;

	public FluidIO() {
		super(2);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, Direction.NORTH, IBlockSupplier.TYPE_ID);
		setPort(1, pos, Direction.SOUTH, IFluidAccess.TYPE_ID);
	}

	@Override
	protected BlockCapability<IFluidHandler, Direction> capability() {
		return Capabilities.FluidHandler.BLOCK;
	}

	@Override
	protected EntityCapability<IFluidHandler, Direction> entityCapability() {
		return Capabilities.FluidHandler.ENTITY;
	}

	@Override
	public Item item() {
		return fluid_io;
	}

	@Override
	public void getContent(ObjIntConsumer<FluidStack> inspector, int rec) {
		IFluidHandler inv = get(null);
		if (inv != null) {
			for (int l = inv.getTanks(), i = 0; i < l; i++)
				inspector.accept(inv.getFluidInTank(i), inv.getTankCapacity(i));
			return;
		}
		ImmutablePair<BlockPos, ServerLevel> b = block.getBlock();
		if (b == null) return;
		FluidState state = b.right.getFluidState(b.left);
		inspector.accept(
			!state.isSource() ? FluidStack.EMPTY
				: new FluidStack(state.getType(), BUCKET_VOLUME),
			BUCKET_VOLUME
		);
	}

	@Override
	public int transfer(
		int amount, Predicate<FluidStack> filter, ToIntFunction<FluidStack> target, int rec
	) {
		//drain remainder
		FluidStack stack = remainder;
		if (!stack.isEmpty()) {
			if (!filter.test(stack)) return 0;
			int i = target.applyAsInt(
				amount >= stack.getAmount() ? stack
					: stack.copyWithAmount(amount)
			);
			stack.shrink(i);
			return i;
		}
		IFluidHandler inv = get(null);
		//drain block
		if (inv == null) {
			ImmutablePair<BlockPos, ServerLevel> b = block.getBlock();
			if (amount < BUCKET_VOLUME || b == null) return 0;
			stack = ItemFluidUtil.drainFluid(b.right, b.left, filter);
			if (stack.isEmpty()) return 0;
			int i = target.applyAsInt(stack);
			if (i < stack.getAmount())
				(remainder = stack).shrink(i);
			return i;
		}
		//drain inventory
		findFluid: {
			stack = inv.drain(amount, SIMULATE);
			if (stack.isEmpty()) return 0;
			if (filter.test(stack)) break findFluid;
			for (int l = inv.getTanks(), i = 0; i < l; i++) {
				stack = inv.getFluidInTank(i);
				if (stack.isEmpty() || !filter.test(stack)) continue;
				stack = inv.drain(stack.copyWithAmount(amount), SIMULATE);
				if (!stack.isEmpty()) break findFluid;
			}
			return 0;
		}
		stack.setAmount(amount = target.applyAsInt(stack));
		if (amount <= 0) return 0;
		inv.drain(stack, EXECUTE);
		return amount;
	}

	@Override
	public int insert(FluidStack stack, int rec) {
		IFluidHandler inv = get(null);
		if (inv != null) return inv.fill(stack, EXECUTE);
		int m = remainder.isFluidEqual(stack) ? remainder.getAmount() : 0;
		(stack = stack.copy()).grow(m);
		if (stack.getAmount() < BUCKET_VOLUME) return 0;
		ImmutablePair<BlockPos, ServerLevel> b = block.getBlock();
		if (b == null) return 0;
		if (!placeFluid(b.right, b.left, stack)) return 0;
		if (m > 0) remainder = FluidStack.EMPTY;
		return BUCKET_VOLUME - m;
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.fluid_io",
			IBlockSupplier.toString(block),
			get(null) != null
		};
	}

}
