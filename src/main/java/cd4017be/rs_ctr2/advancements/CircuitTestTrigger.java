package cd4017be.rs_ctr2.advancements;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.CriterionValidator;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.LootContext;

/**
 * @author CD4017BE */
public class CircuitTestTrigger implements CriterionTrigger<CircuitTestTrigger.Instance> {

	private final Map<PlayerAdvancements, Set<Listener<Instance>>> players = Maps.newIdentityHashMap();
	private final Map<PlayerAdvancements, Set<ResourceLocation>> active = Maps.newIdentityHashMap();

	@Override
	public Codec<Instance> codec() {
		return Instance.CODEC;
	}

	@Override
	public void addPlayerListener(PlayerAdvancements advancements, Listener<Instance> listener) {
		active.computeIfAbsent(advancements, k -> Sets.newHashSet())
		.add(listener.trigger().test);
		players.computeIfAbsent(advancements, k -> Sets.newHashSet()).add(listener);
	}

	@Override
	public void removePlayerListener(PlayerAdvancements advancements, Listener<Instance> listener) {
		active.computeIfPresent(advancements, (k, v) -> {
			v.remove(listener.trigger().test);
			return v.isEmpty() ? null : v;
		});
		players.computeIfPresent(advancements, (k, v) -> {
			v.remove(listener);
			return v.isEmpty() ? null : v;
		});
	}

	@Override
	public void removePlayerListeners(PlayerAdvancements advancements) {
		active.remove(advancements);
		players.remove(advancements);
	}

	public void trigger(ServerPlayer player, ResourceLocation test) {
		PlayerAdvancements advancements = player.getAdvancements();
		Set<Listener<Instance>> listeners = players.get(advancements);
		if (listeners == null || listeners.isEmpty()) return;
		LootContext ctx = EntityPredicate.createContext(player, player);
		List<Listener<Instance>> matched = new ArrayList<>();
		for (Listener<Instance> listener : listeners) {
			Instance inst = listener.trigger();
			if (inst.matches(test) && inst.player.map(p -> p.matches(ctx)).orElse(true))
				matched.add(listener);
		}
		for (Listener<Instance> listener : matched)
			listener.run(advancements);
	}

	public Set<ResourceLocation> getActive(ServerPlayer player) {
		return active.get(player.getAdvancements());
	}

	public static class Instance implements CriterionTriggerInstance {

		public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
			EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
			ResourceLocation.CODEC.optionalFieldOf("test").forGetter(Instance::test)
		).apply(i, Instance::new));

		public final Optional<ContextAwarePredicate> player;
		public final ResourceLocation test;

		public Instance(Optional<ContextAwarePredicate> player, Optional<ResourceLocation> test) {
			this.player = player;
			this.test = test.orElse(null);
		}

		public Optional<ContextAwarePredicate> player() {
			return player;
		}

		public Optional<ResourceLocation> test() {
			return Optional.ofNullable(test);
		}

		@Override
		public void validate(CriterionValidator validator) {
			validator.validateEntity(player, ".player");
		}

		public boolean matches(ResourceLocation test) {
			return this.test == null || this.test.equals(test);
		}

	}

}
