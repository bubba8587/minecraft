// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Soul Sand vents under Soulfire Lava: steadily emit rising solid cyan bubbles. */
public final class SoulBubbleGeysers {
	private static final long VENT_SALT = 0x534F554CL;

	private SoulBubbleGeysers() {
	}

	public static void initialize() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % WorldTweaksTuning.SOUL_BUBBLE_CHECK_TICKS != 0) {
				return;
			}
			long step = level.getGameTime() / WorldTweaksTuning.SOUL_BUBBLE_CHECK_TICKS;
			LongOpenHashSet visited = new LongOpenHashSet();
			for (ServerPlayer player : level.players()) {
				if (EntitySelector.NO_SPECTATORS.test(player)) {
					checkAround(level, player, step, visited);
				}
			}
		});
	}

	private static void checkAround(ServerLevel level, ServerPlayer player, long step, @Nullable LongOpenHashSet visited) {
		int r = WorldTweaksTuning.SOUL_BUBBLE_SEARCH_RADIUS;
		int minY = level.getMinY();
		int maxY = Math.min(level.getMaxY(), player.getBlockY() + 16);
		for (int cx = (player.getBlockX() - r) >> 4; cx <= (player.getBlockX() + r) >> 4; cx++) {
			for (int cz = (player.getBlockZ() - r) >> 4; cz <= (player.getBlockZ() + r) >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk != null) {
					ventsIn(level, chunk, minY, maxY, step, visited);
				}
			}
		}
	}

	private static void ventsIn(ServerLevel level, LevelChunk chunk, int minY, int maxY, long step, @Nullable LongOpenHashSet visited) {
		LevelChunkSection[] sections = chunk.getSections();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		int cx = chunk.getPos().x();
		int cz = chunk.getPos().z();
		for (int i = level.getSectionIndex(minY); i <= level.getSectionIndex(maxY) && i < sections.length; i++) {
			int sectionY = level.getSectionYFromSectionIndex(i);
			if (visited != null && !visited.add(SectionPos.asLong(cx, sectionY, cz))) {
				continue;
			}
			LevelChunkSection section = sections[i];
			if (section.hasOnlyAir() || !section.maybeHas(st -> st.is(Blocks.SOUL_SAND))) {
				continue;
			}
			int baseY = sectionY << 4;
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					for (int z = 0; z < 16; z++) {
						if (section.getBlockState(x, y, z).is(Blocks.SOUL_SAND)) {
							p.set(chunk.getPos().getMinBlockX() + x, baseY + y, chunk.getPos().getMinBlockZ() + z);
							ventAt(level, p, step);
						}
					}
				}
			}
		}
	}

	private static void ventAt(ServerLevel level, BlockPos soulSand, long step) {
		BlockPos.MutableBlockPos q = soulSand.mutable();
		for (int depth = 1; depth <= WorldTweaksTuning.SOUL_BUBBLE_DEPTH; depth++) {
			q.move(0, 1, 0);
			if (!SoulfireLava.isSoulfireLava(level.getFluidState(q))) {
				return;
			}
			if (level.getBlockState(q.above()).isAir()) {
				int period = Math.max(1, WorldTweaksTuning.SOUL_BUBBLE_PERIOD_TICKS / WorldTweaksTuning.SOUL_BUBBLE_CHECK_TICKS);
				long offset = Math.floorMod(Mth.getSeed(soulSand) ^ VENT_SALT, period);
				if (Math.floorMod(step + offset, period) == 0) {
					spawnBubble(level, q.immutable());
				}
				return;
			}
		}
	}

	/** Spawns a rising SoulBubble above the given Soulfire Lava surface block if space is clear. */
	public static @Nullable SoulBubble spawnBubble(ServerLevel level, BlockPos surface) {
		AABB nearby = new AABB(surface.getX() - 0.8, surface.getY() + 0.5, surface.getZ() - 0.8,
				surface.getX() + 1.8, surface.getY() + 3.5, surface.getZ() + 1.8);
		if (!level.getEntitiesOfClass(SoulBubble.class, nearby).isEmpty()) {
			return null;
		}
		SoulBubble bubble = SoulfireLava.BUBBLE_ENTITY.create(level, EntitySpawnReason.NATURAL);
		if (bubble == null) {
			return null;
		}
		bubble.snapTo(surface.getX() + 0.5, surface.getY() + 0.85, surface.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(bubble);
		return bubble;
	}
}
