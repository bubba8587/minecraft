// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.stoker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.mixin.AbstractFurnaceStokerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Stoker Golem's work: finding its chests and furnaces, picking the next trip, and moving items at the end of one. */
public final class StokerWork {
	public static final int SLOT_INPUT = 0;
	public static final int SLOT_FUEL = 1;
	public static final int SLOT_RESULT = 2;

	private StokerWork() {
	}

	/** The item move at the end of a trip. */
	public enum Transfer {
		TAKE_INPUT(false), TAKE_FUEL(false), TAKE_OUTPUT(true), LOAD(true), FUEL(true), STORE(false);

		public final boolean atFurnace;

		Transfer(boolean atFurnace) {
			this.atFurnace = atFurnace;
		}
	}

	/** One trip: go to {@code pos}, do {@code transfer} with {@code item} (up to {@code count}, from {@code slot}), then go on to {@code then}. */
	public record Task(Transfer transfer, BlockPos pos, int slot, Item item, int count, @Nullable BlockPos then) {
	}

	public record Chest(BlockPos pos, Container container) {
		/** A chest vanilla's item transport would use (a double chest as one), or null. */
		public static @org.jspecify.annotations.Nullable Chest of(TransportItemsBetweenContainers.@org.jspecify.annotations.Nullable TransportItemTarget target, net.minecraft.world.level.Level level) {
			if (target == null || !(target.state().getBlock() instanceof ChestBlock block)) {
				return null;
			}
			Container container = ChestBlock.getContainer(block, target.state(), level, target.pos(), false);
			return container == null ? null : new Chest(target.pos(), container);
		}
	}

	public record Furnace(BlockPos pos, AbstractFurnaceBlockEntity entity, RecipeType<? extends AbstractCookingRecipe> type) {
	}

	/** The chests and furnaces in reach, nearest first. */
	public record Site(List<Chest> chests, List<Furnace> furnaces) {
		public @Nullable Chest chest(BlockPos pos) {
			for (Chest chest : this.chests) {
				if (chest.pos.equals(pos)) {
					return chest;
				}
			}
			return null;
		}

		public @Nullable Furnace furnace(BlockPos pos) {
			for (Furnace furnace : this.furnaces) {
				if (furnace.pos.equals(pos)) {
					return furnace;
				}
			}
			return null;
		}

		public boolean anyBurning() {
			return this.furnaces.stream().anyMatch(f -> ((AbstractFurnaceStokerAccessor) f.entity).bubbas_world_tweaks$litTimeRemaining() > 0);
		}
	}

	// --- Finding chests and furnaces ---

