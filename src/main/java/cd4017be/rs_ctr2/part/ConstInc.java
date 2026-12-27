package cd4017be.rs_ctr2.part;

import static cd4017be.lib.network.Sync.GUI;
import static cd4017be.lib.network.Sync.SAVE;
import static cd4017be.rs_ctr2.Content.const_inc;

import cd4017be.lib.container.IUnnamedContainerProvider;
import cd4017be.lib.network.IPlayerPacketReceiver;
import cd4017be.lib.network.Sync;
import cd4017be.rs_ctr2.container.ContainerConstant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;

/**
 * @author CD4017BE */
public class ConstInc  extends DirectGate
implements IUnnamedContainerProvider, IPlayerPacketReceiver {

	@Sync(to = SAVE|GUI)
	public int value = 1;

	@Override
	public Item item() {
		return const_inc;
	}

	protected int result() {
		return in + value;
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
	public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new ContainerConstant(id, inv, this);
	}

	@Override
	public void handlePlayerPacket(FriendlyByteBuf pkt, ServerPlayer sender)
	throws Exception {
		int v = pkt.readInt();
		if (v != value) {
			value = v;
			out.updateInput(result());
		}
	}

	@Override
	public Object[] stateInfo() {
		return new Object[]{
			"state.rs_ctr2.const_inc",
			value, in, result()
		};
	}

}
