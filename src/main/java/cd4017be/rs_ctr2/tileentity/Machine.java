package cd4017be.rs_ctr2.tileentity;

import static cd4017be.lib.network.Sync.SAVE;
import cd4017be.api.grid.ExtGridPorts;
import cd4017be.api.grid.IGridPortHolder;
import cd4017be.lib.tileentity.BaseTileEntity;
import cd4017be.lib.util.Orientation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.Tag;
import net.minecraft.core.RegistryAccess;

/**@author CD4017BE */
public abstract class Machine extends BaseTileEntity implements IGridPortHolder {

	protected final ExtGridPorts ports = new ExtGridPorts(this);

	public Machine(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public ExtGridPorts extPorts() {
		return ports;
	}

	@Override
	public void storeState(CompoundTag nbt, int mode) {
		super.storeState(nbt, mode);
		if ((mode & SAVE) != 0)
			nbt.put("ports", ports.serializeNBT(RegistryAccess.EMPTY));
	}

	@Override
	public void loadState(CompoundTag nbt, int mode) {
		super.loadState(nbt, mode);
		if ((mode & SAVE) != 0 && nbt.contains("ports", Tag.TAG_LONG_ARRAY))
			ports.deserializeNBT(RegistryAccess.EMPTY, (LongArrayTag)nbt.get("ports"));
	}

	@Override
	public void clearCache() {
		super.clearCache();
		if (level.isClientSide) return;
		ports.clear();
		init(ports, orientation());
	}

	protected abstract void init(ExtGridPorts ports, Orientation o);

	@Override
	public void onLoad() {
		if (!level.isClientSide) ports.onLoad();
		super.onLoad();
	}

	@Override
	protected void onUnload() {
		super.onUnload();
		if (!level.isClientSide) ports.onUnload();
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		if (!level.isClientSide) ports.onRemove();
	}

	@Override
	public Level world() {
		return level;
	}

	@Override
	public BlockPos pos() {
		return worldPosition;
	}

}
