package cd4017be.rs_ctr2.tileentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import static cd4017be.lib.network.Sync.GUI;
import static cd4017be.lib.network.Sync.SAVE;
import static cd4017be.lib.part.OrientedPart.port;
import static cd4017be.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.lib.util.ItemFluidUtil.canSlotStack;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;
import static net.minecraft.core.Direction.SOUTH;

import java.util.function.*;

import cd4017be.api.grid.ExtGridPorts;
import cd4017be.api.grid.port.IEnergyAccess;
import cd4017be.api.grid.port.IInventoryAccess;
import cd4017be.api.grid.port.ISignalReceiver;
import cd4017be.lib.block.BlockTE.ITEBreak;
import cd4017be.lib.capability.BasicInventory;
import cd4017be.lib.container.IUnnamedContainerProvider;
import cd4017be.lib.network.IPlayerPacketReceiver;
import cd4017be.lib.network.Sync;
import cd4017be.lib.tick.IGate;
import cd4017be.lib.util.ItemFluidUtil;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.container.ContainerAutoCraft;
import cd4017be.rs_ctr2.util.RefCraftingInventory;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.neoforged.neoforge.capabilities.BaseCapability;
import net.minecraft.nbt.Tag;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.items.IItemHandler;

/**@author CD4017BE */
public class AutoCrafter extends Machine
implements ITEBreak, IUnnamedContainerProvider, IGate, IProbeInfo,
ISignalReceiver, IInventoryAccess, IPlayerPacketReceiver {

	private static final byte R_SUCCESS = 0, R_MISSING_INGRED = 1,
	R_INVALID_RECIPE = 2, R_OUT_FULL = 4, R_NO_ENERGY = 8;

	public final BasicInventory inv = new BasicInventory(16);
	public final RefCraftingInventory craftInv;
	ISignalReceiver out = ISignalReceiver.NOP;
	IEnergyAccess energy = IEnergyAccess.NOP;
	RecipeHolder<CraftingRecipe> last;
	@Sync(to=SAVE|GUI)
	public long pattern;
	@Sync(to=SAVE|GUI)
	public int p2, p1;
	@Sync public int clk, res, e;
	@Sync public byte slotI, slot, active;

	public AutoCrafter(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.craftInv = new RefCraftingInventory(3, 3, inv.items, this::index, null);
		p1 = 0x321;
		p2 = 0x00987654;
		e = -SERVER_CFG.craft.get();
		updatePattern();
	}

	public int index(int slot) {
		return (int)(pattern >>> (slot << 2)) & 15;
	}

	private int craft() {
		{//check input slots
			int[] n = new int[16];
			for (int i = 0; i < 9; i++) n[index(i)]++;
			for (int i = 1; i < 16; i++) {
				int ni = n[i], m;
				if (ni > 0 && (m = inv.items[i].getCount()) > 0 && m < ni)
					return R_MISSING_INGRED;
			}
		}
		//check recipe
		if (last == null || !last.value().matches(craftInv.asCraftInput(), level)) {
			RecipeManager rm = level.getRecipeManager();
			last = rm.getRecipeFor(RecipeType.CRAFTING, craftInv.asCraftInput(), level).orElse(null);
			if (last == null) return R_INVALID_RECIPE;
		}
		//check result
		ItemStack out = last.value().assemble(craftInv.asCraftInput(), level.registryAccess());
		if (!inv.insertItem(index(10), out, true).isEmpty()) return R_OUT_FULL;
		//check remainders
		boolean hasRem = false;
		NonNullList<ItemStack> rem = last.value().getRemainingItems(craftInv.asCraftInput());
		int x = index(9);
		ItemStack stackR = x != 0 ? inv.items[x] : ItemStack.EMPTY;
		for (int i = 0; i < rem.size(); i++) {
			ItemStack stack = rem.get(i);
			int n = stack.getCount();
			if (n <= 0) continue;
			hasRem = true;
			if (craftInv.getItem(i).getCount() <= 1) continue;
			if (x == 0 || !canSlotStack(stackR, stack)) return R_OUT_FULL;
			if (stackR.isEmpty())
				stackR = stack.copy();
			else if ((n += stackR.getCount()) <= stackR.getMaxStackSize())
				stackR.setCount(n);
			else return R_OUT_FULL;
		}
		//craft
		for (int i = 0; i < 9; i++) craftInv.removeItem(i, 1);
		inv.insertItem(index(10), out, false);
		if (hasRem)
			for (int i = 0; i < rem.size(); i++) {
				ItemStack stack = rem.get(i);
				int n = stack.getCount();
				if (n <= 0) continue;
				if (craftInv.getItem(i).isEmpty()) {
					if (x == 0 || !canSlotStack(stackR, stack)
					|| (n += stackR.getCount()) > stack.getMaxStackSize()) {
						craftInv.setItem(i, stack);
						continue;
					}
					stackR.setCount(n);
				}
				inv.insertItem(x, stack, false);
			}
		e = -SERVER_CFG.craft.get();
		return R_SUCCESS;
	}

	@Override
	public Object getHandler(int port) {
		switch(port) {
		case 0: return (ISignalReceiver)this::updateClock;
		case 1: return (ISignalReceiver)(v, r)-> p2 = v;
		case 2: return (ISignalReceiver)(v, r)-> p1 = v;
		case 3: case 4: return this;
		default: return null;
		}
	}

	@Override
	public void setHandler(int port, Object handler) {
		switch(port) {
		case 5: (out = ISignalReceiver.of(handler)).updateInput(res); break;
		case 6: energy = IEnergyAccess.of(handler); break;
		}
	}

	public void updateClock(int value, int rec) {
		if ((~clk & (clk = value)) == 0) return;
		if (e < 0 && (e -= energy.transferEnergy(e, false)) < 0) {
			if (res != R_NO_ENERGY && --rec >= 0)
				out.updateInput(res = R_NO_ENERGY, rec);
			return;
		}
		if (active == 0) GATE_UPDATER.add(this);
		active |= 2;
	}

	@Override
	public void updateInput(int value, int rec) {
		if (slotI == (slotI = (byte)(value & 15))) return;
		if (active == 0) GATE_UPDATER.add(this);
		active |= 1;
	}

	@Override
	public boolean evaluate() {
		if (unloaded) return false;
		if ((active & 1) != 0) slot = slotI;
		if ((active & 2) == 0) {
			active = 0;
			return false;
		}
		active = 0;
		updatePattern();
		return res != (res = craft());
	}

	private void updatePattern() {
		pattern = p1 & 0xfff | (long)p2 << 12;
	}

	@Override
	public void latchOut() {
		out.updateInput(res);
	}

	@Override
	public void getContent(ObjIntConsumer<ItemStack> inspector, int rec) {
		inspector.accept(inv.items[slot & 15], 64);
	}

	@Override
	public int transfer(
		int amount, Predicate<ItemStack> filter, ToIntFunction<ItemStack> target, int rec
	) {
		ItemStack stack = inv.extractItem(slot & 15, amount, true);
		if (stack.isEmpty() || !filter.test(stack)) return 0;
		amount = target.applyAsInt(stack);
		if (amount > 0) inv.extractItem(slot & 15, amount, false);
		return amount;
	}

	@Override
	public int insert(ItemStack stack, int rec) {
		return stack.getCount() - inv.insertItem(slot & 15, stack, false).getCount();
	}

	@Override
	public void storeState(CompoundTag nbt, int mode) {
		super.storeState(nbt, mode);
		if ((mode & SAVE) != 0)
			nbt.put("inv", inv.write());
	}

	@Override
	public void loadState(CompoundTag nbt, int mode) {
		super.loadState(nbt, mode);
		if ((mode & SAVE) != 0)
			inv.read(nbt.getList("inv", Tag.TAG_COMPOUND));
	}

	@Override
	protected void init(ExtGridPorts ports, Orientation o) {
		ports.createPort(port(o, 0x32, SOUTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x30, SOUTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x31, SOUTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x33, SOUTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x37, SOUTH, IInventoryAccess.TYPE_ID), false, true);
		ports.createPort(port(o, 0x34, SOUTH, ISignalReceiver.TYPE_ID), true, true);
		ports.createPort(port(o, 0x36, SOUTH, IEnergyAccess.TYPE_ID), true, true);
	}

	@Override
	public void onLoad() {
		if (!level.isClientSide && active != 0)
			GATE_UPDATER.add(this);
		super.onLoad();
	}

	@Override
	protected void onUnload() {
		super.onUnload();
	}

	@Override
	public void onBreak(BlockState newState, boolean moving) {
		for (ItemStack stack : inv.items)
			ItemFluidUtil.dropStack(stack, level, worldPosition);
	}

	@Override
	public ContainerAutoCraft createMenu(int id, Inventory inv, Player player) {
		return new ContainerAutoCraft(id, inv, this);
	}

	@Override
	public void handlePlayerPacket(FriendlyByteBuf pkt, ServerPlayer sender)
	throws Exception {
		switch(pkt.readByte()) {
		case 0: p2 = pkt.readInt(); break;
		case 1: p1 = pkt.readInt(); break;
		default: return;
		}
		updatePattern();
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.autocraft", clk, p2, p1, slotI, res,
			-energy.transferEnergy(-Integer.MAX_VALUE, true)
		};
	}

}
