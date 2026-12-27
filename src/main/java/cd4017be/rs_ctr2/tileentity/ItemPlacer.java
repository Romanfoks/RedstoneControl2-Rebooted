package cd4017be.rs_ctr2.tileentity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import static cd4017be.lib.network.Sync.GUI;
import static cd4017be.lib.network.Sync.SAVE;
import static cd4017be.lib.part.OrientedPart.port;
import static cd4017be.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.lib.util.Orientation.*;
import static cd4017be.math.Linalg.*;
import static cd4017be.math.Orient.orient;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;
import static net.minecraft.world.item.ItemStack.isSameItemSameComponents;

import java.util.UUID;

import org.apache.commons.lang3.tuple.ImmutablePair;

import com.mojang.authlib.GameProfile;

import cd4017be.api.grid.ExtGridPorts;
import cd4017be.api.grid.port.*;
import cd4017be.lib.block.BlockTE.ITEPlace;
import cd4017be.lib.container.IUnnamedContainerProvider;
import cd4017be.lib.network.Sync;
import cd4017be.lib.tick.IGate;
import cd4017be.lib.util.Orientation;
import cd4017be.lib.util.SaferFakePlayer;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.container.ContainerItemPlacer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BaseCapability;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.Optional;


/**
 * @author CD4017BE */
