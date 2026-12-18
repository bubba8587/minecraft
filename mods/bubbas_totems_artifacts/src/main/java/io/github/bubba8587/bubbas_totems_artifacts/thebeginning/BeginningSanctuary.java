// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Orchestrates The Beginning sanctuary: initial construction, cardinal gate syncing,
 * plinth validation, gated Heart Altar, and triggering the Finality 5th bridge & island
 * (specs/totems-artifacts/the-beginning.md).
 */
public final class BeginningSanctuary {
	private BeginningSanctuary() {
	}

	/** Returns The Beginning ServerLevel if registered on this server. */
	public static @Nullable ServerLevel level(MinecraftServer server) {
		return server.getLevel(BeginningTuning.DIMENSION);
	}

	/** Ensures the sanctuary exists and all 3 cardinal gates match current progression. */
	public static void ensureReady(ServerLevel beginning) {
		BeginningState state = BeginningState.get(beginning.getServer());
		if (!state.isSanctuaryBuilt()) {
			BeginningSanctuaryBuilder.buildSanctuary(beginning);
			state.markSanctuaryBuilt();
		}
		syncAllGates(beginning, state);
	}

	/** Syncs all 3 standing cardinal gates' runes and white portals inside The Beginning. */
	public static void syncAllGates(ServerLevel beginning, BeginningState state) {
		for (BeginningSanctuaryBuilder.CardinalGate gate : BeginningSanctuaryBuilder.GATES) {
			BeginningSanctuaryBuilder.syncGate(beginning, state, gate);
		}
	}

	/** Called when a player enters a normal dimension (e.g. Nether or End) to reveal its pattern in The Beginning. */
	public static void onDimensionVisited(MinecraftServer server, Identifier dimensionId) {
		if (!BeginningPatterns.isLinkableDimension(dimensionId)) {
			return;
		}
		BeginningState state = BeginningState.get(server);
		if (state.reveal(dimensionId)) {
			ServerLevel beginning = level(server);
			if (beginning != null && state.isSanctuaryBuilt()) {
				BeginningSanctuaryBuilder.CardinalGate gate = BeginningSanctuaryBuilder.gateForDimension(dimensionId);
				if (gate != null) {
					BeginningSanctuaryBuilder.syncGate(beginning, state, gate);
				}
			}
		}
	}

	/** Called when a player steps through a carved 14-rune gate from {@code sourceDim} into The Beginning. */
	public static void onDimensionLinked(MinecraftServer server, Identifier sourceDim, BlockPos returnPos) {
		onDimensionLinked(server, sourceDim, returnPos, null, false);
	}

	/**
	 * As above, for one player: their own exit is where they came from; a carved gate (not a pocket gate) is also the
	 * world-wide fallback exit.
	 */
	public static void onDimensionLinked(MinecraftServer server, Identifier sourceDim, BlockPos returnPos,
			java.util.@Nullable UUID player, boolean pocketGate) {
		BeginningState state = BeginningState.get(server);
		if (player != null) {
			state.setReturnGate(player, sourceDim, returnPos);
		}
		if (!pocketGate) {
			state.setReturnGate(sourceDim, returnPos);
		}
		boolean newlyLinked = state.link(sourceDim);
		ServerLevel beginning = level(server);
		if (beginning != null) {
			ensureReady(beginning);
			if (newlyLinked) {
				BeginningSanctuaryBuilder.CardinalGate gate = BeginningSanctuaryBuilder.gateForDimension(sourceDim);
				if (gate != null) {
					BeginningSanctuaryBuilder.syncGate(beginning, state, gate);
					BlockPos p = gate.landingPos();
					beginning.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 1.5, p.getZ() + 0.5,
							40, 1.5, 1.5, 1.5, 0.08);
					beginning.playSound(null, p, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
				}
			}
		}
	}

