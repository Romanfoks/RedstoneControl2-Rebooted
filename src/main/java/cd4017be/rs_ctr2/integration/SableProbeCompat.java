package cd4017be.rs_ctr2.integration;

import java.lang.reflect.Method;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Bridges Gate Probe target lookup into Sable sub-levels without a compile-time
 * dependency on Sable. Uses Sable's public helper/container API via reflection,
 * guarded by {@link ModList#isLoaded(String)}.
 */
public final class SableProbeCompat {

	/** Read-only view of a sub-level's block storage. */
	public interface LevelAccess {
		BlockState getBlockState(BlockPos pos);
		BlockEntity getBlockEntity(BlockPos pos);
	}

	private static boolean initialized;
	private static Object helper;
	private static Method helperContainingBE, helperContainingPos;
	private static Method containerGet, containerSubLevel, subLevelPlot, subLevelId, plotAccessor;
	private static Method accessorState, accessorEntity;

	private SableProbeCompat() {}

	private static synchronized boolean init() {
		if (initialized) return containerGet != null;
		initialized = true;
		if (!ModList.get().isLoaded("sable")) return false;
		try {
			helper = Class.forName("dev.ryanhcode.sable.Sable").getField("HELPER").get(null);
			Class<?> helperClass = helper.getClass();
			helperContainingBE = helperClass.getMethod("getContaining", BlockEntity.class);
			helperContainingPos = helperClass.getMethod("getContaining", Level.class, Position.class);
			Class<?> containerClass = Class.forName("dev.ryanhcode.sable.api.sublevel.SubLevelContainer");
			containerGet = containerClass.getMethod("getContainer", Level.class);
			containerSubLevel = containerClass.getMethod("getSubLevel", UUID.class);
			Class<?> subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
			subLevelId = subLevelClass.getMethod("getUniqueId");
			subLevelPlot = subLevelClass.getMethod("getPlot");
			plotAccessor = Class.forName("dev.ryanhcode.sable.sublevel.plot.LevelPlot")
				.getMethod("getEmbeddedLevelAccessor");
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

	/** @return UUID of the Sable sub-level at a global position, or null */
	public static UUID subLevelAt(Level level, Vec3 globalPos) {
		if (level == null || globalPos == null || !init()) return null;
		try {
			return idOf(helperContainingPos.invoke(helper, level, globalPos));
		} catch (Throwable t) {
			return null;
		}
	}

	/**
	 * Resolve a loaded sub-level by UUID on either physical side.
	 * @return block access into the sub-level, or null if Sable is absent/unloaded
	 */
	public static LevelAccess resolve(Level level, UUID subLevel) {
		if (level == null || subLevel == null || !init()) return null;
		try {
			Object container = containerGet.invoke(null, level);
			Object sl = containerSubLevel.invoke(container, subLevel);
			if (sl == null) return null;
			Object accessor = plotAccessor.invoke(subLevelPlot.invoke(sl));
			Class<?> cls = accessor.getClass();
			if (accessorState == null || accessorState.getDeclaringClass() != cls) {
				accessorState = cls.getMethod("getBlockState", BlockPos.class);
				accessorEntity = cls.getMethod("getBlockEntity", BlockPos.class);
			}
			Method state = accessorState, entity = accessorEntity;
			return new LevelAccess() {
				@Override
				public BlockState getBlockState(BlockPos pos) {
					try { return (BlockState)state.invoke(accessor, pos); }
					catch (Throwable t) { return null; }
				}

				@Override
				public BlockEntity getBlockEntity(BlockPos pos) {
					try { return (BlockEntity)entity.invoke(accessor, pos); }
					catch (Throwable t) { return null; }
				}
			};
		} catch (Throwable t) {
			return null;
		}
	}

	/** Combine sub-level lookup from the hit BlockEntity and the global hit location. */
	public static UUID detect(Level level, BlockPos localPos, Vec3 globalPos, BlockEntity host) {
		UUID fromBE = subLevelOf(host);
		UUID fromPos = subLevelAt(level, globalPos);
		if (fromBE != null && fromBE.equals(fromPos)) return fromBE;
		if (fromBE != null) {
			LevelAccess access = resolve(level, fromBE);
			if (access != null) {
				BlockEntity atPos = access.getBlockEntity(localPos);
				if (atPos != null && (host == null || atPos == host)) return fromBE;
			}
		}
		if (fromPos != null) {
			LevelAccess access = resolve(level, fromPos);
			if (access != null && access.getBlockEntity(localPos) != null) return fromPos;
		}
		return fromBE != null ? fromBE : fromPos;
	}
}
