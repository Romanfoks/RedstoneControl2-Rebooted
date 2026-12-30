package cd4017be.rs_ctr2.network;

import cd4017be.api.grid.IGridHost;
import cd4017be.rs_ctr2.Main;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = Main.ID, bus = EventBusSubscriber.Bus.MOD)
public final class NetworkHandler {

	private NetworkHandler() {}

	@SubscribeEvent
	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1");
		registrar.playToServer(ServerboundBreakGridPartPacket.TYPE, ServerboundBreakGridPartPacket.CODEC,
			(payload, context) -> {
				var player = context.player();
				var level = player.level();
				if (level.getBlockEntity(payload.pos()) instanceof IGridHost grid) {
					grid.onInteract(player, null, new BlockHitResult(
						payload.location(), payload.direction(), payload.pos(), false));
				}
			});
	}
}
