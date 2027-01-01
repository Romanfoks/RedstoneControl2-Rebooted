package cd4017be.rs_ctr2.item;

import java.util.Objects;
import java.util.UUID;

import org.apache.commons.lang3.ArrayUtils;

import cd4017be.api.grid.*;
import cd4017be.lib.item.DocumentedItem;
import cd4017be.lib.text.TooltipUtil;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.integration.SableProbeCompat;
import cd4017be.rs_ctr2.integration.SableProbeCompat.Target;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.Tag;

import cd4017be.lib.Lib;

/** @author CD4017BE */
public class SignalProbeItem extends DocumentedItem implements IGridItem {

	public SignalProbeItem(Properties p) {
		super(p);
	}

	@Override
	public GridPart createPart() {
		return null;
	}

	@Override
	public boolean
	doesSneakBypassUse(ItemStack stack, LevelReader world, BlockPos pos, Player player) {
		return world.getBlockEntity(pos) instanceof IGridHost;
	}

	@Override
	public InteractionResult onInteract(
		IGridHost grid, ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit
	) {
		long start = System.nanoTime();
		Lib.LOG.info("[SignalProbeItem] onInteract START hand={} hit={} pos={}", hand, hit, hit.getBlockPos());
		if (hand == null) return InteractionResult.PASS;
		int pos = IGridHost.target(hit, false);
		if (pos < 0) return InteractionResult.PASS;
		if (player.level().isClientSide) {
			Lib.LOG.debug("[SignalProbeItem] onInteract: clientSide early return time={}ms", (System.nanoTime() - start) / 1_000_000);
			return InteractionResult.CONSUME;
		}
		
		CompoundTag nbt = cd4017be.lib.util.ItemFluidUtil.createTag(stack);
		nbt.putByte("gp", (byte)pos);
		BlockEntity host = grid instanceof BlockEntity ? (BlockEntity)grid : null;
		BlockPos targetPos = host != null ? host.getBlockPos() : hit.getBlockPos();
		
		long sStart = System.nanoTime();
		UUID sub = SableProbeCompat.detect(player.level(), hit.getBlockPos(), host);
		Lib.LOG.info("[SignalProbeItem] onInteract: SableProbeCompat.detect took {}ms sub={}", (System.nanoTime() - sStart) / 1_000_000, sub);
		if (sub != null) {
			// BlockEntity.getBlockPos() is already in main-Level (plot-offset) coordinates.
			nbt.putUUID("sp", sub);
			nbt.putLong("bp", targetPos.asLong());
			Lib.LOG.info("[SignalProbeItem] onInteract: set Sable sub={} bp={}", sub, targetPos);
		} else {
			nbt.remove("sp");
			nbt.putLong("bp", hit.getBlockPos().asLong());
			Lib.LOG.info("[SignalProbeItem] onInteract: no Sable, bp={}", hit.getBlockPos());
		}
		cd4017be.lib.util.ItemFluidUtil.setTag(stack, nbt);
		Lib.LOG.info("[SignalProbeItem] onInteract END time={}ms", (System.nanoTime() - start) / 1_000_000);
		return InteractionResult.SUCCESS;
	}

