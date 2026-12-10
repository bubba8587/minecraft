// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where the structure kinds go, worked out from noise terrain before anything is built (specs/wanderings/structures.md). */
public final class Plans {
	private Plans() {
	}

	/** The terrain a plan reads: worldgen heights before features, and whether a biome suits a sightline. */
	public interface Terrain {
		/** First free height over the top block, water included (exact: a whole noise column). */
		int surface(int x, int z);

		/** First free height over solid ground, under any water (exact, from the same column). */
		int floor(int x, int z);

		/** The ground's estimated height, within about ROUGH_SLACK (cheap: no caves, overhangs or jagged peaks). */
		default int rough(int x, int z) {
			return surface(x, z);
		}

		/** Whether a sightline may pass over this spot (no forests). */
		boolean open(int x, int y, int z);
	}

	/** A look-through: the opening's bottom-middle block, the pumpkin, the ground under it, the arch's facing and size. */
	public record Look(BlockPos arch, BlockPos pumpkin, int pumpkinFloor, Direction facing, boolean big) {
		/** The opening's middle, where the sightline passes. */
		public Vec3 opening() {
			return new Vec3(arch.getX() + 0.5, arch.getY() + 1.5, arch.getZ() + 0.5);
		}
	}

	/** A dry summit at least {@code minY} high, climbed to from the chunk at {@code (minX, minZ)}, nothing higher within {@code radius}. */
	public static @Nullable BlockPos summit(Terrain t, int minX, int minZ, int minY, int radius) {
		if (t.rough(minX + 8, minZ + 8) < minY - 48) {
			return null;
		}
		int bx = minX;
		int bz = minZ;
		int top = Integer.MIN_VALUE;
		for (int x = minX + 1; x < minX + 16; x += 2) {
			for (int z = minZ + 1; z < minZ + 16; z += 2) {
				int h = t.rough(x, z);
				if (h > top) {
					top = h;
					bx = x;
					bz = z;
				}
			}
		}
		int step = WanderingsTuning.FLAGPOLE_CLIMB_STEP;
		for (int i = 0; i < WanderingsTuning.FLAGPOLE_CLIMB_STEPS + 4; i++) {
			int reach = i < WanderingsTuning.FLAGPOLE_CLIMB_STEPS ? step : 1;
			int cx = bx;
			int cz = bz;
			for (int dx = -reach; dx <= reach; dx += reach) {
				for (int dz = -reach; dz <= reach; dz += reach) {
					int h = t.rough(cx + dx, cz + dz);
					if (h > top) {
						top = h;
						bx = cx + dx;
						bz = cz + dz;
					}
				}
			}
			if (bx == cx && bz == cz && i < WanderingsTuning.FLAGPOLE_CLIMB_STEPS) {
				i = WanderingsTuning.FLAGPOLE_CLIMB_STEPS - 1;
			}
		}
		if (top + WanderingsTuning.ROUGH_SLACK < minY) {
			return null;
		}
		for (int r = 2; r <= radius; r += 2) {
			int points = Math.max(8, r * 3);
			for (int i = 0; i < points; i++) {
				double a = i * Math.PI * 2 / points;
				if (t.rough(bx + Mth.floor(Math.cos(a) * r + 0.5), bz + Mth.floor(Math.sin(a) * r + 0.5)) > top) {
					return null;
				}
			}
		}
		// Exact top near the estimate
		int exact = t.surface(bx, bz);
		for (int reach = 2; reach >= 1; reach--) {
			for (int i = 0; i < WanderingsTuning.SUMMIT_EXACT_STEPS; i++) {
				int cx = bx;
				int cz = bz;
				for (int dx = -reach; dx <= reach; dx += reach) {
					for (int dz = -reach; dz <= reach; dz += reach) {
						int h = t.surface(cx + dx, cz + dz);
						if (h > exact) {
							exact = h;
							bx = cx + dx;
							bz = cz + dz;
						}
					}
				}
				if (bx == cx && bz == cz) {
					break;
				}
			}
		}
		if (exact < minY || t.floor(bx, bz) != exact) {
			return null;
		}
		return new BlockPos(bx, exact, bz);
	}

