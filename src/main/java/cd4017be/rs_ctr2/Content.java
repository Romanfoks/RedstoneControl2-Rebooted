package cd4017be.rs_ctr2;

import static cd4017be.lib.block.BlockTE.flags;
import static cd4017be.lib.property.PropertyOrientation.HOR_AXIS;
import static cd4017be.rs_ctr2.Main.*;

import java.util.function.Supplier;

import cd4017be.api.grid.port.*;
import cd4017be.rs_ctr2.block.AccessPipe;
import cd4017be.rs_ctr2.container.*;
import cd4017be.rs_ctr2.container.gui.GuiRAM;
import cd4017be.rs_ctr2.item.*;
import cd4017be.rs_ctr2.part.*;
import cd4017be.rs_ctr2.render.FrameRenderer;
import cd4017be.rs_ctr2.tileentity.*;
import cd4017be.lib.block.BlockTE;
import cd4017be.lib.block.OrientedBlock;
import cd4017be.lib.item.DocumentedBlockItem;
import cd4017be.lib.item.DocumentedItem;
import cd4017be.lib.part.OrientedPart;
import cd4017be.lib.templates.BaseSound;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**Registers all added game content. */
@EventBusSubscriber(modid = Main.ID, bus = EventBusSubscriber.Bus.MOD)
public class Content {

	// blocks:
	public static OrientedBlock<AutoCrafter> AUTOCRAFT;
	public static OrientedBlock<BlockBreaker> BLOCK_BREAKER;
	public static OrientedBlock<ItemPlacer> ITEM_PLACER;
	public static OrientedBlock<PipeController> PIPE_CONTROLLER;
	public static OrientedBlock<FrameController> FRAME_CONTROLLER;
	public static AccessPipe ACCESS_PIPE;
	public static BlockTE<Frame> FRAME;
	public static OrientedBlock<CircuitTester> CIRCUIT_TESTER;

	// items:
	public static DocumentedBlockItem
	autocraft, block_breaker, item_placer,
	pipe_controller, frame_controller;
	public static DocumentedBlockItem frame, access_pipe;
	public static DocumentedBlockItem circuit_tester;

	public static SignalProbeItem probe;
	public static ScrewdriverItem screwdriver;
	public static CableItem
	data_cable, power_cable, item_cable, fluid_cable, block_cable;
	public static OrientedPartItem<?>
	analog_in, logic_in, analog_out, logic_out,
	comp_in, power_io, item_io, fluid_io, block_io,
	splitter, power_splitter, item_splitter, fluid_splitter, block_splitter,
	not_gate, clock, constant, and_filter, const_inc,
	or_gate, and_gate, nor_gate, nand_gate,
	xor_gate, schmitt_trigger, delay, comparator,
	sr_latch, data_mux, clamp_gate, or_buffer,
	bit_shift, sum_gate, product_gate, division_gate,
	neg_gate, counter, mem_read, mem_write,
	transformer, item_mover, fluid_mover,
	item_filter, item_counter, item_dropper,
	fluid_filter, fluid_counter, power_counter,
	switcH, led, switch_array, led_array,
	_7segment, bcd_converter, label, button,
	hardness_sensor, growth_sensor, gyro;
	public static WirelessItem
	data_send, data_recv, block_send, block_recv;
	public static MultiblockItem<Battery> battery;
	public static MultiblockItem<SolarCell> solarcell;
	public static MultiblockItem<Memory> memory;
	public static MultiblockItem<ItemBuffer> item_buffer;
	public static MultiblockItem<FluidBuffer> fluid_buffer;

	// containers:
	public static MenuType<ContainerConstant> cONSTANT;
	public static MenuType<ContainerBitShuffle> bIT_SHUFFLE;
	public static MenuType<ContainerAutoCraft> aUTOCRAFT;
	public static MenuType<ContainerMemory> mEMORY;
	public static MenuType<ContainerItemPlacer> iTEM_PLACER;
	public static MenuType<ContainerItemFilter> iTEM_FILTER;
	public static MenuType<ContainerItemBuffer> iTEM_BUFFER;
	public static MenuType<ContainerLabel> lABEL;
	public static MenuType<ContainerButton> bUTTON;
	public static MenuType<ContainerCircuitTest> cIRCUIT_TESTER;

	//sounds:
	public static BaseSound SWITCH_FLIp, BUTTON_PRESs, BUTTON_RELEASe;

