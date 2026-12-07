// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import java.util.ArrayDeque;
import java.util.BitSet;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Block columns (x, z), each with its own height range: the walls and closed loops of linked Warding statues. */
public final class ColumnShape implements WardShape {
	private final int x0;
	private final int z0;
	private final int width;
	private final int length;
	private final BitSet cells;
	/** Each column's lowest covered block and the block above its highest (by cell index). */
	private final int[] low;
	private final int[] high;
	private final AABB bounds;
	private final boolean enclosed;

	/** A column's height range: lowest covered block, and the block just above the highest. */
	public interface Span {
		int low(int x, int z);

		int high(int x, int z);

		static Span constant(int low, int high) {
			return new Span() {
				@Override
				public int low(int x, int z) {
					return low;
				}

				@Override
				public int high(int x, int z) {
					return high;
				}
			};
		}
	}

	private ColumnShape(int x0, int z0, int width, int length, BitSet cells, Span span, boolean enclosed) {
		this.x0 = x0;
		this.z0 = z0;
		this.width = width;
		this.length = length;
		this.cells = cells;
		this.enclosed = enclosed;
		this.low = new int[width * length];
		this.high = new int[width * length];
		int minY = Integer.MAX_VALUE;
		int maxY = Integer.MIN_VALUE;
		int minX = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1)) {
			minX = Math.min(minX, x0 + i % width);
			maxX = Math.max(maxX, x0 + i % width);
			minZ = Math.min(minZ, z0 + i / width);
			maxZ = Math.max(maxZ, z0 + i / width);
			low[i] = span.low(x0 + i % width, z0 + i / width);
			high[i] = span.high(x0 + i % width, z0 + i / width);
			minY = Math.min(minY, low[i]);
			maxY = Math.max(maxY, high[i]);
		}
		this.bounds = cells.isEmpty() ? new AABB(x0, minY, z0, x0, minY, z0) : new AABB(minX, minY, minZ, maxX + 1, maxY, maxZ + 1);
	}

	/**
	 * Walls along every segment (x1, z1, x2, z2 per row, block centres) and, when fill is set, every column the walls enclose
	 * (not reachable from outside without crossing a wall).
	 */
	public static ColumnShape of(int[][] segments, boolean fill, int minY, int maxY) {
		return of(segments, fill, Span.constant(minY, maxY));
	}

	/** As above, each column's heights from span. */
	public static ColumnShape of(int[][] segments, boolean fill, Span span) {
		int minX = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (int[] s : segments) {
			minX = Math.min(minX, Math.min(s[0], s[2]));
			maxX = Math.max(maxX, Math.max(s[0], s[2]));
			minZ = Math.min(minZ, Math.min(s[1], s[3]));
			maxZ = Math.max(maxZ, Math.max(s[1], s[3]));
		}
		int x0 = minX - 1;
		int z0 = minZ - 1;
		int width = maxX - minX + 3;
		int length = maxZ - minZ + 3;
		BitSet wall = new BitSet(width * length);
		for (int[] s : segments) {
			line(wall, width, s[0] - x0, s[1] - z0, s[2] - x0, s[3] - z0);
		}
		if (!fill) {
			return new ColumnShape(x0, z0, width, length, wall, span, false);
		}
		BitSet outside = new BitSet(width * length);
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		for (int x = 0; x < width; x++) {
			seed(wall, outside, queue, x, 0, width);
			seed(wall, outside, queue, x, length - 1, width);
		}
		for (int z = 0; z < length; z++) {
			seed(wall, outside, queue, 0, z, width);
			seed(wall, outside, queue, width - 1, z, width);
		}
		while (!queue.isEmpty()) {
			int i = queue.poll();
			int x = i % width;
			int z = i / width;
			if (x > 0) {
				seed(wall, outside, queue, x - 1, z, width);
			}
			if (x < width - 1) {
				seed(wall, outside, queue, x + 1, z, width);
			}
			if (z > 0) {
				seed(wall, outside, queue, x, z - 1, width);
			}
			if (z < length - 1) {
				seed(wall, outside, queue, x, z + 1, width);
			}
		}
		BitSet inside = new BitSet(width * length);
		inside.set(0, width * length);
		inside.andNot(outside);
		return new ColumnShape(x0, z0, width, length, inside, span, inside.cardinality() > wall.cardinality());
	}

	private static void seed(BitSet wall, BitSet outside, ArrayDeque<Integer> queue, int x, int z, int width) {
		int i = z * width + x;
		if (!wall.get(i) && !outside.get(i)) {
			outside.set(i);
			queue.add(i);
		}
	}

	/** Every cell the segment passes through, stepping one axis at a time so the wall has no diagonal gaps. */
	private static void line(BitSet wall, int width, int x1, int z1, int x2, int z2) {
		int dx = Math.abs(x2 - x1);
		int dz = Math.abs(z2 - z1);
		int sx = Integer.signum(x2 - x1);
		int sz = Integer.signum(z2 - z1);
		int x = x1;
		int z = z1;
		wall.set(z * width + x);
		int ix = 0;
		int iz = 0;
		while (ix < dx || iz < dz) {
			if ((1 + 2 * ix) * dz < (1 + 2 * iz) * dx) {
				x += sx;
				ix++;
			} else {
				z += sz;
				iz++;
			}
			wall.set(z * width + x);
		}
	}

	/** Columns covered (for reports and tests). */
	public int columns() {
		return cells.cardinality();
	}

	/** Whether the walls enclose at least one interior column beyond the deduplicated wall cells. */
	public boolean enclosed() {
		return enclosed;
	}

	/** The cell index of column (x, z), or -1 when it isn't covered. */
	private int index(int x, int z) {
		int i = x - x0;
		int k = z - z0;
		return i >= 0 && k >= 0 && i < width && k < length && cells.get(k * width + i) ? k * width + i : -1;
	}

	private boolean cell(int x, int z) {
		return index(x, z) >= 0;
	}

	/** Whether the column (x, z) is covered at height y. */
	private boolean covers(int x, int z, double y) {
		int i = index(x, z);
		return i >= 0 && y >= low[i] && y < high[i];
	}

	/** The covered range of column (x, z) as {low, high}, or null when it isn't covered (tests). */
	public int @org.jspecify.annotations.Nullable [] span(int x, int z) {
		int i = index(x, z);
		return i < 0 ? null : new int[] { low[i], high[i] };
	}

	@Override
	public AABB bounds() {
		return bounds;
	}

	@Override
	public boolean contains(double x, double y, double z) {
		return covers(Mth.floor(x), Mth.floor(z), y);
	}

	@Override
	public Vec3 exitNormal(Vec3 from, boolean vertical) {
		int bx = Mth.floor(from.x);
		int bz = Mth.floor(from.z);
		if (!contains(from)) {
			// Outside: the side of the nearest covered neighbour column it faces, or ZERO if not beside a face.
			Vec3 best = Vec3.ZERO;
			double bestGap = Double.MAX_VALUE;
			for (int a = 0; a < 4; a++) {
				Vec3 n = AXES[a];
				int nx = bx - (int) n.x;
				int nz = bz - (int) n.z;
				if (covers(nx, nz, from.y)) {
					double gap = n.x < 0 ? (bx + 1) - from.x : n.x > 0 ? from.x - bx : n.z < 0 ? (bz + 1) - from.z : from.z - bz;
					if (gap < bestGap) {
						bestGap = gap;
						best = n;
					}
				}
			}
			if (vertical) {
				int here = index(bx, bz);
				if (here >= 0) {
					if (from.y < low[here]) {
						double gap = low[here] - from.y;
						if (gap < 1.0 && gap < bestGap) {
							bestGap = gap;
							best = AXES[5];
						}
					} else if (from.y >= high[here]) {
						double gap = from.y - high[here];
						if (gap < 1.0 && gap < bestGap) {
							bestGap = gap;
							best = AXES[4];
						}
					}
				}
			}
			return best;
		}
		int best = 0;
		double bestDepth = Double.MAX_VALUE;
		for (int a = 0; a < (vertical ? 6 : 4); a++) {
			double d = depth(from, AXES[a]);
			if (d < bestDepth) {
				bestDepth = d;
				best = a;
			}
		}
		return AXES[best];
	}

	@Override
	public double depth(Vec3 from, Vec3 normal) {
		int here = index(Mth.floor(from.x), Mth.floor(from.z));
		if (normal.y < 0) {
			return here < 0 ? 0 : from.y - low[here];
		}
		if (normal.y > 0) {
			return here < 0 ? 0 : high[here] - from.y;
		}
		int sx = (int) normal.x;
		int sz = (int) normal.z;
		int x = Mth.floor(from.x);
		int z = Mth.floor(from.z);
		while (covers(x + sx, z + sz, from.y)) {
			x += sx;
			z += sz;
		}
		if (sx < 0) {
			return from.x - x;
		}
		if (sx > 0) {
			return x + 1 - from.x;
		}
		return sz < 0 ? from.z - z : z + 1 - from.z;
	}

	private static final Vec3[] AXES = WardShape.AXES;
}
