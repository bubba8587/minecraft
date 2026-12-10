// dte:C4,B16
package io.github.bubba8587.bubbas_infused_gems.client;

import java.util.Arrays;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import io.github.bubba8587.bubbas_infused_gems.BubbasInfusedGems;
import io.github.bubba8587.bubbas_infused_gems.effect.GemBeacons;
import io.github.bubba8587.bubbas_infused_gems.effect.GemEntity;
import io.github.bubba8587.bubbas_infused_gems.effect.GemTotals;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

public class BubbasInfusedGemsClient implements ClientModInitializer {
	/** The local player's armor last time its gem totals were computed. */
	private static final ItemStack[] LAST_ARMOR = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
	private static LocalPlayer lastPlayer;
	private static java.util.List<GemBeacons.Received> lastBeacon;
	private static int lastLiveBeacons;

	@Override
	public void onInitializeClient() {
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, BubbasInfusedGems.id("gem_color"), GemColorSource.MAP_CODEC);
		// The local player moves on the client
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			LocalPlayer player = mc.player;
			if (player == null) {
				if (lastPlayer != null) {
					lastPlayer = null;
					lastBeacon = null;
					lastLiveBeacons = 0;
					Arrays.fill(LAST_ARMOR, ItemStack.EMPTY);
				}
				return;
			}
			boolean changed = player != lastPlayer;
			lastPlayer = player;
			for (int i = 0; i < 4; i++) {
				ItemStack now = player.getItemBySlot(GemTotals.ARMOR[i]);
				if (!ItemStack.matches(now, LAST_ARMOR[i])) {
					LAST_ARMOR[i] = now.copy();
					changed = true;
				}
			}
			// Gems from Reworked Beacons arrive as a synced attachment
			var beacon = player.getAttached(io.github.bubba8587.bubbas_infused_gems.registry.ModAttachments.BEACON_GEMS);
			int live = 0;
			if (beacon != null) {
				long now = player.level().getGameTime();
				for (int i = 0; i < beacon.size(); i++) {
					if (beacon.get(i).until() > now) {
						live++;
					}
				}
			}
			if (beacon != lastBeacon || live != lastLiveBeacons) {
				lastBeacon = beacon;
				lastLiveBeacons = live;
				changed = true;
			}
			if (changed) {
				((GemEntity) player).bubbas$setWornGems(GemTotals.ofArmor(player));
			}
		});
	}
}