	@SubscribeEvent
	public static void registerBlocks(RegisterEvent ev) {
		ev.register(Registries.BLOCK, helper -> {
			Properties p = Properties.of().mapColor(MapColor.STONE).strength(1.5F).requiresCorrectToolForDrops();
			AUTOCRAFT = new OrientedBlock<>(p, flags(AutoCrafter.class), HOR_AXIS);
			BLOCK_BREAKER = new OrientedBlock<>(p, flags(BlockBreaker.class), HOR_AXIS);
			ITEM_PLACER = new OrientedBlock<>(p, flags(ItemPlacer.class), HOR_AXIS);
			PIPE_CONTROLLER = new OrientedBlock<>(p, flags(PipeController.class), HOR_AXIS);
			FRAME_CONTROLLER = new OrientedBlock<>(p, flags(FrameController.class), HOR_AXIS);
			ACCESS_PIPE = new AccessPipe(Properties.ofFullCopy(Blocks.OBSIDIAN));
			FRAME = new BlockTE<>(p, flags(Frame.class));
			CIRCUIT_TESTER = new OrientedBlock<>(p, flags(CircuitTester.class), HOR_AXIS);
			helper.register(rl("autocraft"), AUTOCRAFT);
			helper.register(rl("block_breaker"), BLOCK_BREAKER);
			helper.register(rl("item_placer"), ITEM_PLACER);
			helper.register(rl("pipe_controller"), PIPE_CONTROLLER);
			helper.register(rl("frame_controller"), FRAME_CONTROLLER);
			helper.register(rl("access_pipe"), ACCESS_PIPE);
			helper.register(rl("frame"), FRAME);
			helper.register(rl("circuit_tester"), CIRCUIT_TESTER);
		});
	}

