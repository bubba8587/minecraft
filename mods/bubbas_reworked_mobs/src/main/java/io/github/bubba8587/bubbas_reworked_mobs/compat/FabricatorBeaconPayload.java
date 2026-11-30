// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.compat;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconContext;
import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconPayload;
import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconSlots;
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

/**
 * The Fabricator Heart in a Bubba's Reworked Beacons beacon (specs/mob-factory/README.md, F7): every player in the beacon's
 * area (a Fabricator's paired box) gets Mining Fatigue III, Weakness and Slowness, so tunnelling in is slow. The only
 * class that touches the beacons API, loaded only through its entrypoint (so only with that mod installed).
 */
public final class FabricatorBeaconPayload implements BeaconPayload {
	/** Corner particle colour. */
	@Override
	public int color(ItemStack stack) {
		return 0x1F8A8A;
	}

	@Override
	public boolean accepts(ItemStack stack) {
		return FabricatorLink.isHeart(stack);
	}

	@Override
	public List<Component> describe(ItemStack stack, BeaconContext context) {
		return List.of(Component.literal("Mining Fatigue III").withStyle(ChatFormatting.RED),
				Component.literal("Weakness").withStyle(ChatFormatting.RED),
				Component.literal("Slowness").withStyle(ChatFormatting.RED));
	}

	@Override
	public void apply(ServerLevel level, ItemStack stack, BeaconContext context) {
		for (LivingEntity e : context.livingEntities()) {
			if (e instanceof Player player && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)) {
				Fabricators.applyDebuffs(player, context.effectDurationTicks());
			}
		}
	}

	/** Loads the floor beacon (first time a Fabricator runs): the Infused Gems gem or a Fabricator Heart. */
	public static void placeItem(ServerLevel level, BlockPos floorBeacon, ItemStack item) {
		if (BeaconSlots.item(level, floorBeacon).isEmpty()) {
			BeaconSlots.setItem(level, floorBeacon, item);
		}
	}
}
