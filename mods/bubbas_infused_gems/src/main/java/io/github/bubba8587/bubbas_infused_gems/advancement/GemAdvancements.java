// dte:A3
package io.github.bubba8587.bubbas_infused_gems.advancement;

import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.effect.GemTotals;
import io.github.bubba8587.bubbas_infused_gems.effect.HiddenArmor;
import io.github.bubba8587.bubbas_infused_gems.gem.Gem;
import io.github.bubba8587.bubbas_infused_gems.gem.InfusedGem;
import io.github.bubba8587.bubbas_infused_gems.registry.ModComponents;
import io.github.bubba8587.bubbas_infused_gems.registry.ModItems;
import io.github.bubba8587.bubbas_infused_gems.station.InvertGemRecipe;
import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.phys.Vec3;

/** The Infused Gems advancement moments (specs/advancements.md, "Infused Gems"). */
public final class GemAdvancements {
	/** Brewing-stand moments go to players this close to the stand. */
	public static final double BREWING_WITNESS_RADIUS = 16.0;

	private GemAdvancements() {
	}

	/** After the wearer's armor totals change. */
	public static void worn(ServerPlayer player) {
		int full = 0;
		for (EquipmentSlot slot : GemTotals.ARMOR) {
			ItemStack stack = player.getItemBySlot(slot);
			int slots = Sockets.slots(stack);
			if (slots > 0 && Sockets.list(stack).size() >= slots) {
				full++;
			}
		}
		if (full > 0) {
			EventTrigger.award(player, "armor_full_sockets");
		}
		if (full == GemTotals.ARMOR.length) {
			EventTrigger.award(player, "gems_worn_12");
		}
		if (HiddenArmor.active(player)) {
			EventTrigger.award(player, "hidden_armor_active");
		}
	}

	/** A gem just enchanted at the table. */
	public static void enchanted(ServerPlayer player, Gem gem) {
		if (!gem.hasMain()) {
			EventTrigger.award(player, "gem_drawback_only");
		} else if (gem.main() >= 1.0F && gem.drawback().isEmpty()) {
			EventTrigger.award(player, "gem_enchanted_perfect");
		}
	}

	/** A gem or Infused Gem in a player's inventory. */
	public static void held(ServerPlayer player, ItemStack stack) {
		String key = null;
		Gem gem = stack.get(ModComponents.GEM);
		InfusedGem infused = stack.get(ModComponents.INFUSED_GEM);
		if (gem != null) {
			key = gem.key();
		} else if (infused != null) {
			key = infused.key();
		}
		Balance.EffectData e = key == null ? null : Balance.get().effect(key);
		if (e != null && "found".equals(e.source())) {
			EventTrigger.award(player, "gem_found_only");
		}
	}

	/** One bottle slot of a brewing stand just brewed. */
	public static void brewed(ServerLevel level, BlockPos pos, BrewingRecipe recipe, BrewingInput input, ItemStack result) {
		if (recipe instanceof InvertGemRecipe) {
			EventTrigger.awardNear(level, Vec3.atCenterOf(pos), BREWING_WITNESS_RADIUS, "gem_inverted");
		} else if (result.is(ModItems.INFUSED_GEM) && input.reagent().is(Items.NETHER_STAR)) {
			EventTrigger.awardNear(level, Vec3.atCenterOf(pos), BREWING_WITNESS_RADIUS, "gem_brewed_nether_star");
		}
	}
}
