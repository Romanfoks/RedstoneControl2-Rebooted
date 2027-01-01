package cd4017be.rs_ctr2.part;

import static cd4017be.lib.tick.GateUpdater.TICK;

import java.util.Objects;

import org.apache.commons.lang3.tuple.ImmutablePair;

import cd4017be.api.grid.GridPart;
import cd4017be.api.grid.IGridHost;
import cd4017be.api.grid.port.IBlockSupplier;
import cd4017be.lib.part.OrientedPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.EntityCapability;

/**@author CD4017BE */
public abstract class CapabilityIO<T> extends OrientedPart implements IBlockSupplier {

	protected IBlockSupplier block = this;
	private BlockPos lastPos;
	T cap;
	protected int t, exp;

	public CapabilityIO(int ports) {
		super(ports);
	}

	protected abstract BlockCapability<T, Direction> capability();

	protected EntityCapability<T, Direction> entityCapability() { return null; }

	@Override
	public Object getHandler(int port) {
		return port != 0 ? this : null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		if (port == 0) {
			block = IBlockSupplier.of(handler, this);
			lastPos = null;
		}
	}

	@Override
	public boolean isMaster(int port) {
		return port == 0;
	}

	@Override
	public GridPart setHost(IGridHost host) {
		cap = null;
		lastPos = null;
		return super.setHost(host);
	}

	protected T get(T fallback) {
		ImmutablePair<BlockPos, ServerLevel> current = block.getBlock();
		BlockPos currentPos = current != null ? current.left : null;
		if (t != TICK && !(
			Objects.equals(lastPos, currentPos)
			&& TICK < exp && cap != null
		)) {
			lastPos = currentPos;
			cap = getCap(current);
		}
		return cap != null ? cap : fallback;
	}

	protected T getCap(ImmutablePair<BlockPos, ServerLevel> block) {
		t = TICK; //To not request block multiple times per tick
		if (block == null) return null;
		BlockEntity te = block.right.getBlockEntity(block.left);
		if (te != null) {
			exp = Integer.MAX_VALUE;
			return block.right.getCapability(capability(), block.left, orient.b);
		}
		EntityCapability<T, Direction> ec = entityCapability();
		if (ec != null) for (Entity e : block.right.getEntities(null, new AABB(block.left))) {
			T val = e.getCapability(ec, orient.b);
			if (val != null) {
				exp = t + 10; //refresh regularly as entities may move around.
				return val;
			}
		}
		exp = 0;
		return alternative(block);
	}

	protected T alternative(ImmutablePair<BlockPos, ServerLevel> block) {
		return null;
	}

	@Override
	public ImmutablePair<BlockPos, ServerLevel> getBlock(int rec) {
		return lastPos != null && host != null ? ImmutablePair.of(lastPos, (ServerLevel)host.world())
		: onEdge() && host != null ? new ImmutablePair<>(
			host.pos().relative(orient.b, -1),
			(ServerLevel)host.world()
		) : null;
	}

}
