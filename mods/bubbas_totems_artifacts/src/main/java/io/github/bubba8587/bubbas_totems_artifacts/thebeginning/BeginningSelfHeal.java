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
	private record PendingPlaced(BlockPos pos, @Nullable UUID playerId, ItemStack returnStack, boolean creative, long dueTick) {
	}

	private record PendingRestore(BlockPos pos, BlockState state, List<Runes.Carving> runes, long dueTick) {
	}

	private static final Map<BlockPos, PendingPlaced> PENDING_PLACED = new HashMap<>();
	private static final Map<BlockPos, PendingRestore> PENDING_RESTORE = new HashMap<>();

	private BeginningSelfHeal() {
	}

	/** Records a player-placed block in The Beginning so it returns after SELF_HEAL_TICKS. */
	public static void onPlayerPlaced(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player, ItemStack placedCopy) {
		if (!BeginningTuning.isBeginning(level)) {
			return;
		}
		BlockPos immutable = pos.immutable();
		// If they placed something into a spot currently waiting to heal back, let the heal overwrite it.
		if (PENDING_RESTORE.containsKey(immutable)) {
			return;
		}
		boolean creative = player != null && player.isCreative();
		UUID id = player != null ? player.getUUID() : null;
		PENDING_PLACED.put(immutable, new PendingPlaced(immutable, id, placedCopy.copyWithCount(1), creative,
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
		// Taking a Totem Statue off a plinth, Heart Altar, or Finality Island is always allowed.
		if (oldState.is(ModBlocks.TOTEM_STATUE)) {
			return false;
		}
		// Breaking a temporary player-placed block before it auto-returns: cancel its timer and allow normal break.
		if (PENDING_PLACED.remove(immutable) != null) {
			return false;
		}
		// Snapshot any runes on this block before it is cleared.
		List<Runes.Carving> savedRunes = snapshotRunes(level, immutable);
		PENDING_RESTORE.put(immutable, new PendingRestore(immutable, oldState, savedRunes,
				level.getGameTime() + BeginningTuning.SELF_HEAL_TICKS));
		return true;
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
				BlockState current = level.getBlockState(entry.pos());
				if (current.isAir() || current.is(ModBlocks.TOTEM_STATUE)) {
					continue;
				}
				level.setBlock(entry.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				playHealEffects(level, entry.pos());
				if (!entry.creative() && !entry.returnStack().isEmpty()) {
					returnItem(level, entry.pos(), entry.playerId(), entry.returnStack().copy());
				}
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
				level.setBlock(entry.pos(), entry.state(), Block.UPDATE_ALL);
				if (!entry.runes().isEmpty()) {
					Map<Runes.Cell, BlockPos> toLight = new HashMap<>();
					for (Runes.Carving c : entry.runes()) {
						Runes.set(level, c.pos(), c.face(), c.rune());
						toLight.put(new Runes.Cell(c.pos(), c.face()), c.toward().orElse(null));
					}
					Runes.lightFaces(level, true, toLight, false);
				}
				playHealEffects(level, entry.pos());
			}
		}

		// 3. Void-fall rescue: gently blink falling players back to the central plaza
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

	/** Flushes all pending restores immediately on server stop so shutdown never leaves holes. */
	public static void flushAndClear(@Nullable ServerLevel beginning) {
		if (beginning != null) {
			for (PendingRestore entry : PENDING_RESTORE.values()) {
				beginning.setBlock(entry.pos(), entry.state(), Block.UPDATE_ALL);
				if (!entry.runes().isEmpty()) {
					Map<Runes.Cell, BlockPos> toLight = new HashMap<>();
					for (Runes.Carving c : entry.runes()) {
						Runes.set(beginning, c.pos(), c.face(), c.rune());
						toLight.put(new Runes.Cell(c.pos(), c.face()), c.toward().orElse(null));
					}
					Runes.lightFaces(beginning, true, toLight, false);
				}
			}
		}
		PENDING_PLACED.clear();
		PENDING_RESTORE.clear();
	}
}
