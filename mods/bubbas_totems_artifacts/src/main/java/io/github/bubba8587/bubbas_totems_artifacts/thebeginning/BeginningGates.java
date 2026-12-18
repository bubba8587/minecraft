// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Detects, ignites, and collapses 14-rune white Beginning Gates (5x5 frame, two plain keystones) when runes are
 * carved or frame blocks change (specs/totems-artifacts/the-beginning.md).
 */
public final class BeginningGates {
	private BeginningGates() {
	}

	/** Called whenever a rune is carved on a block face. */
	public static void onRuneCarved(ServerLevel level, @Nullable Player player, BlockPos pos, Direction face) {
		if (BeginningTuning.isBeginning(level)) {
			// Every carved rune inside The Beginning glows white all the time.
			if (Runes.at(level, pos, face) != Runes.BLANK) {
				Runes.light(level, pos, face, true, null, false);
			}
			return;
		}
		if (face.getAxis().isVertical()) {
			return;
		}
		Identifier dimId = level.dimension().identifier();
		if (!BeginningPatterns.isLinkableDimension(dimId)) {
			return;
		}
		Direction.Axis frameAxis = face.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
		long worldSeed = level.getServer().overworld().getSeed();
		int[] target = BeginningPatterns.pattern(worldSeed, dimId);

		// Every rune slot `pos` could fill in a 5x5 frame along `frameAxis`
		boolean ignitedAny = false;
		for (int[] uv : BeginningPatterns.RUNE_SLOTS) {
			int u = uv[0];
			int v = uv[1];
			BlockPos origin = frameAxis == Direction.Axis.X
					? pos.offset(-u, -v, 0)
					: pos.offset(0, -v, -u);
			if (tryIgnite(level, origin, frameAxis, face, target)) {
				ignitedAny = true;
			}
		}

		// If the player changed a rune on an already-lit frame so it no longer matches, collapse its portal
		if (!ignitedAny) {
			collapseBrokenPortalsNear(level, pos);
		}
	}

