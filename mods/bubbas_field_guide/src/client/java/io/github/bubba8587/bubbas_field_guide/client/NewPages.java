package io.github.bubba8587.bubbas_field_guide.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuideTuning;
import io.github.bubba8587.bubbas_field_guide.book.SeenPages;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The new-page cue (specs/field-guide-mod.md "New-page cue"): the pause button's unread pip, from the pages seen in the book
 * per world or server (kept in the config folder), and a quiet page-turn when a page first opens in play.
 */
public final class NewPages {
	private static final Logger LOGGER = LogUtils.getLogger();
	public static final String FILE = "bubbas_field_guide_seen_pages.json";
	private static @Nullable SeenPages seen;
	/** Pages open at the last advancement update this connection, or null before the first. */
	private static @Nullable Set<String> heard;
	/** Page sounds played since the game started. */
	private static int cues;

	private NewPages() {
	}

	static void register() {
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> heard = null);
	}

	/** After the client applies an advancement update: a reset (joining, /reload) only notes what's open; otherwise new pages sound. */
	public static void afterUpdate(Minecraft mc, boolean reset) {
		Set<String> now = open(mc);
		Set<String> before = heard;
		heard = now;
		if (reset || before == null) {
			return;
		}
		if (!SeenPages.newlyOpen(before, now).isEmpty()) {
			cues++;
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, BubbasFieldGuideTuning.NEW_PAGE_PITCH,
					BubbasFieldGuideTuning.NEW_PAGE_VOLUME));
		}
	}

	/** Page sounds played since the game started (tests). */
	public static int cues() {
		return cues;
	}

	/** Whether a page has opened since the book was last open in this world. */
	public static boolean unread(Minecraft mc) {
		return mc.getConnection() != null && seen().unread(world(mc), open(mc));
	}

	/** The book is open: every open page is seen. */
	public static void markSeen(Minecraft mc) {
		if (mc.getConnection() != null && seen().markSeen(world(mc), open(mc))) {
			save();
		}
	}

	/** Forgets what this world has seen (tests). */
	public static void forget(Minecraft mc) {
		seen().forget(world(mc));
		save();
	}

	/** This world's key: its save folder in singleplayer, the server's address in multiplayer. */
	static String world(Minecraft mc) {
		IntegratedServer server = mc.getSingleplayerServer();
		if (server != null) {
			return "world:" + server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
		}
		ServerData data = mc.getCurrentServer();
		return data != null ? "server:" + data.ip.toLowerCase(Locale.ROOT) : "unknown";
	}

	private static Set<String> open(Minecraft mc) {
		return SeenPages.open(FieldGuideScreen.index(), ClientUnlocks.done(mc));
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE);
	}

	private static SeenPages seen() {
		if (seen == null) {
			seen = new SeenPages();
			Path file = file();
			if (Files.exists(file)) {
				try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
					if (JsonParser.parseReader(in) instanceof JsonObject json) {
						seen = SeenPages.fromJson(json);
					}
				} catch (IOException | RuntimeException e) {
					LOGGER.warn("Couldn't read {}; starting with no pages seen", file, e);
				}
			}
		}
		return seen;
	}

	private static void save() {
		Path file = file();
		try {
			Files.createDirectories(file.getParent());
			try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				new GsonBuilder().setPrettyPrinting().create().toJson(seen().toJson(), out);
			}
		} catch (IOException e) {
			LOGGER.warn("Couldn't save {}", file, e);
		}
	}
}
