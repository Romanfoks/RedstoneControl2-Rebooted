package cd4017be.rs_ctr2.part;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.resources.ResourceLocation;

import cd4017be.api.grid.IGridHost;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.util.Orientation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


/**
 * @author CD4017BE */
public abstract class ExtendablePart extends OrientedPart {

	public ExtendablePart(int ports) {
		super(ports);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos + (pos >> 6 & 3));
	}

	@Override
	public ItemStack asItemStack() {
		return new ItemStack(item(), (pos >> 6 & 3) + 1);
	}

	@Override
	public InteractionResult
	onInteract(Player player, InteractionHand hand, BlockHitResult hit, int pos) {
		ItemStack stack;
		if (hand == null || (stack = player.getItemInHand(hand)).getItem() != item())
			return super.onInteract(player, hand, hit, pos);
		Direction d = hit.getDirection(), r = orient.r;
		if (d != r && d != r.getOpposite()) return InteractionResult.PASS;
		if (player.level().isClientSide) return InteractionResult.CONSUME;
		pos = this.pos;
		if (d == r) {
			if ((pos & 3) + (pos >> 6 & 3) >= 3) return InteractionResult.FAIL;
			pos += 64;
		} else {
			if ((pos & 3) == 0) return InteractionResult.FAIL;
			pos += 63;
		}
		if (!player.isCreative()) stack.shrink(1);
		IGridHost host = this.host;
		host.removePart(this);
		set(pos, orient);
		host.addPart(this);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected ResourceLocation model() {
		ResourceLocation res = item().builtInRegistryHolder().key().location();
		return ResourceLocation.fromNamespaceAndPath(res.getNamespace(), "part/" + res.getPath() + (pos >> 6 & 3));
	}

	@OnlyIn(Dist.CLIENT)
	public static void registerModels(Item item) {
		// models are registered via ModelEvent.RegisterAdditional in Content
	}

}
