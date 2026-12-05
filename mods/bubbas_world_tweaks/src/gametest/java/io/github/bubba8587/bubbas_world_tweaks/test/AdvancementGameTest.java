// dte:A3
package io.github.bubba8587.bubbas_world_tweaks.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;

/** Advancements (specs/advancements.md): every file loads, and the mod's event trigger awards. */
public class AdvancementGameTest {
	/** Every advancement file of this mod (recipe unlocks aside) loaded, unless its mods aren't loaded. */
	@GameTest
	public void everyAdvancementLoads(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		Map<Identifier, Resource> files = server.getResourceManager().listResources("advancement",
				id -> id.getNamespace().equals(BubbasWorldTweaks.MOD_ID) && !id.getPath().startsWith("advancement/recipes/"));
		List<String> missing = new ArrayList<>();
		for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
			String path = file.getKey().getPath();
			Identifier id = Identifier.fromNamespaceAndPath(BubbasWorldTweaks.MOD_ID,
					path.substring("advancement/".length(), path.length() - ".json".length()));
			if (modsLoaded(file.getValue()) && server.getAdvancements().get(id) == null) {
				missing.add(id.toString());
			}
		}
		helper.assertTrue(!files.isEmpty(), "no advancement files found");
		helper.assertTrue(missing.isEmpty(), "advancements that failed to load: " + missing);
		helper.succeed();
	}

	/** A custom event awards its advancement. */
	@GameTest
	public void eventAwardsItsAdvancement(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		AdvancementHolder hotAir = helper.getLevel().getServer().getAdvancements().get(BubbasWorldTweaks.id("hot_air"));
		helper.assertTrue(hotAir != null, "hot_air missing");
		helper.assertFalse(player.getAdvancements().getOrStartProgress(hotAir).isDone(), "done before the event");
		EventTrigger.award(player, "geyser_lift");
		helper.assertTrue(player.getAdvancements().getOrStartProgress(hotAir).isDone(), "geyser_lift didn't award Hot Air");
		helper.succeed();
	}

	/** Each golem, Glimmer and rope event awards its advancement. */
	@GameTest
	public void theGolemGlimmerAndRopeEventsAwardTheirAdvancements(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		String[][] pairs = {{"tether_linked", "tether_link"}, {"tether_carried", "tether_ride"}, {"glimmer_made", "glimmer"},
				{"glimmer_lit", "glimmer_light"}, {"rope_swung", "rope_swing"}, {"rope_spanned", "rope_span"}, {"vine_swung", "vine_swing"}};
		for (String[] pair : pairs) {
			AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(BubbasWorldTweaks.id(pair[1]));
			helper.assertTrue(holder != null, pair[1] + " missing");
			helper.assertFalse(player.getAdvancements().getOrStartProgress(holder).isDone(), pair[1] + " done before its event");
			EventTrigger.award(player, pair[0]);
			helper.assertTrue(player.getAdvancements().getOrStartProgress(holder).isDone(), pair[0] + " didn't award " + pair[1]);
		}
		helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(BubbasWorldTweaks.id("tether_golem")) != null, "tether_golem missing");
		helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(BubbasWorldTweaks.id("rope_weave")) != null, "rope_weave missing");
		helper.succeed();
	}

	/** Your own thrown trident hitting you awards What Goes Up; another player's does not. */
	@GameTest(maxTicks = 120)
	public void yourOwnTridentHittingYouAwardsItsAdvancement(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ServerPlayer other = helper.makeMockServerPlayerInLevel();
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		AdvancementHolder own = helper.getLevel().getServer().getAdvancements().get(BubbasWorldTweaks.id("own_trident"));
		helper.assertTrue(own != null, "own_trident missing");
		net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TRIDENT);
		helper.runAfterDelay(70, () -> {
			var theirs = new net.minecraft.world.entity.projectile.arrow.ThrownTrident(helper.getLevel(), other, stack);
			player.hurtServer(helper.getLevel(), player.damageSources().trident(theirs, other), 2.0F);
			helper.assertTrue(player.getHealth() < player.getMaxHealth(), "another player's trident should hurt");
			helper.assertFalse(player.getAdvancements().getOrStartProgress(own).isDone(), "another player's trident should not award it");
			var mine = new net.minecraft.world.entity.projectile.arrow.ThrownTrident(helper.getLevel(), player, stack);
			player.hurtServer(helper.getLevel(), player.damageSources().trident(mine, player), 6.0F);
			helper.assertTrue(player.getAdvancements().getOrStartProgress(own).isDone(), "your own trident hitting you should award What Goes Up");
			helper.succeed();
		});
	}

	private static boolean modsLoaded(Resource resource) {
		try (Reader reader = resource.openAsReader()) {
			JsonElement conditions = JsonParser.parseReader(reader).getAsJsonObject().get("fabric:load_conditions");
			if (conditions == null) {
				return true;
			}
			for (JsonElement c : conditions.getAsJsonArray()) {
				JsonObject condition = c.getAsJsonObject();
				for (JsonElement mod : condition.getAsJsonArray("values")) {
					if (!FabricLoader.getInstance().isModLoaded(mod.getAsString())) {
						return false;
					}
				}
			}
			return true;
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
