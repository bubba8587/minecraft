// dte:C6,B15
package io.github.bubba8587.bubbas_totems_artifacts.statue;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** The totem a statue was set down from, kept on its chunk when it carries data (a charge, a name), so breaking it gives the same totem back. */
public final class StatueStacks {
	/** One statue's totem. */
	public record Kept(BlockPos pos, ItemStack stack) {
		public static final Codec<Kept> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Kept::pos),
				ItemStack.CODEC.fieldOf("stack").forGetter(Kept::stack)).apply(i, Kept::new));
	}

	private StatueStacks() {
	}

	/** Remembers the totem set down at {@code pos}; a plain totem (no changed components) clears the spot instead. */
	public static void put(Level level, BlockPos pos, ItemStack stack) {
		LevelChunk chunk = level.getChunkAt(pos);
		List<Kept> kept = without(chunk, pos);
		if (!stack.isEmpty() && !stack.getComponentsPatch().isEmpty()) {
			kept.add(new Kept(pos.immutable(), stack.copyWithCount(1)));
		}
		chunk.setAttached(ModAttachments.STATUE_STACKS, kept.isEmpty() ? null : List.copyOf(kept));
		chunk.markUnsaved();
	}

	/** Takes (and forgets) the totem kept at {@code pos}, or null for a plain one. */
	public static @Nullable ItemStack take(Level level, BlockPos pos) {
		LevelChunk chunk = level.getChunkAt(pos);
		List<Kept> list = chunk.getAttached(ModAttachments.STATUE_STACKS);
		if (list == null) {
			return null;
		}
		for (Kept k : list) {
			if (k.pos().equals(pos)) {
				List<Kept> rest = without(chunk, pos);
				chunk.setAttached(ModAttachments.STATUE_STACKS, rest.isEmpty() ? null : List.copyOf(rest));
				chunk.markUnsaved();
				return k.stack().copy();
			}
		}
		return null;
	}

	private static List<Kept> without(LevelChunk chunk, BlockPos pos) {
		List<Kept> list = chunk.getAttached(ModAttachments.STATUE_STACKS);
		List<Kept> out = new ArrayList<>();
		if (list != null) {
			for (Kept k : list) {
				if (!k.pos().equals(pos)) {
					out.add(k);
				}
			}
		}
		return out;
	}
}
