// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Detects, lights, and extinguishes 14-rune 4x5 Beginning Gates in any dimension. */
public final class BeginningGates {
	/** One 4x5 gate frame: bottom-left corner (u=0, v=0) and horizontal span axis. */
	public record Frame(BlockPos origin, Direction.Axis axis) {
		public BlockPos at(int u, int v) {
			return axis == Direction.Axis.X
					? new BlockPos(origin.getX() + u, origin.getY() + v, origin.getZ())
					: new BlockPos(origin.getX(), origin.getY() + v, origin.getZ() + u);
		}

		public List<BlockPos> frameBlocks() {
			List<BlockPos> out = new ArrayList<>(BeginningPatterns.FRAME_COUNT);
			for (int[] uv : BeginningPatterns.SLOTS) {
				out.add(at(uv[0], uv[1]));
			}
			return out;
		}

		public List<BlockPos> interiorBlocks() {
			List<BlockPos> out = new ArrayList<>(6);
			for (int u = 1; u <= 2; u++) {
				for (int v = 1; v <= 3; v++) {
					out.add(at(u, v));
				}
			}
			return out;
		}

		public BlockPos center() {
			return at(1, 2);
		}

		public Direction frontFace() {
			return axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
		}

		public Direction backFace() {
			return frontFace().getOpposite();
		}
	}

	private BeginningGates() {
	}

	/** Called whenever a rune is carved on a block face in a non-Beginning dimension. */
	public static void onRuneCarved(ServerLevel level, BlockPos pos, Direction face) {
		DimensionSlot slot = DimensionSlot.forDimension(level.dimension());
		if (slot == null) {
			return;
		}
		int[] pattern = BeginningPatterns.pattern(level.getServer().overworld().getSeed(), slot);
		for (Direction.Axis axis : new Direction.Axis[] { Direction.Axis.X, Direction.Axis.Z }) {
			for (int[] uv : BeginningPatterns.SLOTS) {
				BlockPos origin = axis == Direction.Axis.X
						? new BlockPos(pos.getX() - uv[0], pos.getY() - uv[1], pos.getZ())
						: new BlockPos(pos.getX(), pos.getY() - uv[1], pos.getZ() - uv[0]);
				Frame frame = new Frame(origin, axis);
				if (isValidFrame(level, frame) && matchesFace(level, frame, pattern)) {
					ignite(level, frame);
					return;
				}
			}
		}
		// If a rune on a lit gate was altered, extinguish any now-invalid adjacent portal.
		extinguishInvalidAround(level, pos, slot);
	}

	/** Checks whether all 14 frame blocks are carvable and the 2x3 interior is air or already a Beginning portal. */
	public static boolean isValidFrame(Level level, Frame frame) {
		for (BlockPos p : frame.frameBlocks()) {
			if (!Runes.carvable(level, p, level.getBlockState(p))) {
				return false;
			}
		}
		for (BlockPos p : frame.interiorBlocks()) {
			BlockState state = level.getBlockState(p);
			if (!state.isAir() && !state.is(ModBlocks.BEGINNING_PORTAL)) {
				return false;
			}
		}
		return true;
	}

	/** True when either face of the 14 frame blocks matches the dimension's 14-rune pattern. */
	public static boolean matchesFace(Level level, Frame frame, int[] pattern) {
		return matchesOneFace(level, frame, frame.frontFace(), pattern)
				|| matchesOneFace(level, frame, frame.backFace(), pattern);
	}

	private static boolean matchesOneFace(Level level, Frame frame, Direction face, int[] pattern) {
		int[] carved = new int[BeginningPatterns.FRAME_COUNT];
		for (int i = 0; i < BeginningPatterns.FRAME_COUNT; i++) {
			int[] uv = BeginningPatterns.SLOTS[i];
			int rune = Runes.at(level, frame.at(uv[0], uv[1]), face);
			if (rune == Runes.BLANK) {
				return false;
			}
			carved[i] = rune;
		}
		return BeginningPatterns.matches(carved, pattern);
	}

	/** Lights all 14 frame runes and fills the 2x3 interior with pure-white portal panes. */
	public static void ignite(ServerLevel level, Frame frame) {
		BlockState portal = ModBlocks.BEGINNING_PORTAL.defaultBlockState().setValue(BeginningPortalBlock.AXIS, frame.axis());
		boolean changed = false;
		for (BlockPos p : frame.interiorBlocks()) {
			if (!level.getBlockState(p).is(ModBlocks.BEGINNING_PORTAL)) {
				level.setBlock(p, portal, 3);
				changed = true;
			}
		}
		BlockPos center = frame.center();
		for (BlockPos p : frame.frameBlocks()) {
			if (Runes.at(level, p, frame.frontFace()) != Runes.BLANK) {
				Runes.light(level, p, frame.frontFace(), true, center, false);
			}
			if (Runes.at(level, p, frame.backFace()) != Runes.BLANK) {
				Runes.light(level, p, frame.backFace(), true, center, false);
			}
		}
		if (changed) {
			level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.35F);
			level.sendParticles(ParticleTypes.END_ROD, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5,
					40, 0.8, 1.2, 0.8, 0.04);
		}
	}

	/** Finds the enclosing 4x5 frame for a lit portal block, or empty if it is a temporary pocket gate. */
	public static Optional<Frame> findFrameForPortal(Level level, BlockPos portalPos, Direction.Axis axis) {
		for (int u = 1; u <= 2; u++) {
			for (int v = 1; v <= 3; v++) {
				BlockPos origin = axis == Direction.Axis.X
						? new BlockPos(portalPos.getX() - u, portalPos.getY() - v, portalPos.getZ())
						: new BlockPos(portalPos.getX(), portalPos.getY() - v, portalPos.getZ() - u);
				Frame frame = new Frame(origin, axis);
				if (isValidFrame(level, frame)) {
					return Optional.of(frame);
				}
			}
		}
		return Optional.empty();
	}

	/** Extinguishes any Beginning portal touching {@code pos} whose frame or 14-rune pattern is no longer valid. */
	public static void extinguishInvalidAround(ServerLevel level, BlockPos pos, @Nullable DimensionSlot slot) {
		if (slot == null) {
			return;
		}
		int[] pattern = BeginningPatterns.pattern(level.getServer().overworld().getSeed(), slot);
		for (Direction dir : Direction.values()) {
			BlockPos adj = pos.relative(dir);
			BlockState state = level.getBlockState(adj);
			if (!state.is(ModBlocks.BEGINNING_PORTAL) || BeginningState.isTempGateCell(slot, adj)) {
				continue;
			}
			Direction.Axis axis = state.getValue(BeginningPortalBlock.AXIS);
			Optional<Frame> frame = findFrameForPortal(level, adj, axis);
			if (frame.isEmpty() || !matchesFace(level, frame.get(), pattern)) {
				clearPortalCluster(level, adj);
			}
		}
	}

	private static void clearPortalCluster(ServerLevel level, BlockPos start) {
		List<BlockPos> queue = new ArrayList<>();
		queue.add(start);
		for (int i = 0; i < queue.size() && i < 16; i++) {
			BlockPos cur = queue.get(i);
			if (!level.getBlockState(cur).is(ModBlocks.BEGINNING_PORTAL)) {
				continue;
			}
			level.setBlock(cur, Blocks.AIR.defaultBlockState(), 3);
			for (Direction dir : Direction.values()) {
				BlockPos next = cur.relative(dir);
				if (level.getBlockState(next).is(ModBlocks.BEGINNING_PORTAL) && !queue.contains(next)) {
					queue.add(next);
				}
			}
		}
	}
}
