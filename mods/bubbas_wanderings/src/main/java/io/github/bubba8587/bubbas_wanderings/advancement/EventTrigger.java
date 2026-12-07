// dte:B15
package io.github.bubba8587.bubbas_wanderings.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import java.util.Optional;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.AABB;

/** Advancement trigger {@code bubbas_wanderings:event}: one string event key per moment. */
public final class EventTrigger extends SimpleCriterionTrigger<EventTrigger.Instance> {
	public static final EventTrigger INSTANCE = new EventTrigger();

	public static void register() {
		Registry.register(BuiltInRegistries.TRIGGER_TYPES, BubbasWanderings.id("event"), INSTANCE);
	}

	public static void award(ServerPlayer player, String event) {
		INSTANCE.trigger(player, i -> i.event().equals(event));
	}

	/** Server players only; a client-side player is ignored. */
	public static void award(Player player, String event) {
		if (player instanceof ServerPlayer serverPlayer) {
			award(serverPlayer, event);
		}
	}

	/** Every player inside an area (around a solved site). */
	public static void awardIn(ServerLevel level, AABB area, String event) {
		for (ServerPlayer player : level.getPlayers(p -> area.contains(p.position()))) {
			award(player, event);
		}
	}

	@Override
	public Codec<Instance> codec() {
		return Instance.CODEC;
	}

	public record Instance(Optional<Holder<LootItemCondition>> player, String event) implements SimpleCriterionTrigger.SimpleInstance {
		public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
				LootItemCondition.CODEC.optionalFieldOf("player").forGetter(Instance::player),
				Codec.STRING.fieldOf("event").forGetter(Instance::event)
		).apply(i, Instance::new));
	}
}
