package cd4017be.rs_ctr2;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cd4017be.rs_ctr2.advancements.CircuitTestTrigger;
import cd4017be.rs_ctr2.advancements.TestLoader;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**@author CD4017BE */
@Mod(Main.ID)
public class Main {

	public static final String ID = "rs_ctr2";
	public static final Logger LOG = LogManager.getLogger(ID);
	public static final ConfigServer SERVER_CFG = new ConfigServer();
	public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(BuiltInRegistries.TRIGGER_TYPES, ID);
	public static final DeferredHolder<CriterionTrigger<?>, CircuitTestTrigger> CIRCUIT_TEST_CRIT
		= TRIGGERS.register("circuit_test", CircuitTestTrigger::new);

	public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATIVE_TAB = TABS.register("main", () ->
		CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.rs_ctr2"))
			.icon(() -> new ItemStack(Content.autocraft))
			.displayItems((params, output) -> {
				// blocks / block items
				output.accept(Content.autocraft);
				output.accept(Content.block_breaker);
				output.accept(Content.item_placer);
				output.accept(Content.pipe_controller);
				output.accept(Content.frame_controller);
				output.accept(Content.frame);
				output.accept(Content.access_pipe);
				output.accept(Content.circuit_tester);
				output.accept(Content.probe);
				output.accept(Content.screwdriver);
				// cables
				output.accept(Content.data_cable);
				output.accept(Content.power_cable);
				output.accept(Content.item_cable);
				output.accept(Content.fluid_cable);
				output.accept(Content.block_cable);
				// parts
				output.accept(Content.analog_in);
				output.accept(Content.logic_in);
				output.accept(Content.analog_out);
				output.accept(Content.logic_out);
				output.accept(Content.comp_in);
				output.accept(Content.power_io);
				output.accept(Content.item_io);
				output.accept(Content.fluid_io);
				output.accept(Content.block_io);
				output.accept(Content.splitter);
				output.accept(Content.power_splitter);
				output.accept(Content.item_splitter);
				output.accept(Content.fluid_splitter);
				output.accept(Content.block_splitter);
				output.accept(Content.not_gate);
				output.accept(Content.clock);
				output.accept(Content.constant);
				output.accept(Content.and_filter);
				output.accept(Content.const_inc);
				output.accept(Content.or_gate);
				output.accept(Content.and_gate);
				output.accept(Content.nor_gate);
				output.accept(Content.nand_gate);
				output.accept(Content.xor_gate);
				output.accept(Content.schmitt_trigger);
				output.accept(Content.delay);
				output.accept(Content.comparator);
				output.accept(Content.sr_latch);
				output.accept(Content.data_mux);
				output.accept(Content.clamp_gate);
				output.accept(Content.or_buffer);
				output.accept(Content.bit_shift);
				output.accept(Content.sum_gate);
				output.accept(Content.product_gate);
				output.accept(Content.division_gate);
				output.accept(Content.neg_gate);
				output.accept(Content.counter);
				output.accept(Content.mem_read);
				output.accept(Content.mem_write);
				output.accept(Content.transformer);
				output.accept(Content.item_mover);
				output.accept(Content.fluid_mover);
				output.accept(Content.item_filter);
				output.accept(Content.item_counter);
				output.accept(Content.item_dropper);
				output.accept(Content.fluid_filter);
				output.accept(Content.fluid_counter);
				output.accept(Content.power_counter);
				output.accept(Content.switcH);
				output.accept(Content.led);
				output.accept(Content.switch_array);
				output.accept(Content.led_array);
				output.accept(Content._7segment);
				output.accept(Content.bcd_converter);
				output.accept(Content.label);
				output.accept(Content.button);
				output.accept(Content.hardness_sensor);
				output.accept(Content.growth_sensor);
				output.accept(Content.gyro);
				output.accept(Content.data_send);
				output.accept(Content.data_recv);
				output.accept(Content.block_send);
				output.accept(Content.block_recv);
				output.accept(Content.battery);
				output.accept(Content.solarcell);
				output.accept(Content.memory);
				output.accept(Content.item_buffer);
				output.accept(Content.fluid_buffer);
			})
			.build()
	);

	public static ResourceLocation rl(String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	public Main(IEventBus modBus) {
		LOG.info("[RSCTR2] RedstoneControl2 loading (modid={})...", ID);
		SERVER_CFG.register("RedstoneControl2");
		TRIGGERS.register(modBus);
		TABS.register(modBus);
		NeoForge.EVENT_BUS.addListener(TestLoader::onAddReloadListener);
		LOG.info("[RSCTR2] RedstoneControl2 loaded (modid={})", ID);
	}
}
