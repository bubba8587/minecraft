// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

/** The shared site system: record a site on its chunk, check it when its block changes, pay once (specs/wanderings/README.md). */
public final class Sites {
	private Sites() {
	}

	/** Records a site on the chunk holding its block (worldgen and tests). */
	public static void add(ChunkAccess chunk, Site site) {
		List<Site> list = new ArrayList<>(chunk.getAttachedOrElse(ModAttachments.SITES, List.of()));
		list.add(site);
		chunk.setAttached(ModAttachments.SITES, List.copyOf(list));
	}

	/** The sites recorded on the chunk holding this position. */
	public static List<Site> at(ServerLevel level, BlockPos pos) {
		return level.getChunkAt(pos).getAttachedOrElse(ModAttachments.SITES, List.of());
	}

	/** After any block change on the server: an unsolved site whose block now solves it pays out and is marked solved. */
	public static void blockChanged(ServerLevel level, BlockPos pos, BlockState old, BlockState now) {
		if (old == now) {
			return;
		}
		LevelChunk chunk = level.getChunkAt(pos);
		List<Site> sites = chunk.getAttached(ModAttachments.SITES);
		if (sites == null) {
			return;
		}
		for (int i = 0; i < sites.size(); i++) {
			Site site = sites.get(i);
			if (!site.solved() && site.pos().equals(pos) && site.solvedBy(now)) {
				List<Site> list = new ArrayList<>(sites);
				list.set(i, site.asSolved());
				chunk.setAttached(ModAttachments.SITES, List.copyOf(list));
				chunk.markUnsaved();
				pay(level, site);
				return;
			}
		}
	}

	/** A Wanderite pops out of the site with a chime and sparkles. */
	private static void pay(ServerLevel level, Site site) {
		BlockPos pos = site.kind() == Site.Kind.CAMPFIRE ? site.pos().above() : site.pos();
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.3;
		double z = pos.getZ() + 0.5;
		ItemEntity item = new ItemEntity(level, x, y, z, new ItemStack(ModItems.WANDERITE), 0, 0.25, 0);
		item.setDefaultPickUpDelay();
		level.addFreshEntity(item);
		level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, WanderingsTuning.SOLVE_VOLUME, WanderingsTuning.SOLVE_PITCH);
		level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1F, 1F);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, WanderingsTuning.SOLVE_PARTICLES, 0.5, 0.5, 0.5, 0);
	}
}
