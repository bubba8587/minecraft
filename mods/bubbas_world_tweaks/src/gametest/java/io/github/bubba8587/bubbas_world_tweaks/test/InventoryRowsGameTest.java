// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.SimpleContainer;

/** Extra inventory rows (specs/world-tweaks/inventory-rows.md). */
public class InventoryRowsGameTest {
	@SuppressWarnings("removal")
	static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	/** 54 main slots; armor and offhand still land in their own slots; the player menu shows every row. */
	public static void slotsAndEquipment(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Inventory inv = player.getInventory();
		helper.assertValueEqual(inv.getNonEquipmentItems().size(), 54, "main inventory size");
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
		helper.assertTrue(inv.getItem(ExtraRows.SIZE + 3).is(Items.IRON_HELMET), "helmet at the moved head index");
		helper.assertTrue(inv.getItem(ExtraRows.OFFHAND).is(Items.SHIELD), "shield at the moved offhand index");
		for (int i = 0; i < ExtraRows.SIZE; i++) {
			helper.assertTrue(inv.getItem(i).isEmpty(), "main slot " + i + " empty");
		}
		InventoryMenu menu = player.inventoryMenu;
		helper.assertValueEqual(menu.slots.size(), 46 + ExtraRows.SLOTS, "player menu slots");
		helper.assertTrue(menu.getSlot(5).getItem().is(Items.IRON_HELMET), "menu helmet slot");
		helper.assertTrue(menu.getSlot(45 + ExtraRows.SLOTS).getItem().is(Items.SHIELD), "menu offhand slot");
		helper.assertValueEqual(menu.getSlot(36 + ExtraRows.SLOTS).getContainerSlot(), 0, "first hotbar menu slot");
		helper.succeed();
	}

	/** Picked-up items fill the extra rows once the vanilla ones are full; shift-click from a chest reaches them too. */
	public static void itemsReachExtraRows(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Inventory inv = player.getInventory();
		for (int i = 0; i < 36; i++) {
			inv.setItem(i, new ItemStack(Items.DIRT, 64));
		}
		helper.assertTrue(inv.add(new ItemStack(Items.STONE, 64)), "a 37th stack fits");
		helper.assertTrue(inv.getItem(36).is(Items.STONE), "it lands in the first extra slot");
		ChestMenu chest = ChestMenu.threeRows(1, inv, new SimpleContainer(27));
		chest.getSlot(0).set(new ItemStack(Items.GOLD_INGOT, 64));
		chest.quickMoveStack(player, 0);
		boolean moved = false;
		for (int i = 37; i < ExtraRows.SIZE; i++) {
			moved |= inv.getItem(i).is(Items.GOLD_INGOT);
		}
		helper.assertTrue(moved && chest.getSlot(0).getItem().isEmpty(), "shift-click from a chest fills an extra slot");
		inv.setItem(0, ItemStack.EMPTY);
		player.inventoryMenu.quickMoveStack(player, 9 + 27);
		helper.assertTrue(inv.getItem(0).is(Items.STONE), "shift-click in the inventory moves an extra-row stack to the hotbar");
		helper.succeed();
	}

	/** Items in the extra rows survive a save and load. */
	public static void extraRowsSave(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getInventory().setItem(ExtraRows.SIZE - 1, new ItemStack(Items.DIAMOND, 7));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		player.saveWithoutId(out);
		ServerPlayer copy = player(helper);
		copy.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), out.buildResult()));
		ItemStack back = copy.getInventory().getItem(ExtraRows.SIZE - 1);
		helper.assertTrue(back.is(Items.DIAMOND) && back.getCount() == 7, "last extra slot reloads");
		helper.assertTrue(copy.getItemBySlot(EquipmentSlot.FEET).is(Items.GOLDEN_BOOTS), "boots reload");
		helper.succeed();
	}
}
