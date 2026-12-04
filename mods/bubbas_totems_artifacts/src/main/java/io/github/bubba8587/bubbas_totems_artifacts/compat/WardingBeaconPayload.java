// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.compat;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.warding.Wards;
import io.github.bubba8587.bubbas_totems_artifacts.warding.WardingTuning;
import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconContext;
import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** Totem of Warding in a Reworked Beacons beacon: the area becomes a ward (specs/totems-artifacts/warding.md). */
public final class WardingBeaconPayload implements BeaconPayload {
	/** Pyramid layers at which the ward also keeps sleepers asleep. */
	public static final int SLEEP_LEVELS = 4;

	/** Corner particle colour. */
	@Override
	public int color(ItemStack stack) {
		return 0x9B6BE8;
	}

	@Override
	public boolean accepts(ItemStack stack) {
		return stack.is(ModItems.TOTEM_OF_WARDING);
	}

	@Override
	public List<Component> describe(ItemStack stack, BeaconContext context) {
		List<Component> out = new ArrayList<>();
		out.add(Component.translatable("beacon.bubbas_totems_artifacts.ward").withStyle(ChatFormatting.BLUE));
		// The sleepers line only means something with Bubba's Reworked Mobs installed (its sleeping undead).
		if (SleeperHook.get() != SleeperHook.NONE) {
			out.add(Component.translatable(context.levels() >= SLEEP_LEVELS ? "beacon.bubbas_totems_artifacts.ward_sleepers"
					: "beacon.bubbas_totems_artifacts.ward_sleepers_needs").withStyle(context.levels() >= SLEEP_LEVELS ? ChatFormatting.BLUE : ChatFormatting.GRAY));
		}
		return out;
	}

	@Override
	public void apply(ServerLevel level, ItemStack stack, BeaconContext context) {
		Wards.put(level, context.pos(), context.area(), context.levels() >= SLEEP_LEVELS,
				WardingTuning.WARD_DEFAULT_LIFETIME_TICKS);
		io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.awardIn(level, context.area(), "beacon_warding");
	}
}
