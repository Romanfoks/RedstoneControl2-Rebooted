package cd4017be.rs_ctr2.integration;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.UUID;

import cd4017be.api.grid.IGridHost;
import cd4017be.api.grid.IGridItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

import cd4017be.lib.Lib;

/**
 * Bridges Gate Probe target lookup into Sable sub-levels without a compile-time
 * dependency on Sable. Uses Sable's public helper/container API via reflection,
 * guarded by {@code ModList.get().isLoaded("sable")}.
 *
 * <p>Sable stores sub-level blocks in chunks of the main Level, offset by
 * the plot's center. {@code SubLevelContainer.getContainer(Level)} returns the
 * container for the main level. Each {@code SubLevel} has a {@code getLevel()}
 * method returning its internal Level. Blocks are addressed by the same
 * BlockPos in both levels; the offset is handled by Sable's chunk storage.
 */
public final class SableProbeCompat {

	private SableProbeCompat() {}

	private static Object helper = null;
	private static Method getContainer = null;
	private static Method getAllSubLevels = null;
	private static Method getLevel = null;
	private static Method getBoundingBox = null;
	private static Method min = null;
	private static Method max = null;
	private static Class<?> boundingBoxClass = null;
	private static Class<?> plotCenterClass = null;
	private static Field plotCenterField = null;
	private static Method getPlot = null;
	private static boolean initFailed = false;

	/** Initialize reflection handles. Called lazily on first use. */
	private static void init() {
		long start = System.nanoTime();
		if (initFailed || helper != null) return;
		Lib.LOG.info("[SableProbeCompat] init START");
		try {
			Class<?> sableClass = Class.forName("dev.ryanhcode.sable.Sable");
			Field helperField = sableClass.getField("HELPER");
			helper = helperField.get(null);
			if (helper == null) throw new IllegalStateException("Sable.HELPER is null");

			Class<?> containerClass = Class.forName("dev.ryanhcode.sable.api.sublevel.SubLevelContainer");
			getContainer = containerClass.getMethod("getContainer", Level.class);
			getAllSubLevels = containerClass.getMethod("getAllSubLevels");

			Class<?> subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
			getLevel = subLevelClass.getMethod("getLevel");

			boundingBoxClass = Class.forName("dev.ryanhcode.sable.util.BoundingBox3d");
			getBoundingBox = subLevelClass.getMethod("getBoundingBox");
			min = boundingBoxClass.getMethod("min");
			max = boundingBoxClass.getMethod("max");

			plotCenterClass = Class.forName("dev.ryanhcode.sable.sublevel.plot.LevelPlot");
			plotCenterField = plotCenterClass.getField("center");

			Class<?> helperClass = helper.getClass();
			getPlot = helperClass.getMethod("getPlot", Level.class, BlockPos.class);
			Lib.LOG.info("[SableProbeCompat] init SUCCESS time={}ms helper={}", (System.nanoTime() - start) / 1_000_000, helper);
		} catch (Throwable e) {
			initFailed = true;
			Lib.LOG.error("[SableProbeCompat] init FAILED time={}ms", (System.nanoTime() - start) / 1_000_000, e);
		}
	}

	/** @return whether Sable is loaded and reflection init succeeded */
	public static boolean isAvailable() {
		boolean loaded = ModList.get().isLoaded("sable");
		if (!loaded) {
			Lib.LOG.debug("[SableProbeCompat] isAvailable: Sable not loaded");
			return false;
		}
		init();
		boolean avail = !initFailed && helper != null;
		Lib.LOG.debug("[SableProbeCompat] isAvailable={} initFailed={} helper={}", avail, initFailed, helper);
		return avail;
	}

