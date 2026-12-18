// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.compat;

import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Everything that touches Reworked Mobs' sleepers and endermen (specs/totems-artifacts/independence.md). */
public interface SleeperHook {
	/** The hook for this game, picked once. */
	static SleeperHook get() {
		return Holder.HOOK;
	}

	/** Reworked Mobs' camps turn haunted once {@code finality} holds. */
	default void setUpHauntedCamps(Predicate<net.minecraft.server.MinecraftServer> finality) {
	}

	/** Called when a haunted camp is cleared, with its level and advancement area. */
	default void onHauntedCampCleared(java.util.function.BiConsumer<ServerLevel, AABB> listener) {
	}

	/** Takes {@code points} off the disturbance meter of sleepers within {@code radius} (a held totem's pulse). */
	default void calm(ServerLevel level, Vec3 centre, double radius, float points) {
	}

	/** Sleepers inside {@code area} stay asleep for {@code lifetimeTicks} (a full-pyramid ward); refresh to keep it. */
	default void keepAsleep(ServerLevel level, Object source, AABB area, int lifetimeTicks) {
	}

	/** Ends {@code source}'s keep-asleep area. */
	default void release(ServerLevel level, Object source) {
	}

	/** Reworked Mobs' endermen do no work inside {@code area} (any ward) for {@code lifetimeTicks}; refresh to keep it. */
	default void keepEndermenOut(ServerLevel level, Object source, AABB area, int lifetimeTicks) {
	}

	/** Ends {@code source}'s keep-endermen-out area. */
	default void releaseEndermen(ServerLevel level, Object source) {
	}

	/** A ward leaves this mob alone: a Reworked Mobs Fabricator mob still deactivated (limp, waiting to be teleported). */
	default boolean wardIgnores(Entity entity) {
		return false;
	}

	/**
	 * Starts the Totem of the Beginning's ripple: the ground round {@code centre} goes back to how it generated (Reworked
	 * Mobs' endermen's target world). False when it can't (no generated terrain here).
	 */
	default boolean restoreAround(ServerLevel level, BlockPos centre, int radius, int ticksPerBlock) {
		return false;
	}

	/**
	 * Starts the Totem of the Beginning's pulse: like {@link #restoreAround}, but each block only goes back with a chance
	 * (ores far less), never where {@code player} may not build. False when it can't.
	 */
	default boolean pulseAround(ServerLevel level, BlockPos centre, int radius, int ticksPerBlock, float chance, float oreChance,
			@org.jspecify.annotations.Nullable Player player) {
		return false;
	}

	/**
	 * Tells Reworked Mobs what its cairns give ({@code offering}: laid at some complete cairns) and which players its
	 * endermen treat as kin.
	 */
	default void setUpEndermen(Supplier<ItemStack> offering, Predicate<Player> kin) {
	}

	/** Squared distance to the nearest sleeper within {@code range} (client or server), or {@code Double.MAX_VALUE}. */
	default double nearestSleeperSqr(Level level, Vec3 centre, double range) {
		return Double.MAX_VALUE;
	}

	/** Reworked Mobs adds the piece {@code vault} gives (or none, for null) behind each noble crypt's far wall. */
	default void attachToNobleCrypts(java.util.function.BiFunction<Long, BlockPos, net.minecraft.world.level.levelgen.structure.@org.jspecify.annotations.Nullable StructurePiece> vault) {
	}

	/** Reworked Mobs' loot displays are there to place. */
	default boolean hasDisplays() {
		return false;
	}

	/** Puts {@code stack} on a Reworked Mobs loot display at {@code pos}; false if it can't. */
	default boolean placeDisplay(net.minecraft.world.level.LevelAccessor level, BlockPos pos, net.minecraft.core.Direction facing, ItemStack stack) {
		return false;
	}

	/** Plants {@code stack} point-down on a Reworked Mobs loot display at {@code pos}; false if it can't. */
	default boolean placeStuckDisplay(net.minecraft.world.level.LevelAccessor level, BlockPos pos, net.minecraft.core.Direction facing, ItemStack stack) {
		return false;
	}

	/** A sitting skeleton sleeper in {@code gear} at {@code pos}; false if it can't. */
	default boolean placeSittingSleeper(net.minecraft.world.level.LevelAccessor level, BlockPos pos, net.minecraft.core.Direction facing,
			java.util.Map<net.minecraft.world.entity.EquipmentSlot, ItemStack> gear) {
		return false;
	}

	/** Gives an entity Reworked Mobs' ghostly white look (api/Ghostly): pale, see-through, lit, white motes, a burst on death. */
	default void markGhostly(Entity entity) {
	}

	/** Whether an entity has the ghostly look. */
	default boolean isGhostly(Entity entity) {
		return false;
	}

	/** The ghostly burst of white wisps where an entity stands (what a ghostly entity shows on death). */
	default void ghostlyBurst(ServerLevel level, Entity entity) {
	}

	/** Clears Phasing, Soulfire burning, and fire on an entity. */
	default void extinguishSoulfire(net.minecraft.world.entity.LivingEntity entity) {
	}

	final class Holder {
		private static final SleeperHook HOOK = new ReworkedMobsSleepers();

		private Holder() {
		}
	}
}