	/** Attempts to ignite a 5x5 gate anchored at {@code origin} along {@code axis} if all 14 runes match. */
	public static boolean tryIgnite(ServerLevel level, BlockPos origin, Direction.Axis axis, Direction face, int[] target) {
		List<BlockPos> frame = BeginningPatterns.framePositions(origin, axis);
		int[] actual = readRunes(level, frame, face);
		if (actual == null || !BeginningPatterns.matches(actual, target) || !keystonesPlain(level, origin, axis)) {
			return false;
		}

		// Interior must be air or already Beginning Portal
		List<BlockPos> interior = BeginningPatterns.interiorPositions(origin, axis);
		for (BlockPos ip : interior) {
			BlockState s = level.getBlockState(ip);
			if (!s.isAir() && !s.is(ModBlocks.BEGINNING_PORTAL)) {
				return false;
			}
		}

		// Light all 14 frame runes white, swirling enchanting glyphs inward toward the portal center
		BlockPos center = BeginningPatterns.center(origin, axis);
		Map<BlockPos, BlockPos> toward = new LinkedHashMap<>();
		for (BlockPos fp : frame) {
			toward.put(fp, center);
		}
		Runes.lightAll(level, face, true, toward, false);

		// Fill the 3x3 interior with pure luminous white portal blocks
		BlockState portalState = ModBlocks.BEGINNING_PORTAL.defaultBlockState().setValue(BeginningPortalBlock.AXIS, axis);
		boolean changed = false;
		for (BlockPos ip : interior) {
			if (!level.getBlockState(ip).equals(portalState)) {
				level.setBlock(ip, portalState, Block.UPDATE_ALL);
				changed = true;
			}
		}

		if (changed) {
			double cx = center.getX() + 0.5;
			double cy = center.getY() + 0.5;
			double cz = center.getZ() + 0.5;
			level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 45, 0.9, 1.2, 0.9, 0.06);
			level.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 60, 1.2, 1.4, 1.2, 0.4);
			level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.25F);
		}
		return true;
	}

	/** Collapses any non-temporary Beginning Portal adjacent to {@code pos} whose 14-rune frame is no longer valid. */
	public static void collapseBrokenPortalsNear(ServerLevel level, BlockPos pos) {
		for (BlockPos check : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
			checkPortal(level, check.immutable());
		}
	}

	/**
	 * Collapses the portal at {@code pos} if it is a non-temporary Beginning Portal outside The Beginning whose frame no
	 * longer holds a matching pattern; returns whether it still stands.
	 */
	public static boolean checkPortal(ServerLevel level, BlockPos pos) {
		BlockState bs = level.getBlockState(pos);
		if (!bs.is(ModBlocks.BEGINNING_PORTAL)) {
			return false;
		}
		if (BeginningTuning.isBeginning(level)) {
			return true;
		}
		Identifier dimId = level.dimension().identifier();
		if (BeginningState.get(level.getServer()).isTempPortalBlock(dimId, pos)) {
			return true;
		}
		int[] target = BeginningPatterns.pattern(level.getServer().overworld().getSeed(), dimId);
		Direction.Axis axis = bs.getValue(BeginningPortalBlock.AXIS);
		BlockPos origin = findOriginFromInterior(level, pos, axis);
		if (origin != null && isFrameValid(level, origin, axis, target)) {
			return true;
		}
		collapsePortalCluster(level, pos, origin, axis);
		return false;
	}

	/** The 14 runes on one face in pattern order, or null if a slot is not carvable or blank. */
	private static int @Nullable [] readRunes(ServerLevel level, List<BlockPos> frame, Direction face) {
		int[] actual = new int[BeginningPatterns.RUNES];
		for (int i = 0; i < BeginningPatterns.RUNES; i++) {
			BlockPos fp = frame.get(i);
			if (!Runes.carvable(level, fp, level.getBlockState(fp))) {
				return null;
			}
			int r = Runes.at(level, fp, face);
			if (r == Runes.BLANK) {
				return null;
			}
			actual[i] = r;
		}
		return actual;
	}

	/** Whether both keystones are carvable and uncarved on both faces. */
	public static boolean keystonesPlain(ServerLevel level, BlockPos origin, Direction.Axis axis) {
		for (BlockPos kp : BeginningPatterns.keystonePositions(origin, axis)) {
			if (!Runes.carvable(level, kp, level.getBlockState(kp))) {
				return false;
			}
			for (Direction face : BeginningPatterns.facesFor(axis)) {
				if (Runes.at(level, kp, face) != Runes.BLANK) {
					return false;
				}
			}
		}
		return true;
	}

	private static @Nullable BlockPos findOriginFromInterior(ServerLevel level, BlockPos portalPos, Direction.Axis axis) {
		for (int[] uv : BeginningPatterns.INTERIOR) {
			BlockPos candidate = axis == Direction.Axis.X
					? portalPos.offset(-uv[0], -uv[1], 0)
					: portalPos.offset(0, -uv[1], -uv[0]);
			boolean allPortal = true;
			for (BlockPos ip : BeginningPatterns.interiorPositions(candidate, axis)) {
				if (!level.getBlockState(ip).is(ModBlocks.BEGINNING_PORTAL)) {
					allPortal = false;
					break;
				}
			}
			if (allPortal) {
				return candidate;
			}
		}
		return null;
	}

	private static boolean isFrameValid(ServerLevel level, BlockPos origin, Direction.Axis axis, int[] target) {
		if (!keystonesPlain(level, origin, axis)) {
			return false;
		}
		List<BlockPos> frame = BeginningPatterns.framePositions(origin, axis);
		for (Direction face : BeginningPatterns.facesFor(axis)) {
			int[] actual = readRunes(level, frame, face);
			if (actual != null && BeginningPatterns.matches(actual, target)) {
				return true;
			}
		}
		return false;
	}

	private static void collapsePortalCluster(ServerLevel level, BlockPos seed, @Nullable BlockPos origin, Direction.Axis axis) {
		if (origin != null) {
			for (BlockPos ip : BeginningPatterns.interiorPositions(origin, axis)) {
				if (level.getBlockState(ip).is(ModBlocks.BEGINNING_PORTAL)) {
					level.setBlock(ip, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
			}
			List<BlockPos> frame = BeginningPatterns.framePositions(origin, axis);
			for (Direction face : BeginningPatterns.facesFor(axis)) {
				Map<BlockPos, BlockPos> unlight = new LinkedHashMap<>();
				for (BlockPos fp : frame) {
					unlight.put(fp, null);
				}
				Runes.lightAll(level, face, false, unlight, false);
			}
		} else {
			// Fallback: flood-remove connected non-temp portal blocks
			List<BlockPos> queue = new ArrayList<>();
			queue.add(seed.immutable());
			BeginningState state = BeginningState.get(level.getServer());
			Identifier dimId = level.dimension().identifier();
			for (int i = 0; i < queue.size() && i < BeginningPatterns.INTERIOR.length; i++) {
				BlockPos cur = queue.get(i);
				if (!level.getBlockState(cur).is(ModBlocks.BEGINNING_PORTAL) || state.isTempPortalBlock(dimId, cur)) {
					continue;
				}
				level.setBlock(cur, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				for (Direction d : Direction.values()) {
					BlockPos n = cur.relative(d);
					if (level.getBlockState(n).is(ModBlocks.BEGINNING_PORTAL) && !queue.contains(n)) {
						queue.add(n);
					}
				}
			}
		}
		level.playSound(null, seed, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.7F, 1.4F);
	}
}
