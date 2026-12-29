package cd4017be.rs_ctr2.integration;

import cd4017be.api.grid.IGridItem;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * While the player holds an RC2 grid item (screwdriver, cable, part), Sable's
 * sub-level punch strength is zeroed so left-clicking a microblock breaks it
 * rather than shoving the sub-level away. Reflection + ModList guard keeps
 * Sable an optional runtime-only dependency.
 */
@EventBusSubscriber(modid = "rs_ctr2")
public final class SableGridCompat {

	private static final ResourceLocation MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("rs_ctr2", "no_sublevel_punch");
	private static final AttributeModifier NO_PUNCH = new AttributeModifier(MODIFIER_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	private static Holder<Attribute> punchStrength;
	private static boolean resolved;

	private SableGridCompat() {}

	@SuppressWarnings("unchecked")
	private static synchronized Holder<Attribute> punchStrength() {
		if (resolved) return punchStrength;
		resolved = true;
		if (!ModList.get().isLoaded("sable")) return null;
		try {
			Object field = Class.forName("dev.ryanhcode.sable.index.SableAttributes")
				.getField("PUNCH_STRENGTH").get(null);
			if (field instanceof Holder<?> holder) punchStrength = (Holder<Attribute>)holder;
			else if (field instanceof Attribute attr) punchStrength = Holder.direct(attr);
		} catch (Throwable ignored) {
			punchStrength = null;
		}
		return punchStrength;
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post ev) {
		Player player = ev.getEntity();
		if (player.level().isClientSide) return;
		Holder<Attribute> attr = punchStrength();
		if (attr == null) return;
		AttributeInstance instance = player.getAttribute(attr);
		if (instance == null) return;
		boolean gridItem = player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof IGridItem;
		boolean applied = instance.getModifier(MODIFIER_ID) != null;
		if (gridItem && !applied) instance.addTransientModifier(NO_PUNCH);
		else if (!gridItem && applied) instance.removeModifier(MODIFIER_ID);
	}
}
