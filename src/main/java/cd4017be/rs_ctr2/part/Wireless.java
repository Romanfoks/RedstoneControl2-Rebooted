package cd4017be.rs_ctr2.part;

import cd4017be.api.grid.*;
import cd4017be.lib.network.Sync;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.util.ItemFluidUtil;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.item.WirelessItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;


/**
 * @author CD4017BE */
public abstract class Wireless extends OrientedPart implements IProbeInfo {

	private final WirelessItem item;
	@Sync public int link;

	public Wireless(WirelessItem item) {
		super(1);
		this.item = item;
	}

	@Override
	public Item item() {
		return item;
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, Direction.NORTH, item.type);
	}

	@Override
	public Object getHandler(int port) {
		return this;
	}

	@Override
	public boolean isMaster(int port) {
		return false;
	}

	@Override
	public GridPart setHost(IGridHost host) {
		if (host != null) Link.load(this, 1, link);
		else Link.unload(this, 1, link);
		return super.setHost(host);
	}

	@Override
	public ItemStack asItemStack() {
		ItemStack stack = super.asItemStack();
		CompoundTag nbt = cd4017be.lib.util.ItemFluidUtil.createTag(stack);
		nbt.putInt("link", link);
		cd4017be.lib.util.ItemFluidUtil.setTag(stack, nbt);
		return stack;
	}

	@Override
	public InteractionResult
	onInteract(Player player, InteractionHand hand, BlockHitResult hit, int pos) {
		ItemStack stack = player.getMainHandItem();
		if (hand != null) return InteractionResult.PASS;
		if (!player.level().isClientSide && stack.getItem() instanceof IGridItem) {
			IGridHost host = this.host;
			host.removePart(this);
			host.removeIfEmpty();
			if (stack.getItem() == item.pair && WirelessItem.hasLink(stack)) {
				stack.shrink(1);
				ItemFluidUtil.dropStack(super.asItemStack(), player);
			} else ItemFluidUtil.dropStack(asItemStack(), player);
		}
		return InteractionResult.CONSUME;
	}

}
