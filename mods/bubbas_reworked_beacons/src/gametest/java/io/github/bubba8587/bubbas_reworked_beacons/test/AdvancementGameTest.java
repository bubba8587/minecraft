// dte:A3
package io.github.bubba8587.bubbas_reworked_beacons.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.bubba8587.bubbas_reworked_beacons.BubbasReworkedBeacons;
import io.github.bubba8587.bubbas_reworked_beacons.advancement.EventTrigger;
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
				id -> id.getNamespace().equals(BubbasReworkedBeacons.MOD_ID) && !id.getPath().startsWith("advancement/recipes/"));
		List<String> missing = new ArrayList<>();
		for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
			String path = file.getKey().getPath();
			Identifier id = Identifier.fromNamespaceAndPath(BubbasReworkedBeacons.MOD_ID,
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
		AdvancementHolder awarded = helper.getLevel().getServer().getAdvancements().get(BubbasReworkedBeacons.id("nether/one_slot"));
		helper.assertTrue(awarded != null, "nether/one_slot missing");
		helper.assertFalse(player.getAdvancements().getOrStartProgress(awarded).isDone(), "done before the event");
		EventTrigger.award(player, "beacon_payload");
		helper.assertTrue(player.getAdvancements().getOrStartProgress(awarded).isDone(), "beacon_payload didn't award Slot Machine");
		helper.succeed();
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
