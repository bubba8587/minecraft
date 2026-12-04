// dte:A3
package io.github.bubba8587.bubbas_extra_recipes.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.bubba8587.bubbas_extra_recipes.BubbasExtraRecipes;
import io.github.bubba8587.bubbas_extra_recipes.advancement.EventTrigger;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** Advancements (specs/advancements.md): every file loads, and the mod's event trigger awards. */
public class AdvancementGameTest {
	/** Every advancement file of this mod (recipe unlocks aside) loaded, unless its mods aren't loaded. */
	@GameTest
	public void everyAdvancementLoads(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		Map<Identifier, Resource> files = server.getResourceManager().listResources("advancement",
				id -> id.getNamespace().equals(BubbasExtraRecipes.MOD_ID) && !id.getPath().startsWith("advancement/recipes/"));
		List<String> missing = new ArrayList<>();
		for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
			String path = file.getKey().getPath();
			Identifier id = Identifier.fromNamespaceAndPath(BubbasExtraRecipes.MOD_ID,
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
		AdvancementHolder awarded = helper.getLevel().getServer().getAdvancements().get(BubbasExtraRecipes.id("story/lab_dud"));
		helper.assertTrue(awarded != null, "story/lab_dud missing");
		helper.assertFalse(player.getAdvancements().getOrStartProgress(awarded).isDone(), "done before the event");
		EventTrigger.award(player, "synthetic_dud");
		helper.assertTrue(player.getAdvancements().getOrStartProgress(awarded).isDone(), "synthetic_dud didn't award Lab-Grown Disappointment");
		helper.succeed();
	}

	/** The datapack's item advancements match the real recipe results: cured leather, Synthetic Diamond Ore. */
	@GameTest
	public void recipeResultsAwardTheirAdvancements(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().add(cook(helper, RecipeType.SMOKING, Items.ROTTEN_FLESH));
		player.getInventory().add(cook(helper, RecipeType.BLASTING, Items.COAL_BLOCK));
		helper.succeedWhen(() -> {
			for (String id : new String[] {"husbandry/gross", "story/lab_grown"}) {
				AdvancementHolder advancement = helper.getLevel().getServer().getAdvancements().get(BubbasExtraRecipes.id(id));
				helper.assertTrue(advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone(), id + " not awarded");
			}
		});
	}

	/** The Glider shows in the recipe book on phantom membrane, not on its easy ingredients (specs/build.md, recipe unlocks). */
	@GameTest
	public void gliderUnlocksOnPhantomMembrane(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ResourceKey<Recipe<?>> glider = ResourceKey.create(Registries.RECIPE, BubbasExtraRecipes.id("glider"));
		player.getInventory().add(new ItemStack(Items.DIAMOND));
		player.getInventory().add(new ItemStack(Items.BAMBOO));
		player.getInventory().add(new ItemStack(Items.FEATHER));
		helper.runAfterDelay(5, () -> {
			helper.assertFalse(player.getRecipeBook().contains(glider), "Glider unlocked by diamond, bamboo or feather");
			player.getInventory().add(new ItemStack(Items.PHANTOM_MEMBRANE));
			helper.succeedWhen(() -> helper.assertTrue(player.getRecipeBook().contains(glider), "phantom membrane didn't unlock the Glider"));
		});
	}

	private static <T extends AbstractCookingRecipe> ItemStack cook(GameTestHelper helper, RecipeType<T> type, Item input) {
		return helper.getLevel().getServer().getRecipeManager().getRecipeFor(type, new SingleRecipeInput(new ItemStack(input)), helper.getLevel())
				.orElseThrow().value().assemble(new SingleRecipeInput(new ItemStack(input)));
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
