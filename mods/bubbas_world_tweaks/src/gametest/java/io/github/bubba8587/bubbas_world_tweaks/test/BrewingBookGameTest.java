// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

/** Brewing Stand recipe book: catalog collection and server-side click-to-fill into BrewingStandMenu. */
public class BrewingBookGameTest {
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 60)
	public void collectsBrewingRecipesAndFillsBrewingStand(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		List<BrewingBook.Entry> entries = BrewingBook.collectRecipes(server);
		helper.assertTrue(entries.size() >= 20, "expected vanilla brewing recipes, got " + entries.size());

		// Find Awkward Potion + Blaze Powder -> Strength Potion.
		ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
		BrewingBook.Entry strength = entries.stream()
				.filter(e -> e.reagent().is(Items.BLAZE_POWDER)
						&& ItemStack.isSameItemSameComponents(e.input(), awkward)
						&& e.output().is(Items.POTION))
				.findFirst()
				.orElse(null);
		helper.assertTrue(strength != null, "expected Awkward + Blaze Powder brewing recipe");

		BlockPos standPos = new BlockPos(4, 1, 4);
		helper.setBlock(standPos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity be = helper.getBlockEntity(standPos, BrewingStandBlockEntity.class);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		player.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 4));
		player.openMenu(be);

		// Normal click: moves 1 reagent + 1 bottle.
		helper.assertTrue(BrewingBook.fillMenu(player, server, strength.recipeId(), false), "fillMenu should move ingredients");
		helper.assertTrue(be.getItem(3).is(Items.BLAZE_POWDER) && be.getItem(3).getCount() == 1, "reagent slot should have 1 blaze powder");
		helper.assertTrue(be.getItem(0).is(Items.POTION), "bottle slot 0 should be filled");
		helper.assertTrue(be.getItem(1).isEmpty(), "normal click should only fill 1 bottle");

		// Shift click: fills remaining bottle slots and stacks remaining reagent.
		helper.assertTrue(BrewingBook.fillMenu(player, server, strength.recipeId(), true), "shift fillMenu should fill remaining slots");
		helper.assertTrue(be.getItem(3).getCount() == 4, "shift click should stack blaze powder");
		helper.assertTrue(be.getItem(1).is(Items.POTION) && be.getItem(2).is(Items.POTION), "shift click should fill all 3 bottle slots");
		helper.succeed();
	}
}
