package cd4017be.rs_ctr2.integration;

import java.lang.reflect.Method;
import java.util.UUID;

import org.joml.Vector3d;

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
	/** Gyro: SubLevel.logicalPose() -> Pose3dc.orientation() -> Quaterniondc.getEulerAnglesYXZ(Vector3d) */
	private static Method subLevelLogicalPose, poseOrientation, quatGetEulerAnglesYXZ;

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
			subLevelLogicalPose = subLevelClass.getMethod("logicalPose");
			Class<?> poseClass = subLevelLogicalPose.getReturnType();
			poseOrientation = poseClass.getMethod("orientation");
			Class<?> quatClass = poseOrientation.getReturnType();
			quatGetEulerAnglesYXZ = quatClass.getMethod("getEulerAnglesYXZ", Vector3d.class);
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

	/**
	 * Resolve the main-Level position of a microblock host block for a click position,
	 * handling Sable sub-level coordinate offsets. On a sub-level the hit position may be
	 * plot-local, while the host block entity lives in the main Level at {@code pos + center}.
	 * @return the adjusted host position in main-Level coords, or null if no {@link IGridHost} found
	 */
	public static BlockPos resolveHost(Level level, BlockPos pos) {
		if (level == null || pos == null || !init()) return null;
		// direct hit (main Level)
		if (level.getBlockEntity(pos) instanceof IGridHost) return pos;
		// sub-level offset
		Object subLevel;
		try {
			subLevel = helperContainingPos.invoke(helper, level, pos);
		} catch (Throwable t) {
			return null;
		}
		if (subLevel == null) return null;
		BlockPos center;
		try {
			center = (BlockPos) plotCenter.invoke(subLevelPlot.invoke(subLevel));
		} catch (Throwable t) {
			center = BlockPos.ZERO;
		}
		if (level.getBlockEntity(pos.offset(center)) instanceof IGridHost) return pos.offset(center);
		if (level.getBlockEntity(pos.subtract(center)) instanceof IGridHost) return pos.subtract(center);
		return null;
	}

	/**
	 * Gyro: rotation of the whole Sable construction (sub-level) containing the given block position,
	 * taken from the center of the construction's logical pose.
	 * @return {@code int[] {yawDeg, pitchDeg, rollDeg}} in [0, 360), or null when Sable is not loaded
	 *         or the position is not inside any sub-level.
	 */
	public static int[] constructionRotation(Level level, BlockPos pos) {
		if (level == null || pos == null || !initialized || quatGetEulerAnglesYXZ == null)
			return null;
		try {
			Object subLevel = helperContainingPos.invoke(helper, level, pos);
			if (subLevel == null) return null;
			Object pose = subLevelLogicalPose.invoke(subLevel);
			Object orientation = poseOrientation.invoke(pose);
			Vector3d angles = new Vector3d();
			quatGetEulerAnglesYXZ.invoke(orientation, angles);
			// JOML getEulerAnglesYXZ: dest.x = yaw around Y, dest.y = pitch around X, dest.z = roll around Z
			return new int[] {
				normDeg(angles.x),
				normDeg(angles.y),
				normDeg(angles.z)
			};
		} catch (Throwable t) {
			return null;
		}
	}

	private static int normDeg(double rad) {
		int d = (int) Math.round(Math.toDegrees(rad));
		return ((d % 360) + 360) % 360;
	}
}
