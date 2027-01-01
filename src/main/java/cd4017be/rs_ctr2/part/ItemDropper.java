package cd4017be.rs_ctr2.part;

import static cd4017be.rs_ctr2.Content.item_dropper;

import java.util.function.*;

import org.apache.commons.lang3.tuple.ImmutablePair;

import com.google.common.base.Predicates;

import cd4017be.api.grid.port.IBlockSupplier;
import cd4017be.api.grid.port.IInventoryAccess;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;


/**
 * @author CD4017BE */
public class ItemDropper extends OrientedPart
implements IInventoryAccess, IBlockSupplier, IProbeInfo {

	protected IBlockSupplier block = this;
	private BlockPos lastPos;
	float y;

	public ItemDropper() {
		super(2);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, Direction.NORTH, IBlockSupplier.TYPE_ID);
		setPort(1, pos, Direction.SOUTH, IInventoryAccess.TYPE_ID);
		int d = orient.b.getStepY();
		y = (d != 0 ? d + 2 << 1 : ports[0] >> 4 & 15) * .125F;
	}

	@Override
	public Item item() {
		return item_dropper;
	}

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
	public void getContent(ObjIntConsumer<ItemStack> inspector, int rec) {
		ImmutablePair<BlockPos, ServerLevel> pos = block.getBlock();
		if (pos == null) return;
		for (ItemEntity ei : pos.right.getEntities(
			EntityType.ITEM, new AABB(pos.left), Predicates.alwaysTrue()
		)) inspector.accept(ei.getItem(), 0);
	}

	@Override
	public int transfer(
		int amount, Predicate<ItemStack> filter, ToIntFunction<ItemStack> target, int rec
	) {
		ImmutablePair<BlockPos, ServerLevel> pos = block.getBlock();
		if (pos == null) return 0;
		int am0 = amount;
		for (ItemEntity ei : pos.right.getEntities(
			EntityType.ITEM, new AABB(pos.left), e -> filter.test(e.getItem())
		)) {
			ItemStack stack = ei.getItem();
			int n = target.applyAsInt(
				stack.getCount() <= amount ? stack
				: stack.copyWithCount(amount)
			);
			stack.shrink(n);
			if (stack.isEmpty()) ei.discard();
			else ei.setItem(stack);
			if ((amount -= n) <= 0) break;
		}
		return am0 - amount;
	}

	@Override
	public int insert(ItemStack stack, int rec) {
		ImmutablePair<BlockPos, ServerLevel> pos = block.getBlock();
		if (pos == null) return 0;
		BlockPos p = pos.left;
		ItemEntity ei = new ItemEntity(
			pos.right, p.getX() + 0.5, p.getY() + (double)y, p.getZ() + 0.5, stack.copy()
		);
		ei.setDefaultPickUpDelay();
		ei.setDeltaMovement(Vec3.ZERO);
		pos.right.addFreshEntity(ei);
		return stack.getCount();
	}

	@Override
	public ImmutablePair<BlockPos, ServerLevel> getBlock(int rec) {
		return lastPos != null && host != null ? ImmutablePair.of(lastPos, (ServerLevel)host.world())
		: onEdge() && host != null ? new ImmutablePair<>(
			host.pos().relative(orient.b, -1),
			(ServerLevel)host.world()
		) : null;
	}

	@Override
	public Object[] stateInfo() {
		int[] n = {0};
		getContent((stack, cap) -> n[0] += stack.getCount());
		return new Object[] {
			"state.rs_ctr2.dropper",
			IBlockSupplier.toString(block), n[0]
		};
	}

}
