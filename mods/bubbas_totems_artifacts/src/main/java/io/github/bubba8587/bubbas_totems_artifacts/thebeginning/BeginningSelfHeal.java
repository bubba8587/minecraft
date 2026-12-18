// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Self-healing sanctuary logic and void-fall rescue for The Beginning dimension
 * (specs/totems-artifacts/the-beginning.md).
 */
public final class BeginningSelfHeal {
	private record PendingPlaced(BlockPos pos, @Nullable UUID playerId, ItemStack returnStack, boolean giveBack, long dueTick) {
	}

	private record PendingRestore(BlockPos pos, BlockState state, List<Runes.Carving> runes, long dueTick) {
	}

	private static final Map<BlockPos, PendingPlaced> PENDING_PLACED = new HashMap<>();
	private static final Map<BlockPos, PendingRestore> PENDING_RESTORE = new HashMap<>();

	private BeginningSelfHeal() {
	}

	/**
	 * Records a player-placed block in The Beginning so it returns after SELF_HEAL_TICKS. A block placed into a
	 * sanctuary block (a slab onto a slab) or into a spot waiting to heal also comes back to its owner.
	 */
	public static void onPlayerPlaced(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player, ItemStack placedCopy) {
		onPlayerPlaced(level, pos, player, placedCopy, true);
	}

	/** As above; {@code paidWithItem} false when the block cost no item (creative, or paid with Unending charge): nothing comes back. */
	public static void onPlayerPlaced(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player, ItemStack placedCopy, boolean paidWithItem) {
		if (!BeginningTuning.isBeginning(level)) {
			return;
		}
		BlockPos immutable = pos.immutable();
		boolean giveBack = paidWithItem && (player == null || !player.hasInfiniteMaterials());
		UUID id = player != null ? player.getUUID() : null;
		PENDING_PLACED.put(immutable, new PendingPlaced(immutable, id, placedCopy.copyWithCount(1), giveBack,
				level.getGameTime() + BeginningTuning.SELF_HEAL_TICKS));
	}

	/**
	 * Handles a player breaking a block in The Beginning.
	 * Returns true if the break is intercepted as a self-healing sanctuary block (caller suppresses drops).
	 */
	public static boolean onPlayerBreaking(ServerLevel level, BlockPos pos, BlockState oldState) {
		if (!BeginningTuning.isBeginning(level)) {
			return false;
		}
		BlockPos immutable = pos.immutable();
		// Taking a Totem Statue off a plinth, Heart Altar, or Finality Island is allowed; the Sifting statue heals back.
		if (oldState.is(ModBlocks.TOTEM_STATUE) && io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock.type(oldState)
				!= io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType.SIFTING) {
			return false;
		}
		// Breaking a temporary player-placed block before it auto-returns: cancel its timer and allow normal break,
		// unless it was merged into a sanctuary block (a double slab): then it returns now and the sanctuary block heals.
		PendingPlaced placed = PENDING_PLACED.remove(immutable);
		if (placed != null) {
			BlockState canonical = canonical(level, immutable);
			if (canonical == null) {
				return false;
			}
			if (placed.giveBack()) {
				returnItem(level, immutable, placed.playerId(), placed.returnStack().copy());
			}
			PENDING_RESTORE.put(immutable, new PendingRestore(immutable, canonical, List.of(),
					level.getGameTime() + BeginningTuning.SELF_HEAL_TICKS));
			return true;
		}
		// A stray block (pushed, fallen or left here): it breaks without drops and stays gone
		BlockState canonical = canonical(level, immutable);
		if (canonical == null) {
			return true;
		}
		// Snapshot any runes on this block before it is cleared.
		List<Runes.Carving> savedRunes = snapshotRunes(level, immutable);
		BlockState restoreTo = oldState.is(canonical.getBlock()) ? oldState : canonical;
		PENDING_RESTORE.put(immutable, new PendingRestore(immutable, restoreTo, savedRunes,
				level.getGameTime() + BeginningTuning.SELF_HEAL_TICKS));
		return true;
	}