	@SubscribeEvent
	public static void registerItems(RegisterEvent ev) {
		ev.register(Registries.ITEM, helper -> {
			Item.Properties rs = new Item.Properties();
			Item.Properties p = new Item.Properties();
			autocraft = new DocumentedBlockItem(AUTOCRAFT, p);
			block_breaker = new DocumentedBlockItem(BLOCK_BREAKER, p);
			item_placer = new DocumentedBlockItem(ITEM_PLACER, p);
			pipe_controller = new DocumentedBlockItem(PIPE_CONTROLLER, p);
			frame_controller = new DocumentedBlockItem(FRAME_CONTROLLER, p);
			access_pipe = new DocumentedBlockItem(ACCESS_PIPE, p);
			frame = new DocumentedBlockItem(FRAME, p);
			circuit_tester = new DocumentedBlockItem(CIRCUIT_TESTER, p);
			probe = new SignalProbeItem(new Item.Properties().stacksTo(1));
			screwdriver = new ScrewdriverItem(new Item.Properties().stacksTo(1));
			data_cable = new CableItem(rs, ISignalReceiver.TYPE_ID);
			power_cable = new CableItem(rs, IEnergyAccess.TYPE_ID);
			item_cable = new CableItem(rs, IInventoryAccess.TYPE_ID);
			fluid_cable = new CableItem(rs, IFluidAccess.TYPE_ID);
			block_cable = new CableItem(rs, IBlockSupplier.TYPE_ID);
			analog_in = orientedPart(AnalogIn::new); logic_in = orientedPart(LogicIn::new);
			comp_in = orientedPart(ComparatorIn::new); analog_out = orientedPart(AnalogOut::new);
			logic_out = orientedPart(LogicOut::new); power_io = orientedPart(PowerIO::new);
			item_io = orientedPart(ItemIO::new); fluid_io = orientedPart(FluidIO::new); block_io = orientedPart(BlockIO::new);
			splitter = orientedPart(Splitter::new); power_splitter = orientedPart(SplitterP::new);
			item_splitter = orientedPart(SplitterI::new); fluid_splitter = orientedPart(SplitterF::new);
			block_splitter = orientedPart(SplitterB::new);
			not_gate = orientedPart(NotGate::new); clock = orientedPart(Clock::new); constant = orientedPart(Constant::new);
			and_filter = orientedPart(BitShuffle::new); const_inc = orientedPart(ConstInc::new);
			or_gate = orientedPart(OrGate::new); and_gate = orientedPart(AndGate::new);
			nor_gate = orientedPart(NorGate::new); nand_gate = orientedPart(NandGate::new);
			xor_gate = orientedPart(XorGate::new); schmitt_trigger = orientedPart(SchmittTrigger::new);
			delay = orientedPart(Delay::new); comparator = orientedPart(Comparator::new);
			sr_latch = orientedPart(SRLatch::new); data_mux = orientedPart(DataMux::new);
			clamp_gate = orientedPart(ClampGate::new); or_buffer = orientedPart(OrBuffer::new);
			bit_shift = orientedPart(BitShift::new); sum_gate = orientedPart(SumGate::new);
			product_gate = orientedPart(MultiplyGate::new); division_gate = orientedPart(DivisionGate::new);
			neg_gate = orientedPart(Negate::new); counter = orientedPart(Counter::new);
			mem_read = orientedPart(MemRead::new); mem_write = orientedPart(MemWrite::new);
			transformer = orientedPart(Transformer::new); item_mover = orientedPart(ItemMover::new);
			fluid_mover = orientedPart(FluidMover::new);
			item_filter = orientedPart(ItemFilter::new); item_counter = orientedPart(ItemCounter::new); item_dropper = orientedPart(ItemDropper::new);
			fluid_filter = orientedPart(FluidFilter::new); fluid_counter = orientedPart(FluidCounter::new); power_counter = orientedPart(EnergyCounter::new);
			label = orientedPart(Label::new); button = orientedPart(Button::new);
			switcH = orientedPart(Switch::new); led = orientedPart(LED::new);
			switch_array = orientedPart(SwitchArray::new); led_array = orientedPart(LEDArray::new);
			_7segment = orientedPart(_7Segment::new); bcd_converter = orientedPart(BCDConverter::new);
			hardness_sensor = orientedPart(HardnessSensor::new); growth_sensor = orientedPart(GrowthSensor::new);
			gyro = orientedPart(Gyro::new);
			data_send = new WirelessItem(p, null, ISignalReceiver.TYPE_ID);
			data_recv = data_send.pair;
			block_send = new WirelessItem(p, null, IBlockSupplier.TYPE_ID);
			block_recv = block_send.pair;
			battery = new MultiblockItem<>(p, Battery::new);
			solarcell = new MultiblockItem<>(p, SolarCell::new);
			memory = new MultiblockItem<>(p, Memory::new);
			item_buffer = new MultiblockItem<>(p, ItemBuffer::new);
			fluid_buffer = new MultiblockItem<>(p, FluidBuffer::new);

			helper.register(rl("autocraft"), autocraft);
			helper.register(rl("block_breaker"), block_breaker);
			helper.register(rl("item_placer"), item_placer);
			helper.register(rl("pipe_controller"), pipe_controller);
			helper.register(rl("frame_controller"), frame_controller);
			helper.register(rl("access_pipe"), access_pipe);
			helper.register(rl("frame"), frame);
			helper.register(rl("circuit_tester"), circuit_tester);
			helper.register(rl("probe"), probe);
			helper.register(rl("screwdriver"), screwdriver);
			helper.register(rl("data_cable"), data_cable);
			helper.register(rl("power_cable"), power_cable);
			helper.register(rl("item_cable"), item_cable);
			helper.register(rl("fluid_cable"), fluid_cable);
			helper.register(rl("block_cable"), block_cable);
			reg(helper, "analog_in", analog_in); reg(helper, "logic_in", logic_in);
			reg(helper, "comp_in", comp_in); reg(helper, "analog_out", analog_out);
			reg(helper, "logic_out", logic_out); reg(helper, "power_io", power_io);
			reg(helper, "item_io", item_io); reg(helper, "fluid_io", fluid_io); reg(helper, "block_io", block_io);
			reg(helper, "splitter", splitter); reg(helper, "power_splitter", power_splitter);
			reg(helper, "item_splitter", item_splitter); reg(helper, "fluid_splitter", fluid_splitter); reg(helper, "block_splitter", block_splitter);
			reg(helper, "not_gate", not_gate); reg(helper, "clock", clock); reg(helper, "constant", constant);
			reg(helper, "and_filter", and_filter); reg(helper, "const_inc", const_inc);
			reg(helper, "or_gate", or_gate); reg(helper, "and_gate", and_gate); reg(helper, "nor_gate", nor_gate); reg(helper, "nand_gate", nand_gate);
			reg(helper, "xor_gate", xor_gate); reg(helper, "schmitt_trigger", schmitt_trigger);
			reg(helper, "delay", delay); reg(helper, "comparator", comparator);
			reg(helper, "sr_latch", sr_latch); reg(helper, "data_mux", data_mux);
			reg(helper, "clamp_gate", clamp_gate); reg(helper, "or_buffer", or_buffer);
			reg(helper, "bit_shift", bit_shift); reg(helper, "sum_gate", sum_gate);
			reg(helper, "product_gate", product_gate); reg(helper, "division_gate", division_gate);
			reg(helper, "neg_gate", neg_gate); reg(helper, "counter", counter);
			reg(helper, "mem_read", mem_read); reg(helper, "mem_write", mem_write);
			reg(helper, "transformer", transformer); reg(helper, "item_mover", item_mover); reg(helper, "fluid_mover", fluid_mover);
			reg(helper, "item_filter", item_filter); reg(helper, "item_counter", item_counter); reg(helper, "item_dropper", item_dropper);
			reg(helper, "fluid_filter", fluid_filter); reg(helper, "fluid_counter", fluid_counter); reg(helper, "power_counter", power_counter);
			reg(helper, "label", label); reg(helper, "button", button);
			reg(helper, "switch", switcH); reg(helper, "led", led);
			reg(helper, "switch_array", switch_array); reg(helper, "led_array", led_array);
			reg(helper, "_7segment", _7segment); reg(helper, "bcd_converter", bcd_converter);
			reg(helper, "hardness_sensor", hardness_sensor); reg(helper, "growth_sensor", growth_sensor);
			reg(helper, "gyro", gyro);
			helper.register(rl("data_send"), data_send);
			helper.register(rl("data_recv"), data_recv);
			helper.register(rl("block_send"), block_send);
			helper.register(rl("block_recv"), block_recv);
			helper.register(rl("battery"), battery);
			helper.register(rl("solarcell"), solarcell);
			helper.register(rl("memory"), memory);
			helper.register(rl("item_buffer"), item_buffer);
			helper.register(rl("fluid_buffer"), fluid_buffer);
			helper.register(rl("corerope1"), new DocumentedItem(p));
			helper.register(rl("corerope2"), new DocumentedItem(p));
		});
	}

