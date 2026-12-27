package cd4017be.rs_ctr2.tileentity;

import static cd4017be.api.grid.port.ISignalReceiver.NOP;
import static cd4017be.api.grid.port.ISignalReceiver.TYPE_ID;
import static cd4017be.lib.network.Sync.GUI;
import static cd4017be.lib.network.Sync.SAVE;
import static cd4017be.lib.network.Sync.Type.I8;
import static cd4017be.lib.part.OrientedPart.port;
import static cd4017be.lib.tick.GateUpdater.GATE_UPDATER;
import static net.minecraft.core.Direction.SOUTH;

import java.util.Set;

import cd4017be.api.grid.ExtGridPorts;
import cd4017be.api.grid.port.ISignalReceiver;
import cd4017be.lib.block.BlockTE.ITEInteract;
import cd4017be.lib.container.IUnnamedContainerProvider;
import cd4017be.lib.network.Sync;
import cd4017be.lib.tick.IGate;
import cd4017be.lib.util.Orientation;
import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.advancements.CircuitTest;
import cd4017be.rs_ctr2.container.ContainerCircuitTest;
import it.unimi.dsi.fastutil.bytes.ByteArrays;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * @author CD4017BE */
public class CircuitTester extends Machine
implements IGate, IUnnamedContainerProvider, ITEInteract {

	public CircuitTest test;
	ISignalReceiver[] out = {NOP, NOP, NOP, NOP};
	@Sync(to = SAVE|GUI, type = I8)
	public int lat = 5, intv = 5;
	@Sync(to = SAVE|GUI)
	public int inX, inY, t = -1, err;
	@Sync(to = GUI)
	public short rows() {return (short)(test == null ? 0 : test.rows());}
	@Sync(to = GUI)
	public byte[] header() {return test == null ? ByteArrays.EMPTY_ARRAY : test.columns;}
	@Sync(to = GUI)
	public String name() {return test == null ? "" : test.name;}
	@Sync public byte[] perm = ByteArrays.EMPTY_ARRAY;

	public CircuitTester(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public ISignalReceiver getHandler(int port) {
		return port == 4 ? (v, r) -> inX = v
			: port == 5 ? (v, r) -> inY = v
			: null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		if (port < 4) out[port] = ISignalReceiver.of(handler);
	}

	@Override
	protected void init(ExtGridPorts ports, Orientation o) {
		ports.createPort(port(o, 0x30, SOUTH, TYPE_ID), true, true);
		ports.createPort(port(o, 0x31, SOUTH, TYPE_ID), true, true);
		ports.createPort(port(o, 0x32, SOUTH, TYPE_ID), true, true);
		ports.createPort(port(o, 0x33, SOUTH, TYPE_ID), true, true);
		ports.createPort(port(o, 0x34, SOUTH, TYPE_ID), false, true);
		ports.createPort(port(o, 0x37, SOUTH, TYPE_ID), false, true);
	}

	@Override
	public boolean evaluate() {
		if (unloaded || t < 0 || test == null) return false;
		int i = t - lat - 1;
		if (i >= 0 && i % intv == 0) {
			int i0 = i / intv;
			i = i0 * test.columns();
			int[] val = test.values;
			if (i >= val.length) {
				t = err == 0 ? -2 : -3;
				return false;
			}
			i = permute(i0);
			byte[] col = test.columns;
			for (int j = 0; j < col.length; j++, i++) {
				int xy;
				switch(col[j] & 0xff) {
				case 4: xy = inX; break;
				case 5: xy = inY; break;
				default: continue;
				}
				val[i + 1] = xy;
				if (val[i] != xy) err++;
			}
		}
		return true;
	}

	@Override
	public void latchOut() {
		if (t % intv == 0 && test != null) {
			int i0 = t / intv;
			int i = i0 * test.columns();
			int[] val = test.values;
			if (i < val.length) {
				i = permute(i0);
				byte[] col = test.columns;
				for (int j = 0; j < col.length; j++, i++) {
					int k = col[j] & 0xff;
					if (k < 4) out[k].updateInput(val[i]);
				}
			}
		}
		t++;
		GATE_UPDATER.add(this);
	}

	public int permute(int i) {
		return (i < perm.length ? perm[i] & 0xff : i) * (test == null ? 0 : test.columns());
	}

	public void setTest(String id) {
		test = CircuitTest.TESTS.get(ResourceLocation.tryParse(id));
		t = -1;
		perm = ByteArrays.EMPTY_ARRAY;
		clientDirty(true);
	}

	public void startStop(ServerPlayer sender) {
		if (test == null || t >= 0) t = -1;
		else if (t == -2) Main.CIRCUIT_TEST_CRIT.get().trigger(sender, test.id);
		else {
			t = 0;
			err = 0;
			if (test.shuffle) {
				int r = test.rows();
				byte[] perm = this.perm;
				if (perm.length != r) {
					this.perm = perm = new byte[r];
					for (int i = 0; i < r; i++)
						perm[i] = (byte)i;
				}
				RandomSource rand = level.random;
				for (int i = r - 1; i > 0; i--) {
					int j = rand.nextInt(i + 1);
					byte tmp = perm[i];
					perm[i] = perm[j];
					perm[j] = tmp;
				}
			} else perm = ByteArrays.EMPTY_ARRAY;
			GATE_UPDATER.add(this);
		}
	}

	public void setInterval(int dt) {
		intv = Math.max(1, dt);
		t = -1;
	}

	public void setLatency(int dt) {
		lat = Math.max(0, dt);
		t = -1;
	}

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (hit.getDirection() == orientation().b)
			return InteractionResult.PASS;
		if (player instanceof ServerPlayer spe) {
			spe.openMenu(this, pkt -> {
				CircuitTest[] tests = CircuitTest.SORTED;
				Set<ResourceLocation> active = Main.CIRCUIT_TEST_CRIT.get().getActive(spe);
				pkt.writeVarInt(tests.length);
				for (CircuitTest test : tests) {
					pkt.writeUtf(test.id.toString());
					pkt.writeUtf(test.name);
					pkt.writeBoolean(active != null && active.contains(test.id));
				}
			});
		}
		return InteractionResult.sidedSuccess(level != null && level.isClientSide);
	}

	@Override
	public void onClicked(Player player) {}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new ContainerCircuitTest(id, inv, this, this);
	}

	@Override
	public void storeState(CompoundTag nbt, int mode) {
		if ((mode & SAVE) != 0 && test != null)
			nbt.putString("test", test.id.toString());
		super.storeState(nbt, mode);
	}

	@Override
	public void loadState(CompoundTag nbt, int mode) {
		if ((mode & SAVE) != 0)
			test = CircuitTest.TESTS.get(ResourceLocation.tryParse(nbt.getString("test")));
		super.loadState(nbt, mode);
	}

}
