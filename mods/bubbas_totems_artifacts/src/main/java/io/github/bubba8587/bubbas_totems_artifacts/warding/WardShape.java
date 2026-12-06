// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The space a ward covers: a box, or block columns (statue links). */
public interface WardShape {
	/** A box around the whole shape. */
	AABB bounds();

	boolean contains(double x, double y, double z);

	default boolean contains(Vec3 pos) {
		return contains(pos.x, pos.y, pos.z);
	}

	/** The axis unit vector out of the shape through its nearest side (for a point outside: the side it would cross). */
	Vec3 exitNormal(Vec3 from, boolean vertical);

	/** How far inside the shape from is, measured along the exit normal. */
	double depth(Vec3 from, Vec3 normal);

	static WardShape box(AABB box) {
		return new Box(box);
	}

	/** An axis-aligned box. */
	record Box(AABB box) implements WardShape {
		@Override
		public AABB bounds() {
			return box;
		}

		@Override
		public boolean contains(double x, double y, double z) {
			return box.contains(x, y, z);
		}

		@Override
		public Vec3 exitNormal(Vec3 from, boolean vertical) {
			double[] d = {from.x - box.minX, box.maxX - from.x, from.z - box.minZ, box.maxZ - from.z,
					vertical ? from.y - box.minY : Double.MAX_VALUE, vertical ? box.maxY - from.y : Double.MAX_VALUE};
			int best = 0;
			for (int i = 1; i < d.length; i++) {
				if (d[i] < d[best]) {
					best = i;
				}
			}
			return AXES[best];
		}

		@Override
		public double depth(Vec3 from, Vec3 normal) {
			if (normal.x < 0) {
				return from.x - box.minX;
			}
			if (normal.x > 0) {
				return box.maxX - from.x;
			}
			if (normal.z < 0) {
				return from.z - box.minZ;
			}
			if (normal.z > 0) {
				return box.maxZ - from.z;
			}
			return normal.y < 0 ? from.y - box.minY : box.maxY - from.y;
		}
	}

	/** -x, +x, -z, +z, -y, +y. */
	Vec3[] AXES = {new Vec3(-1, 0, 0), new Vec3(1, 0, 0), new Vec3(0, 0, -1), new Vec3(0, 0, 1), new Vec3(0, -1, 0), new Vec3(0, 1, 0)};
}