	private static <T extends OrientedPart> OrientedPartItem<T> orientedPart(Supplier<T> factory) {
		return new OrientedPartItem<>(new Item.Properties(), factory);
	}
	private static void reg(RegisterEvent.RegisterHelper<Item> h, String id, Item item) { h.register(rl(id), item); }

	@SubscribeEvent
	public static void registerTileEntities(RegisterEvent ev) {
		ev.register(Registries.BLOCK_ENTITY_TYPE, helper -> {
			helper.register(rl("autocraft"), AUTOCRAFT.makeTEType("autocraft", (type, pos, state) -> new AutoCrafter(type, pos, state)));
			helper.register(rl("block_breaker"), BLOCK_BREAKER.makeTEType("block_breaker", (type, pos, state) -> new BlockBreaker(type, pos, state)));
			helper.register(rl("item_placer"), ITEM_PLACER.makeTEType("item_placer", (type, pos, state) -> new ItemPlacer(type, pos, state)));
			helper.register(rl("pipe_controller"), PIPE_CONTROLLER.makeTEType("pipe_controller", (type, pos, state) -> new PipeController(type, pos, state)));
			helper.register(rl("frame_controller"), FRAME_CONTROLLER.makeTEType("frame_controller", (type, pos, state) -> new FrameController(type, pos, state)));
			helper.register(rl("frame"), FRAME.makeTEType("frame", (type, pos, state) -> new Frame(type, pos, state)));
			helper.register(rl("circuit_tester"), CIRCUIT_TESTER.makeTEType("circuit_tester", (type, pos, state) -> new CircuitTester(type, pos, state)));
		});
	}

	@SubscribeEvent
	public static void registerContainers(RegisterEvent ev) {
		ev.register(Registries.MENU, helper -> {
			cONSTANT = IMenuTypeExtension.create(ContainerConstant::new); helper.register(rl("constant"), cONSTANT);
			bIT_SHUFFLE = IMenuTypeExtension.create(ContainerBitShuffle::new); helper.register(rl("bit_shuffle"), bIT_SHUFFLE);
			aUTOCRAFT = IMenuTypeExtension.create(ContainerAutoCraft::new); helper.register(rl("autocraft"), aUTOCRAFT);
			mEMORY = IMenuTypeExtension.create(ContainerMemory::new); helper.register(rl("memory"), mEMORY);
			iTEM_PLACER = IMenuTypeExtension.create(ContainerItemPlacer::new); helper.register(rl("item_placer"), iTEM_PLACER);
			iTEM_FILTER = IMenuTypeExtension.create(ContainerItemFilter::new); helper.register(rl("item_filter"), iTEM_FILTER);
			iTEM_BUFFER = IMenuTypeExtension.create(ContainerItemBuffer::new); helper.register(rl("item_buffer"), iTEM_BUFFER);
			lABEL = IMenuTypeExtension.create(ContainerLabel::new); helper.register(rl("label"), lABEL);
			bUTTON = IMenuTypeExtension.create(ContainerButton::new); helper.register(rl("button"), bUTTON);
			cIRCUIT_TESTER = IMenuTypeExtension.create(ContainerCircuitTest::new); helper.register(rl("circuit_tester"), cIRCUIT_TESTER);
		});
	}

