// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.compat;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconContext;
import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconPayload;
import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconSlots;
import io.github.bubba8587.bubbas_reworked_beacons.beacon.Payloads;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLink;
import io.github.bubba8587.bubbas_reworked_mobs.factory.Fabricators;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The Fabricator Heart in a Reworked Beacons beacon; the only class that touches the beacons API
 * (specs/mob-factory/running.md).
 */
public final class FabricatorBeaconPayload implements BeaconPayload {
	@Override
	public int priority() {
		return 10;
	}

	/** Corner particle colour. */
	@Override
	public int color(ItemStack stack) {
		BeaconPayload other = delegate(stack);
		return other != null ? other.color(stack) : 0x1F8A8A;
	}

	@Override
	public int power(ItemStack stack) {
		BeaconPayload other = delegate(stack);
		return other != null ? other.power(stack) : 1;
	}

	@Override
	public int requiredLevels(ItemStack stack) {
		BeaconPayload other = delegate(stack);
		return other != null ? other.requiredLevels(stack) : 1;
	}

	@Override
	public boolean accepts(ItemStack stack) {
		return FabricatorLink.isHeart(stack);
	}

	@Override
	public List<Component> describe(ItemStack stack, BeaconContext context) {
		BeaconPayload other = delegate(stack);
		if (other != null) {
			return other.describe(stack, context);
		}
		return List.of(
				Component.translatable("potion.withAmplifier", net.minecraft.world.effect.MobEffects.MINING_FATIGUE.value().getDisplayName(),
						Component.translatable("potion.potency.2")).withStyle(ChatFormatting.RED),
				net.minecraft.world.effect.MobEffects.WEAKNESS.value().getDisplayName().copy().withStyle(ChatFormatting.RED),
				net.minecraft.world.effect.MobEffects.SLOWNESS.value().getDisplayName().copy().withStyle(ChatFormatting.RED));
	}

	@Override
	public void apply(ServerLevel level, ItemStack stack, BeaconContext context) {
		boolean own = !fabricatorBeacon(level, context.pos());
		if (own) {
			for (LivingEntity e : context.livingEntities()) {
				if (e instanceof net.minecraft.server.level.ServerPlayer player) {
					io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(player, "beacon_payload_heart");
				}
			}
		}
		BeaconPayload other = delegate(stack);
		if (other != null) {
			other.apply(level, stack, context);
			return;
		}
		for (LivingEntity e : context.livingEntities()) {
			if (e instanceof Player player && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)) {
				Fabricators.applyDebuffs(player, context.effectDurationTicks());
			}
		}
	}

	private @Nullable BeaconPayload delegate(ItemStack stack) {
		for (BeaconPayload other : Payloads.all()) {
			if (other != this && other.accepts(stack)) {
				return other;
			}
		}
		return null;
	}

	/** One of a Fabricator's own two beacons. */
	private static boolean fabricatorBeacon(ServerLevel level, BlockPos pos) {
		return io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorSites.near(level, pos,
				io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorTuning.OWN_BEACON_SEARCH, false).stream()
				.anyMatch(site -> site.floorBeacon().equals(pos) || site.ceilingBeacon().equals(pos));
	}

	/** Loads the floor beacon (first time a Fabricator runs): the Infused Gems gem or a Fabricator Heart. */
	public static void placeItem(ServerLevel level, BlockPos floorBeacon, ItemStack item) {
		if (BeaconSlots.item(level, floorBeacon).isEmpty()) {
			BeaconSlots.setItem(level, floorBeacon, item);
		}
	}
}
