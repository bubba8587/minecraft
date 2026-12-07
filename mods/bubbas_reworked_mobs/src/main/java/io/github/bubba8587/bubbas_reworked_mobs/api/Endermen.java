// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.api;

import java.util.function.Predicate;
import java.util.function.Supplier;

import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnGifts;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnSite;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnSites;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanWards;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.Ripples;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Public hook for keeping caretaker endermen out of an area, ripples and cairn gifts
 * (specs/endermen/vigil-and-hostility.md, specs/endermen/ripple-and-pulse.md). Stable: add, don't change. Server thread
 * only.
 */
public final class Endermen {
	private Endermen() {
	}

	/**
	 * Keeps endermen's work out of {@code area} for {@code lifetimeTicks}. {@code source} is any key of the caller's;
	 * calling again replaces and refreshes that source's area, so a caller that stops refreshing needs no cleanup.
	 */
	public static void keepOut(ServerLevel level, Object source, AABB area, int lifetimeTicks) {
		EndermanWards.put(level, source, area, lifetimeTicks);
	}

	/** Ends {@code source}'s area now. */
	public static void release(ServerLevel level, Object source) {
		EndermanWards.remove(level, source);
	}

	/** Whether some caller's area keeps endermen out of {@code pos}. */
	public static boolean isKeptOut(Level level, BlockPos pos) {
		return EndermanWards.isWarded(level, pos);
	}

	/** Whether {@code pos} is part of a (worked-out) cairn site's design. */
	public static boolean isCairnBlock(ServerLevel level, BlockPos pos) {
		CairnSite site = CairnSites.covering(level, pos);
		return site != null && site.at(pos) != null;
	}

	/** Whether (x, z) lies within {@code radius} blocks horizontally of a natural cairn site candidate (seed math only). */
	public static boolean nearCairnCandidate(ServerLevel level, int x, int z, int radius) {
		if (!CairnSites.naturalSites(level)) {
			return false;
		}
		int size = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.SITE_REGION_CHUNKS;
		int rx = Math.floorDiv(x >> 4, size);
		int rz = Math.floorDiv(z >> 4, size);
		long r2 = (long) radius * radius;
		long seed = level.getSeed();
		for (int i = 0; i < 9; i++) {
			long[] c = CairnSites.candidate(seed, rx + (i % 3) - 1, rz + (i / 3) - 1);
			long ox = c[0] - x;
			long oz = c[1] - z;
			if (ox * ox + oz * oz <= r2) {
				return true;
			}
		}
		return false;
	}

	// --- ripples and pulses (Totems of the Beginning and the End) -------------------------------------------

	/**
	 * Starts a ripple restoring generated terrain within {@code radius} of {@code centre}. False when this level has no
	 * generated terrain to go back to.
	 */
	public static boolean restoreAround(ServerLevel level, BlockPos centre, int radius, int ticksPerBlock) {
		return Ripples.start(level, centre, radius, ticksPerBlock);
	}

	/**
	 * Starts a pulse: a ripple where each block goes back only with {@code chance} ({@code oreChance} for ore); {@code
	 * player} may be null. False with no generated terrain.
	 */
	public static boolean pulseAround(ServerLevel level, BlockPos centre, int radius, int ticksPerBlock, float chance, float oreChance,
			@Nullable Player player) {
		return Ripples.pulse(level, centre, radius, ticksPerBlock, new Ripples.Odds(chance, oreChance, player));
	}

	/** The revert effect on one block: a particle puff and a soft, low sound (throttled per level). */
	public static void revertEffect(ServerLevel level, BlockPos pos) {
		Ripples.revertEffect(level, pos);
	}

	/** Kept for older callers; does nothing (the nexus spawner was removed). */
	@Deprecated
	public static void drawIn(ServerLevel level, Object source, AABB area, int lifetimeTicks) {
	}

	/** Kept for older callers; does nothing. */
	@Deprecated
	public static void stopDrawing(ServerLevel level, Object source) {
	}

	/**
	 * Players endermen treat as their own: breaking or hitting near a cairn doesn't turn the others on them. (Eye
	 * contact is the caller's: a vanilla rule, so a mixin of its own covers every enderman.) Replaces any earlier one.
	 */
	public static void setKin(Predicate<Player> kin) {
		io.github.bubba8587.bubbas_reworked_mobs.enderman.Endermen.setKin(kin);
	}

	/** The once-ever offering laid at some complete cairns; null for none. */
	public static void setCairnGifts(@Nullable Supplier<ItemStack> offering) {
		CairnGifts.set(offering);
	}
}
