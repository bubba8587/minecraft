// dte:C3
package io.github.bubba8587.bubbas_extra_recipes.test;

import java.util.Collections;

import io.github.bubba8587.bubbas_extra_recipes.BubbasExtraRecipes;
import io.github.bubba8587.bubbas_extra_recipes.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Quartz shards: andesite, diorite, granite and netherrack blast into 2, 4, 8 and 1 shards; four shards craft one nether quartz. */
public class QuartzShardGameTest {
	@SuppressWarnings("unchecked")
	private static <T extends net.minecraft.world.item.crafting.RecipeInput> Recipe<T> recipe(GameTestHelper helper, String path) {
		ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, BubbasExtraRecipes.id(path));
		return (Recipe<T>) helper.getLevel().recipeAccess().byKey(key).orElseThrow(() -> helper.assertionException("no recipe " + path)).value();
	}

	/** Shards a stone blasts into. */
	private static int shards(GameTestHelper helper, net.minecraft.world.item.Item stone) {
		Recipe<SingleRecipeInput> blast = recipe(helper, "blast_quartz_shard_" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stone).getPath());
		SingleRecipeInput in = new SingleRecipeInput(new ItemStack(stone));
		helper.assertTrue(blast.matches(in, helper.getLevel()), "blasting doesn't take " + stone);
		ItemStack out = blast.assemble(in);
		helper.assertTrue(out.is(ModItems.QUARTZ_SHARD), stone + " blasts into " + out);
		return out.getCount();
	}

	/** Count a vanilla crafting recipe makes from this grid. */
	private static int vanillaCount(GameTestHelper helper, String path, CraftingInput grid) {
		ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, net.minecraft.resources.Identifier.withDefaultNamespace(path));
		@SuppressWarnings("unchecked")
		Recipe<CraftingInput> r = (Recipe<CraftingInput>) helper.getLevel().recipeAccess().byKey(key).orElseThrow().value();
		helper.assertTrue(r.matches(grid, helper.getLevel()), "vanilla " + path + " doesn't match");
		return r.assemble(grid).getCount();
	}

	@GameTest
	public void stoneBlastsToShardsAndFourMakeQuartz(GameTestHelper helper) {
		helper.assertTrue(shards(helper, Items.ANDESITE) == 2 && shards(helper, Items.DIORITE) == 4 && shards(helper, Items.GRANITE) == 8
				&& shards(helper, Items.NETHERRACK) == 1, "andesite, diorite, granite, netherrack should blast into 2, 4, 8, 1 shards");
		Recipe<CraftingInput> craft = recipe(helper, "quartz_from_shards");
		CraftingInput four = CraftingInput.of(2, 2, Collections.nCopies(4, new ItemStack(ModItems.QUARTZ_SHARD)));
		helper.assertTrue(craft.matches(four, helper.getLevel()), "four shards in a square don't craft");
		ItemStack quartz = craft.assemble(four);
		helper.assertTrue(quartz.is(Items.QUARTZ) && quartz.getCount() == 1, "four shards make " + quartz);
		for (String old : java.util.List.of("blast_quartz", "blast_quartz_shard")) {
			ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, BubbasExtraRecipes.id(old));
			helper.assertTrue(helper.getLevel().recipeAccess().byKey(key).isEmpty(), "old recipe " + old + " is still there");
		}
		helper.succeed();
	}

	/** Each stone blasts back into exactly the quartz vanilla's recipes spend on it: no loop gains or loses quartz. */
	@GameTest
	public void everyStoneLoopBreaksEven(GameTestHelper helper) {
		ItemStack c = new ItemStack(Items.COBBLESTONE), q = new ItemStack(Items.QUARTZ), d = new ItemStack(Items.DIORITE);
		double diorite = 2.0 / vanillaCount(helper, "diorite", CraftingInput.of(2, 2, java.util.List.of(c, q, q, c)));
		double andesite = diorite / vanillaCount(helper, "andesite", CraftingInput.of(2, 1, java.util.List.of(d, c)));
		double granite = (diorite + 1.0) / vanillaCount(helper, "granite", CraftingInput.of(2, 1, java.util.List.of(d, q)));
		double perShard = 1.0 / 4;
		helper.assertTrue(shards(helper, Items.DIORITE) * perShard == diorite, "diorite costs " + diorite + " quartz");
		helper.assertTrue(shards(helper, Items.ANDESITE) * perShard == andesite, "andesite costs " + andesite + " quartz");
		helper.assertTrue(shards(helper, Items.GRANITE) * perShard == granite, "granite costs " + granite + " quartz");
		helper.succeed();
	}
}