	/** A block destroyed without a player in The Beginning drops nothing; true when handled (vanilla's destroy is skipped). */
	public static boolean onDestroyBlock(ServerLevel level, BlockPos pos) {
		if (!BeginningTuning.isBeginning(level)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.is(ModBlocks.TOTEM_STATUE)) {
			return false;
		}
		BlockPos immutable = pos.immutable();
		PendingPlaced placed = PENDING_PLACED.get(immutable);
		BlockState canonical = canonical(level, immutable);
		if (placed != null && canonical == null) {
			PENDING_PLACED.remove(immutable);
			level.setBlock(immutable, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			if (placed.giveBack()) {
				returnItem(level, immutable, placed.playerId(), placed.returnStack().copy());
			}
			return true;
		}
		if (canonical == null) {
			level.setBlock(immutable, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			return true;
		}
		if (placed != null) {
			PENDING_PLACED.remove(immutable);
			if (placed.giveBack()) {
				returnItem(level, immutable, placed.playerId(), placed.returnStack().copy());
			}
		}
		if (!PENDING_RESTORE.containsKey(immutable)) {
			PENDING_RESTORE.put(immutable, new PendingRestore(immutable, state.is(canonical.getBlock()) && placed == null ? state : canonical,
					snapshotRunes(level, immutable), level.getGameTime() + BeginningTuning.SELF_HEAL_TICKS));
		}
		level.setBlock(immutable, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		return true;
	}

	/** An explosion in The Beginning drops nothing: sanctuary blocks heal, strays go; returns the blocks left to blow (none). */
	public static List<BlockPos> onExplosion(ServerLevel level, net.minecraft.world.level.Explosion.BlockInteraction interaction,
			List<BlockPos> blocks) {
		if (blocks.isEmpty() || !BeginningTuning.isBeginning(level) || (interaction != net.minecraft.world.level.Explosion.BlockInteraction.DESTROY
				&& interaction != net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY)) {
			return blocks;
		}
		long due = level.getGameTime() + BeginningTuning.SELF_HEAL_TICKS;
		for (BlockPos pos : blocks) {
			BlockState state = level.getBlockState(pos);
			if (state.is(ModBlocks.TOTEM_STATUE) || PENDING_PLACED.containsKey(pos)) {
				continue;
			}
			BlockState canonical = canonical(level, pos);
			BlockPos immutable = pos.immutable();
			if (canonical == null) {
				level.setBlock(immutable, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				continue;
			}
			if (!PENDING_RESTORE.containsKey(immutable)) {
				PENDING_RESTORE.put(immutable, new PendingRestore(immutable, canonical, snapshotRunes(level, immutable), due));
			}
			level.setBlock(immutable, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		return List.of();
	}

	private static List<Runes.Carving> snapshotRunes(ServerLevel level, BlockPos pos) {
		List<Runes.Carving> chunkRunes = level.getChunkAt(pos).getAttached(ModAttachments.RUNES);
		if (chunkRunes == null || chunkRunes.isEmpty()) {
			return List.of();
		}
		List<Runes.Carving> out = new ArrayList<>();
		for (Runes.Carving c : chunkRunes) {
			if (c.pos().equals(pos)) {
				out.add(c);
			}
		}
		return out;
	}

	/** Ticks self-healing queues and void rescue inside The Beginning. */
	public static void tick(ServerLevel level) {
		if (!BeginningTuning.isBeginning(level)) {
			return;
		}
		long now = level.getGameTime();

		// 1. Return player-placed blocks
		if (!PENDING_PLACED.isEmpty()) {
			var it = PENDING_PLACED.entrySet().iterator();
			while (it.hasNext()) {
				PendingPlaced entry = it.next().getValue();
				if (now < entry.dueTick()) {
					continue;
				}
				it.remove();
				returnPlaced(level, entry);
			}
		}

		// 2. Ripple destroyed sanctuary blocks back into place
		if (!PENDING_RESTORE.isEmpty()) {
			var it = PENDING_RESTORE.entrySet().iterator();
			while (it.hasNext()) {
				PendingRestore entry = it.next().getValue();
				if (now < entry.dueTick()) {
					continue;
				}
				it.remove();
				restore(level, entry);
				playHealEffects(level, entry.pos());
			}
		}

		// 3. Anything else that changed a sanctuary block (explosions, fire, pistons, a Wither) ripples back too
		if (now % BeginningTuning.SANCTUARY_SWEEP_TICKS == 0) {
			sweep(level, now);
		}

		// 4. Void-fall rescue: gently blink falling players back to the central plaza
		for (ServerPlayer player : level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.getY() < BeginningTuning.VOID_RESCUE_Y)) {
			BlockPos spawn = BeginningSanctuaryBuilder.PLAZA_SPAWN;
			player.resetFallDistance();
			player.setDeltaMovement(Vec3.ZERO);
			player.teleportTo(level, spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5,
					java.util.Set.of(), player.getYRot(), player.getXRot(), false);
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5,
					30, 0.5, 0.8, 0.5, 0.05);
			level.sendParticles(ParticleTypes.END_ROD, spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5,
					16, 0.4, 0.6, 0.4, 0.04);
			level.playSound(null, spawn, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.35F);
		}
	}

	/** The sanctuary's canonical block at {@code pos} in this world (Finality's bridge once it stands), or null. */
	private static @Nullable BlockState canonical(ServerLevel level, BlockPos pos) {
		BeginningState state = BeginningState.get(level.getServer());
		if (!state.isSanctuaryBuilt()) {
			return null;
		}
		return BeginningSanctuaryBuilder.canonical(pos, state.isFinalityUnlocked());
	}

	/** Takes a placed block back (to the sanctuary's block, or air) and gives its item back. */
	private static void returnPlaced(ServerLevel level, PendingPlaced entry) {
		BlockState current = level.getBlockState(entry.pos());
		// A statue set on its plinth stays; anything else placed comes back, whatever became of the block
		if (current.is(ModBlocks.TOTEM_STATUE)) {
			return;
		}
		BlockState canonical = canonical(level, entry.pos());
		BlockState target = canonical != null ? canonical : Blocks.AIR.defaultBlockState();
		// A spot already waiting to heal gets its block from that heal
		if (!PENDING_RESTORE.containsKey(entry.pos()) && !current.equals(target)) {
			level.setBlock(entry.pos(), target, Block.UPDATE_ALL);
			if (canonical != null) {
				BeginningSanctuaryBuilder.reapplyRunes(level, BeginningState.get(level.getServer()), entry.pos());
			}
			playHealEffects(level, entry.pos());
		}
		if (entry.giveBack()) {
			returnItem(level, entry.pos(), entry.playerId(), entry.returnStack().copy());
		}
	}

	private static void restore(ServerLevel level, PendingRestore entry) {
		level.setBlock(entry.pos(), entry.state(), Block.UPDATE_ALL);
		BeginningSanctuaryBuilder.reapplyRunes(level, BeginningState.get(level.getServer()), entry.pos());
		if (!entry.runes().isEmpty()) {
			Map<Runes.Cell, BlockPos> toLight = new HashMap<>();
			for (Runes.Carving c : entry.runes()) {
				Runes.set(level, c.pos(), c.face(), c.rune());
				toLight.put(new Runes.Cell(c.pos(), c.face()), c.toward().orElse(null));
			}
			Runes.lightFaces(level, true, toLight, false);
		}
	}

	/** Queues every loaded sanctuary block that no longer matches the canonical layout to ripple back. */
	public static void sweep(ServerLevel level, long now) {
		BeginningState state = BeginningState.get(level.getServer());
		if (!state.isSanctuaryBuilt()) {
			return;
		}
		sweep(level, now, BeginningSanctuaryBuilder.sanctuaryLayout());
		if (state.isFinalityUnlocked()) {
			sweep(level, now, BeginningSanctuaryBuilder.finalityLayout());
		}
	}

	private static void sweep(ServerLevel level, long now, Map<BlockPos, BlockState> layout) {
		for (Map.Entry<BlockPos, BlockState> e : layout.entrySet()) {
			BlockPos pos = e.getKey();
			if (PENDING_RESTORE.containsKey(pos) || PENDING_PLACED.containsKey(pos) || !level.isLoaded(pos)) {
				continue;
			}
			// Same block is enough: neighbours may reshape a stair, and a placed slab is tracked on placement
			if (!level.getBlockState(pos).is(e.getValue().getBlock())) {
				PENDING_RESTORE.put(pos, new PendingRestore(pos, e.getValue(), List.of(), now + BeginningTuning.SELF_HEAL_TICKS));
			}
		}
	}

	private static void returnItem(ServerLevel level, BlockPos pos, @Nullable UUID playerId, ItemStack stack) {
		ServerPlayer player = playerId != null ? level.getServer().getPlayerList().getPlayer(playerId) : null;
		if (player != null && player.isAlive()) {
			if (!player.getInventory().add(stack)) {
				level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), stack));
			}
		} else {
			level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
		}
	}

	private static void playHealEffects(ServerLevel level, BlockPos pos) {
		double cx = pos.getX() + 0.5;
		double cy = pos.getY() + 0.5;
		double cz = pos.getZ() + 0.5;
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy, cz, 14, 0.35, 0.35, 0.35, 0.04);
		level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 4, 0.25, 0.25, 0.25, 0.02);
		level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 0.45F, 0.65F);
	}

	/**
	 * Flushes everything pending on server stop: placed blocks come down and go back to their owners (still online
	 * while the server stops), and broken sanctuary blocks are restored, so a restart never leaves either behind.
	 */
	public static void flushAndClear(@Nullable ServerLevel beginning) {
		if (beginning != null) {
			for (PendingPlaced entry : List.copyOf(PENDING_PLACED.values())) {
				returnPlaced(beginning, entry);
			}
			for (PendingRestore entry : PENDING_RESTORE.values()) {
				restore(beginning, entry);
			}
		}
		PENDING_PLACED.clear();
		PENDING_RESTORE.clear();
	}

	/** Whether a spot is waiting to heal or to give a placed block back (tests). */
	public static boolean isPending(BlockPos pos) {
		return PENDING_RESTORE.containsKey(pos) || PENDING_PLACED.containsKey(pos);
	}
}
