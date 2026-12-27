package cd4017be.rs_ctr2.util;

import java.util.List;
import java.util.function.*;

import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;

/**Crafting Inventory with referenced slot access.
 * @author CD4017BE */
public class RefCraftingInventory implements CraftingContainer {

	private static final AbstractContainerMenu DUMMY = new AbstractContainerMenu(null, -1) {
		@Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) { return ItemStack.EMPTY; }
		@Override public boolean stillValid(net.minecraft.world.entity.player.Player p) { return false; }
	};

	private final ItemStack[] inv;
	private final IntUnaryOperator slot;
	private final Runnable update;
	private final int w, h, n;

	/**@param w grid width
	 * @param h grid height
	 * @param inv reference inventory
	 * @param slot mapper */
	public RefCraftingInventory(
		int w, int h, ItemStack[] inv, IntUnaryOperator slot, Runnable update
	) {
		this.inv = inv;
		this.slot = slot;
		this.update = update;
		this.w = w;
		this.h = h;
		this.n = w * h;
	}

	@Override public int getHeight() { return h; }
	@Override public int getWidth() { return w; }
	@Override public int getContainerSize() { return n; }
	@Override public boolean isEmpty() {
		for (int i = 0; i < n; i++) if (!getItem(i).isEmpty()) return false;
		return true;
	}
	@Override public ItemStack getItem(int s) {
		s = slot.applyAsInt(s);
		return s > 0 ? inv[s] : ItemStack.EMPTY;
	}
	@Override public void setItem(int s, ItemStack stack) {
		s = slot.applyAsInt(s);
		if (s <= 0) return;
		inv[s] = stack;
		if (update != null) update.run();
	}
	@Override public ItemStack removeItem(int s, int amount) {
		ItemStack stack = getItem(s);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack ret;
		if (amount >= stack.getCount()) { ret = stack; stack = ItemStack.EMPTY; }
		else ret = stack.split(amount);
		setItem(s, stack);
		return ret;
	}
	@Override public ItemStack removeItemNoUpdate(int s) {
		ItemStack stack = getItem(s);
		if (!stack.isEmpty()) setItem(s, ItemStack.EMPTY);
		return stack;
	}
	@Override public boolean canPlaceItem(int s, ItemStack stack) { return slot.applyAsInt(s) > 0; }
	@Override public void clearContent() { for (int i=0;i<n;i++) setItem(i, ItemStack.EMPTY); }
	@Override public void setChanged() { if (update != null) update.run(); }
	@Override public boolean stillValid(net.minecraft.world.entity.player.Player p) { return true; }
	@Override public void fillStackedContents(StackedContents helper) { for (int i=0;i<n;i++) helper.accountSimpleStack(getItem(i)); }
	@Override public List<ItemStack> getItems() {
		java.util.ArrayList<ItemStack> list = new java.util.ArrayList<>(n);
		for (int i=0;i<n;i++) list.add(getItem(i));
		return list;
	}
}
