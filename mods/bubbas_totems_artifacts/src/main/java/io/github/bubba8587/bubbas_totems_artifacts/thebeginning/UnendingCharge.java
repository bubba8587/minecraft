// dte:C6,B19,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import org.jspecify.annotations.Nullable;

/**
 * The Totem of Unending's charge (specs/totems-artifacts/echoes.md, "The Unending charge"): ghosts laid to rest fill
 * it; each block placed with the totem in the other hand spends one instead of the block. Stored on the stack, shown
 * as its item bar.
 */
public final class UnendingCharge {
	private UnendingCharge() {
	}

	/** The charge on a stack (0 when it has none). */
	public static int get(ItemStack stack) {
		return stack.getOrDefault(ModComponents.UNENDING_CHARGE, 0);
	}

	/** Sets the charge, kept within 0..capacity (no component at 0). */
	public static void set(ItemStack stack, int charge) {
		int clamped = clamp(charge);
		if (clamped == 0) {
			stack.remove(ModComponents.UNENDING_CHARGE);
		} else {
			stack.set(ModComponents.UNENDING_CHARGE, clamped);
		}
	}

	/** A charge kept within 0..capacity. */
	public static int clamp(int charge) {
		return Math.clamp(charge, 0, EchoTuning.CHARGE_CAPACITY);
	}

	/** The item bar's width in vanilla's 0-13 steps: empty only at 0, full only at capacity. */
	public static int barWidth(int charge) {
		int c = clamp(charge);
		if (c <= 0) {
			return 0;
		}
		if (c >= EchoTuning.CHARGE_CAPACITY) {
			return 13;
		}
		return Math.clamp(Math.round(13.0F * c / EchoTuning.CHARGE_CAPACITY), 1, 12);
	}

	/**
	 * Adds charge to the Totem of Unending the player carries (hands first, then the hotbar, then the rest); with none,
	 * it is lost. Returns how much was added.
	 */
	public static int add(ServerPlayer player, int amount) {
		ItemStack totem = TotemOfUnendingItem.findInInventory(player);
		if (totem == null || amount <= 0) {
			return 0;
		}
		int before = get(totem);
		set(totem, before + amount);
		return get(totem) - before;
	}

	/**
	 * The Totem of Unending in the hand other than {@code placingHand}, if it has charge; else null. Client and server
	 * both ask, so a placed block's count agrees on both.
	 */
	public static @Nullable ItemStack chargedTotemBeside(Player player, InteractionHand placingHand) {
		InteractionHand other = placingHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		ItemStack stack = player.getItemInHand(other);
		return stack.is(ModItems.TOTEM_OF_UNENDING) && get(stack) > 0 ? stack : null;
	}

	/** The blocks the charge pays for: plain building blocks, nothing with contents or worth more than its look. */
	public static final TagKey<Item> PAYABLE = TagKey.create(Registries.ITEM,
			io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id("unending_building_blocks"));

	/** Whether placing {@code stack} may be paid with charge. */
	public static boolean payable(ItemStack stack) {
		return stack.is(PAYABLE) && stack.getItem() instanceof BlockItem block && !(block.getBlock() instanceof EntityBlock);
	}

	/** A block about to be used up by placing: spends one charge instead when a charged totem is in the other hand. */
	public static boolean spendInsteadOfBlock(@Nullable Player player, InteractionHand placingHand, ItemStack placed) {
		// Creative needs none; in The Beginning placed blocks heal back to the placer, so they cost nothing there anyway
		if (player == null || player.hasInfiniteMaterials() || BeginningTuning.isBeginning(player.level()) || !payable(placed)) {
			return false;
		}
		ItemStack totem = chargedTotemBeside(player, placingHand);
		if (totem == null) {
			return false;
		}
		set(totem, get(totem) - 1);
		return true;
	}
}
