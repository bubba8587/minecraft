// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.Locale;

import io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook;
import io.github.bubba8587.bubbas_world_tweaks.client.brewing.BrewingBookClient;
import io.github.bubba8587.bubbas_world_tweaks.client.brewing.BrewingBookPanel;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

/**
 * Brewing Stand recipe book ({@code -PclientTests=brewing_book}): open beside the stand, typing in the search box filters
 * it, an incomplete recipe only shows a ghost, a complete one fills the stand, and a narrow window lays the book over.
 */
@SuppressWarnings("UnstableApiUsage")
public class BrewingBookClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("brewing_book")) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL))
				.create()) {
			sp.getConnection().waitForChunksRender();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			sp.getServer().runOnServer(s -> {
				var player = s.getPlayerList().getPlayers().getFirst();
				BlockPos standPos = base.north(2);
				s.overworld().setBlockAndUpdate(standPos, Blocks.BREWING_STAND.defaultBlockState());
				player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.WATER));
				player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
				player.getInventory().add(new ItemStack(Items.NETHER_WART, 8));
				player.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 8));
				player.getInventory().add(new ItemStack(Items.GLOWSTONE_DUST, 8));
				player.getInventory().add(new ItemStack(Items.REDSTONE, 8));
				if (s.overworld().getBlockEntity(standPos) instanceof BrewingStandBlockEntity be) {
					player.openMenu(be);
				}
			});
			context.runOnClient(mc -> BrewingBookClient.setOpen(true));
			context.waitForScreen(BrewingStandScreen.class);
			context.waitFor(mc -> panel().shown().size() > 20);
			// Water Bottle + Nether Wart, both in the inventory: green once the inventory has synced.
			context.waitFor(mc -> waterAndWartBrewable(), 40);
			context.takeScreenshot("brewing-book-open");

			// Search: click the box, type, and the list narrows to matching recipes.
			int before = context.computeOnClient(mc -> panel().shown().size());
			double[] box = context.computeOnClient(mc -> {
				double scale = mc.getWindow().getGuiScale();
				return new double[] {(panel().searchBox().getX() + 10) * scale, (panel().searchBox().getY() + 4) * scale};
			});
			context.getInput().setCursorPos(box[0], box[1]);
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTick();
			check(context.computeOnClient(mc -> panel().searchBox().isFocused()), "a click on the search box did not focus it");
			context.getInput().typeChars("strength");
			context.waitTicks(2);
			context.runOnClient(mc -> {
				var shown = panel().shown();
				check(!shown.isEmpty() && shown.size() < before, "search did not narrow the list: " + before + " -> " + shown.size());
				for (BrewingBook.Entry e : shown) {
					check(name(e).contains("strength"), "search kept " + name(e));
				}
			});
			hoverCell(context, 0);
			context.takeScreenshot("brewing-book-search");

			// An incomplete recipe (no Strength potion to lengthen) shows a ghost and moves nothing.
			int ghostIdx = context.computeOnClient(mc -> firstWith(false));
			check(ghostIdx >= 0, "no unbrewable Strength recipe on the page");
			clickCell(context, ghostIdx);
			context.getInput().setCursorPos(5, 5);
			context.waitTicks(3);
			context.runOnClient(mc -> {
				check(panel().ghostShown(), "no ghost after clicking an unbrewable recipe");
				check(!((BrewingStandScreen) mc.gui.screen()).getMenu().getSlot(BrewingBook.REAGENT_SLOT).hasItem(), "an unbrewable click moved items");
			});
			context.takeScreenshot("brewing-book-ghost");

			// A complete one (Awkward + Blaze Powder) fills the stand and clears the ghost.
			int fillIdx = context.computeOnClient(mc -> firstWith(true));
			check(fillIdx >= 0, "Awkward + Blaze Powder is not brewable");
			clickCell(context, fillIdx);
			context.waitFor(mc -> ((BrewingStandScreen) mc.gui.screen()).getMenu().getSlot(BrewingBook.REAGENT_SLOT).getItem().is(Items.BLAZE_POWDER), 40);
			context.getInput().setCursorPos(5, 5);
			context.waitTicks(2);
			check(!context.computeOnClient(mc -> panel().ghostShown()), "the ghost stayed after the stand filled");
			context.takeScreenshot("brewing-book-filled");

			// Narrow window: vanilla's rule, the book covers the stand.
			context.getInput().resizeWindow(700, 480);
			context.waitTicks(5);
			context.runOnClient(mc -> check(mc.getWindow().getGuiScaledWidth() < BrewingBookPanel.NARROW_WIDTH,
					"window not narrow: " + mc.getWindow().getGuiScaledWidth()));
			check("strength".equals(context.computeOnClient(mc -> panel().searchBox().getValue())), "a resize lost the search");
			context.runOnClient(mc -> {
				int x = panel().bookX();
				check(x >= 0 && x + BrewingBookPanel.WIDTH <= mc.getWindow().getGuiScaledWidth(), "the book is off screen at x " + x);
			});
			context.getInput().setCursorPos(5, 5);
			context.waitTick();
			context.takeScreenshot("brewing-book-narrow");
			context.getInput().resizeWindow(1280, 720);
			context.runOnClient(mc -> BrewingBookClient.setOpen(false));
		}
	}

	private static BrewingBookPanel panel() {
		BrewingBookPanel panel = BrewingBookClient.panel();
		check(panel != null, "no brewing book on screen");
		return panel;
	}

	private static boolean waterAndWartBrewable() {
		ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
		var shown = panel().shown();
		for (int i = 0; i < shown.size(); i++) {
			BrewingBook.Entry e = shown.get(i);
			if (e.reagent().is(Items.NETHER_WART) && ItemStack.isSameItemSameComponents(e.input(), water)) {
				return panel().brewable(i);
			}
		}
		return false;
	}

	private static String name(BrewingBook.Entry e) {
		return e.output().getHoverName().getString().toLowerCase(Locale.ROOT) + " " + e.input().getHoverName().getString().toLowerCase(Locale.ROOT)
				+ " " + e.reagent().getHoverName().getString().toLowerCase(Locale.ROOT);
	}

	private static int firstWith(boolean brewable) {
		BrewingBookPanel panel = panel();
		for (int i = 0; i < panel.shown().size(); i++) {
			if (panel.brewable(i) == brewable && panel.cellCentre(i) != null) {
				return i;
			}
		}
		return -1;
	}

	private static void hoverCell(ClientGameTestContext context, int idx) {
		double[] at = context.computeOnClient(mc -> {
			int[] c = panel().cellCentre(idx);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {c[0] * scale, c[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
	}

	private static void clickCell(ClientGameTestContext context, int idx) {
		hoverCell(context, idx);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}
}
