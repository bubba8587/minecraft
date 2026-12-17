// dte:C4
package io.github.bubba8587.bubbas_infused_gems.test;

import static io.github.bubba8587.bubbas_infused_gems.test.GemKit.check;
import static io.github.bubba8587.bubbas_infused_gems.test.GemKit.close;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.gem.Gem;
import io.github.bubba8587.bubbas_infused_gems.gem.GemForm;
import io.github.bubba8587.bubbas_infused_gems.gem.GemText;
import io.github.bubba8587.bubbas_infused_gems.gem.InfusedGem;
import io.github.bubba8587.bubbas_infused_gems.registry.ModComponents;
import io.github.bubba8587.bubbas_infused_gems.station.GemEnchanting;
import io.github.bubba8587.bubbas_infused_gems.station.GemInversion;
import io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Gem inversion: a gem with a drawback + a fermented spider eye at a real brewing stand. */
public class GemInversionGameTest {
	/** A Speed gem rolled strongest at Infusion VI from a strong potion. */
	private static Gem speedWithHunger(int infusion, String grade) {
		Balance b = Balance.get();
		double main = b.infusion(infusion).factor() * b.grades.get(grade);
		return new Gem(GemText.holder("speed"), infusion, 3, (float) main,
				Optional.of(new Gem.Roll(GemText.holder("strength"), 0.5F)), Optional.of(new Gem.Roll(GemText.holder("hunger"), (float) b.drawbackOne)));
	}

	@GameTest(maxTicks = 900)
	public void brewingStandInvertsAndRevertsGems(GameTestHelper helper) {
		Balance b = Balance.get();
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = helper.getBlockEntity(pos, BrewingStandBlockEntity.class);
		var access = helper.getLevel().recipeAccess();
		Gem gem = speedWithHunger(6, "strongest");
		check(helper, PotionIngredient.isPotionInput(GemKit.item(gem), access), "the bottle slot refuses an invertible gem");
		// Refused: no drawback, a weak grade, Infusion I
		check(helper, !PotionIngredient.isPotionInput(GemKit.item(GemKit.gem("speed", 1.0)), access), "a gem without a drawback goes in");
		check(helper, !PotionIngredient.isPotionInput(GemKit.item(speedWithHunger(6, "weak")), access), "a weak-grade gem goes in");
		check(helper, !PotionIngredient.isPotionInput(GemKit.item(speedWithHunger(1, "strongest")), access), "an Infusion I gem goes in");
		stand.setItem(0, GemKit.item(gem));
		stand.setItem(3, new ItemStack(Items.FERMENTED_SPIDER_EYE, 2));
		stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
		Gem expected = GemInversion.invert(gem);
		helper.succeedWhen(() -> {
			Gem out = stand.getItem(0).get(ModComponents.GEM);
			check(helper, out != null && !out.equals(gem), "not inverted yet");
			check(helper, GemText.key(out.effect()).equals("hunger"), "new main " + GemText.key(out.effect()));
			check(helper, out.drawback().map(r -> r.key().equals("speed") && Math.abs(r.strength() - b.drawbackOne) < 1e-6).orElse(false),
					"old main is not the drawback at the old drawback's size: " + out.drawback());
			close(out.main(), b.infusion(5).factor() * b.grades.get("medium"), 1e-5, helper, "one grade and one Infusion lower");
			check(helper, out.infusion() == 5 && out.tier() == 3, "Infusion " + out.infusion());
			check(helper, out.other().equals(gem.other()), "the bonus changed");
			check(helper, out.equals(expected), "stand result differs from the model");
			// Inverting back: Speed again, medium -> weak, Infusion IV
			Gem back = GemInversion.invert(out);
			check(helper, GemText.key(back.effect()).equals("speed") && back.infusion() == 4, "reverted " + back);
			close(back.main(), b.infusion(4).factor() * b.grades.get("weak"), 1e-5, helper, "reverted strength");
			check(helper, back.other().equals(gem.other()), "the bonus changed on reverting");
			check(helper, !GemInversion.canInvert(back), "a weak-grade gem could invert again");
			check(helper, out.main() < 1.0F, "an inverted gem is perfect");
		});
	}

