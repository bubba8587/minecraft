// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Placeholder stations: what counts as a pickup and a drop-off, when a barrel is ready, where the golem stands,
 * and the click-click-click route setup.
 */
public final class ScuttlerStations {
	private static final String DELIVERED_KEY = "bubbas_world_tweaks:scuttler_delivered";
	private static final String DELIVERED_POWERED_KEY = "bubbas_world_tweaks:scuttler_delivered_powered";
	private static final Map<UUID, Link> LINKS = new HashMap<>();

	private ScuttlerStations() {
	}

	/** A route being set: which golem, the pickup once clicked, and when the setup lapses. */
	private record Link(UUID golem, ResourceKey<Level> dimension, @Nullable BlockPos pickup, long expires) {
	}

	// --- Stations ---

	/** Pickup: a barrel standing on a sculk block (the barrel's position). */
	public static boolean isPickup(Level level, BlockPos barrel) {
		return level.getBlockState(barrel).is(Blocks.BARREL) && level.getBlockState(barrel.below()).is(Blocks.SCULK);
	}

	/** Drop-off: a bare sculk block with air above (the sculk's position). */
	public static boolean isDropoff(Level level, BlockPos sculk) {
		return level.getBlockState(sculk).is(Blocks.SCULK) && level.getBlockState(sculk.above()).isAir();
	}

