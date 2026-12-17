// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.brewing;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.jspecify.annotations.Nullable;

/** Brewing Stand recipe book, client state: the synced catalog, open, tab and brewable filter. */
public final class BrewingBookClient {
	public enum Tab {
		ALL,
		POTIONS,
		MODDED
	}

	private static List<BrewingBook.Entry> entries = List.of();
	private static int version;
	private static boolean open;
	private static Tab tab = Tab.ALL;
	private static boolean brewableOnly;
	private static @Nullable BrewingBookPanel panel;

	private BrewingBookClient() {
	}

	public static void initialize() {
		ClientPlayNetworking.registerGlobalReceiver(BrewingBook.SyncPayload.TYPE, (payload, context) ->
				context.client().execute(() -> setEntries(payload.entries())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> setEntries(List.of()));
	}

	public static List<BrewingBook.Entry> entries() {
		return entries;
	}

	private static void setEntries(List<BrewingBook.Entry> value) {
		entries = List.copyOf(value);
		version++;
	}

	/** Bumped on every catalog sync, so an open book refreshes. */
	public static int version() {
		return version;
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

	/** The open Brewing Stand's book, if any (client tests read it). */
	public static @Nullable BrewingBookPanel panel() {
		return panel;
	}

	public static void setPanel(BrewingBookPanel value) {
		panel = value;
	}

	public static void clearPanel(BrewingBookPanel value) {
		if (panel == value) {
			panel = null;
		}
	}
}
