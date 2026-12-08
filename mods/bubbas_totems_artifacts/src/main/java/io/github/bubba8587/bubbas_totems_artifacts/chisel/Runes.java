// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;


/** Chiselled runes: one per block face, kept on the chunk, saved and sent to every player who has the chunk. */
public final class Runes {
	/** A rune on one face of one block; lit in a solved panel, toward its target: into a block there, or the spot itself. */
	public record Carving(BlockPos pos, Direction face, int rune, boolean lit, Optional<BlockPos> toward, boolean intoBlock) {
		public static final Codec<Carving> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Carving::pos),
				Direction.CODEC.fieldOf("face").forGetter(Carving::face),
				Codec.intRange(0, ChiselTuning.RUNES - 1).fieldOf("rune").forGetter(Carving::rune),
				Codec.BOOL.optionalFieldOf("lit", false).forGetter(Carving::lit),
				BlockPos.CODEC.optionalFieldOf("toward").forGetter(Carving::toward),
				Codec.BOOL.optionalFieldOf("into_block", true).forGetter(Carving::intoBlock)).apply(i, Carving::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Carving> STREAM_CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Carving::pos,
				Direction.STREAM_CODEC, Carving::face,
				ByteBufCodecs.VAR_INT, Carving::rune,
				ByteBufCodecs.BOOL, Carving::lit,
				ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Carving::toward,
				ByteBufCodecs.BOOL, Carving::intoBlock,
				Carving::new);

		/** Where this rune's enchanting glyphs fly now: its target while lit, and while a block stands there if they fly into one. */
		public Optional<BlockPos> glyphsTo(net.minecraft.world.level.BlockGetter level) {
			if (!lit || toward.isEmpty()) {
				return Optional.empty();
			}
			return intoBlock && level.getBlockState(toward.get()).isAir() ? Optional.empty() : toward;
		}
	}


	/** A face with no rune. */
	public static final int BLANK = -1;

	private Runes() {
	}

	/** The rune on a face, or -1. */
	public static int at(Level level, BlockPos pos, Direction face) {
		List<Carving> list = level.getChunkAt(pos).getAttached(ModAttachments.RUNES);
		if (list != null) {
			for (Carving c : list) {
				if (c.face() == face && c.pos().equals(pos)) {
					return c.rune();
				}
			}
		}
		return -1;
	}

	/** The rune after this one in the chisel's cycle (blank, 0, 1, ... last, blank), or before it going back. */
	public static int next(int rune, boolean back) {
		int slots = ChiselTuning.RUNES + 1;
		int slot = (rune + 1 + (back ? slots - 1 : 1)) % slots;
		return slot - 1;
	}

	/** What a click carves on a face that has {@code rune}: the picked rune, or blank if it is already there; blank with None; cycling without a pick. */
	public static int click(int rune, int picked, boolean back) {
		if (picked == ChiselPick.CYCLE) {
			return next(rune, back);
		}
		if (picked == BLANK) {
			return BLANK;
		}
		return rune == picked ? BLANK : picked;
	}

	/** Whether a block takes runes: full cubes only (not slabs, stairs, fences, plants or air). */
	public static boolean carvable(net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		return !state.isAir() && net.minecraft.world.level.block.Block.isShapeFullBlock(state.getShape(level, pos));
	}

	/** Puts a rune on a face (-1 clears it). */
	public static void set(Level level, BlockPos pos, Direction face, int rune) {
		set(level.getChunkAt(pos), pos, face, rune);
	}

	/** Puts a rune on a face of a block in this chunk (worldgen too). */
	public static void set(ChunkAccess chunk, BlockPos pos, Direction face, int rune) {
		List<Carving> old = chunk.getAttached(ModAttachments.RUNES);
		List<Carving> list = new ArrayList<>();
		if (old != null) {
			for (Carving c : old) {
				if (!(c.face() == face && c.pos().equals(pos))) {
					list.add(c);
				}
			}
		}
		if (rune >= 0 && rune < ChiselTuning.RUNES) {
			list.add(new Carving(pos.immutable(), face, rune, false, Optional.empty(), true));
		}
		put(chunk, list);
	}

	/** Lights or puts out the rune on a face, if it has one; a lit one is toward {@code toward}, if given (into a block there, or the spot itself). */
	public static void light(Level level, BlockPos pos, Direction face, boolean lit, @Nullable BlockPos toward, boolean intoBlock) {
		java.util.Map<BlockPos, @Nullable BlockPos> one = new java.util.HashMap<>();
		one.put(pos, toward);
		lightAll(level, face, lit, one, intoBlock);
	}

	/**
	 * Lights or puts out many faces' runes at once (a whole panel), each lit one toward its own target: one write, so one
	 * sync to watching players, per chunk instead of one per rune.
	 */
	public static void lightAll(Level level, Direction face, boolean lit, java.util.Map<BlockPos, @Nullable BlockPos> towardByCell, boolean intoBlock) {
		java.util.Map<Long, List<BlockPos>> byChunk = new java.util.LinkedHashMap<>();
		for (BlockPos pos : towardByCell.keySet()) {
			byChunk.computeIfAbsent(net.minecraft.world.level.ChunkPos.pack(pos), k -> new ArrayList<>()).add(pos);
		}
		for (List<BlockPos> cells : byChunk.values()) {
			ChunkAccess chunk = level.getChunkAt(cells.getFirst());
			List<Carving> old = chunk.getAttached(ModAttachments.RUNES);
			if (old == null) {
				continue;
			}
			List<Carving> list = new ArrayList<>(old.size());
			boolean changed = false;
			for (Carving c : old) {
				Optional<BlockPos> target = lit && c.face() == face && towardByCell.containsKey(c.pos())
						? Optional.ofNullable(towardByCell.get(c.pos())) : Optional.empty();
				if (c.face() == face && towardByCell.containsKey(c.pos()) && (c.lit() != lit || !c.toward().equals(target) || c.intoBlock() != intoBlock)) {
					list.add(new Carving(c.pos(), face, c.rune(), lit, target, intoBlock));
					changed = true;
				} else {
					list.add(c);
				}
			}
			if (changed) {
				put(chunk, list);
			}
		}
	}

	/** Clears many cells' runes on one face at once (a whole panel): one write, so one sync to watching players, per chunk. */
	public static void clearAll(Level level, Direction face, java.util.Collection<BlockPos> cells) {
		java.util.Map<Long, java.util.Set<BlockPos>> byChunk = new java.util.LinkedHashMap<>();
		for (BlockPos pos : cells) {
			byChunk.computeIfAbsent(net.minecraft.world.level.ChunkPos.pack(pos), k -> new java.util.HashSet<>()).add(pos);
		}
		for (java.util.Set<BlockPos> inChunk : byChunk.values()) {
			ChunkAccess chunk = level.getChunkAt(inChunk.iterator().next());
			List<Carving> old = chunk.getAttached(ModAttachments.RUNES);
			if (old == null) {
				continue;
			}
			List<Carving> list = new ArrayList<>(old.size());
			for (Carving c : old) {
				if (!(c.face() == face && inChunk.contains(c.pos()))) {
					list.add(c);
				}
			}
			if (list.size() != old.size()) {
				put(chunk, list);
			}
		}
	}

	/** Clears every rune on a block (it was broken or replaced). */
	public static boolean clear(ChunkAccess chunk, BlockPos pos) {
		List<Carving> old = chunk.getAttached(ModAttachments.RUNES);
		if (old == null) {
			return false;
		}
		List<Carving> list = new ArrayList<>(old.size());
		for (Carving c : old) {
			if (!c.pos().equals(pos)) {
				list.add(c);
			}
		}
		if (list.size() != old.size()) {
			put(chunk, list);
			return true;
		}
		return false;
	}

	private static void put(ChunkAccess chunk, List<Carving> list) {
		if (list.isEmpty()) {
			chunk.removeAttached(ModAttachments.RUNES);
		} else {
			chunk.setAttached(ModAttachments.RUNES, List.copyOf(list));
		}
		chunk.markUnsaved();
	}
}