	/** A look-through with its pumpkin in the start chunk, from vantage points (specs/wanderings/structures.md, "Look-through"). */
	public static @Nullable Look look(Terrain t, RandomSource random, int chunkX, int chunkZ, int seaLevel) {
		for (int i = 0; i < WanderingsTuning.LOOK_TRIES; i++) {
			double a = heading(random);
			boolean big = random.nextFloat() < WanderingsTuning.ARCH_BIG_CHANCE;
			int px = 0;
			int pz = 0;
			int best = Integer.MIN_VALUE;
			for (int k = 0; k < WanderingsTuning.LOOK_PUMPKIN_SPOTS; k++) {
				int x = (chunkX << 4) + Mth.nextInt(random, 2, 13);
				int z = (chunkZ << 4) + Mth.nextInt(random, 2, 13);
				int g = t.rough(x, z);
				if (g > best) {
					best = g;
					px = x;
					pz = z;
				}
			}
			List<int[]> arches = new ArrayList<>();
			for (int d = WanderingsTuning.LOOK_MIN_DISTANCE; d <= WanderingsTuning.LOOK_MAX_DISTANCE; d += WanderingsTuning.LOOK_ARCH_STEP) {
				int ax = inChunk(px - Math.cos(a) * d, 3, 12);
				int az = inChunk(pz - Math.sin(a) * d, 3, 12);
				if (Math.max(Math.abs((ax >> 4) - chunkX), Math.abs((az >> 4) - chunkZ)) <= 7
						&& arches.stream().noneMatch(c -> c[0] == ax && c[1] == az)) {
					arches.add(new int[] { ax, az, t.rough(ax, az) });
				}
			}
			arches.sort(Comparator.comparingInt((int[] c) -> c[2]).reversed());
			for (int k = 0; k < Math.min(WanderingsTuning.LOOK_ARCH_SPOTS, arches.size()); k++) {
				int ax = arches.get(k)[0];
				int az = arches.get(k)[1];
				Look look = plan(t, ax, az, px, pz, seaLevel, big, WanderingsTuning.LOOK_MIN_DISTANCE, WanderingsTuning.LOOK_MAX_DISTANCE, Integer.MAX_VALUE);
				if (look == null && big) {
					look = plan(t, ax, az, px, pz, seaLevel, false, WanderingsTuning.LOOK_MIN_DISTANCE, WanderingsTuning.LOOK_MAX_DISTANCE, Integer.MAX_VALUE);
				}
				if (look != null) {
					return look;
				}
			}
		}
		return null;
	}

	/** A look-through from a summit: a small frame a few blocks out from the pole and a pumpkin well below in the valley. */
	public static @Nullable Look fromPeak(Terrain t, RandomSource random, BlockPos summit, int seaLevel) {
		return fromPeak(t, random, summit, seaLevel, summit.getX() >> 4, summit.getZ() >> 4);
	}

	/** As above, keeping the pumpkin within 8 chunks of the structure's start chunk {@code (startX, startZ)}, which only reaches that far. */
	public static @Nullable Look fromPeak(Terrain t, RandomSource random, BlockPos summit, int seaLevel, int startX, int startZ) {
		for (int i = 0; i < WanderingsTuning.LOOK_TRIES; i++) {
			double a = heading(random);
			int d = Mth.nextInt(random, WanderingsTuning.LOOK_MIN_DISTANCE, WanderingsTuning.PEAK_LOOK_MAX_DISTANCE);
			int px = inChunk(summit.getX() + Math.cos(a) * d, 2, 13);
			int pz = inChunk(summit.getZ() + Math.sin(a) * d, 2, 13);
			if (Math.max(Math.abs((px >> 4) - startX), Math.abs((pz >> 4) - startZ)) > 7) {
				continue;
			}
			for (int out = WanderingsTuning.PEAK_FRAME_MIN_OUT; out <= WanderingsTuning.PEAK_FRAME_MAX_OUT; out++) {
				int fx = summit.getX() + Mth.floor(Math.cos(a) * out + 0.5);
				int fz = summit.getZ() + Mth.floor(Math.sin(a) * out + 0.5);
				Look look = plan(t, fx, fz, px, pz, seaLevel, false, WanderingsTuning.LOOK_MIN_DISTANCE - 8, WanderingsTuning.PEAK_LOOK_MAX_DISTANCE + 4,
						summit.getY() - WanderingsTuning.PEAK_LOOK_MIN_DROP);
				if (look != null) {
					return look;
				}
			}
		}
		return null;
	}

