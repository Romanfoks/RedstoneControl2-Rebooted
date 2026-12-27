package cd4017be.rs_ctr2.part;

import net.minecraft.client.resources.model.ModelResourceLocation;

import static cd4017be.rs_ctr2.Content.*;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;

import java.util.Arrays;

import org.apache.commons.lang3.ArrayUtils;

import cd4017be.api.grid.IGridHost;
import cd4017be.api.grid.IGridItem;
import cd4017be.lib.container.IUnnamedContainerProvider;
import cd4017be.lib.network.Sync;
import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.container.ContainerMemory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.InteractionResult;
import net.minecraft.resources.ResourceLocation;

/**@author CD4017BE */
public class Memory extends MultiBlock<Memory> implements IUnnamedContainerProvider {

	@Sync
	public int[] data;

	public Memory(int pos) {
		super(pos);
	}

	@Override
	public Item item() {
		return memory;
	}

	@Override
	public Object getHandler(int port) {
		return data;
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public boolean isMaster(int port) {
		return false;
	}

	@Override
	protected void onBoundsChange() {
		int l = Long.bitCount(bounds) * (SERVER_CFG.memory_size.get() >> 5);
		if (data == null) data = new int[l];
		else if (l != data.length) {
			data = Arrays.copyOf(data, l);
			if (host != null) host.removePart(this);
		}
	}

	private boolean isMemory(IGridItem item) {
		return item == mem_read || item == mem_write;
	}

	@Override
	protected InteractionResult createPort(IGridItem item, short port, boolean client) {
		if (!isMemory(item)) return InteractionResult.PASS;
		if (client) return InteractionResult.CONSUME;
		IGridHost host = this.host;
		host.removePart(this);
		ports = ArrayUtils.add(ports, (short)(port | 0xf000));
		host.addPart(this);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult onInteract(Player player, boolean client) {
		if (client) return InteractionResult.CONSUME;
		player.openMenu(this);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected Memory splitOff(long splitBounds, long thisBounds) {
		return new Memory(-1);
	}

	@Override
	protected short[] merge(Memory other) {
		if (other.data.length > this.data.length)
			data = other.data;
		return ArrayUtils.addAll(ports, other.ports);
	}

	public final static ResourceLocation MODEL = Main.rl("part/memory");

	@Override
	protected ResourceLocation model() {
		return MODEL;
	}

	@Override
	public ContainerMemory createMenu(int id, Inventory inv, Player player) {
		return new ContainerMemory(id, inv, this);
	}

	@Override
	public Object[] stateInfo() {
		return new Object[]{"state.rs_ctr2.memory", data.length << 5};
	}

}
