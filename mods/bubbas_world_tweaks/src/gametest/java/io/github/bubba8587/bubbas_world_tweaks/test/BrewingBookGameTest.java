// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

/** Brewing Stand recipe book: the catalog, and the server's fill into an open Brewing Stand (specs/world-tweaks/brewing-book.md). */
public class BrewingBookGameTest {
	private static final BlockPos STAND = new BlockPos(1, 1, 1);

	/** Core: Awkward Potion + Blaze Powder is in the catalog; a click moves 1 powder and 1 potion, Shift the rest. */
	public static void fillsAStand(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		BrewingBook.Entry strength = strength(helper, BrewingBook.collectRecipes(server));
		BrewingStandBlockEntity be = stand(helper);
		ServerPlayer player = playerAt(helper, be);
		for (int i = 0; i < 3; i++) {
			player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		}
		player.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 4));

		helper.assertTrue(BrewingBook.fillMenu(player, server, strength.recipeId(), ItemStack.EMPTY, false), "a click should fill the stand");
		helper.assertTrue(be.getItem(3).is(Items.BLAZE_POWDER) && be.getItem(3).getCount() == 1, "reagent slot: " + be.getItem(3));
		helper.assertTrue(be.getItem(0).is(Items.POTION) && be.getItem(1).isEmpty(), "a click fills one bottle");

		helper.assertTrue(BrewingBook.fillMenu(player, server, strength.recipeId(), ItemStack.EMPTY, true), "Shift should fill the rest");
		helper.assertTrue(be.getItem(3).getCount() == 4, "Shift stacks the reagent: " + be.getItem(3));
		helper.assertTrue(be.getItem(1).is(Items.POTION) && be.getItem(2).is(Items.POTION), "Shift fills all three bottles");
		helper.succeed();
	}

	/** The catalog's sample input and output are the recipe's own: it matches them, and makes that output. */
	@GameTest(maxTicks = 1)
	public void catalogSamplesMatchTheirRecipes(GameTestHelper helper) {
		List<BrewingBook.Entry> entries = BrewingBook.collectRecipes(helper.getLevel().getServer());
		helper.assertTrue(entries.size() >= 20, "expected vanilla brewing recipes, got " + entries.size());
		for (BrewingBook.Entry e : entries) {
			var input = new net.minecraft.world.item.crafting.BrewingInput(e.input(), e.reagent());
			helper.assertTrue(e.recipe().matches(input, helper.getLevel()), e.recipeId() + " does not match its own sample");
			helper.assertTrue(ItemStack.matches(e.recipe().assemble(input), e.output()), e.recipeId() + " shows another output");
		}
		helper.succeed();
	}

	/** Missing a bottle: nothing moves, not even the reagent (the book shows a ghost instead). */
	@GameTest
	public void incompleteBrewMovesNothing(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		BrewingBook.Entry strength = strength(helper, BrewingBook.collectRecipes(server));
		BrewingStandBlockEntity be = stand(helper);
		ServerPlayer player = playerAt(helper, be);
		player.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 4));
		player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.WATER));
		helper.assertFalse(BrewingBook.fillMenu(player, server, strength.recipeId(), ItemStack.EMPTY, true), "fill moved items for an incomplete brew");
		helper.assertTrue(be.getItem(3).isEmpty() && be.getItem(0).isEmpty(), "the stand should stay empty");
		helper.succeed();
	}

	/** Worn and held-in-offhand items never move: only the main inventory feeds the stand, as the client sees it. */
	@GameTest
	public void equipmentNeverMoves(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		BrewingBook.Entry strength = strength(helper, BrewingBook.collectRecipes(server));
		BrewingStandBlockEntity be = stand(helper);
		ServerPlayer player = playerAt(helper, be);
		player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.BLAZE_POWDER, 4));
		helper.assertFalse(BrewingBook.fillMenu(player, server, strength.recipeId(), ItemStack.EMPTY, false), "fill took the offhand's reagent");
		helper.assertTrue(player.getOffhandItem().getCount() == 4 && be.getItem(3).isEmpty(), "offhand changed");
		helper.succeed();
	}

	/** The first brew of all: Water Bottle + Nether Wart fills the stand. */
	@GameTest
	public void waterAndWartFill(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
		List<BrewingBook.Entry> wart = BrewingBook.collectRecipes(server).stream()
				.filter(e -> e.reagent().is(Items.NETHER_WART) && ItemStack.isSameItemSameComponents(e.input(), water)).toList();
		helper.assertTrue(!wart.isEmpty(), "no Water Bottle + Nether Wart entry");
		BrewingStandBlockEntity be = stand(helper);
		ServerPlayer player = playerAt(helper, be);
		player.getInventory().add(water.copy());
		player.getInventory().add(new ItemStack(Items.NETHER_WART, 8));
		for (BrewingBook.Entry e : wart) {
			helper.assertTrue(BrewingBook.plan(e.recipe(), ItemStack.EMPTY, helper.getLevel(), player.getInventory().getNonEquipmentItems(),
					(BrewingStandMenu) player.containerMenu, 1) != null, e.recipeId() + " (" + e.output().getHoverName().getString() + ") is not brewable");
		}
		helper.succeed();
	}

	/** A different reagent already in the stand goes back to the inventory, as vanilla's book clears its grid. */
	@GameTest
	public void otherReagentGoesBack(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		BrewingBook.Entry strength = strength(helper, BrewingBook.collectRecipes(server));
		BrewingStandBlockEntity be = stand(helper);
		be.setItem(3, new ItemStack(Items.SUGAR, 2));
		ServerPlayer player = playerAt(helper, be);
		player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		player.getInventory().add(new ItemStack(Items.BLAZE_POWDER));
		helper.assertTrue(BrewingBook.fillMenu(player, server, strength.recipeId(), ItemStack.EMPTY, false), "fill refused");
		helper.assertTrue(be.getItem(3).is(Items.BLAZE_POWDER), "reagent slot: " + be.getItem(3));
		helper.assertTrue(player.getInventory().countItem(Items.SUGAR) == 2, "the sugar should be back in the inventory");
		helper.succeed();
	}

	private static BrewingBook.Entry strength(GameTestHelper helper, List<BrewingBook.Entry> entries) {
		ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
		BrewingBook.Entry strength = entries.stream()
				.filter(e -> e.reagent().is(Items.BLAZE_POWDER) && ItemStack.isSameItemSameComponents(e.input(), awkward) && e.output().is(Items.POTION))
				.findFirst()
				.orElse(null);
		helper.assertTrue(strength != null, "expected Awkward + Blaze Powder in the catalog");
		return strength;
	}

	private static BrewingStandBlockEntity stand(GameTestHelper helper) {
		helper.setBlock(STAND, Blocks.BREWING_STAND);
		return helper.getBlockEntity(STAND, BrewingStandBlockEntity.class);
	}

	private static ServerPlayer playerAt(GameTestHelper helper, BrewingStandBlockEntity be) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.openMenu(be);
		helper.assertTrue(player.containerMenu instanceof BrewingStandMenu, "the stand's menu did not open");
		return player;
	}
}
