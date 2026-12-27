package cd4017be.rs_ctr2.item;

import java.util.List;
import java.util.function.Supplier;

import cd4017be.api.grid.Link;
import cd4017be.lib.text.TooltipUtil;
import cd4017be.lib.util.ItemFluidUtil;
import cd4017be.rs_ctr2.part.Wireless;
import cd4017be.rs_ctr2.part.WirelessMaster;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.Tag;


/**
 * @author CD4017BE */
public class WirelessItem extends OrientedPartItem<Wireless> {

	public final WirelessItem pair;
	public final int type;

	public WirelessItem(Properties p, Supplier<Wireless> factory, int type) {
		super(p, factory);
		this.type = type;
		this.pair = new WirelessItem(p, this);
	}

	private WirelessItem(Properties p, WirelessItem item) {
		super(p, null);
		this.type = item.type;
		this.pair = item;
	}



	// Rarity is now handled via DataComponents, not getRarity() override

	@Override
	public void appendHoverText(
		ItemStack stack, net.minecraft.world.item.Item.TooltipContext world, List<Component> tooltip, TooltipFlag flag
	) {
		if (hasLink(stack)) tooltip.add(
			TooltipUtil.cFormat("item.wireless.link", cd4017be.lib.util.ItemFluidUtil.createTag(stack).getInt("link"))
		);
		super.appendHoverText(stack, world, tooltip, flag);
	}

	@Override
	public Wireless createPart() {
		return factory != null ? factory.get() : new WirelessMaster(this);
	}

	@Override
	protected void onPlace(Wireless part, ItemStack stack, Player player) {
		super.onPlace(part, stack, player);
		if (hasLink(stack)) part.link = cd4017be.lib.util.ItemFluidUtil.createTag(stack).getInt("link");
		else {
			ItemStack stack1 = new ItemStack(pair);
			CompoundTag nbt = cd4017be.lib.util.ItemFluidUtil.createTag(stack1);
			nbt.putInt("link", part.link = Link.newId());
			cd4017be.lib.util.ItemFluidUtil.setTag(stack1, nbt);
			ItemFluidUtil.dropStack(stack1, player);
		}
		super.onPlace(part, stack, player);
	}

	public static boolean hasLink(ItemStack stack) {
		CompoundTag nbt = cd4017be.lib.util.ItemFluidUtil.createTag(stack);
		return nbt != null && nbt.contains("link", Tag.TAG_INT);
	}

}
