package cd4017be.rs_ctr2.tileentity;

import static cd4017be.lib.network.Sync.ALL;
import static cd4017be.lib.part.OrientedPart.port;
import static cd4017be.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;
import static net.minecraft.core.Direction.NORTH;
import org.apache.commons.lang3.tuple.ImmutablePair;

import cd4017be.api.grid.ExtGridPorts;
import cd4017be.api.grid.port.*;
import cd4017be.lib.block.BlockTE.ITEInteract;
import cd4017be.lib.network.Sync;
import cd4017be.lib.tick.IGate;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IFrame;
import cd4017be.rs_ctr2.api.IFrameOperator;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.util.Utils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.minecraft.nbt.Tag;


/**
 * @author CD4017BE */
public class FrameController extends Machine
implements IFrameOperator, IBlockSupplier, IGate, IProbeInfo, ITEInteract {

	public final int[] region = new int[9];
	private BlockPos blockPos;
	@Sync(to = ALL)
	public int frames, missing;
	@Sync public int dx, dy, dz;
	@Sync public boolean active;
	@Sync(to = ALL) public boolean visible = true;

	public FrameController(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public Object getHandler(int port) {
		switch(port) {
		case 0: return (ISignalReceiver)(v, r) -> update(dx, dx = v);
		case 1: return (ISignalReceiver)(v, r) -> update(dy, dy = v);
		case 2: return (ISignalReceiver)(v, r) -> update(dz, dz = v);
		case 3: return this;
		default: return null;
		}
	}

	private void update(int old, int val) {
		if (old == val || active) return;
		active = true;
		GATE_UPDATER.add(this);
	}

	@Override
	public boolean evaluate() {
		active = false;
		if (unloaded) return false;
		if (missing < 0) updateFrame();
		blockPos = null;
		if (missing != 0) {}
		else {
			int by = region[4] + dy;
			if (by >= region[3] && by <= region[5]) {
				int bx = region[1], bz = region[7];
				switch(orientation()) {
				default:  bx += dx; bz += dz; break;
				case N12: bx -= dx; bz -= dz; break;
				case E12: bx += dz; bz -= dx; break;
				case W12: bx -= dz; bz += dx; break;
				}
				if (bx >= region[0] && bx <= region[2] && bz >= region[6] && bz <= region[8]) {
					blockPos = new BlockPos(bx, by, bz);
				}
			}
		}
		clientDirty(false);
		return false;
	}

	@Override
	public ImmutablePair<BlockPos, ServerLevel> getBlock(int rec) {
		return blockPos != null && level instanceof ServerLevel ? ImmutablePair.of(blockPos, (ServerLevel)level) : null;
	}

	/** Target block selected by the frame controller (not this tile entity's own position). */
	public BlockPos getTargetPos() {
		return blockPos;
	}

	@Override
	protected void init(ExtGridPorts ports, Orientation o) {
		ports.createPort(port(o, 0x03, NORTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x02, NORTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x01, NORTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x00, NORTH, IBlockSupplier.TYPE_ID), false, true);
		missing |= Integer.MIN_VALUE;
		update(0, 1);
	}

	private void updateFrame() {
		IFrame frame = originFrame();
		if (frame == null) {
			setNullRegion();
			return;
		}
		frames = frame.findRegion(region);
		BlockPos pos = worldPosition;
		missing = frames & ~IFrameOperator.findFrames(level, region, frames, f -> f.addListener(pos));
	}

	private IFrame originFrame() {
		boolean valid = region[2] > region[0] && region[5] > region[3] && region[8] > region[6];
		BlockPos pos = worldPosition;
		if (valid) {
			IFrameOperator.findFrames(level, region, frames & ~missing, f -> f.removeListener(pos));
			BlockEntity te = level.getBlockEntity(new BlockPos(region[1], region[4], region[7]));
			if (te instanceof IFrame) {
				return (IFrame)te;
			}
		}
		return IFrameOperator.findNearest(level, pos, SERVER_CFG.device_range.get());
	}

	private void setNullRegion() {
		region[0] = region[1] = region[2] = worldPosition.getX();
		region[3] = region[4] = region[5] = worldPosition.getY();
		region[6] = region[7] = region[8] = worldPosition.getZ();
		frames = 0;
		missing = -1;
	}

	@Override
	public void onFrameChange(IFrame frame) {
		if (frame.exists() ^ missing != 0) return;
		missing |= Integer.MIN_VALUE;
		update(0, 1);
	}

	@Override
	public void storeState(CompoundTag nbt, int mode) {
		nbt.putIntArray("region", region);
		if (blockPos != null)
			nbt.putLong("block", blockPos.asLong());
		super.storeState(nbt, mode);
	}

	@Override
	public void loadState(CompoundTag nbt, int mode) {
		int[] arr = nbt.getIntArray("region");
		System.arraycopy(arr, 0, region, 0, Math.min(9, arr.length));
		blockPos = nbt.contains("block", Tag.TAG_LONG)
			? BlockPos.of(nbt.getLong("block")) : null;
		super.loadState(nbt, mode);
	}

	@Override
	public void onLoad() {
		// blockPos is already set from loadState; ServerLevel is retrieved from level in getBlock()
		if (active && !level.isClientSide)
			GATE_UPDATER.add(this);
		super.onLoad();
	}

	@Override
	public Object[] stateInfo() {
		int x0, x1, z0, z1;
		switch(orientation()) {
		default:  x0 = 0; x1 = 2; z0 = 6; z1 = 8; break;
		case N12: x0 = 2; x1 = 0; z0 = 8; z1 = 6; break;
		case E12: x0 = 8; x1 = 6; z0 = 0; z1 = 2; break;
		case W12: x0 = 6; x1 = 8; z0 = 2; z1 = 0; break;
		}
		int x = region[x0 + x1 >> 1], z = region[z0 + z1 >> 1];
		x0 = region[x0] - x; x1 = region[x1] - x;
		if (x0 > x1) {x0 = -x0; x1 = -x1;}
		z0 = region[z0] - z; z1 = region[z1] - z;
		if (z0 > z1) {z0 = -z0; z1 = -z1;}
		int y = region[4];
		return new Object[] {
			"state.rs_ctr2.frame_controller",
			dx, x0, x1,
			dy, region[3] - y, region[5] - y,
			dz, z0, z1,
			IBlockSupplier.toString(this)
		};
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public AABB getRenderBoundingBox() {
		return new AABB(
			region[0], region[3], region[6],
			region[2]+1, region[5]+1, region[8]+1
		);
	}

	@Override
	public InteractionResult
	onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		return player.getItemInHand(hand).isEmpty() ?
			Utils.serverAction(player, ()-> {
				visible = !visible;
				clientDirty(false);
				player.displayClientMessage(Component.translatable(
					visible ? "msg.rs_ctr2.visible" : "msg.rs_ctr2.invisible"
				), true);
			}) : InteractionResult.PASS;
	}

	@Override
	public void onClicked(Player player) {}

}
