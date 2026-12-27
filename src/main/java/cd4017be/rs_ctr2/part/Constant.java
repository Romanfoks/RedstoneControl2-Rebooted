package cd4017be.rs_ctr2.part;

import static cd4017be.lib.network.Sync.GUI;
import static cd4017be.lib.network.Sync.SAVE;
import static cd4017be.rs_ctr2.Content.constant;

import cd4017be.api.grid.port.ISignalReceiver;
import cd4017be.lib.container.IUnnamedContainerProvider;
import cd4017be.lib.network.IPlayerPacketReceiver;
import cd4017be.lib.network.Sync;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.container.ContainerConstant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;

/**@author CD4017BE */
public class Constant extends OrientedPart
implements IUnnamedContainerProvider, IPlayerPacketReceiver, IProbeInfo {

	ISignalReceiver out = ISignalReceiver.NOP;
	@Sync(to = SAVE|GUI)
	public int value;

	public Constant() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, Direction.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		if (handler instanceof ISignalReceiver)
			(out = (ISignalReceiver)handler).updateInput(value);
		else out = ISignalReceiver.NOP;
	}

	@Override
	public boolean isMaster(int channel) {
		return true;
	}

	@Override
	public Item item() {
		return constant;
	}

	@Override
	public InteractionResult
	onInteract(Player player, InteractionHand hand, BlockHitResult hit, int pos) {
		if (hand == null || player.isCrouching())
			return super.onInteract(player, hand, hit, pos);
		if (player.level().isClientSide) return InteractionResult.CONSUME;
		player.openMenu(this);
		return InteractionResult.SUCCESS;
	}

	@Override
	public ContainerConstant createMenu(int id, Inventory inv, Player player) {
		return new ContainerConstant(id, inv, this);
	}

	@Override
	public void handlePlayerPacket(FriendlyByteBuf pkt, ServerPlayer sender)
	throws Exception {
		int v = pkt.readInt();
		if (v != value)
			out.updateInput(value = v);
	}

	@Override
	public Object[] stateInfo() {
		return new Object[]{"state.rs_ctr2.in", value};
	}

}
