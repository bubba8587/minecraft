// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Rune-addressed Scuttler stations: 2x2 sculk patches carved with all 4 runes as patch addresses, ceiling runes 2-5
 * blocks above floor barrel spots within 5 blocks of a patch, ready-barrel checks, and stand spots.
 */
public final class ScuttlerStations {
	private static final String DELIVERED_KEY = "bubbas_world_tweaks:scuttler_delivered";
	private static final String DELIVERED_POWERED_KEY = "bubbas_world_tweaks:scuttler_delivered_powered";

	/** One rune-marked barrel spot under a ceiling block. */
	public record BarrelStation(int rune, BlockPos ceiling, BlockPos spot) {
	}

	private ScuttlerStations() {
	}

	// --- 2x2 Sculk patches & addresses ---

	private static final BlockPos[] PATCH_OFFSETS = {
			BlockPos.ZERO, new BlockPos(1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(1, 0, 1)
	};
	private static final BlockPos[] CORNER_OFFSETS = {
			BlockPos.ZERO, new BlockPos(-1, 0, 0), new BlockPos(0, 0, -1), new BlockPos(-1, 0, -1)
	};

	/** Whether all four blocks of the 2x2 patch are still sculk (even if temporarily covered on top). */
	public static boolean hasSculkBase(Level level, BlockPos corner) {
		for (BlockPos off : PATCH_OFFSETS) {
			if (!level.getBlockState(corner.offset(off)).is(Blocks.SCULK)) {
				return false;
			}
		}
		return true;
	}

	/** A valid 2x2 sculk patch: four level sculk blocks with nothing solid or liquid above each. */
	public static boolean isPatch(Level level, BlockPos corner) {
		for (BlockPos off : PATCH_OFFSETS) {
			BlockPos pos = corner.offset(off);
			if (!level.getBlockState(pos).is(Blocks.SCULK)) {
				return false;
			}
			BlockState above = level.getBlockState(pos.above());
			if (!above.getCollisionShape(level, pos.above()).isEmpty() || !above.getFluidState().isEmpty()) {
				return false;
			}
		}
		return true;
	}

	/** The 4 sculk block positions of a 2x2 patch from its north-west corner. */
	public static List<BlockPos> patchBlocks(BlockPos corner) {
		return List.of(corner.immutable(), corner.offset(1, 0, 0), corner.offset(0, 0, 1), corner.offset(1, 0, 1));
	}

	/** How many of the 4 sculk blocks in this 2x2 patch currently have a top rune carved (0 to 4). */
	public static int carvedCount(Level level, BlockPos corner) {
		int count = 0;
		for (BlockPos pos : patchBlocks(corner)) {
			if (ScuttlerRunes.at(level, pos, Direction.UP) >= 0) {
				count++;
			}
		}
		return count;
	}

	/** Rotation-free patch address: sorted list of all 4 runes carved on top of the 2x2 sculk patch, or empty if any block is blank. */
	public static List<Integer> patchAddress(Level level, BlockPos corner) {
		List<Integer> runes = new ArrayList<>(4);
		for (BlockPos pos : patchBlocks(corner)) {
			int r = ScuttlerRunes.at(level, pos, Direction.UP);
			if (r < 0) {
				return List.of();
			}
			runes.add(r);
		}
		runes.sort(Integer::compareTo);
		return List.copyOf(runes);
	}

	/** Best valid 2x2 sculk patch containing {@code sculkPos} (most carved top runes, then NW corner order). */
	public static @Nullable BlockPos findPatchContaining(Level level, BlockPos sculkPos) {
		BlockPos best = null;
		int bestCount = -1;
		for (BlockPos off : CORNER_OFFSETS) {
			BlockPos corner = sculkPos.offset(off);
			if (!isPatch(level, corner)) {
				continue;
			}
			int count = carvedCount(level, corner);
			if (count > bestCount || count == bestCount && (best == null || corner.compareTo(best) < 0)) {
				best = corner.immutable();
				bestCount = count;
			}
		}
		return best;
	}

	/** Nearest clear 2x2 sculk patch within {@code radius}: a carved one (all 4 runes) first, then any unless {@code requireCarved}. */
	public static @Nullable BlockPos findNearestPatch(Level level, BlockPos centre, int radius, boolean requireCarved, Predicate<BlockPos> skip) {
		if (!level.hasChunksAt(centre.offset(-radius - 1, 0, -radius - 1), centre.offset(radius + 1, 0, radius + 1))) {
			return null;
		}
		BlockPos carved = nearestPatch(level, centre, radius, c -> !skip.test(c) && !patchAddress(level, c).isEmpty());
		if (carved != null || requireCarved) {
			return carved;
		}
		return nearestPatch(level, centre, radius, c -> !skip.test(c));
	}

	private static @Nullable BlockPos nearestPatch(Level level, BlockPos centre, int radius, Predicate<BlockPos> accept) {
		BlockPos[] best = {null};
		double[] bestDist = {Double.MAX_VALUE};
		Set<BlockPos> seen = new HashSet<>();
		level.findBlocksInBoxByManhattanDistance(centre, radius, WorldTweaksTuning.SCUTTLER_PATCH_HEIGHT)
				.filterState(state -> state.is(Blocks.SCULK))
				.forEach((pos, state) -> {
					for (BlockPos off : CORNER_OFFSETS) {
						BlockPos corner = pos.offset(off);
						if (!seen.add(corner) || !isPatch(level, corner) || !accept.test(corner)) {
							continue;
						}
						double d = corner.offset(1, 0, 1).distSqr(centre);
						if (d < bestDist[0]) {
							best[0] = corner.immutable();
							bestDist[0] = d;
						}
					}
				});
		return best[0];
	}

	/** Whether the 2x2 patch's own blocks are all in loaded chunks. */
	public static boolean patchLoaded(Level level, BlockPos corner) {
		return level.hasChunksAt(corner, corner.offset(1, 0, 1));
	}

	/** Whether every block its barrel stations could use is in loaded chunks. */
	public static boolean stationsLoaded(Level level, BlockPos corner) {
		int r = WorldTweaksTuning.SCUTTLER_STATION_RADIUS + 1;
		return level.hasChunksAt(corner.offset(-r, 0, -r), corner.offset(r + 1, 0, r + 1));
	}

	/** Whether two 2x2 patches share a block. */
	public static boolean overlaps(BlockPos a, BlockPos b) {
		return a.getY() == b.getY() && Math.abs(a.getX() - b.getX()) <= 1 && Math.abs(a.getZ() - b.getZ()) <= 1;
	}

	// --- Ceiling-above-barrel stations ---

	/**
	 * Resolves the ground-level barrel spot directly under a ceiling block (2 to 5 blocks down, with at least 1 air
	 * block above the barrel and a sturdy floor under it), or null if blocked or too far.
	 */
	public static @Nullable BlockPos barrelSpotUnder(Level level, BlockPos ceilingPos) {
		if (!level.getBlockState(ceilingPos.below()).isAir()) {
			return null;
		}
		for (int dy = WorldTweaksTuning.SCUTTLER_CEILING_MIN; dy <= WorldTweaksTuning.SCUTTLER_CEILING_MAX; dy++) {
			BlockPos spot = ceilingPos.below(dy);
			BlockState at = level.getBlockState(spot);
			BlockPos floor = spot.below();
			BlockState below = level.getBlockState(floor);
			if (at.is(Blocks.BARREL)) {
				return below.isFaceSturdy(level, floor, Direction.UP) ? spot.immutable() : null;
			}
			if (at.isAir()) {
				if (below.is(Blocks.BARREL) || below.isAir()) {
					continue;
				}
				if (below.isFaceSturdy(level, floor, Direction.UP)) {
					return spot.immutable();
				}
				return null;
			}
			return null;
		}
		return null;
	}

	/** Whether {@code barrelSpot} is within 5 blocks horizontally (and ±2 vertically) of the 2x2 patch, and not on top of it. */
	public static boolean inStationRange(BlockPos patchCorner, BlockPos barrelSpot) {
		int minX = patchCorner.getX();
		int maxX = patchCorner.getX() + 1;
		int minZ = patchCorner.getZ();
		int maxZ = patchCorner.getZ() + 1;
		int dx = barrelSpot.getX() < minX ? minX - barrelSpot.getX() : Math.max(0, barrelSpot.getX() - maxX);
		int dz = barrelSpot.getZ() < minZ ? minZ - barrelSpot.getZ() : Math.max(0, barrelSpot.getZ() - maxZ);
		if (Math.max(dx, dz) > WorldTweaksTuning.SCUTTLER_STATION_RADIUS) {
			return false;
		}
		if (dx == 0 && dz == 0 && barrelSpot.getY() == patchCorner.getY() + 1) {
			return false;
		}
		return Math.abs(barrelSpot.getY() - (patchCorner.getY() + 1)) <= WorldTweaksTuning.SCUTTLER_PATCH_HEIGHT;
	}

	/** Up to 8 rune-marked barrel spots around a 2x2 sculk patch, sorted deterministically by distance then position. */
	public static List<BarrelStation> barrelStations(Level level, BlockPos patchCorner) {
		int scan = WorldTweaksTuning.SCUTTLER_STATION_RADIUS + WorldTweaksTuning.SCUTTLER_CEILING_MAX + WorldTweaksTuning.SCUTTLER_PATCH_HEIGHT + 1;
		List<ScuttlerRunes.Face> faces = ScuttlerRunes.near(level, patchCorner, scan);
		List<BarrelStation> found = new ArrayList<>();
		for (ScuttlerRunes.Face f : faces) {
			if (f.face() != Direction.DOWN || f.rune() < 0) {
				continue;
			}
			BlockPos spot = barrelSpotUnder(level, f.pos());
			if (spot != null && inStationRange(patchCorner, spot)) {
				found.add(new BarrelStation(f.rune(), f.pos().immutable(), spot));
			}
		}
		double cx = patchCorner.getX() + 1.0;
		double cz = patchCorner.getZ() + 1.0;
		found.sort(Comparator
				.comparingDouble((BarrelStation s) -> {
					double ddx = s.spot().getX() + 0.5 - cx;
					double ddz = s.spot().getZ() + 0.5 - cz;
					return ddx * ddx + ddz * ddz;
				})
				.thenComparing(BarrelStation::spot));
		Map<BlockPos, BarrelStation> deduped = new LinkedHashMap<>();
		for (BarrelStation s : found) {
			if (deduped.size() >= WorldTweaksTuning.SCUTTLER_MAX_BARRELS) {
				break;
			}
			deduped.putIfAbsent(s.spot(), s);
		}
		return List.copyOf(deduped.values());
	}

	/** Whether a barrel spot is empty and ready to receive a barrel. */
	public static boolean isEmptySpot(Level level, BlockPos spot) {
		BlockPos floor = spot.below();
		return level.getBlockState(spot).isAir() && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
	}

	/** Whether a barrel stands at {@code spot}. */
	public static boolean hasBarrel(Level level, BlockPos spot) {
		return level.getBlockState(spot).is(Blocks.BARREL);
	}

	// --- Ready barrel & delivered mark ---

	/**
	 * The barrel is ready to go: full (comparator 15) or powered. One a Scuttler delivered waits for its contents to
	 * change or for power to come on (having been off since it arrived).
	 */
	public static boolean isReady(Level level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) {
			return false;
		}
		boolean powered = level.hasNeighborSignal(pos);
		CompoundTag tag = barrel.components().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		if (!tag.contains(DELIVERED_KEY) || tag.getIntOr(DELIVERED_KEY, 0) != contents(barrel)) {
			return powered || AbstractContainerMenu.getRedstoneSignalFromContainer(barrel) >= 15;
		}
		boolean wasPowered = tag.getBooleanOr(DELIVERED_POWERED_KEY, false);
		if (wasPowered && !powered) {
			mark(barrel, tag, false);
		}
		return powered && !wasPowered;
	}