	/**
	 * Checks whether placing a Totem Statue of {@code type} at {@code pos} in The Beginning is allowed.
	 * If refused (wrong plinth, or Heart Altar still gated), sends a helpful actionbar message and returns false.
	 */
	public static boolean canPlaceStatue(ServerLevel level, BlockPos pos, TotemType type, @Nullable ServerPlayer player) {
		if (!BeginningTuning.isBeginning(level)) {
			return true;
		}
		// Heart Altar: Totem of the Beginning only, gated on the 11 player-filled plinths + all available dimensions linked
		if (pos.equals(BeginningSanctuaryBuilder.HEART_ALTAR_STATUE)) {
			if (type != TotemType.BEGINNING) {
				if (player != null) {
					player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.heart_altar_only_beginning"));
				}
				playRefuseSound(level, pos);
				return false;
			}
			BeginningState state = BeginningState.get(level.getServer());
			if (!state.isFinalityUnlocked()) {
				int missingPlinths = countMissingPlinths(level);
				boolean dimsLinked = state.allAvailableDimensionsLinked();
				if (missingPlinths > 0 || !dimsLinked) {
					if (player != null) {
						if (missingPlinths > 0 && !dimsLinked) {
							player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.heart_altar_gated_both", missingPlinths));
						} else if (missingPlinths > 0) {
							player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.heart_altar_gated_plinths", missingPlinths));
						} else {
							player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.heart_altar_gated_dimensions"));
						}
					}
					playRefuseSound(level, pos);
					return false;
				}
			}
			return true;
		}

		// Outer ring plinth: must match the dedicated TotemType
		BeginningSanctuaryBuilder.Plinth plinth = BeginningSanctuaryBuilder.plinthForStatue(pos);
		if (plinth != null) {
			if (plinth.type() != type) {
				if (player != null) {
					player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.plinth_mismatch",
							new net.minecraft.world.item.ItemStack(plinth.type().item()).getHoverName()));
				}
				playRefuseSound(level, pos);
				return false;
			}
			return true;
		}

		// Placing a statue anywhere else in The Beginning is refused (sanctuary stays clean)
		if (player != null) {
			player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.sanctuary_plinth_only"));
		}
		playRefuseSound(level, pos);
		return false;
	}

	/** Called right after a Totem Statue is placed in The Beginning: lights plinth runes or triggers Finality! */
	public static void onStatuePlaced(ServerLevel level, BlockPos pos, TotemType type) {
		if (!BeginningTuning.isBeginning(level)) {
			return;
		}
		BeginningSanctuaryBuilder.Plinth plinth = BeginningSanctuaryBuilder.plinthForStatue(pos);
		if (plinth != null && plinth.type() == type) {
			Runes.light(level, plinth.plinthPos(), plinth.runeFace(), true, BeginningSanctuaryBuilder.HEART_ALTAR_BASE, true);
			level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
					18, 0.35, 0.45, 0.35, 0.04);
			level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.15F);
			return;
		}

		if (pos.equals(BeginningSanctuaryBuilder.HEART_ALTAR_STATUE) && type == TotemType.BEGINNING) {
			BeginningState state = BeginningState.get(level.getServer());
			if (countMissingPlinths(level) == 0 && state.allAvailableDimensionsLinked() && state.unlockFinality()) {
				triggerFinality(level);
			}
		}
	}

	/** Called after a Totem Statue leaves a spot in The Beginning: its plinth's rune goes back to its unfilled look. */
	public static void onStatueRemoved(ServerLevel level, BlockPos pos) {
		if (!BeginningTuning.isBeginning(level)) {
			return;
		}
		BeginningSanctuaryBuilder.Plinth plinth = BeginningSanctuaryBuilder.plinthForStatue(pos);
		if (plinth != null && BeginningState.get(level.getServer()).isSanctuaryBuilt()) {
			BeginningSanctuaryBuilder.reapplyRunes(level, BeginningState.get(level.getServer()), plinth.plinthPos());
		}
	}

	/** Counts how many of the 11 player-filled plinths (all but Sifting's) do NOT hold their matching Totem Statue. */
	public static int countMissingPlinths(ServerLevel level) {
		int missing = 0;
		for (BeginningSanctuaryBuilder.Plinth p : BeginningSanctuaryBuilder.PLINTHS) {
			if (p.type() == TotemType.SIFTING) {
				continue;
			}
			BlockState s = level.getBlockState(p.statuePos());
			if (!s.is(ModBlocks.TOTEM_STATUE) || TotemStatueBlock.type(s) != p.type()) {
				missing++;
			}
		}
		return missing;
	}

	private static void triggerFinality(ServerLevel level) {
		BeginningSanctuaryBuilder.buildFinalityBridgeAndIsland(level);
		BeginningSky.reveal(level.getServer());
		// Radiant white ripple across plaza and north bridge
		BlockPos center = BeginningSanctuaryBuilder.HEART_ALTAR_STATUE;
		level.sendParticles(ParticleTypes.END_ROD, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5,
				120, 8.0, 2.0, 8.0, 0.12);
		level.sendParticles(ParticleTypes.ENCHANT, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5,
				100, 6.0, 2.0, 6.0, 0.5);
		level.playSound(null, center, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.AMBIENT, 1.0F, 1.0F);
		level.playSound(null, center, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.2F, 0.85F);
		// World-wide: every online player hears it and earns it; anyone else on joining or entering The Beginning
		level.getServer().getPlayerList().getPlayers().forEach(player -> {
			player.sendSystemMessage(Component.translatable("message.bubbas_totems_artifacts.finality_unlocked"));
			awardFinalityIfReached(player);
		});
	}

	/** Awards "And So It Begins" once this world has reached Finality. */
	public static void awardFinalityIfReached(ServerPlayer player) {
		if (BeginningState.get(player.level().getServer()).isFinalityUnlocked()) {
			io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.award(player, "the_beginning_finality");
		}
	}

	private static void playRefuseSound(ServerLevel level, BlockPos pos) {
		level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 0.6F, 0.5F);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				12, 0.3, 0.3, 0.3, 0.04);
	}
}