	@SuppressWarnings("resource")
	@Override
	public InteractionResult useOn(UseOnContext use) {
		long start = System.nanoTime();
		Lib.LOG.info("[SignalProbeItem] useOn START pos={}", use.getClickedPos());
		if (use.getLevel().isClientSide) {
			Lib.LOG.debug("[SignalProbeItem] useOn: clientSide early return");
			return InteractionResult.CONSUME;
		}
		CompoundTag nbt = cd4017be.lib.util.ItemFluidUtil.createTag(use.getItemInHand());
		nbt.putByte("gp", (byte)-1);
		UUID sub = SableProbeCompat.detect(use.getLevel(), use.getClickedPos(),
			use.getLevel().getBlockEntity(use.getClickedPos()));
		if (sub != null) nbt.putUUID("sp", sub);
		else nbt.remove("sp");
		nbt.putLong("bp", use.getClickedPos().asLong());
		cd4017be.lib.util.ItemFluidUtil.setTag(use.getItemInHand(), nbt);
		Lib.LOG.info("[SignalProbeItem] useOn END pos={} sub={} time={}ms", use.getClickedPos(), sub, (System.nanoTime() - start) / 1_000_000);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void inventoryTick(
		ItemStack stack, Level world, Entity entity, int slot, boolean sel
	) {
		if(world.isClientSide) return;
		long start = System.nanoTime();
		Lib.LOG.debug("[SignalProbeItem] inventoryTick START slot={}", slot);
		CompoundTag old = cd4017be.lib.util.ItemFluidUtil.createTag(stack);
		CompoundTag nbt = old.copy();
		UUID sub = nbt.hasUUID("sp") ? nbt.getUUID("sp") : null;
		BlockPos pos = BlockPos.of(nbt.getLong("bp"));
		byte gp = nbt.getByte("gp");
		Target target = null;
		// Avoid SableProbeCompat.query on server side to prevent chunk generation crashes
		if (sub != null && world.isClientSide) {
			Lib.LOG.warn("[SignalProbeItem] inventoryTick: sub != null on server side! sub={}", sub);
		}
		if (sub != null && target == null) {
			Lib.LOG.debug("[SignalProbeItem] inventoryTick: no target for sub={}", sub);
			return;
		}
		if (sub == null && !pos.closerThan(entity.blockPosition(), 8)) {
			Lib.LOG.debug("[SignalProbeItem] inventoryTick: too far pos={} entity={}", pos, entity.blockPosition());
			nbt.remove("ports");
			nbt.remove("info");
			if (!nbt.equals(old))
				cd4017be.lib.util.ItemFluidUtil.setTag(stack, nbt);
			return;
		}
		// Always re-read current part state so NBT stays in sync with world.
		// No distance check — the probe visual now always reads from world
		// (drawDisplay), but keeping NBT updated is good for other consumers.
		BlockEntity te = target != null ? target.entity : world.getBlockEntity(pos);
		if (gp >= 0 && te instanceof IGridHost) {
			IGridHost host = (IGridHost)te;
			long m = 1L << gp;
			GridPart part = host.findPart(p -> (p.bounds & m) != 0 && p.ports.length > 0);
			if (part != null) {
				packInfo(nbt, part);
			} else {
				nbt.putByte("gp", (byte)-1);
				packInfo(nbt, te);
			}
		} else {
			packInfo(nbt, te);
		}
		//createTag returns a copy in the 1.21 data components world,
		//so changed data must be written back to the stack explicitly.
		if (!nbt.equals(old))
			cd4017be.lib.util.ItemFluidUtil.setTag(stack, nbt);
		Lib.LOG.debug("[SignalProbeItem] inventoryTick END time={}ms", (System.nanoTime() - start) / 1_000_000);
	}

	public static void packInfo(CompoundTag nbt, Level world) {
		long start = System.nanoTime();
		if (nbt == null || !nbt.contains("bp")) {
			Lib.LOG.debug("[SignalProbeItem.packInfo] nbt null or no bp");
			return;
		}
		UUID sub = nbt.hasUUID("sp") ? nbt.getUUID("sp") : null;
		BlockPos pos = BlockPos.of(nbt.getLong("bp"));
		byte gp = nbt.getByte("gp");
		Lib.LOG.debug("[SignalProbeItem.packInfo] world START pos={} sub={} gp={}", pos, sub, gp);
		Target target = null;
		if (sub != null && world.isClientSide) {
			try {
				target = SableProbeCompat.query(world, sub, pos, gp >= 0);
			} catch (Throwable e) {
				Lib.LOG.error("[SignalProbeItem.packInfo] SableProbeCompat.query ERROR", e);
				target = null;
			}
		}
		BlockEntity te = target != null ? target.entity : world.getBlockEntity(pos);
		Object info = te;
		if (gp >= 0 && te instanceof IGridHost) {
			long m = 1L << gp;
			GridPart part = ((IGridHost)te).findPart(p -> (p.bounds & m) != 0 && p.ports.length > 0);
			if (part != null) info = part;
		}
		packInfo(nbt, info);
		Lib.LOG.debug("[SignalProbeItem.packInfo] world END time={}ms", (System.nanoTime() - start) / 1_000_000);
	}

	public static void packInfo(CompoundTag nbt, Object info) {
		long start = System.nanoTime();
		//ports:
		if (info instanceof IGridPortHolder) {
			Lib.LOG.debug("[SignalProbeItem.packInfo] IGridPortHolder");
			nbt.put("ports", ((IGridPortHolder)info).extPorts().serializeNBT(net.minecraft.core.RegistryAccess.EMPTY));
		} else if (info instanceof GridPart) {
			Lib.LOG.debug("[SignalProbeItem.packInfo] GridPart ports={}", ((GridPart)info).ports.length);
			short[] ports = ((GridPart)info).ports;
			int[] arr = new int[ports.length];
			for (int i = 0; i < ports.length; i++)
				arr[i] = ports[i] & 0xffff
				| (((GridPart)info).isMaster(i) ? 0x90000000 : 0x10000000);
			nbt.putIntArray("ports", arr);
		} else {
			Lib.LOG.debug("[SignalProbeItem.packInfo] other info type: {}", info != null ? info.getClass().getName() : "null");
			nbt.putIntArray("ports", ArrayUtils.EMPTY_INT_ARRAY);
		}
		//info:
		Object[] args = info instanceof IProbeInfo ?
			((IProbeInfo)info).stateInfo() : null;
		if (args == null || args.length < 1) {
			nbt.remove("info");
			Lib.LOG.debug("[SignalProbeItem.packInfo] no info args");
			return;
		}
		CompoundTag tag = new CompoundTag();
		tag.putString("key", Objects.toString(args[0]));
		for (int i = 1; i < args.length; i++) {
			String key = Integer.toString(i - 1);
			Object o = args[i];
			if (o instanceof Double || o instanceof Float)
				tag.putDouble(key, ((Number)o).doubleValue());
			else if (o instanceof Long)
				tag.putLong(key, (Long)o);
			else if (o instanceof Number)
				tag.putInt(key, ((Number)o).intValue());
			else if (o instanceof Boolean)
				tag.putBoolean(key, (Boolean)o);
			else tag.putString(key, Objects.toString(o));
		}
		nbt.put("info", tag);
		Lib.LOG.debug("[SignalProbeItem.packInfo] END time={}ms args={}", (System.nanoTime() - start) / 1_000_000, args.length);
	}

	public static int[] readPorts(CompoundTag nbt) {
		Tag tag = nbt.get("ports");
		if (tag instanceof IntArrayTag)
			return ((IntArrayTag)tag).getAsIntArray();
		if (tag instanceof LongArrayTag) {
			long[] arr = ((LongArrayTag)tag).getAsLongArray();
			int[] ports = new int[arr.length];
			for (int i = 0; i < arr.length; i++)
				ports[i] = (int)(arr[i] >> 32);
			return ports;
		}
		return null;
	}

	public static String readInfo(CompoundTag nbt) {
		nbt = nbt.getCompound("info");
		if (nbt.isEmpty()) return TooltipUtil.translate("state.rs_ctr2.none");
		String key = nbt.getString("key");
		Object[] args = new Object[nbt.size() - 1];
		for (String k : nbt.getAllKeys()) {
			try {
				int i = Integer.parseInt(k);
				if (i >= args.length) continue;
				Tag tag = nbt.get(k);
				switch(tag.getId()) {
				case Tag.TAG_BYTE: args[i] = ((NumericTag)tag).getAsByte() != 0; break;
				case Tag.TAG_INT: args[i] = ((NumericTag)tag).getAsInt(); break;
				case Tag.TAG_LONG: args[i] = ((NumericTag)tag).getAsLong(); break;
				case Tag.TAG_DOUBLE: args[i] = ((NumericTag)tag).getAsDouble(); break;
				case Tag.TAG_STRING: args[i] = TooltipUtil.translate(((StringTag)tag).getAsString()); break;
				default: continue;
				}
			} catch (NumberFormatException e) {}
		}
		return TooltipUtil.format(key, args);
	}

	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		return slotChanged || oldStack.getItem() != newStack.getItem();
	}

	@Override
	public boolean canAttackBlock(
		BlockState state, Level world, BlockPos pos, Player player
	) {
		if (!world.isClientSide && player.isCreative())
			world.getBlockState(pos).attack(world, pos, player);
		return false;
	}

}