	/**
	 * The pickup's barrel is ready to go: full (comparator 15) or powered. One a Scuttler delivered waits for its contents to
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

	/** A barrel's contents as one number. */
	private static int contents(BarrelBlockEntity barrel) {
		int hash = 1;
		for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
			ItemStack stack = barrel.getItem(slot);
			hash = 31 * hash + (stack.isEmpty() ? 0 : ItemStack.hashItemAndComponents(stack) * 31 + stack.getCount());
		}
		return hash;
	}

	/** Where a barrel sits at a drop-off. */
	public static BlockPos barrelSpot(BlockPos dropoff) {
		return dropoff.above();
	}

	/**
	 * The nearest 2x2 patch of open sculk near a station, as its north-west corner block (see {@link #isPatch}), skipping corners
	 * {@code skip} rules out.
	 */
	public static @Nullable BlockPos patchNear(Level level, BlockPos station, BlockPos pickup, BlockPos dropoff, Predicate<BlockPos> skip) {
		return level.findBlocksInBoxByManhattanDistance(station, WorldTweaksTuning.SCUTTLER_PATCH_RADIUS, WorldTweaksTuning.SCUTTLER_PATCH_HEIGHT)
				.filterState(state -> state.is(Blocks.SCULK))
				.findFirst((pos, state) -> !skip.test(pos) && isPatch(level, pos, pickup, dropoff))
				.map(BlockPos::immutable)
				.orElse(null);
	}

	public static @Nullable BlockPos patchNear(Level level, BlockPos station, BlockPos pickup, BlockPos dropoff) {
		return patchNear(level, station, pickup, dropoff, pos -> false);
	}

	/**
	 * A patch: four sculk blocks level with each other, {@code corner} the north-west one, with room to stand on each (nothing solid
	 * or liquid above), and neither the pickup's sculk nor the drop-off among them.
	 */
	public static boolean isPatch(Level level, BlockPos corner, BlockPos pickup, BlockPos dropoff) {
		BlockPos pickupSculk = pickup.below();
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				BlockPos pos = corner.offset(dx, 0, dz);
				if (pos.equals(pickupSculk) || pos.equals(dropoff) || !level.getBlockState(pos).is(Blocks.SCULK)) {
					return false;
				}
				BlockState above = level.getBlockState(pos.above());
				if (!above.getCollisionShape(level, pos.above()).isEmpty() || !above.getFluidState().isEmpty()) {
					return false;
				}
			}
		}
		return true;
	}

	/** Sculk charge sparks over a patch, so the player sees which one a route uses. */
	public static void showPatch(ServerLevel level, @Nullable BlockPos corner) {
		if (corner == null) {
			return;
		}
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, corner.getX() + 1.0, corner.getY() + 1.05, corner.getZ() + 1.0, 24, 0.5, 0.02, 0.5,
				0.01);
	}

	/** A free spot beside a station's barrel (level with it, then one lower, then one higher), or above it. */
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

	/** Every free spot beside a station's barrel (level with it, one lower or one higher). */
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

	private static boolean canStand(Level level, BlockPos spot) {
		BlockState at = level.getBlockState(spot);
		BlockState below = level.getBlockState(spot.below());
		return at.getCollisionShape(level, spot).isEmpty() && at.getFluidState().isEmpty()
				&& below.isFaceSturdy(level, spot.below(), Direction.UP);
	}

	// --- Route setup ---

	/** Right-click on the golem: the next two block clicks set its pickup and drop-off. */
	public static void startLink(ServerLevel level, Player player, ScuttlerGolem golem) {
		if (golem.isCarrying()) {
			tell(level, player, "busy", true, SoundEvents.SCULK_CLICKING_STOP, 0.8F);
			return;
		}
		LINKS.put(player.getUUID(), new Link(golem.getUUID(), level.dimension(), null,
				level.getGameTime() + WorldTweaksTuning.SCUTTLER_LINK_TICKS));
		tell(level, player, "pick_pickup", false, SoundEvents.SCULK_CLICKING, 1.0F);
	}

	/** Block clicks during route setup (specs/world-tweaks/scuttler-golem.md "Route clicks"). */
	public static InteractionResult onUseBlock(Player player, Level world, InteractionHand hand, BlockHitResult hit) {
		if (!(world instanceof ServerLevel level) || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		Link link = LINKS.get(player.getUUID());
		if (link == null) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		if (level.getGameTime() > link.expires() || player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty()
				|| !state.is(Blocks.BARREL) && !state.is(Blocks.SCULK)) {
			LINKS.remove(player.getUUID());
			return InteractionResult.PASS;
		}
		if (!level.dimension().equals(link.dimension())) {
			return fail(level, player, "other_dimension");
		}
		if (link.pickup() == null) {
			if (!isPickup(level, pos)) {
				return fail(level, player, "not_pickup");
			}
			if (patchNear(level, pos, pos, pos.below()) == null) {
				return fail(level, player, "no_pickup_patch");
			}
			LINKS.put(player.getUUID(), new Link(link.golem(), link.dimension(), pos.immutable(), link.expires()));
			tell(level, player, "pick_dropoff", false, SoundEvents.SCULK_CLICKING, 1.3F);
			return InteractionResult.SUCCESS;
		}
		if (!isDropoff(level, pos)) {
			return fail(level, player, "not_dropoff");
		}
		if (patchNear(level, pos, link.pickup(), pos) == null) {
			return fail(level, player, "no_dropoff_patch");
		}
		if (patchNear(level, link.pickup(), link.pickup(), pos) == null) {
			return fail(level, player, "no_pickup_patch");
		}
		if (!(level.getEntity(link.golem()) instanceof ScuttlerGolem golem)) {
			return fail(level, player, "golem_gone");
		}
		if (!golem.setRoute(link.pickup(), pos.immutable())) {
			return fail(level, player, "busy");
		}
		LINKS.remove(player.getUUID());
		showPatch(level, patchNear(level, link.pickup(), link.pickup(), pos));
		showPatch(level, patchNear(level, pos, link.pickup(), pos));
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.0F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	/** A wrong station click: the hint, and the setup ends (only this one click is used up). */
	private static InteractionResult fail(ServerLevel level, Player player, String key) {
		LINKS.remove(player.getUUID());
		tell(level, player, key, true, SoundEvents.SCULK_CLICKING_STOP, 0.8F);
		return InteractionResult.SUCCESS;
	}

	/** Whether this player is setting a route (tests). */
	public static boolean isLinking(Player player) {
		return LINKS.containsKey(player.getUUID());
	}

	/** Drops one player's pending route setup (disconnect). */
	public static void clearPlayer(UUID player) {
		LINKS.remove(player);
	}

	/** Drops all pending route setups (server stop). */
	public static void clearAll() {
		LINKS.clear();
	}

	/** A setup step: its prompt and sound; a refusal (warn): the sound and a puff of smoke, no text. */
	private static void tell(ServerLevel level, Player player, String key, boolean warn, SoundEvent sound, float pitch) {
		if (warn) {
			net.minecraft.world.phys.Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.8));
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, at.x, at.y - 0.2, at.z, 6, 0.1, 0.1, 0.1, 0.01);
		} else {
			player.sendOverlayMessage(Component.translatable("message.bubbas_world_tweaks.scuttler." + key));
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
	}
}