	/** Detect if a position is inside a Sable sub-level. */
	public static UUID detect(Level level, BlockPos pos, BlockEntity host) {
		long start = System.nanoTime();
		if (!isAvailable() || level == null || pos == null) {
			Lib.LOG.debug("[SableProbeCompat] detect: not available or null args level={} pos={} time={}ms", level != null, pos != null, (System.nanoTime() - start) / 1_000_000);
			return null;
		}
		Lib.LOG.info("[SableProbeCompat] detect START pos={} host={}", pos, host);
		try {
			long cStart = System.nanoTime();
			Object container = getContainer.invoke(null, level);
			Lib.LOG.debug("[SableProbeCompat] detect: getContainer took {}ms container={}", (System.nanoTime() - cStart) / 1_000_000, container);
			if (container == null) {
				Lib.LOG.warn("[SableProbeCompat] detect: container is null");
				return null;
			}
			Collection<?> subLevels = (Collection<?>) getAllSubLevels.invoke(container);
			Lib.LOG.info("[SableProbeCompat] detect: getAllSubLevels count={} time={}ms", subLevels != null ? subLevels.size() : 0, (System.nanoTime() - cStart) / 1_000_000);
			if (subLevels == null || subLevels.isEmpty()) {
				Lib.LOG.warn("[SableProbeCompat] detect: no subLevels");
				return null;
			}

			Class<?> subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
			Method getLevel = subLevelClass.getMethod("getLevel");
			Method getUuid = subLevelClass.getMethod("getUUID");

			int checked = 0;
			for (Object subLevel : subLevels) {
				long slStart = System.nanoTime();
				Object subWorld = getLevel.invoke(subLevel);
				if (!(subWorld instanceof Level)) continue;
				Level sl = (Level) subWorld;
				BlockEntity be = sl.getBlockEntity(pos);
				if (be != null && (host == null || be == host)) {
					UUID uuid = (UUID) getUuid.invoke(subLevel);
					Lib.LOG.info("[SableProbeCompat] detect FOUND uuid={} pos={} host={} checked={} time={}ms", 
						uuid, pos, host, checked, (System.nanoTime() - start) / 1_000_000);
					return uuid;
				}
				checked++;
				if ((System.nanoTime() - slStart) > 10_000_000) 
					Lib.LOG.warn("[SableProbeCompat] detect: SubLevel check took {}ms pos={}", (System.nanoTime() - slStart) / 1_000_000, pos);
			}
			Lib.LOG.info("[SableProbeCompat] detect NOT FOUND pos={} checked={} totalTime={}ms", pos, checked, (System.nanoTime() - start) / 1_000_000);
		} catch (Throwable e) {
			Lib.LOG.error("[SableProbeCompat] detect ERROR pos={} time={}ms", pos, (System.nanoTime() - start) / 1_000_000, e);
		}
		return null;
	}

	/** Read a block in a Sable sub-level. */
	public static Target query(Level level, UUID subLevelUuid, BlockPos pos, boolean needPorts) {
		long start = System.nanoTime();
		if (!isAvailable() || level == null || pos == null || subLevelUuid == null) {
			Lib.LOG.debug("[SableProbeCompat] query: not available or null args level={} pos={} uuid={} time={}ms", level != null, pos != null, subLevelUuid != null, (System.nanoTime() - start) / 1_000_000);
			return null;
		}
		Lib.LOG.info("[SableProbeCompat] query START uuid={} pos={} needPorts={}", subLevelUuid, pos, needPorts);
		try {
			Object container = getContainer.invoke(null, level);
			if (container == null) return null;
			Collection<?> subLevels = (Collection<?>) getAllSubLevels.invoke(container);
			if (subLevels == null || subLevels.isEmpty()) return null;

			Class<?> subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
			Method getLevel = subLevelClass.getMethod("getLevel");
			Method getUuid = subLevelClass.getMethod("getUUID");

			for (Object subLevel : subLevels) {
				if (!subLevelUuid.equals(getUuid.invoke(subLevel))) continue;
				Object subWorld = getLevel.invoke(subLevel);
				if (!(subWorld instanceof Level)) continue;
				Level sl = (Level) subWorld;
				BlockEntity be = sl.getBlockEntity(pos);
				if (be == null) continue;
				Lib.LOG.info("[SableProbeCompat] query FOUND uuid={} pos={} be={} time={}ms", 
					subLevelUuid, pos, be, (System.nanoTime() - start) / 1_000_000);
				return new Target(be, pos, sl.getBlockState(pos));
			}
		} catch (Throwable e) {
			Lib.LOG.error("[SableProbeCompat] query ERROR uuid={} pos={} time={}ms", subLevelUuid, pos, (System.nanoTime() - start) / 1_000_000, e);
		}
		return null;
	}

