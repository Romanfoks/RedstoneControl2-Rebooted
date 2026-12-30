package cd4017be.rs_ctr2.part;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;

import static cd4017be.lib.network.Sync.ALL;
import static cd4017be.lib.network.Sync.GUI;
import static cd4017be.lib.network.Sync.Type.Enum;
import static cd4017be.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.math.Linalg.dadd;
import static cd4017be.math.Linalg.sca;
import static cd4017be.rs_ctr2.Content.*;
import static cd4017be.rs_ctr2.util.Utils.heldColor;
import static cd4017be.rs_ctr2.util.Utils.serverAction;
import static java.lang.Math.max;
import static java.lang.Math.min;

import com.mojang.blaze3d.vertex.PoseStack;

import cd4017be.api.grid.IDynamicPart;
import cd4017be.api.grid.port.ISignalReceiver;
import cd4017be.lib.container.IUnnamedContainerProvider;
import cd4017be.lib.network.IPlayerPacketReceiver;
import cd4017be.lib.network.Sync;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.render.GridModels;
import cd4017be.lib.tick.IGate;
import cd4017be.lib.tileentity.BaseTileEntity;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.container.ContainerButton;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


/**
 * @author CD4017BE */
public class Button extends OrientedPart
implements IDynamicPart, IGate, IUnnamedContainerProvider, IPlayerPacketReceiver {

	ISignalReceiver out = ISignalReceiver.NOP;
	@Sync(to = ALL|GUI) public byte delay = 5;
	@Sync(to = ALL) public byte state;
	@Sync(to = ALL, type = Enum)
	public DyeColor color = DyeColor.RED;

	public Button() {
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
		return button;
	}

	@Override
	public byte getLayer() {
		return L_INNER;
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		(out = ISignalReceiver.of(handler)).updateInput(state != 0 ? -1 : 0);
	}

	@Override
	public boolean isMaster(int port) {
		return true;
	}

	@Override
	public InteractionResult
	onInteract(Player player, InteractionHand hand, BlockHitResult hit, int pos) {
		boolean crouch = player.isCrouching();
		if (hand == null || crouch && !player.getItemInHand(hand).isEmpty())
			return super.onInteract(player, hand, hit, pos);
		DyeColor color = heldColor(player, hand);
		// Client-side prediction: animate the button immediately so it responds
		// without waiting for the server sync packet (which breaks on Sable
		// sub-levels due to global/local coordinate mismatch).
		if (player.level().isClientSide && host != null) {
			if (state == 0) {
				GATE_UPDATER.add(this);
				state = -1;
			} else state = delay;
			((BaseTileEntity)host).refreshRender();
			return InteractionResult.CONSUME;
		}
		return serverAction(player,
			color != null ? ()-> {
				this.color = color;
				host.onPartChange();
			} :
			crouch ? ()-> player.openMenu(this) :
			()-> {
				if (state == 0) {
					GATE_UPDATER.add(this);
					state = -1;
				} else state = delay;
			}
		);
	}

	@Override
	public boolean evaluate() {
		if (host == null) return false;
		return true;
	}

	@Override
	public void latchOut() {
		if (state == -1) {
			state = delay;
			changeState(-1);
		} else if (--state == 0) {
			changeState(0);
			return;
		}
		GATE_UPDATER.add(this);
	}

	private void changeState(int state) {
		float[] vec = sca(3, dadd(3, vec(pos(pos, orient)), .5F), .25F);
		BlockPos bp = host.pos();
		host.world().playSound(null,
			(double)bp.getX() + vec[0],
			(double)bp.getY() + vec[1],
			(double)bp.getZ() + vec[2],
			state < 0 ? BUTTON_PRESs.event : BUTTON_RELEASe.event,
			SoundSource.BLOCKS, 3F, 2F
		);
		host.updateDisplay();
		out.updateInput(state);
	}

	public static final ResourceLocation
	ON = Main.rl("part/button_on"), OFF = Main.rl("part/button_off");

	@Override
	@OnlyIn(Dist.CLIENT)
	protected ResourceLocation model() {
		return Switch.BASE;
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
			color.getTextColor(),
			state != 0 ? 0xf0 : light, overlay
		);
		ms.popPose();
	}

	@Override
	public void readSync(FriendlyByteBuf pkt) {
		state = pkt.readByte();
	}

	@Override
	public void writeSync(FriendlyByteBuf pkt, boolean init) {
		pkt.writeByte(state);
	}

	@Override
	public ContainerButton createMenu(int id, Inventory inv, Player player) {
		return new ContainerButton(id, inv, this);
	}

	@Override
	public void handlePlayerPacket(FriendlyByteBuf pkt, ServerPlayer sender)
	throws Exception {
		int d = min(max(pkt.readByte() & 0xff, 1), 250);
		delay = (byte)d;
		if ((state + 1 & 0xff) - 1 > d) state = delay;
	}

}
