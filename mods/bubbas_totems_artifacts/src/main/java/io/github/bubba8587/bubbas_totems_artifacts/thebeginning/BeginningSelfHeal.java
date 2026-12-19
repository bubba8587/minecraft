// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The sanctuary's safety net and void rescue (specs/totems-artifacts/the-beginning.md): players can't change The
 * Beginning (BeginningUntouchable), so a sweep heals whatever changed anyway, and a player falling into the void is
 * blinked back to the plaza.
 */
public final class BeginningSelfHeal {
	private record PendingRestore(BlockPos pos, BlockState state, long dueTick) {
	}

	private static final Map<BlockPos, PendingRestore> PENDING_RESTORE = new HashMap<>();

	private BeginningSelfHeal() {
	}

	/** Each tick in The Beginning: due heals ripple back, the sweep, the void rescue. */
	public static void tick(ServerLevel level) {
		if (!BeginningTuning.isBeginning(level)) {
			return;
		}
		long now = level.getGameTime();
		if (!PENDING_RESTORE.isEmpty()) {
			var it = PENDING_RESTORE.values().iterator();
			while (it.hasNext()) {
				PendingRestore entry = it.next();
				if (now >= entry.dueTick()) {
					it.remove();
					restore(level, entry);
					playHealEffects(level, entry.pos());
				}
			}
		}
		if (now % BeginningTuning.SANCTUARY_SWEEP_TICKS == 0) {
			sweep(level, now);
		}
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

	private static void restore(ServerLevel level, PendingRestore entry) {
		level.setBlock(entry.pos(), entry.state(), Block.UPDATE_ALL);
		BeginningSanctuaryBuilder.reapplyRunes(level, BeginningState.get(level.getServer()), entry.pos());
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
			if (PENDING_RESTORE.containsKey(pos) || !level.isLoaded(pos)) {
				continue;
			}
			// Same block is enough (neighbors may reshape a stair); a statue of the layout must face as built too
			BlockState here = level.getBlockState(pos);
			if (!here.is(e.getValue().getBlock()) || e.getValue().is(io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks.TOTEM_STATUE) && !here.equals(e.getValue())) {
				PENDING_RESTORE.put(pos, new PendingRestore(pos, e.getValue(), now + BeginningTuning.SELF_HEAL_TICKS));
			}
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

	/** At server stop: every heal still waiting lands now. */
	public static void flushAndClear(@Nullable ServerLevel beginning) {
		if (beginning != null) {
			PENDING_RESTORE.values().forEach(entry -> restore(beginning, entry));
		}
		PENDING_RESTORE.clear();
	}
}