	/** An arch at (ax, az) and a pumpkin at (px, pz), if the arch stands on dry, even ground and the sightline between is clear. */
	static @Nullable Look plan(Terrain t, int ax, int az, int px, int pz, int seaLevel, boolean big, int minDistance, int maxDistance, int maxPumpkinY) {
		double dist = Math.sqrt((double) (px - ax) * (px - ax) + (double) (pz - az) * (pz - az));
		if (dist < minDistance || dist > maxDistance) {
			return Refusals.no("look-through: distance out of range");
		}
		Direction facing = Math.abs(px - ax) >= Math.abs(pz - az) ? (px > ax ? Direction.EAST : Direction.WEST) : (pz > az ? Direction.SOUTH : Direction.NORTH);
		double major = Math.max(Math.abs(px - ax), Math.abs(pz - az));
		double minor = Math.min(Math.abs(px - ax), Math.abs(pz - az));
		if (minor > major * Math.tan(Math.toRadians(WanderingsTuning.LOOK_MAX_SKEW))) {
			return Refusals.no("look-through: heading too skewed");
		}
		// Screen on the estimate
		int slack = WanderingsTuning.ROUGH_SLACK;
		int ra = t.rough(ax, az);
		int rp = t.rough(px, pz);
		if (ra + slack <= seaLevel || rp + 2 - slack > maxPumpkinY || !t.open(ax, ra, az) || !t.open(px, rp, pz)) {
			return Refusals.no("look-through: rough: arch in sea, pumpkin too high or ground not open");
		}
		Vec3 roughFrom = new Vec3(ax + 0.5, ra + 1.5, az + 0.5);
		Vec3 roughTo = new Vec3(px + 0.5, rp + 2.5, pz + 0.5);
		if (Math.abs(roughTo.y - roughFrom.y) > dist * WanderingsTuning.LOOK_MAX_SLOPE + 2 * slack || !sightline(t, roughFrom, roughTo, true)) {
			return Refusals.no("look-through: rough: too steep or sightline blocked");
		}
		// Confirm on exact columns.
		int ga = t.surface(ax, az);
		if (t.floor(ax, az) != ga || ga <= seaLevel) {
			return Refusals.no("look-through: arch ground wet or not solid");
		}
		Direction side = facing.getClockWise();
		int leg = big ? 2 : 1;
		for (int s = -leg; s <= leg; s += 2 * leg) {
			int lx = ax + side.getStepX() * s;
			int lz = az + side.getStepZ() * s;
			int g = t.surface(lx, lz);
			if (t.floor(lx, lz) != g || Math.abs(g - ga) > WanderingsTuning.ARCH_GROUND_STEP) {
				return Refusals.no("look-through: arch legs uneven");
			}
		}
		for (int back = 2; back <= WanderingsTuning.LOOK_BEHIND; back++) {
			int bx = ax - facing.getStepX() * back;
			int bz = az - facing.getStepZ() * back;
			int g = t.surface(bx, bz);
			if (t.floor(bx, bz) != g || Math.abs(g - ga) > 1) {
				return Refusals.no("look-through: ground behind the arch uneven");
			}
		}
		int gp = t.surface(px, pz);
		int fp = t.floor(px, pz);
		int py = gp + 2;
		if (fp < gp || py > maxPumpkinY) {
			return Refusals.no("look-through: pumpkin spot wet or too high");
		}
		Look look = new Look(new BlockPos(ax, ga, az), new BlockPos(px, py, pz), fp, facing, big);
		Vec3 from = look.opening();
		Vec3 to = new Vec3(px + 0.5, py + 0.5, pz + 0.5);
		if (Math.abs(to.y - from.y) > dist * WanderingsTuning.LOOK_MAX_SLOPE || !sightline(t, from, to, false)) {
			return Refusals.no("look-through: exact: too steep or sightline blocked");
		}
		return look;
	}

	/**
	 * Whether the line between two points stays above the ground along its middle: on the estimate (less its slack, and over open
	 * biomes only) when {@code rough}, else on exact columns.
	 */
	static boolean sightline(Terrain t, Vec3 from, Vec3 to, boolean rough) {
		double len = Math.sqrt((to.x - from.x) * (to.x - from.x) + (to.z - from.z) * (to.z - from.z));
		for (double s = WanderingsTuning.LOOK_LINE_SKIP_NEAR; s <= len - WanderingsTuning.LOOK_LINE_SKIP_FAR; s += WanderingsTuning.LOOK_LINE_STEP) {
			Vec3 p = from.lerp(to, s / len);
			int x = Mth.floor(p.x);
			int z = Mth.floor(p.z);
			int ground = rough ? t.rough(x, z) : t.surface(x, z);
			if (rough ? p.y < ground - WanderingsTuning.ROUGH_SLACK || !t.open(x, ground, z) : p.y < ground + WanderingsTuning.LOOK_LINE_CLEARANCE) {
				return false;
			}
		}
		return true;
	}

	/** A heading in radians within {@code LOOK_MAX_SKEW} of north, east, south or west, the ways an arch can face. */
	static double heading(RandomSource random) {
		double skew = Math.toRadians(WanderingsTuning.LOOK_MAX_SKEW) * (random.nextDouble() * 2 - 1);
		return random.nextInt(4) * Math.PI / 2 + skew;
	}

	/** A block coordinate moved into its chunk's [lo, hi] columns, so a small piece stays inside one chunk. */
	static int inChunk(double v, int lo, int hi) {
		int b = Mth.floor(v);
		int base = b & ~15;
		return base + Math.clamp(b - base, lo, hi);
	}
}
