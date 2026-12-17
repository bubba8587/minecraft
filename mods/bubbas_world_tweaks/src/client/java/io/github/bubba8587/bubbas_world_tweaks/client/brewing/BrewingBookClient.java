// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.brewing;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client-side state for the Brewing Stand recipe book: synced recipes, open toggle, active tab, and brewable filter. */
public final class BrewingBookClient {
	public enum Tab {
		ALL,
		POTIONS,
		MODDED
	}

	private static List<BrewingBook.Entry> entries = List.of();
	private static boolean open;
	private static Tab tab = Tab.ALL;
	private static boolean brewableOnly;

	private BrewingBookClient() {
	}

	public static void initialize() {
		ClientPlayNetworking.registerGlobalReceiver(BrewingBook.SyncPayload.TYPE, (payload, context) ->
				context.client().execute(() -> entries = List.copyOf(payload.entries())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> entries = List.of());
	}

	public static List<BrewingBook.Entry> entries() {
		return entries;
	}

	public static boolean isOpen() {
		return open;
	}

	public static void setOpen(boolean value) {
		open = value;
	}

	public static void toggleOpen() {
		open = !open;
	}

	public static Tab tab() {
		return tab;
	}

	public static void setTab(Tab value) {
		tab = value;
	}

	public static boolean isBrewableOnly() {
		return brewableOnly;
	}

	public static void toggleBrewableOnly() {
		brewableOnly = !brewableOnly;
	}
}
