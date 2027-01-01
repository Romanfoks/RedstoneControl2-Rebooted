package cd4017be.rs_ctr2.part;

import static cd4017be.rs_ctr2.Content.gyro;

import cd4017be.api.grid.port.ISignalReceiver;
import cd4017be.lib.network.Sync;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
// SableProbeCompat disabled due to Sable 2.0.7 mixin crash
// import cd4017be.rs_ctr2.integration.SableProbeCompat;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;

import cd4017be.lib.Lib;

/**
 * Gyroscope microblock: reads its own orientation as tilt angles (pitch, roll, yaw).
 * Each angle is output on a different side: pitch on NORTH, roll on EAST, yaw on SOUTH
 * (relative to the microblock orientation). Does not stabilize anything - just reports angles.
 * Sable integration is guarded by {@code ModList.get().isLoaded("sable")};
 * collision integration is deferred.
 * @author CD4017BE */
public class Gyro extends OrientedPart implements ISignalReceiver, IProbeInfo {

	@Sync public int pitch, roll, yaw;

	public Gyro() {
		super(3);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, Direction.NORTH, ISignalReceiver.TYPE_ID);
		setPort(1, pos, Direction.EAST, ISignalReceiver.TYPE_ID);
		setPort(2, pos, Direction.SOUTH, ISignalReceiver.TYPE_ID);
		updateAngles();
		Lib.LOG.info("[Gyro] set pos={} orient={} bounds={}", pos, orient, this.bounds);
	}

	@Override
	protected void onAxisRotate(int o, int steps, Direction axis, int dx, int dy, int dz) {
		super.onAxisRotate(o, steps, axis, dx, dy, dz);
		updateAngles();
		Lib.LOG.info("[Gyro] onAxisRotate axis={} steps={} pitch={} roll={} yaw={}", axis, steps, pitch, roll, yaw);
	}

	private void updateAngles() {
		long start = System.nanoTime();
		// SableProbeCompat disabled due to Sable 2.0.7 mixin crash
		// Prefer the rotation of the whole Sable construction (sub-level) this microblock is part of,
		// measured from the center of the construction's logical pose.
		// if (host != null && ModList.get().isLoaded("sable")) {
		// 	Lib.LOG.debug("[Gyro] updateAngles: Sable loaded, host={}", host);
		// 	int[] rot = SableProbeCompat.constructionRotation(host.world(), host.pos());
		// 	if (rot != null) {
		// 		yaw = rot[0];
		// 		pitch = rot[1];
		// 		roll = rot[2];
		// 		Lib.LOG.info("[Gyro] updateAngles: Sable rotation yaw={} pitch={} roll={} time={}ms", 
		// 			yaw, pitch, roll, (System.nanoTime() - start) / 1_000_000);
		// 		return;
		// 	}
		// 	Lib.LOG.warn("[Gyro] updateAngles: SableProbeCompat.constructionRotation returned null");
		// }
		// Fallback: microblock's own orientation
		Lib.LOG.debug("[Gyro] updateAngles: using fallback orientation");
		Direction u = orient.u;
		Direction b = orient.b;
		Direction r = orient.r;

		// Pitch: tilt of up vector from vertical
		if (u == Direction.UP) pitch = 0;
		else if (u == Direction.DOWN) pitch = 180;
		else pitch = 90;

		// Yaw: direction back points in horizontal plane
		switch(b) {
		case NORTH: yaw = 0; break;
		case EAST: yaw = 90; break;
		case SOUTH: yaw = 180; break;
		case WEST: yaw = 270; break;
		default: yaw = 0; break; // UP or DOWN
		}

		// Roll: rotation around back-forward axis
		if (u == Direction.UP) {
			switch(r) {
			case EAST: roll = 0; break;
			case SOUTH: roll = 90; break;
			case WEST: roll = 180; break;
			default: roll = 270; break; // NORTH
			}
		} else if (u == Direction.DOWN) {
			switch(r) {
			case EAST: roll = 180; break;
			case NORTH: roll = 90; break;
			case WEST: roll = 0; break;
			default: roll = 270; break; // SOUTH
			}
		} else {
			// u is horizontal: roll is which way local-up points
			switch(u) {
			case NORTH: roll = 0; break;
			case EAST: roll = 90; break;
			case SOUTH: roll = 180; break;
			default: roll = 270; break; // WEST
			}
		}
		Lib.LOG.info("[Gyro] updateAngles END pitch={} roll={} yaw={} time={}ms", 
			pitch, roll, yaw, (System.nanoTime() - start) / 1_000_000);
	}

	@Override
	public Item item() {
		return gyro;
	}

	@Override
	public boolean isMaster(int channel) {
		return true;
	}

	@Override
	public Object getHandler(int port) {
		return this;
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public void updateInput(int value, int rec) {}

	@Override
	public int analogOutput(Direction side) {
		Direction local = orient.inv().apply(side);
		switch(local) {
		case NORTH: return pitch;
		case EAST: return roll;
		case SOUTH: return yaw;
		default: return 0;
		}
	}

	@Override
	public Object[] stateInfo() {
		updateAngles();
		boolean sable = ModList.get().isLoaded("sable");
		return new Object[] {
			"state.rs_ctr2.gyro", pitch, roll, yaw, sable
		};
	}

	/**Sable runtime guard placeholder. Collision integration deferred. */
	public static boolean sableLoaded() {
		return ModList.get().isLoaded("sable");
	}
}