	/** Chests (any {@link ChestBlockEntity}: chests, trapped and copper chests) and furnaces around the golem, the copper golem's way. */
	public static Site scan(ServerLevel level, StokerGolem golem, Predicate<BlockPos> skip) {
		int h = golem.workRange();
		AABB area = new AABB(golem.blockPosition()).inflate(h, WorldTweaksTuning.STOKER_SEARCH_HEIGHT, h);
		List<Chest> chests = new ArrayList<>();
		List<Furnace> furnaces = new ArrayList<>();
		for (ChunkPos chunkPos : ChunkPos.rangeClosed(ChunkPos.containing(golem.blockPosition()), Math.floorDiv(h, 16) + 1).toList()) {
			LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z());
			if (chunk == null) {
				continue;
			}
			for (BlockEntity entity : chunk.getBlockEntities().values()) {
				BlockPos pos = entity.getBlockPos();
				if (!area.contains(pos.getX(), pos.getY(), pos.getZ()) || skip.test(pos)
						|| entity instanceof BaseContainerBlockEntity base && base.isLocked()) {
					continue;
				}
				if (entity instanceof ChestBlockEntity) {
					if (ChestBlock.isChestBlockedAt(level, pos)) {
						continue;
					}
					TransportItemsBetweenContainers.TransportItemTarget target = TransportItemsBetweenContainers.TransportItemTarget
							.tryCreatePossibleTarget(entity, level);
					Chest chest = Chest.of(target, level);
					if (chest != null) {
						chests.add(chest);
					}
				} else if (entity instanceof AbstractFurnaceBlockEntity furnace) {
					furnaces.add(new Furnace(pos, furnace, StokerCooking.typeOf(furnace)));
				}
			}
		}
		Vec3 at = golem.position();
		chests.sort(Comparator.comparingDouble(c -> c.pos.distToCenterSqr(at)));
		furnaces.sort(Comparator.comparingDouble(f -> f.pos.distToCenterSqr(at)));
		return new Site(chests, furnaces);
	}

	// --- Picking the next trip ---

	/** The next trip: carry what it holds on, else empty a furnace, else fuel one, else load one. */
	public static @Nullable Task plan(ServerLevel level, StokerGolem golem, Site site) {
		ItemStack held = golem.getMainHandItem();
		if (!held.isEmpty()) {
			return route(level, site, held);
		}
		Task task = emptyFurnace(level, site);
		if (task == null) {
			task = fuelFurnace(level, site);
		}
		if (task == null) {
			task = loadFurnace(level, site, golem.lastInput());
		}
		if (task == null) {
			task = emptyAnyOutput(site);
		}
		return task;
	}

	/** Where a held stack goes: a furnace that cooks it, a furnace short of fuel, or a chest. */
	public static @Nullable Task route(ServerLevel level, Site site, ItemStack held) {
		if (StokerCooking.input(level, held)) {
			Furnace furnace = furnaceFor(level, site, held);
			if (furnace != null) {
				return new Task(Transfer.LOAD, furnace.pos, SLOT_INPUT, held.getItem(), held.getCount(), null);
			}
		} else if (StokerCooking.fuel(level, held)) {
			for (Furnace furnace : site.furnaces) {
				if (fuelDeficit(level, furnace) > 0 && fuelFits(furnace, held)) {
					return new Task(Transfer.FUEL, furnace.pos, SLOT_FUEL, held.getItem(), held.getCount(), null);
				}
			}
		}
		return store(site, held);
	}

	/** Output into a chest: one already holding that item with room, else one with an empty slot. */
	public static @Nullable Task store(Site site, ItemStack held) {
		Chest chest = chestFor(site, held);
		return chest == null ? null : new Task(Transfer.STORE, chest.pos, -1, held.getItem(), held.getCount(), null);
	}

	/** Finished output, leftover non-fuel in the fuel slot, and an input this furnace can never cook (it would block it forever). */
	private static @Nullable Task emptyFurnace(ServerLevel level, Site site) {
		for (Furnace furnace : site.furnaces) {
			Container f = furnace.entity;
			ItemStack stuck = f.getItem(SLOT_INPUT);
			if (!stuck.isEmpty() && !StokerCooking.cooksIn(level, furnace.type, stuck) && chestFor(site, stuck) != null) {
				return new Task(Transfer.TAKE_OUTPUT, furnace.pos, SLOT_INPUT, stuck.getItem(), stuck.getCount(), null);
			}
			ItemStack out = f.getItem(SLOT_RESULT);
			boolean done = f.getItem(SLOT_INPUT).isEmpty() || out.getCount() >= WorldTweaksTuning.STOKER_OUTPUT_BATCH
					|| out.getCount() >= f.getMaxStackSize(out);
			if (!out.isEmpty() && done && chestFor(site, out) != null) {
				return new Task(Transfer.TAKE_OUTPUT, furnace.pos, SLOT_RESULT, out.getItem(), out.getCount(), null);
			}
			ItemStack left = f.getItem(SLOT_FUEL);
			if (!left.isEmpty() && !left.has(DataComponents.COOKING_FUEL) && chestFor(site, left) != null) {
				return new Task(Transfer.TAKE_OUTPUT, furnace.pos, SLOT_FUEL, left.getItem(), left.getCount(), null);
			}
		}
		return null;
	}

	/** With nothing else to do, any finished output goes to a chest, even short of a batch. */
	private static @Nullable Task emptyAnyOutput(Site site) {
		for (Furnace furnace : site.furnaces) {
			ItemStack out = furnace.entity.getItem(SLOT_RESULT);
			if (!out.isEmpty() && chestFor(site, out) != null) {
				return new Task(Transfer.TAKE_OUTPUT, furnace.pos, SLOT_RESULT, out.getItem(), out.getCount(), null);
			}
		}
		return null;
	}

	private static @Nullable Task fuelFurnace(ServerLevel level, Site site) {
		for (Furnace furnace : site.furnaces) {
			int deficit = fuelDeficit(level, furnace);
			if (deficit <= 0) {
				continue;
			}
			for (Chest chest : site.chests) {
				Container c = chest.container;
				for (int slot = 0; slot < c.getContainerSize(); slot++) {
					ItemStack stack = c.getItem(slot);
					if (!StokerCooking.fuel(level, stack) || !fuelFits(furnace, stack)) {
						continue;
					}
					int burn = burnTicks(level, furnace, stack);
					if (burn <= 0) {
						continue;
					}
					int count = Math.min(Math.min((deficit + burn - 1) / burn, stack.getCount()),
							Math.min(WorldTweaksTuning.STOKER_CARRY, room(furnace.entity, SLOT_FUEL, stack)));
					if (count > 0) {
						return new Task(Transfer.TAKE_FUEL, chest.pos, slot, stack.getItem(), count, furnace.pos);
					}
				}
			}
		}
		return null;
	}

	private static @Nullable Task loadFurnace(ServerLevel level, Site site, @Nullable Item last) {
		Task fallback = null;
		for (Chest chest : site.chests) {
			Container c = chest.container;
			for (int slot = 0; slot < c.getContainerSize(); slot++) {
				ItemStack stack = c.getItem(slot);
				if (!StokerCooking.input(level, stack) || fallback != null && stack.is(fallback.item())) {
					continue;
				}
				Furnace furnace = furnaceFor(level, site, stack);
				if (furnace == null) {
					continue;
				}
				int count = Math.min(Math.min(stack.getCount(), WorldTweaksTuning.STOKER_CARRY), room(furnace.entity, SLOT_INPUT, stack));
				Task task = new Task(Transfer.TAKE_INPUT, chest.pos, slot, stack.getItem(), count, furnace.pos);
				if (last == null || !stack.is(last)) {
					return task;
				}
				if (fallback == null) {
					fallback = task;
				}
			}
		}
		return fallback;
	}

	/**
	 * The furnace for a cooking input: one whose type cooks it and whose input slot is empty or holds the same item with room.
	 * Smokers and blast furnaces first, then an empty input slot, then the nearest.
	 */
	public static @Nullable Furnace furnaceFor(ServerLevel level, Site site, ItemStack stack) {
		Furnace best = null;
		int bestScore = Integer.MIN_VALUE;
		for (Furnace furnace : site.furnaces) {
			if (!StokerCooking.cooksIn(level, furnace.type, stack) || room(furnace.entity, SLOT_INPUT, stack) <= 0) {
				continue;
			}
			int score = (StokerCooking.specialised(furnace.type) ? 2 : 0) + (furnace.entity.getItem(SLOT_INPUT).isEmpty() ? 1 : 0);
			if (score > bestScore) {
				best = furnace;
				bestScore = score;
			}
		}
		return best;
	}

	/** Burn ticks still needed to cook what's in the input slot, beyond the flame and the fuel already there. */
	public static int fuelDeficit(ServerLevel level, Furnace furnace) {
		AbstractFurnaceBlockEntity f = furnace.entity;
		ItemStack input = f.getItem(SLOT_INPUT);
		if (!StokerCooking.cooksIn(level, furnace.type, input)) {
			return 0;
		}
		AbstractFurnaceStokerAccessor timers = (AbstractFurnaceStokerAccessor) f;
		int perItem = timers.bubbas_world_tweaks$cookingTotalTime() > 0 ? timers.bubbas_world_tweaks$cookingTotalTime()
				: AbstractFurnaceBlockEntity.BURN_TIME_STANDARD;
		int needed = input.getCount() * perItem - timers.bubbas_world_tweaks$cookingTimer();
		ItemStack fuel = f.getItem(SLOT_FUEL);
		int have = timers.bubbas_world_tweaks$litTimeRemaining() + (fuel.isEmpty() ? 0 : fuel.getCount() * burnTicks(level, furnace, fuel));
		return needed - have;
	}

	private static int burnTicks(ServerLevel level, Furnace furnace, ItemStack fuel) {
		return ((AbstractFurnaceStokerAccessor) furnace.entity).bubbas_world_tweaks$burnDuration(level, fuel);
	}

	private static boolean fuelFits(Furnace furnace, ItemStack fuel) {
		return room(furnace.entity, SLOT_FUEL, fuel) > 0;
	}

	/** How many of the stack fit in a slot: all of a stack's worth if empty, the rest of the stack if it holds the same item. */
	public static int room(Container container, int slot, ItemStack stack) {
		ItemStack there = container.getItem(slot);
		if (there.isEmpty()) {
			return container.canPlaceItem(slot, stack) ? container.getMaxStackSize(stack) : 0;
		}
		return ItemStack.isSameItemSameComponents(there, stack) ? Math.max(0, container.getMaxStackSize(there) - there.getCount()) : 0;
	}

	private static @Nullable Chest chestFor(Site site, ItemStack stack) {
		Chest empty = null;
		for (Chest chest : site.chests) {
			Container c = chest.container;
			for (int slot = 0; slot < c.getContainerSize(); slot++) {
				ItemStack there = c.getItem(slot);
				if (there.isEmpty()) {
					if (empty == null && c.canPlaceItem(slot, stack)) {
						empty = chest;
					}
				} else if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < c.getMaxStackSize(there)) {
					return chest;
				}
			}
		}
		return empty;
	}

	// --- Moving items at the end of a trip ---

	/** Takes up to {@code count} of {@code item} from a container, the given slot first. */
	public static ItemStack take(Container container, int preferredSlot, Item item, int count) {
		ItemStack taken = ItemStack.EMPTY;
		for (int i = -1; i < container.getContainerSize() && taken.getCount() < count; i++) {
			int slot = i < 0 ? preferredSlot : i;
			if (slot < 0 || slot >= container.getContainerSize() || i == preferredSlot) {
				continue;
			}
			ItemStack there = container.getItem(slot);
			if (!there.is(item) || !taken.isEmpty() && !ItemStack.isSameItemSameComponents(there, taken)) {
				continue;
			}
			ItemStack part = container.removeItem(slot, count - taken.getCount());
			if (taken.isEmpty()) {
				taken = part;
			} else {
				taken.grow(part.getCount());
			}
		}
		container.setChanged();
		return taken;
	}

	/** Puts as much of the stack as fits into one slot; returns what's left. */
	public static ItemStack putInto(Container container, int slot, ItemStack stack) {
		int fit = Math.min(room(container, slot, stack), stack.getCount());
		if (fit <= 0) {
			return stack;
		}
		ItemStack there = container.getItem(slot);
		if (there.isEmpty()) {
			container.setItem(slot, stack.split(fit));
		} else {
			there.grow(fit);
			stack.shrink(fit);
			container.setItem(slot, there);
		}
		container.setChanged();
		return stack;
	}

	/** Puts as much of the stack as fits into a container, topping up matching stacks before empty slots; returns what's left. */
	public static ItemStack store(Container container, ItemStack stack) {
		for (int slot = 0; slot < container.getContainerSize() && !stack.isEmpty(); slot++) {
			if (ItemStack.isSameItemSameComponents(container.getItem(slot), stack)) {
				stack = putInto(container, slot, stack);
			}
		}
		for (int slot = 0; slot < container.getContainerSize() && !stack.isEmpty(); slot++) {
			if (container.getItem(slot).isEmpty()) {
				stack = putInto(container, slot, stack);
			}
		}
		return stack;
	}
}
