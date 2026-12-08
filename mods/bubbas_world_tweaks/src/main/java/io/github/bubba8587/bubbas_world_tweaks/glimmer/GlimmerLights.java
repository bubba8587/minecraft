// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.glimmer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

/** Glimmer lights to put out once their chunk is loaded again, per dimension (a Glimmer let go of them while they were unloaded). */
public class GlimmerLights extends SavedData {
	public static final Codec<GlimmerLights> CODEC = BlockPos.CODEC.listOf()
			.xmap(GlimmerLights::new, data -> List.copyOf(data.pending))
			.fieldOf("pending").codec();
	public static final SavedDataType<GlimmerLights> TYPE = new SavedDataType<>(BubbasWorldTweaks.id("glimmer_lights"),
			GlimmerLights::new, CODEC, null);
	private static final int CHECK_TICKS = 20;

	private final Set<BlockPos> pending = new LinkedHashSet<>();

	public GlimmerLights() {
	}

	private GlimmerLights(List<BlockPos> list) {
		this.pending.addAll(list);
	}

	public static GlimmerLights get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Puts the Glimmer light at pos out now if its chunk is loaded, else the next time it is. */
	public static void putOut(ServerLevel level, BlockPos pos) {
		if (level.isLoaded(pos)) {
			clear(level, pos);
			return;
		}
		GlimmerLights data = get(level);
		if (data.pending.add(pos.immutable())) {
			data.setDirty();
		}
	}

	public boolean isPending(BlockPos pos) {
		return this.pending.contains(pos);
	}

	/** Puts out every pending light whose chunk has loaded. */
	public static void tick(ServerLevel level) {
		if (level.getGameTime() % CHECK_TICKS != 0) {
			return;
		}
		GlimmerLights data = get(level);
		if (data.pending.isEmpty()) {
			return;
		}
		List<BlockPos> done = new ArrayList<>();
		for (BlockPos pos : data.pending) {
			if (level.isLoaded(pos)) {
				done.add(pos);
			}
		}
		for (BlockPos pos : done) {
			data.pending.remove(pos);
			clear(level, pos);
		}
		if (!done.isEmpty()) {
			data.setDirty();
		}
	}

	/** A light block goes back to the water or air it replaced, unless a Glimmer has lit it again since. */
	private static void clear(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!state.is(Blocks.LIGHT)) {
			return;
		}
		if (!level.getEntitiesOfClass(GlimmerEntity.class, new AABB(pos).inflate(2.0), g -> pos.equals(g.litPos())).isEmpty()) {
			return;
		}
		level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
	}
}