	/** Marks a barrel as delivered as it stands now, or clears the mark. */
	public static void markDelivered(Level level, BlockPos pos, BarrelBlockEntity barrel, boolean delivered) {
		CompoundTag tag = barrel.components().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		if (delivered) {
			tag.putInt(DELIVERED_KEY, contents(barrel));
			mark(barrel, tag, level.hasNeighborSignal(pos));
		} else {
			tag.remove(DELIVERED_KEY);
			tag.remove(DELIVERED_POWERED_KEY);
			store(barrel, tag);
		}
	}

	private static void mark(BarrelBlockEntity barrel, CompoundTag tag, boolean powered) {
		tag.putBoolean(DELIVERED_POWERED_KEY, powered);
		store(barrel, tag);
	}

	private static void store(BarrelBlockEntity barrel, CompoundTag tag) {
		DataComponentMap.Builder components = DataComponentMap.builder().addAll(barrel.components().filter(type -> type != DataComponents.CUSTOM_DATA));
		if (!tag.isEmpty()) {
			components.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		}
		barrel.setComponents(components.build());
		barrel.setChanged();
	}

	private static int contents(BarrelBlockEntity barrel) {
		int hash = 1;
		for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
			ItemStack stack = barrel.getItem(slot);
			hash = 31 * hash + (stack.isEmpty() ? 0 : ItemStack.hashItemAndComponents(stack) * 31 + stack.getCount());
		}
		return hash;
	}

	// --- Particles & stand spots ---

	/** Sculk charge sparks over a patch. */
	public static void showPatch(ServerLevel level, @Nullable BlockPos corner) {
		if (corner == null) {
			return;
		}
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, corner.getX() + 1.0, corner.getY() + 1.05, corner.getZ() + 1.0, 24, 0.5, 0.02, 0.5,
				0.01);
	}

	/** A free spot beside a barrel (level with it, then one lower, then one higher), or above it. */
	public static BlockPos standSpot(Level level, BlockPos barrel) {
		for (int dy : new int[] {0, -1, 1}) {
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos spot = barrel.relative(dir).above(dy);
				if (canStand(level, spot)) {
					return spot;
				}
			}
		}
		return barrel.above();
	}

	/** Every free spot beside a barrel (level with it, one lower or one higher). */
	public static Set<BlockPos> standSpots(Level level, BlockPos barrel) {
		Set<BlockPos> spots = new HashSet<>();
		for (int dy : new int[] {0, -1, 1}) {
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos spot = barrel.relative(dir).above(dy);
				if (canStand(level, spot)) {
					spots.add(spot);
				}
			}
		}
		return spots;
	}

	/** Where a Scuttler stranded under a dead patch comes up: the nearest free spot by it, else the top of its column. */
	public static BlockPos besideSpot(Level level, BlockPos corner) {
		BlockPos middle = corner.offset(1, 1, 1);
		return level.findBlocksInBoxByManhattanDistance(middle, 3, 2)
				.findFirst((pos, state) -> canStand(level, pos) && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty())
				.map(BlockPos::immutable)
				.orElseGet(() -> level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, middle));
	}

	private static boolean canStand(Level level, BlockPos spot) {
		BlockState at = level.getBlockState(spot);
		BlockState below = level.getBlockState(spot.below());
		return at.getCollisionShape(level, spot).isEmpty() && at.getFluidState().isEmpty()
				&& below.isFaceSturdy(level, spot.below(), Direction.UP);
	}
}