public class ItemPlacer extends Machine
implements IGate, IBlockSupplier, ISignalReceiver, ITEPlace,
IUnnamedContainerProvider, IProbeInfo {

	private static final int R_SUCCESS = 0, R_UNLOADED = 1,
	R_UNBREAKABLE = 2, R_INV_FULL = 4, R_NO_ENERGY = 8;
	private static final Orientation[] AIM_ORIENTS = {
		S12, W12, N12, E12,
		UN , UE , US , UW ,
		N6 , E6 , S6 , W6 ,
		DS , DW , DN , DE ,
	};
	private static final CompoundTag DEFAULT_DATA = new CompoundTag();
	static {
		DEFAULT_DATA.putString("name", "FakePlayer");
		DEFAULT_DATA.putUUID("uuid", new UUID(0, 0));
	}

	private CompoundTag playerData = DEFAULT_DATA;
	private FakePlayer player = null;
	IBlockSupplier target = this;
	public ItemStack oldStack;
	IEnergyAccess energy = IEnergyAccess.NOP;
	ISignalReceiver out = ISignalReceiver.NOP;
	IInventoryAccess inv = IInventoryAccess.NOP;
	@Sync public int clk, res;
	@Sync(to = SAVE|GUI)
	public int aim0;
	/**bit[0-5]: hotbarSlot, bit[7]: no restock,
	 * bit[8,9]: yaw, bit[10,11]: pitch, bit[12]: sneak, bit[14]: replaceBlock, bit[15]: airUse,
	 * bit[16-19]: pixelX, bit[20-23]: pixelY */
	public int aim;
	@Sync public boolean active;

	public ItemPlacer(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void onPlace(BlockState state, ItemStack stack, LivingEntity entity) {
		if (level instanceof ServerLevel && entity instanceof Player) {
			player = new SaferFakePlayer((ServerLevel)level, ((Player)entity).getGameProfile());
			if (playerData != null) {
				player.getInventory().load(playerData.getList("inv", Tag.TAG_COMPOUND));
				player.getInventory().selected = playerData.getByte("sel") & 0xff;
				playerData = null;
			}
		}
	}

	@Override
	public ISignalReceiver getHandler(int port) {
		return port == 5 ? (v, r) -> aim0 = v
			: port == 0 ? this : null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		switch(port) {
		case 1: out = ISignalReceiver.of(handler); break;
		case 2: energy = IEnergyAccess.of(handler); break;
		case 3: inv = IInventoryAccess.of(handler); break;
		case 4: target = IBlockSupplier.of(handler, this); break;
		}
	}

	@Override
	protected void init(ExtGridPorts ports, Orientation o) {
		ports.createPort(port(o, 0x05, NORTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x06, NORTH, ISignalReceiver.TYPE_ID), true, true);
		ports.createPort(port(o, 0x09, NORTH, IEnergyAccess.TYPE_ID), true, true);
		ports.createPort(port(o, 0x0a, NORTH, IInventoryAccess.TYPE_ID), true, true);
		ports.createPort(port(o, 0x39, SOUTH, IBlockSupplier.TYPE_ID), true, true);
		ports.createPort(port(o, 0x01, NORTH, ISignalReceiver.TYPE_ID), false, true);
	}

	@Override
	public void updateInput(int value, int rec) {
		if ((~clk & (clk = value)) != 0 && !active) {
			active = true;
			GATE_UPDATER.add(this);
		}
	}

	@Override
	public boolean evaluate() {
		active = false;
		aim = aim0;
		return !unloaded;
	}

	@Override
	public void latchOut() {
		ProfilerFiller profiler = level.getProfiler();
		profiler.push("rs_ctr2:ItemPlacer");
		int res = process(profiler, getPlayer());
		profiler.pop();
		if (res != this.res) out.updateInput(this.res = res);
	}

	private int process(ProfilerFiller profiler, FakePlayer player) {
		if (oldStack != null) {
			if (!restock(player)) return R_INV_FULL;
			oldStack = null;
			return R_SUCCESS;
		}
		ImmutablePair<BlockPos, ServerLevel> b = target.getBlock();
		if (b == null) return R_UNLOADED;
		BlockPos pos = b.left;
		ServerLevel world = b.right;
		int e = -SERVER_CFG.item_place.get();
		if (energy.transferEnergy(e, true) != e) return R_NO_ENERGY;
		BlockHitResult res = setupInteraction(player, world, pos, orientation(), aim);
		InteractionHand hand = player.getInventory().selected < 36 ? MAIN_HAND : OFF_HAND;
		ItemStack stack = player.getItemInHand(hand);
		oldStack = stack.copy();
		InteractionResult ar = interact(player, stack, hand, res, (aim & 0x4000) != 0);
		if (ar == null) return R_UNBREAKABLE;
		energy.transferEnergy(e, false);
		if ((aim & 0x80) == 0 && !restock(player)) return R_INV_FULL;
		oldStack = null;
		return ar.consumesAction() ? R_SUCCESS : R_UNBREAKABLE;
	}

	private boolean restock(FakePlayer player) {
		var pinv = player.getInventory();
		int i = pinv.selected;
		ItemStack stack = pinv.getItem(i), old = oldStack;
		if (ItemStack.isSameItemSameComponents(stack, old)) return true;
		if (!stack.isEmpty()) {
			stack.shrink(inv.applyAsInt(stack));
			if (!stack.isEmpty()) return false;
		}
		if (old.isEmpty()) return true;
		return inv.transfer(old.getMaxStackSize(), st -> ItemStack.isSameItemSameComponents(st, old), s -> {
			ItemStack s1 = pinv.getItem(i);
			if (s1.isEmpty()) pinv.setItem(i, s.copy());
			else if (!ItemStack.isSameItemSameComponents(s1, s)) return 0;
			else s1.grow(s.getCount());
			return s.getCount();
		}) > 0;
	}

	public void resetRestock(int slot) {
		if (slot == player.getInventory().selected)
			oldStack = null;
	}

	private static BlockHitResult setupInteraction(
		FakePlayer player, ServerLevel world, BlockPos pos, Orientation o, int aim
	) {
		int i = aim & 0x3f;
		player.getInventory().selected = i < 36 ? i : 40;
		player.setPose((aim & 0x1000) != 0 ? Pose.CROUCHING : Pose.STANDING);
		boolean air = (aim & 0x8000) != 0;
		//create aim vector
		float[] p = {
			.46875F - (aim >> 16 & 15) * .0625F,
			(aim >> 20 & 15) * .0625F - .46875F,
			air ? 0 : -2
		};
		aim >>= 8;
		aim = aim & 12 | aim + (o.ordinal() >> 2) & 3;
		o = AIM_ORIENTS[aim];
		dadd(3, orient(o.o, p), .5F);
		Vec3 vec = new Vec3(
			(double)p[0] + pos.getX(),
			(double)p[1] + pos.getY(),
			(double)p[2] + pos.getZ()
		);
		//position & orient player
		player.moveTo(
			vec.x, vec.y - player.getEyeHeight(), vec.z,
			(aim + 2 & 3) * 90, (((aim >> 2) + 1 & 3) - 1) * -90
		);
		// rotation already set by moveTo with yaw/pitch
		//ray trace
		if (air) return null;
		p = orient(o.o, vec(0, 0, 2.5F));
		Vec3 dir = vec.add(p[0], p[1], p[2]);
		BlockState state = world.getBlockState(pos);
		BlockHitResult res = state.getShape(world, pos).clip(vec, dir, pos);
		if (res != null) return res;
		return new BlockHitResult(dir, o.b.getOpposite(), pos, false);
	}

	private static InteractionResult interact(
		FakePlayer player, ItemStack stack, InteractionHand hand,
		BlockHitResult res, boolean replace
	) {
		ServerPlayerGameMode pim = player.gameMode;
		if (res == null)
			return stack.isEmpty() ? InteractionResult.PASS
				: pim.useItem(player, player.level(), stack, hand);
		if (replace && !new BlockPlaceContext(player, hand, stack, res).replacingClickedOnBlock())
			return null;
		return pim.useItemOn(player, player.level(), stack, hand, res);
	}

	@Override
	public ImmutablePair<BlockPos, ServerLevel> getBlock(int rec) {
		return ports.isLinked(4) ? null //prevent interacting connected cables
			: new ImmutablePair<>(worldPosition.relative(orientation().b), (ServerLevel)level);
	}

	public void storeState(CompoundTag nbt, int mode) {
		super.storeState(nbt, mode);
		if ((mode & SAVE) != 0) {
			if (oldStack != null) nbt.put("stock", oldStack.save(net.minecraft.core.RegistryAccess.EMPTY));
			if (player != null) {
				CompoundTag tag = new CompoundTag();
				tag.put("inv", player.getInventory().save(new ListTag()));
				tag.putUUID("uuid", player.getGameProfile().getId());
				tag.putString("name", player.getGameProfile().getName());
				tag.putByte("sel", (byte)player.getInventory().selected);
				nbt.put("FP", tag);
			} else if (playerData != null) nbt.put("FP", playerData);
		}
	}

	public void loadState(CompoundTag nbt, int mode) {
		super.loadState(nbt, mode);
		if ((mode & SAVE) != 0) {
			oldStack = !nbt.contains("stock", Tag.TAG_COMPOUND) ? null
				: ItemStack.parse((HolderLookup.Provider)RegistryAccess.EMPTY, nbt.get("stock")).orElse(null);
			playerData = nbt.getCompound("FP");
			aim = aim0;
		}
	}

	@Override
	public void onLoad() {
		if (active && !level.isClientSide)
			GATE_UPDATER.add(this);
		super.onLoad();
	}

	public FakePlayer getPlayer() {
		if (player != null) return player;
		CompoundTag nbt = playerData;
		if (!nbt.contains("uuid", Tag.TAG_INT_ARRAY))
			nbt.put("uuid", DEFAULT_DATA.get("uuid"));
		GameProfile gp = new GameProfile(nbt.getUUID("uuid"), nbt.getString("name"));
		player = new SaferFakePlayer((ServerLevel)level, gp);
		player.getInventory().load(nbt.getList("inv", Tag.TAG_COMPOUND));
		player.getInventory().selected = nbt.getByte("sel") & 0xff;
		playerData = null;
		return player;
	}

	@Override
	public ContainerItemPlacer createMenu(int id, Inventory inv, Player player) {
		return new ContainerItemPlacer(id, inv, this);
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.item_placer", clk, aim0, res,
			-energy.transferEnergy(-Integer.MAX_VALUE, true),
			inv != IInventoryAccess.NOP,
			IBlockSupplier.toString(target)
		};
	}

}