	@SubscribeEvent
	public static void registerSounds(RegisterEvent ev) {
		ev.register(Registries.SOUND_EVENT, helper -> {
			SWITCH_FLIp = new BaseSound(rl("switch_flip"));
			BUTTON_PRESs = new BaseSound(rl("button_press"));
			BUTTON_RELEASe = new BaseSound(rl("button_release"));
			helper.register(rl("switch_flip"), SWITCH_FLIp.event);
			helper.register(rl("button_press"), BUTTON_PRESs.event);
			helper.register(rl("button_release"), BUTTON_RELEASe.event);
		});
	}

	@SubscribeEvent
	@OnlyIn(Dist.CLIENT)
	public static void registerScreens(RegisterMenuScreensEvent ev) {
		ev.register(cONSTANT, ContainerConstant::setupGui);
		ev.register(bIT_SHUFFLE, ContainerBitShuffle::setupGui);
		ev.register(aUTOCRAFT, ContainerAutoCraft::setupGui);
		ev.register(mEMORY, GuiRAM::new);
		ev.register(iTEM_PLACER, ContainerItemPlacer::setupGui);
		ev.register(iTEM_FILTER, ContainerItemFilter::setupGui);
		ev.register(iTEM_BUFFER, ContainerItemBuffer::setupGui);
		ev.register(lABEL, ContainerLabel::setupGui);
		ev.register(bUTTON, ContainerButton::setupGui);
		ev.register(cIRCUIT_TESTER, ContainerCircuitTest::setupGui);
	}

	@SubscribeEvent
	@OnlyIn(Dist.CLIENT)
	public static void registerClientExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent ev) {
		ev.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
			private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer;
			@Override
			public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
				//called on every item render, so create the renderer only once
				if (renderer == null) {
					net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
					renderer = new cd4017be.rs_ctr2.render.SignalProbeRenderer(
						mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
				}
				return renderer;
			}
		}, probe);
	}

	@SubscribeEvent
	@OnlyIn(Dist.CLIENT)
	public static void setupClient(FMLClientSetupEvent ev) {
		BlockEntityRenderers.register(FRAME_CONTROLLER.tileType, FrameRenderer::new);
	}

	@SubscribeEvent
	@OnlyIn(Dist.CLIENT)
	public static void registerModels(ModelEvent.RegisterAdditional ev) {
		ev.register(ModelResourceLocation.standalone(cd4017be.rs_ctr2.render.SignalProbeRenderer.baseModel(probe)));
		for (ResourceLocation loc : Cable.MODELS)
			if (loc != null) ev.register(ModelResourceLocation.standalone(loc));
		ev.register(ModelResourceLocation.standalone(Battery.MODEL));
		ev.register(ModelResourceLocation.standalone(Main.rl("gyro")));
		ev.register(ModelResourceLocation.inventory(Main.rl("gyro")));
		ev.register(ModelResourceLocation.standalone(SolarCell.MODEL));
		ev.register(ModelResourceLocation.standalone(Memory.MODEL));
		ev.register(ModelResourceLocation.standalone(ItemBuffer.MODEL));
		ev.register(ModelResourceLocation.standalone(FluidBuffer.MODEL));
		ev.register(ModelResourceLocation.standalone(Label.MODEL));
		ev.register(ModelResourceLocation.standalone(Switch.BASE));
		ev.register(ModelResourceLocation.standalone(Switch.OFF));
		ev.register(ModelResourceLocation.standalone(Switch.ON));
		ev.register(ModelResourceLocation.standalone(LED.LED));
		ev.register(ModelResourceLocation.standalone(Button.OFF));
		ev.register(ModelResourceLocation.standalone(Button.ON));
		for (int i = 0; i < 4; i++) {
			ev.register(ModelResourceLocation.standalone(Main.rl("part/switch_array" + i)));
			ev.register(ModelResourceLocation.standalone(Main.rl("part/_7segment" + i)));
		}
		for (int i = 0; i < 16; i++)
			ev.register(ModelResourceLocation.standalone(_7Segment.MODELS[i] = Main.rl("part/7seg" + Integer.toHexString(i))));
	}
}
