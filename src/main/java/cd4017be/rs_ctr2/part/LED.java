package cd4017be.rs_ctr2.part;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.resources.ResourceLocation;

import static cd4017be.lib.network.Sync.ALL;
import static cd4017be.lib.network.Sync.Type.Enum;
import static cd4017be.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.Content.led;
import static cd4017be.rs_ctr2.util.Utils.heldColor;
import static cd4017be.rs_ctr2.util.Utils.serverAction;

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
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


/**
 * @author CD4017BE */
public class LED extends OrientedPart implements IDynamicPart, ISignalReceiver {

	@Sync(to = ALL)
	public boolean state;
	@Sync(to = ALL, type = Enum)
	public DyeColor color = DyeColor.RED;

	public LED() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, Direction.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public Item item() {
		return led;
	}

	@Override
	public byte getLayer() {
		return L_INNER;
	}

	@Override
	public InteractionResult
	onInteract(Player player, InteractionHand hand, BlockHitResult hit, int pos) {
		if (hand == null) return super.onInteract(player, hand, hit, pos);
		DyeColor color = heldColor(player, hand);
		return color != null ?
			serverAction(player, ()-> {
				this.color = color;
				host.onPartChange();
			}) : InteractionResult.PASS;
	}

	@Override
	public Object getHandler(int port) {
		return this;
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public boolean isMaster(int port) {
		return false;
	}

	@Override
	public void updateInput(int value, int rec) {
		if (state ^ (state = value != 0) && host != null) {
			host.updateDisplay();
			if (host instanceof net.minecraft.world.level.block.entity.BlockEntity) {
				net.minecraft.world.level.Level level = ((net.minecraft.world.level.block.entity.BlockEntity)host).getLevel();
				if (level != null && level.isClientSide())
					((BaseTileEntity)host).refreshRender();
			}
		}
	}

	public static final ResourceLocation LED = Main.rl("part/led");

	@Override
	@OnlyIn(Dist.CLIENT)
	protected ResourceLocation model() {
		return Switch.BASE;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void render(
		PoseStack ms, MultiBufferSource rtb, int light, int overlay, float t, long opaque
	) {
		if ((bounds & ~opaque) == 0) return;
		ms.pushPose();
		transform(ms);
		int color = this.color.getTextColor() | 0xff000000;
		GridModels.draw(
			LED, ms.last(),
			rtb.getBuffer(RenderType.solid()),
			state ? color : color >> 2 & 0xff3f3f3f,
			state ? 0xf0 : light, overlay
		);
		ms.popPose();
	}

	@Override
	public void readSync(FriendlyByteBuf pkt) {
		state = pkt.readBoolean();
		if (host != null) ((BaseTileEntity)host).refreshRender();
	}

	@Override
	public void writeSync(FriendlyByteBuf pkt, boolean init) {
		pkt.writeBoolean(state);
	}

}
