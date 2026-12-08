// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.stoker;

import java.util.IdentityHashMap;
import java.util.List;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.Object2IntOpenCustomHashMap;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import org.jspecify.annotations.Nullable;

/** What cooks where, what is fuel, and items whose cooking leads back to themselves. */
public final class StokerCooking {
	private static final int SMELTS = 1;
	private static final int SMOKES = 2;
	private static final int BLASTS = 4;
	private static final int LOOPS = 8;
	private static final int KNOWN = 16;
	private static final List<RecipeType<? extends AbstractCookingRecipe>> TYPES = List.of(RecipeType.SMELTING, RecipeType.SMOKING,
			RecipeType.BLASTING);

	/** Item plus components: two stacks of one item with different components can cook differently. */
	private static final Hash.Strategy<ItemStack> SAME_KIND = new Hash.Strategy<>() {
		@Override
		public int hashCode(@Nullable ItemStack stack) {
			return stack == null ? 0 : ItemStack.hashItemAndComponents(stack);
		}

		@Override
		public boolean equals(@Nullable ItemStack a, @Nullable ItemStack b) {
			return a == b || a != null && b != null && ItemStack.isSameItemSameComponents(a, b);
		}
	};

	/** Per-kind flags, for the recipe set they were worked out from. */
	private static @Nullable RecipeManager cachedFor;
	private static final Object2IntOpenCustomHashMap<ItemStack> CACHE = new Object2IntOpenCustomHashMap<>(SAME_KIND);

	private StokerCooking() {
	}

	/** The recipe type a furnace block entity cooks. */
	public static RecipeType<? extends AbstractCookingRecipe> typeOf(AbstractFurnaceBlockEntity furnace) {
		if (furnace instanceof SmokerBlockEntity) {
			return RecipeType.SMOKING;
		}
		if (furnace instanceof BlastFurnaceBlockEntity) {
			return RecipeType.BLASTING;
		}
		return RecipeType.SMELTING;
	}

	/** Whether a furnace of this type cooks this stack: the furnace's own recipe check, components included, so any mod's refusal counts. */
	public static boolean cooksIn(ServerLevel level, RecipeType<? extends AbstractCookingRecipe> type, ItemStack stack) {
		return !stack.isEmpty() && (flags(level, stack) & bit(type)) != 0;
	}

	/** Some furnace type cooks it (a cooking input, never fuel). */
	public static boolean cookable(ServerLevel level, ItemStack stack) {
		return !stack.isEmpty() && (flags(level, stack) & (SMELTS | SMOKES | BLASTS)) != 0;
	}

	/** Cookable and its cooking chain doesn't come back to it: the golem takes it as input. */
	public static boolean input(ServerLevel level, ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		int flags = flags(level, stack);
		return (flags & (SMELTS | SMOKES | BLASTS)) != 0 && (flags & LOOPS) == 0;
	}

	/** Furnace fuel that nothing cooks. */
	public static boolean fuel(ServerLevel level, ItemStack stack) {
		return stack.has(DataComponents.COOKING_FUEL) && !cookable(level, stack);
	}

	/** Whether the type is a smoker's or blast furnace's (preferred over a plain furnace). */
	public static boolean specialised(RecipeType<? extends AbstractCookingRecipe> type) {
		return type != RecipeType.SMELTING;
	}

	private static int bit(RecipeType<?> type) {
		return type == RecipeType.SMOKING ? SMOKES : type == RecipeType.BLASTING ? BLASTS : SMELTS;
	}

	/** Drops the cached flags (on server stop or datapack reload). */
	public static synchronized void clearCache() {
		CACHE.clear();
		cachedFor = null;
	}

	private static synchronized int flags(ServerLevel level, ItemStack stack) {
		RecipeManager recipes = level.recipeAccess();
		if (recipes != cachedFor) {
			CACHE.clear();
			cachedFor = recipes;
		}
		int cached = CACHE.getInt(stack);
		if (cached != 0) {
			return cached;
		}
		int flags = KNOWN;
		for (RecipeType<? extends AbstractCookingRecipe> type : TYPES) {
			if (!result(level, type, stack).isEmpty()) {
				flags |= bit(type);
			}
		}
		if ((flags & (SMELTS | SMOKES | BLASTS)) != 0 && loops(level, stack)) {
			flags |= LOOPS;
		}
		CACHE.put(stack.copyWithCount(1), flags);
		return flags;
	}

	/** Checks whether any chain of cooking results across furnace types leads back to the start item. */
	private static boolean loops(ServerLevel level, ItemStack start) {
		Item target = start.getItem();
		java.util.Set<Item> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
		java.util.List<ItemStack> frontier = List.of(start);
		for (int depth = 0; depth < WorldTweaksTuning.STOKER_CHAIN_DEPTH && !frontier.isEmpty(); depth++) {
			java.util.List<ItemStack> nextFrontier = new java.util.ArrayList<>();
			for (ItemStack step : frontier) {
				for (RecipeType<? extends AbstractCookingRecipe> type : TYPES) {
					ItemStack next = result(level, type, step);
					if (next.isEmpty()) {
						continue;
					}
					if (next.is(target)) {
						return true;
					}
					if (seen.add(next.getItem())) {
						nextFrontier.add(next);
					}
				}
			}
			frontier = nextFrontier;
		}
		return false;
	}

	private static <T extends AbstractCookingRecipe> ItemStack result(ServerLevel level, RecipeType<T> type, ItemStack stack) {
		SingleRecipeInput input = new SingleRecipeInput(stack.copyWithCount(1));
		return level.recipeAccess().getRecipeFor(type, input, level).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}
}