	/** A drawback-only gem inverts too. */
	@GameTest(maxTicks = 900)
	public void drawbackOnlyGemInvertsToAWeakMain(GameTestHelper helper) {
		Balance b = Balance.get();
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = helper.getBlockEntity(pos, BrewingStandBlockEntity.class);
		Gem flawed = new Gem(GemText.holder("speed"), 3, 1, 0.0F, Optional.empty(), Optional.of(new Gem.Roll(GemText.holder("hunger"), (float) b.drawbackOne)));
		check(helper, PotionIngredient.isPotionInput(GemKit.item(flawed), helper.getLevel().recipeAccess()), "the bottle slot refuses a drawback-only gem");
		Gem infusionOne = new Gem(GemText.holder("speed"), 1, 1, 0.0F, Optional.empty(), Optional.of(new Gem.Roll(GemText.holder("hunger"), (float) b.drawbackOne)));
		check(helper, !GemInversion.canInvert(infusionOne), "an Infusion I drawback-only gem can invert");
		stand.setItem(0, GemKit.item(flawed));
		stand.setItem(3, new ItemStack(Items.FERMENTED_SPIDER_EYE));
		stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
		helper.succeedWhen(() -> {
			Gem out = stand.getItem(0).get(ModComponents.GEM);
			check(helper, out != null && out.hasMain(), "not inverted yet");
			check(helper, GemText.key(out.effect()).equals("hunger") && out.drawback().isEmpty() && out.infusion() == 2, "inverted " + out);
			close(out.main(), b.infusion(2).factor() * b.grades.get("weak"), 1e-5, helper, "a weak main");
		});
	}

	/** The brewing book lists inversion only for gems the player has, each with its own result, and a click uses that gem. */
	@GameTest
	public void brewingBookInvertsTheGemsYouHave(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var invert = BrewingBook.collectRecipes(server).stream().filter(e -> e.recipeId().getPath().equals("invert_gem")).findFirst().orElseThrow();
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = helper.getBlockEntity(pos, BrewingStandBlockEntity.class);
		var player = helper.makeMockServerPlayerInLevel();
		player.openMenu(stand);
		var menu = (BrewingStandMenu) player.containerMenu;
		var inv = player.getInventory().getNonEquipmentItems();
		player.getInventory().add(new ItemStack(io.github.bubba8587.bubbas_infused_gems.registry.ModItems.GEM));
		player.getInventory().add(new ItemStack(Items.FERMENTED_SPIDER_EYE));
		check(helper, BrewingBook.shownFor(invert, helper.getLevel(), inv, menu).isEmpty(), "inversion is listed without a gem to invert");
		ItemStack first = GemKit.item(speedWithHunger(6, "strongest"));
		ItemStack second = GemKit.item(speedWithHunger(4, "medium"));
		player.getInventory().add(first.copy());
		player.getInventory().add(second.copy());
		var shown = BrewingBook.shownFor(invert, helper.getLevel(), inv, menu);
		check(helper, shown.size() == 2, "expected both gems, got " + shown.size());
		check(helper, ItemStack.matches(shown.get(0).output(), GemInversion.invert(first))
				&& ItemStack.matches(shown.get(1).output(), GemInversion.invert(second)), "a gem shows another gem's result");
		check(helper, BrewingBook.fillMenu(player, server, invert.recipeId(), BrewingBook.bottleFor(shown.get(1)), false), "the click moved nothing");
		check(helper, ItemStack.matches(stand.getItem(0), second), "the click used another gem");
		helper.succeed();
	}

	/**
	 * World Tweaks' brewing book shows inversion with a gem that really inverts and its real result, stews with their
	 * effects, and a click with a plain gem moves nothing.
	 */
	@GameTest
	public void brewingBookShowsRealGemBrews(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var entries = BrewingBook.collectRecipes(server);
		var invert = entries.stream().filter(e -> e.recipeId().getPath().equals("invert_gem")).findFirst().orElse(null);
		check(helper, invert != null, "invert_gem is missing from the brewing book");
		check(helper, GemInversion.canInvert(invert.input()), "the book's inversion sample does not invert");
		check(helper, ItemStack.matches(invert.output(), GemInversion.invert(invert.input())), "the book shows another inversion result");
		var stew = entries.stream().filter(e -> e.input().is(Items.SUSPICIOUS_STEW)).findFirst().orElse(null);
		check(helper, stew != null && stew.input().has(net.minecraft.core.component.DataComponents.SUSPICIOUS_STEW_EFFECTS),
				"stew infusions show a plain stew: " + (stew == null ? "none" : stew.input()));
		check(helper, stew.output().has(ModComponents.INFUSED_GEM), "a stew infusion shows a gem with no infusion: " + stew.output());

		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = helper.getBlockEntity(pos, BrewingStandBlockEntity.class);
		var player = helper.makeMockServerPlayerInLevel();
		player.openMenu(stand);
		player.getInventory().add(new ItemStack(io.github.bubba8587.bubbas_infused_gems.registry.ModItems.GEM));
		player.getInventory().add(new ItemStack(Items.FERMENTED_SPIDER_EYE));
		check(helper, !BrewingBook.fillMenu(player, server, invert.recipeId(), ItemStack.EMPTY, false),
				"a plain gem was moved for inversion");
		check(helper, stand.getItem(0).isEmpty() && stand.getItem(3).isEmpty(), "the stand should stay empty");
		helper.succeed();
	}
}
