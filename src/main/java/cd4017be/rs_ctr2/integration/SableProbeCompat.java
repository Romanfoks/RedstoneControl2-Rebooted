package cd4017be.rs_ctr2.integration;

import java.lang.reflect.Method;
import java.util.UUID;

import cd4017be.api.grid.IGridHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

/**
 * Bridges Gate Probe target lookup into Sable sub-levels without a compile-time
 * dependency on Sable. Uses Sable's public helper/container API via reflection,
 * guarded by {@link ModList#isLoaded(String)}.
 *
 * Sable stores sub-level blocks in chunks of the main Level, offset by
 * {@code LevelPlot.getCenterBlock()}. {@code EmbeddedPlotLevelAccessor} expects
 * plot-local coordinates and adds that center itself, so a BlockEntity's
 * {@code getBlockPos()} (already offset) must be queried directly on the main
 * Level, whereas a plot-local click position must have the center added once.
 */
public final class SableProbeCompat {

	public static final class Target {
		public final BlockPos pos;
		public final BlockState state;
		public final BlockEntity entity;

		Target(BlockPos pos, BlockState state, BlockEntity entity) {
			this.pos = pos;
			this.state = state;
			this.entity = entity;
		}

		public boolean isEmpty() {
			return (state == null || state.isAir()) && entity == null;
		}
	}

	private static boolean initialized;
	private static Object helper;
	private static Method helperContainingBE, helperContainingPos;
	private static Method containerGet, containerSubLevel, subLevelPlot, subLevelId, plotCenter;

	private SableProbeCompat() {}

	private static synchronized boolean init() {
		if (initialized) return containerGet != null;
		initialized = true;
		if (!ModList.get().isLoaded("sable")) return false;
		try {
			helper = Class.forName("dev.ryanhcode.sable.Sable").getField("HELPER").get(null);
			Class<?> helperClass = helper.getClass();
			helperContainingBE = helperClass.getMethod("getContaining", BlockEntity.class);
			helperContainingPos = helperClass.getMethod("getContaining", Level.class, Vec3i.class);
			Class<?> containerClass = Class.forName("dev.ryanhcode.sable.api.sublevel.SubLevelContainer");
			containerGet = containerClass.getMethod("getContainer", Level.class);
			containerSubLevel = containerClass.getMethod("getSubLevel", UUID.class);
			Class<?> subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
			subLevelId = subLevelClass.getMethod("getUniqueId");
			subLevelPlot = subLevelClass.getMethod("getPlot");
			plotCenter = Class.forName("dev.ryanhcode.sable.sublevel.plot.LevelPlot")
				.getMethod("getCenterBlock");
			return true;
		} catch (Throwable t) {
			helper = null;
			containerGet = null;
			return false;
		}
	}

	private static UUID idOf(Object subLevel) {
		if (subLevel == null) return null;
		try {
			return (UUID)subLevelId.invoke(subLevel);
		} catch (Throwable t) {
			return null;
		}
	}

	/** @return UUID of the Sable sub-level containing the given BlockEntity, or null */
	public static UUID subLevelOf(BlockEntity te) {
		if (te == null || !init()) return null;
		try {
			return idOf(helperContainingBE.invoke(helper, te));
		} catch (Throwable t) {
			return null;
		}
	}

	/** @return UUID of the Sable sub-level containing a plot-local position, or null */
	public static UUID subLevelAt(Level level, Vec3i localPos) {
		if (level == null || localPos == null || !init()) return null;
		try {
			return idOf(helperContainingPos.invoke(helper, level, localPos));
		} catch (Throwable t) {
			return null;
		}
	}

	/** Combine sub-level lookup from the hit BlockEntity and the clicked position. */
	public static UUID detect(Level level, Vec3i localPos, BlockEntity host) {
		UUID sub = subLevelOf(host);
		return sub != null ? sub : subLevelAt(level, localPos);
	}

	private static Object subLevelByUUID(Level level, UUID subLevel) {
		if (level == null || subLevel == null || !init()) return null;
		try {
			return containerSubLevel.invoke(containerGet.invoke(null, level), subLevel);
		} catch (Throwable t) {
			return null;
		}
	}

	/**
	 * Read a block in a Sable sub-level. Depending on where the hit position was
	 * captured it may be in main-Level or plot-local coordinates, differing by
	 * {@code LevelPlot.getCenterBlock()}; try both offsets and prefer the actual
	 * grid host when reading a microblock.
	 * @return null if the sub-level is not loaded, otherwise the current state/entity
	 */
	public static Target query(Level level, UUID subLevel, BlockPos pos, boolean gridPart) {
		Object sl = subLevelByUUID(level, subLevel);
		if (sl == null || pos == null) return null;
		BlockPos center;
		try {
			center = (BlockPos)plotCenter.invoke(subLevelPlot.invoke(sl));
		} catch (Throwable t) {
			center = BlockPos.ZERO;
		}
		Target fallback = null;
		BlockPos[] candidates = {pos, pos.offset(center), pos.subtract(center)};
		for (int i = 0; i < candidates.length; i++) {
			BlockPos p = candidates[i];
			Target t = new Target(p, level.getBlockState(p), level.getBlockEntity(p));
			if (gridPart && t.entity instanceof IGridHost) return t;
			if (fallback == null && !t.isEmpty()) fallback = t;
		}
		return fallback != null ? fallback : new Target(pos, level.getBlockState(pos), level.getBlockEntity(pos));
	}
}
