// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.bosspiglin;

import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A player-made throne (specs/boss-piglin.md "Player-made cushion thrones"): any 2 x 2 square of vanilla cushions at
 * one height, found with vanilla's entity search, facing away from a backrest or toward the boss who claims it.
 */
public final class CushionThrone {
	/** One of the four cushions: its entity and where it lay when claimed. */
	public record Spot(UUID id, Vec3 at) {
		public static final Codec<Spot> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Spot::id),
				Vec3.CODEC.fieldOf("at").forGetter(Spot::at)).apply(i, Spot::new));
	}

	/** A square found: where he sits, which way he faces, and its cushions. */
	public record Found(Vec3 seat, Direction facing, List<Spot> cushions) {
	}

	private static final double SAME = 0.05;

	private CushionThrone() {
	}

	/** The nearest free cushion square within {@code range} of {@code boss}, or null. */
	public static @Nullable Found find(ServerLevel level, BossPiglin boss, double range) {
		List<Cushion> all = level.getEntitiesOfClass(Cushion.class, boss.getBoundingBox().inflate(range), Entity::isAlive);
		Found best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Cushion a : all) {
			Cushion b = at(all, a, 1, 0);
			Cushion c = at(all, a, 0, 1);
			Cushion d = at(all, a, 1, 1);
			if (b == null || c == null || d == null) {
				continue;
			}
			Vec3 centre = new Vec3(a.getX() + 0.5, a.getBoundingBox().maxY, a.getZ() + 0.5);
			double distance = centre.distanceTo(boss.position());
			if (distance > range || distance >= bestDistance) {
				continue;
			}
			Direction facing = facing(level, centre, boss.position());
			Vec3 seat = centre.add(facing.getStepX() * (1.0 - ThroneDesign.SEAT_DEPTH), 0.0, facing.getStepZ() * (1.0 - ThroneDesign.SEAT_DEPTH));
			if (taken(level, boss, seat)) {
				continue;
			}
			best = new Found(seat, facing, List.of(spot(a), spot(b), spot(c), spot(d)));
			bestDistance = distance;
		}
		return best;
	}

	/** Whether every cushion is still there where it lay (one whose chunk's entities aren't loaded counts as there). */
	public static boolean stands(ServerLevel level, List<Spot> cushions) {
		for (Spot spot : cushions) {
			if (!level.areEntitiesLoaded(ChunkPos.pack(BlockPos.containing(spot.at())))) {
				continue;
			}
			if (!(level.getEntity(spot.id()) instanceof Cushion cushion) || !cushion.isAlive()
					|| cushion.position().distanceTo(spot.at()) > BossPiglinTuning.CUSHION_MOVED) {
				return false;
			}
		}
		return true;
	}

	/** Away from the side with a backrest behind it; with none, toward {@code from}. */
	static Direction facing(ServerLevel level, Vec3 centre, Vec3 from) {
		Direction back = null;
		int most = BossPiglinTuning.BACKREST_CELLS - 1;
		int y = BlockPos.containing(centre).getY();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			Direction across = side.getClockWise();
			int solid = 0;
			for (double off : new double[] { -0.5, 0.5 }) {
				for (int up = 0; up < 2; up++) {
					BlockPos cell = BlockPos.containing(centre.x + side.getStepX() * 1.5 + across.getStepX() * off, y + up,
							centre.z + side.getStepZ() * 1.5 + across.getStepZ() * off);
					if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) {
						solid++;
					}
				}
			}
			if (solid > most) {
				most = solid;
				back = side;
			}
		}
		if (back != null) {
			return back.getOpposite();
		}
		return Direction.getApproximateNearest(from.x - centre.x, 0.0, from.z - centre.z);
	}

	/** Another boss sits there, or it is an outpost throne's own seat. */
	private static boolean taken(ServerLevel level, BossPiglin boss, Vec3 seat) {
		for (BossPiglin other : level.getEntitiesOfClass(BossPiglin.class, boss.getBoundingBox().inflate(BossPiglinTuning.CLAIM_RANGE * 2.0), Entity::isAlive)) {
			if (other != boss && other.seat() != null && other.seat().distanceTo(seat) < 1.0) {
				return true;
			}
		}
		for (CampSite site : CampSites.all(level)) {
			if (site.throne() != null && site.throne().seat().distanceTo(seat) < 1.0) {
				return true;
			}
		}
		return false;
	}

	private static @Nullable Cushion at(List<Cushion> all, Cushion from, int dx, int dz) {
		for (Cushion c : all) {
			if (Math.abs(c.getX() - from.getX() - dx) < SAME && Math.abs(c.getZ() - from.getZ() - dz) < SAME && Math.abs(c.getY() - from.getY()) < SAME) {
				return c;
			}
		}
		return null;
	}

	private static Spot spot(Cushion cushion) {
		return new Spot(cushion.getUUID(), cushion.position());
	}
}
