package cd4017be.rs_ctr2.tileentity;

import static cd4017be.lib.part.OrientedPart.port;
import static cd4017be.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;

import java.util.ArrayList;
import org.apache.commons.lang3.tuple.ImmutablePair;
import cd4017be.api.grid.ExtGridPorts;
import cd4017be.api.grid.port.*;
import cd4017be.lib.network.Sync;
import cd4017be.lib.tick.IGate;
import cd4017be.lib.util.ItemFluidUtil;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**@author CD4017BE */
public class BlockBreaker extends Machine
implements ISignalReceiver, IGate, IBlockSupplier, IProbeInfo {

	private static final int R_SUCCESS = 0, R_UNLOADED = 1,
	R_UNBREAKABLE = 2, R_INV_FULL = 4, R_NO_ENERGY = 8;

	ArrayList<ItemStack> drops = new ArrayList<>();
	IBlockSupplier target = this;
	IEnergyAccess energy = IEnergyAccess.NOP;
	ISignalReceiver out = ISignalReceiver.NOP;
	IInventoryAccess inv = IInventoryAccess.NOP;
	@Sync public int clk, res;
	@Sync public boolean active;

	public BlockBreaker(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public Object getHandler(int port) {
		return port == 0 ? this : null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		switch(port) {
		case 1: out = ISignalReceiver.of(handler); break;
		case 2: energy = IEnergyAccess.of(handler); break;
		case 3: inv = IInventoryAccess.of(handler); break;
		case 4: target = IBlockSupplier.of(handler, this); break;
		}
	}

	@Override
	protected void init(ExtGridPorts ports, Orientation o) {
		ports.createPort(port(o, 0x05, NORTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x06, NORTH, ISignalReceiver.TYPE_ID), true, true);
		ports.createPort(port(o, 0x09, NORTH, IEnergyAccess.TYPE_ID), true, true);
		ports.createPort(port(o, 0x0a, NORTH, IInventoryAccess.TYPE_ID), true, true);
		ports.createPort(port(o, 0x39, SOUTH, IBlockSupplier.TYPE_ID), true, true);
	}

	@Override
	public void updateInput(int value, int rec) {
		if ((~clk & (clk = value)) != 0 && !active) {
			active = true;
			GATE_UPDATER.add(this);
		}
	}

	@Override
	public boolean evaluate() {
		active = false;
		return !unloaded;
	}

	@Override
	public void latchOut() {
		ProfilerFiller profiler = level.getProfiler();
		profiler.push("rs_ctr2:BlockBreaker");
		int res = process(profiler);
		profiler.pop();
		if (res != this.res) out.updateInput(this.res = res);
	}

	private int process(ProfilerFiller profiler) {
		if (!drops.isEmpty()) return eject();
		ImmutablePair<BlockPos, ServerLevel> b = target.getBlock();
		if (b == null) return R_UNLOADED;
		BlockPos pos = b.left;
		ServerLevel world = b.right;
		BlockState state = world.getBlockState(pos);
		float h = state.getDestroySpeed(world, pos);
		if (h < 0) return R_UNBREAKABLE;
		int e = -(int)(h * SERVER_CFG.hardness_break.get()) - SERVER_CFG.block_break.get();
		if (!state.requiresCorrectToolForDrops()) e >>= 1;
		if (energy.transferEnergy(e, true) != e) return R_NO_ENERGY;
		BlockEntity te = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
		if (!world.destroyBlock(pos, false)) return R_UNBREAKABLE;
		energy.transferEnergy(e, false);
		//Minecraft's loot table code looks potentially performance heavy, let's see how bad it really is ...
		profiler.push("collect_loot");
		world.random.setSeed(e);
		for (ItemStack stack : Block.getDrops(state, world, pos, te))
			addDrop(stack);
		if (te != null)
			for (ItemEntity ie : world.getEntitiesOfClass(ItemEntity.class, new AABB(pos))) {
				addDrop(ie.getItem());
				ie.discard();
			}
		profiler.pop();
		return drops.isEmpty() ? R_SUCCESS : R_INV_FULL;
	}

	private int eject() {
		for (int i = drops.size() - 1; i >= 0; i--) {
			ItemStack stack = drops.get(i);
			stack.shrink(inv.applyAsInt(stack));
			if (stack.isEmpty()) drops.remove(i);
			else drops.set(i, stack);
		}
		return drops.isEmpty() ? R_SUCCESS : R_INV_FULL;
	}

	private void addDrop(ItemStack stack) {
		stack.shrink(inv.applyAsInt(stack));
		if (!stack.isEmpty()) drops.add(stack);
	}

	@Override
	public ImmutablePair<BlockPos, ServerLevel> getBlock(int rec) {
		return ports.isLinked(4) ? null //prevent breaking connected cables
			: new ImmutablePair<>(worldPosition.relative(orientation().b), (ServerLevel)level);
	}

	@Override
	public void onLoad() {
		if (active && !level.isClientSide)
			GATE_UPDATER.add(this);
		super.onLoad();
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		for (ItemStack stack : drops)
			ItemFluidUtil.dropStack(stack, level, worldPosition);
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.block_breaker", clk, res,
			-energy.transferEnergy(-Integer.MAX_VALUE, true),
			inv != IInventoryAccess.NOP,
			IBlockSupplier.toString(target)
		};
	}

}
