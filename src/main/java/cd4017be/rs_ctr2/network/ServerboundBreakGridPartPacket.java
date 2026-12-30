package cd4017be.rs_ctr2.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Client-to-server packet for removing an individual RC2 microblock on a Sable
 * sub-level. The server's usual {@code Grid.onClicked} re-raycasts from the
 * player's eye position, which is in sub-level local coordinates and misses
 * grid hosts stored in the parent Level; sending the exact client hit avoids
 * that and bypasses Sable's sub-level punch interception.
 */
public record ServerboundBreakGridPartPacket(
	BlockPos pos, Vec3 location, Direction direction
) implements CustomPacketPayload {

	public static final Type<ServerboundBreakGridPartPacket> TYPE =
		new Type<>(ResourceLocation.fromNamespaceAndPath("rs_ctr2", "break_grid_part"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundBreakGridPartPacket> CODEC =
		StreamCodec.of(ServerboundBreakGridPartPacket::write, ServerboundBreakGridPartPacket::read);

	private static void write(RegistryFriendlyByteBuf buf, ServerboundBreakGridPartPacket packet) {
		buf.writeBlockPos(packet.pos);
		buf.writeDouble(packet.location.x);
		buf.writeDouble(packet.location.y);
		buf.writeDouble(packet.location.z);
		buf.writeEnum(packet.direction);
	}

	private static ServerboundBreakGridPartPacket read(RegistryFriendlyByteBuf buf) {
		return new ServerboundBreakGridPartPacket(
			buf.readBlockPos(),
			new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
			buf.readEnum(Direction.class)
		);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
