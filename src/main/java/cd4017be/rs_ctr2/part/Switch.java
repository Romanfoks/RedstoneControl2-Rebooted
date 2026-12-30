package cd4017be.rs_ctr2.part;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;

import static cd4017be.lib.network.Sync.ALL;
import static cd4017be.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.Content.SWITCH_FLIp;
import static cd4017be.rs_ctr2.Content.switcH;

import cd4017be.lib.tileentity.BaseTileEntity;

import com.mojang.blaze3d.vertex.PoseStack;

import cd4017be.api.grid.IDynamicPart;
import cd4017be.api.grid.port.ISignalReceiver;
import cd4017be.lib.network.Sync;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.render.GridModels;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.Main;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


/**
 * @author CD4017BE */
public class Switch extends OrientedPart implements IDynamicPart {

	ISignalReceiver out = ISignalReceiver.NOP;
	@Sync(to = ALL) public byte state;

	public Switch() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, Direction.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public InteractionResult
	onInteract(Player player, InteractionHand hand, BlockHitResult hit, int pos) {
		if (hand == null || player.isCrouching())
			return super.onInteract(player, hand, hit, pos);
		// Client-side prediction: animate the switch immediately
		if (player.level().isClientSide && host != null) {
			state = (byte)~state;
			((BaseTileEntity)host).refreshRender();
			return InteractionResult.CONSUME;
		}
		out.updateInput(state = (byte)~state);
		host.updateDisplay();
		Vec3 vec = hit.getLocation();
		player.level().playSound(null, vec.x, vec.y, vec.z, SWITCH_FLIp.event, SoundSource.BLOCKS, 1F, 0.5F);
		return InteractionResult.SUCCESS;
	}

	@Override
	public Item item() {
		return switcH;
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		(out = ISignalReceiver.of(handler)).updateInput(state);
	}

	@Override
	public boolean isMaster(int port) {
		return true;
	}

	@Override
	public byte getLayer() {
		return L_INNER;
	}

	public static final ResourceLocation BASE = Main.rl("part/switch"),
	ON = Main.rl("part/switch_on"), OFF = Main.rl("part/switch_off");

	@Override
	@OnlyIn(Dist.CLIENT)
	protected ResourceLocation model() {
		return BASE;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void render(PoseStack ms, MultiBufferSource rtb, int light, int overlay, float t, long opaque) {
		if ((bounds & ~opaque) == 0) return;
		ms.pushPose();
		transform(ms);
		GridModels.draw(
			state != 0 ? ON : OFF, ms.last(),
			rtb.getBuffer(RenderType.solid()),
			-1, light, overlay
		);
		ms.popPose();
	}

	@Override
	public void readSync(FriendlyByteBuf pkt) {
		state = pkt.readByte();
		if (host != null) ((BaseTileEntity)host).refreshRender();
	}

	@Override
	public void writeSync(FriendlyByteBuf pkt, boolean init) {
		pkt.writeByte(state);
	}

}