	/**
	 * Gyro: rotation of the whole Sable construction (sub-level) containing the given block position,
	 * measured from the center of the construction's logical pose.
	 * @return {@code int[] {yawDeg, pitchDeg, rollDeg}} in [0, 360), or null when Sable is not loaded
	 */
	public static int[] constructionRotation(Level level, BlockPos pos) {
		long start = System.nanoTime();
		if (!isAvailable() || level == null || pos == null) {
			Lib.LOG.debug("[SableProbeCompat] constructionRotation: not available or null args level={} pos={} time={}ms", level != null, pos != null, (System.nanoTime() - start) / 1_000_000);
			return null;
		}
		Lib.LOG.info("[SableProbeCompat] constructionRotation START pos={}", pos);
		try {
			Object container = getContainer.invoke(null, level);
			if (container == null) return null;
			Collection<?> subLevels = (Collection<?>) getAllSubLevels.invoke(container);
			if (subLevels == null || subLevels.isEmpty()) return null;

			Class<?> subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
			Method getLevel = subLevelClass.getMethod("getLevel");
			Method getUuid = subLevelClass.getMethod("getUUID");
			Method getPose = subLevelClass.getMethod("logicalPose");

			for (Object subLevel : subLevels) {
				Object subWorld = getLevel.invoke(subLevel);
				if (!(subWorld instanceof Level)) continue;
				Level sl = (Level) subWorld;
				BlockEntity be = sl.getBlockEntity(pos);
				if (be == null) continue;

				Object pose = getPose.invoke(subLevel);
				if (pose == null) continue;

				// pose is org.joml.Quaterniondc (or similar)
				Method getEulerAnglesYXZ = pose.getClass().getMethod("getEulerAnglesYXZ", Class.forName("org.joml.Vector3d"));
				Object vec = Class.forName("org.joml.Vector3d").getDeclaredConstructor().newInstance();
				getEulerAnglesYXZ.invoke(pose, vec);

				Method x = vec.getClass().getMethod("x");
				Method y = vec.getClass().getMethod("y");
				Method z = vec.getClass().getMethod("z");
				double yawRad = (double) x.invoke(vec);
				double pitchRad = (double) y.invoke(vec);
				double rollRad = (double) z.invoke(vec);

				int yaw = (int) Math.round(Math.toDegrees(yawRad)) % 360;
				int pitch = (int) Math.round(Math.toDegrees(pitchRad)) % 360;
				int roll = (int) Math.round(Math.toDegrees(rollRad)) % 360;
				if (yaw < 0) yaw += 360;
				if (pitch < 0) pitch += 360;
				if (roll < 0) roll += 360;

				Lib.LOG.info("[SableProbeCompat] constructionRotation FOUND yaw={} pitch={} roll={} pos={} time={}ms", 
					yaw, pitch, roll, pos, (System.nanoTime() - start) / 1_000_000);
				return new int[] { yaw, pitch, roll };
			}
		} catch (Throwable e) {
			Lib.LOG.error("[SableProbeCompat] constructionRotation ERROR pos={} time={}ms", pos, (System.nanoTime() - start) / 1_000_000, e);
		}
		return null;
	}

	/** Result of a sub-level block query. */
	public static final class Target {
		public final BlockEntity entity;
		public final BlockPos pos;
		public final net.minecraft.world.level.block.state.BlockState state;

		public Target(BlockEntity entity, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
			this.entity = entity;
			this.pos = pos;
			this.state = state;
		}
	}
}