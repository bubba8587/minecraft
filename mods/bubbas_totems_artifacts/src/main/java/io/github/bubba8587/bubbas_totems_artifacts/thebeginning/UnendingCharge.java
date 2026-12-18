// dte:C6,B19,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The Totem of Unending's charge (specs/totems-artifacts/echoes.md, "The Unending charge"): ghosts laid to rest fill
 * it; each block placed with the totem in the other hand spends its cost instead of the block. Stored on the stack, shown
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

	/** Plain building blocks: one charge each. */
	public static final TagKey<Item> BUILDING = tag("unending_building_blocks");
	/** Ores, metal blocks, shulker boxes. */
	public static final TagKey<Item> VALUABLE = tag("unending_cost_valuable");
	/** Diamond and emerald, ancient debris, conduit, Wanderite. */
	public static final TagKey<Item> PRECIOUS = tag("unending_cost_precious");
	/** Netherite block, beacon, spawner, wither skeleton skull. */
	public static final TagKey<Item> PRICELESS = tag("unending_cost_priceless");
	/** Dragon egg, dragon head, heavy core. */
	public static final TagKey<Item> UNIQUE = tag("unending_cost_unique");
	/** Item components that hold contents: a copy paid with charge comes back without them. */
	private static final List<DataComponentType<?>> CONTENTS = List.of(DataComponents.CONTAINER, DataComponents.CONTAINER_LOOT,
			DataComponents.BUNDLE_CONTENTS, DataComponents.BEES, DataComponents.BLOCK_ENTITY_DATA);

	private static TagKey<Item> tag(String name) {
		return TagKey.create(Registries.ITEM, io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id(name));
	}

	/** The charge placing {@code stack} costs: the highest of its tags and its rarity; 0 if it isn't a block. */
	public static int cost(ItemStack stack) {
		if (!(stack.getItem() instanceof BlockItem)) {
			return 0;
		}
		int cost = stack.is(BUILDING) ? EchoTuning.COST_BUILDING : EchoTuning.COST_DEFAULT;
		cost = Math.max(cost, switch (stack.getRarity()) {
			case EPIC -> EchoTuning.COST_UNIQUE;
			case RARE -> EchoTuning.COST_PRICELESS;
			case UNCOMMON -> EchoTuning.COST_VALUABLE;
			default -> 0;
		});
		if (stack.is(UNIQUE)) {
			return Math.max(cost, EchoTuning.COST_UNIQUE);
		}
		if (stack.is(PRICELESS)) {
			return Math.max(cost, EchoTuning.COST_PRICELESS);
		}
		if (stack.is(PRECIOUS)) {
			return Math.max(cost, EchoTuning.COST_PRECIOUS);
		}
		return stack.is(VALUABLE) ? Math.max(cost, EchoTuning.COST_VALUABLE) : cost;
	}

	/**
	 * A block about to be used up by placing: when a totem in the other hand holds its whole cost, spends that instead of
	 * the block, and the copy left behind loses any contents (a placed full shulker box leaves an empty one in hand).
	 */
	public static boolean spendInsteadOfBlock(@Nullable Player player, InteractionHand placingHand, ItemStack placed) {
		// Creative needs none; in The Beginning placed blocks heal back to the placer, so they cost nothing there anyway
		if (player == null || player.hasInfiniteMaterials() || BeginningTuning.isBeginning(player.level())) {
			return false;
		}
		ItemStack totem = chargedTotemBeside(player, placingHand);
		int cost = cost(placed);
		if (totem == null || cost <= 0 || get(totem) < cost) {
			return false;
		}
		set(totem, get(totem) - cost);
		emptied(player, placed);
		return true;
	}

	/** Takes the contents off the copy left in hand: the stack itself if it's one, else one of it swapped for an empty copy. */
	private static void emptied(Player player, ItemStack stack) {
		ItemStack empty = stack.copyWithCount(1);
		CONTENTS.forEach(type -> reset(empty, type));
		if (ItemStack.isSameItemSameComponents(empty, stack)) {
			return;
		}
		if (stack.getCount() == 1) {
			CONTENTS.forEach(type -> reset(stack, type));
			return;
		}
		stack.shrink(1);
		player.getInventory().placeItemBackInInventory(empty, net.minecraft.util.Prediction.PREDICTED);
	}

	/** Puts one component back to the item's default (an empty chest still carries its empty container). */
	private static <T> void reset(ItemStack stack, DataComponentType<T> type) {
		T fallback = stack.getItem().components().get(type);
		if (fallback == null) {
			stack.remove(type);
		} else {
			stack.set(type, fallback);
		}
	}
}
