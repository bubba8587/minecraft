// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.List;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/** Wishing wells: an offering that reaches the water at the bottom is taken, and the well spits up a Wanderite. */
public final class WishingWells {
	/** What a wishing well takes: a gold nugget. */
	public static final TagKey<Item> OFFERINGS = TagKey.create(Registries.ITEM, BubbasWanderings.id("wishing_well_offerings"));

	private WishingWells() {
	}

	/** Whether this block lies inside any recorded wishing well's water layer. */
	public static boolean isWellWater(LevelReader level, BlockPos water) {
		int r = Site.REACH;
		for (int cx = (water.getX() - r) >> 4; cx <= (water.getX() + r) >> 4; cx++) {
			for (int cz = (water.getZ() - r) >> 4; cz <= (water.getZ() + r) >> 4; cz++) {
				ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.EMPTY, false);
				List<Site> sites = chunk == null ? null : chunk.getAttached(ModAttachments.SITES);
				if (sites == null) {
					continue;
				}
				for (Site site : sites) {
					if (site.wellWater(water)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** Who threw an item (its thrower's id, or null): vanilla's merge keeps only one, so offerings with different throwers aren't merged. */
	public static java.util.@org.jspecify.annotations.Nullable UUID thrower(ItemEntity item) {
		var ref = ((io.github.bubba8587.bubbas_wanderings.mixin.ItemThrowerAccessor) item).bubbas$thrower();
		return ref == null ? null : ref.getUUID();
	}

	/** Whenever an item is in a water block (vanilla's entity-inside-fluid check): an offering in an unsolved well's water pays. */
	public static void itemInWater(ServerLevel level, BlockPos water, ItemEntity item) {
		if (item.isRemoved()) {
			return;
		}
		int r = Site.REACH;
		for (int cx = (water.getX() - r) >> 4; cx <= (water.getX() + r) >> 4; cx++) {
			for (int cz = (water.getZ() - r) >> 4; cz <= (water.getZ() + r) >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				List<Site> sites = chunk == null ? null : chunk.getAttached(ModAttachments.SITES);
				if (sites == null) {
					continue;
				}
				net.minecraft.server.level.ServerPlayer thrower = item.getOwner() instanceof net.minecraft.server.level.ServerPlayer p ? p : null;
				for (int i = 0; i < sites.size(); i++) {
					Site site = sites.get(i);
					if (site.doneFor(thrower) || !site.wellWater(water)) {
						continue;
					}
					ItemStack stack = item.getItem();
					if (!stack.is(OFFERINGS)) {
						return;
					}
					level.sendParticles(ParticleTypes.SPLASH, item.getX(), item.getY() + 0.2, item.getZ(), WanderingsTuning.WELL_SPLASH_PARTICLES, 0.4, 0.1, 0.4, 0.1);
					level.playSound(null, water, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, 1.0F, 1.0F);
					Vec3 mouth = site.payPoint(site.payAt());
					for (double y = water.getY() + 1; y < mouth.y; y += 1.0) {
						level.sendParticles(ParticleTypes.BUBBLE_POP, mouth.x, y, mouth.z, 3, 0.3, 0.2, 0.3, 0.02);
					}
					ItemStack rest = stack.copy();
					rest.shrink(1);
					Sites.solveForPlayer(level, chunk, i, thrower);
					if (rest.isEmpty()) {
						item.discard();
					} else {
						item.setItem(rest);
						item.setPos(mouth);
						item.setDeltaMovement(site.payMotion(level.getRandom()));
					}
					return;
				}
			}
		}
	}
}
