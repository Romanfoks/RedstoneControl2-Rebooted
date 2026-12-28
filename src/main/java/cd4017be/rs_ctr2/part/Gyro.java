package cd4017be.rs_ctr2.part;

import static cd4017be.rs_ctr2.Content.gyro;

import cd4017be.lib.network.Sync;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;

/**
 * Gyroscope microblock: reads its own orientation as tilt angles (pitch, roll, yaw).
 * Does not stabilize anything - just reports the current angle.
 * Sable integration is guarded by {@code ModList.get().isLoaded("sable")};
 * collision integration is deferred.
 * @author CD4017BE */
public class Gyro extends OrientedPart implements IProbeInfo {

	@Sync public int pitch, roll, yaw;

	public Gyro() {
		super(0);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		updateAngles();
	}

	@Override
	protected void onAxisRotate(int o, int steps, Direction axis, int dx, int dy, int dz) {
		super.onAxisRotate(o, steps, axis, dx, dy, dz);
		updateAngles();
	}

	private void updateAngles() {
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
	}

	@Override
	public Item item() {
		return gyro;
	}

	@Override
	public boolean isMaster(int port) {
		return false;
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public Object[] stateInfo() {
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
