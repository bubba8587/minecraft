// dte:C6,B17,B18
package io.github.bubba8587.bubbas_totems_artifacts.herding;

import java.util.Comparator;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemAreas;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/** The Totem of Herding. */
public final class Herding {
	private Herding() {
	}

	/** Whether holder holds a Totem of Herding in either hand. */
	public static boolean holds(LivingEntity holder) {
		return holder.getMainHandItem().is(ModItems.TOTEM_OF_HERDING) || holder.getOffhandItem().is(ModItems.TOTEM_OF_HERDING);
	}

	/** Whether mob is livestock the totem herds. */
	public static boolean isLivestock(Mob mob) {
		return mob instanceof Animal && !(mob instanceof TamableAnimal pet && pet.isTame());
	}

	/** Pasture edge for pathfinding: blocks livestock from leaving its own pasture. */
	public static boolean keepsIn(Mob mob, int x, int y, int z) {
		if (!(mob.level() instanceof ServerLevel level) || !isLivestock(mob) || mob.isLeashed() || WhistleMind.answering(mob)) {
			return false;
		}
		TotemAreas.Area pasture = pastureOf(level, mob.position());
		if (pasture == null || pasture.box().contains(x + 0.5, y + 0.5, z + 0.5)) {
			return false;
		}
		return level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), TotemsTuning.HERD_LEAD_OUT_RANGE,
				EntitySelector.NO_SPECTATORS.and(p -> p instanceof LivingEntity living && holds(living))) == null;
	}

	/** The pasture an animal at pos belongs to: of those holding it, the one whose centre is nearest, ties by box corners. */
	public static TotemAreas.Area pastureOf(ServerLevel level, Vec3 pos) {
		java.util.List<TotemAreas.Area> areas = TotemAreas.all(level, TotemAreas.Kind.HERDING);
		if (areas.isEmpty()) {
			return null;
		}
		TotemAreas.Area best = null;
		double bestDist = Double.POSITIVE_INFINITY;
		for (int i = 0; i < areas.size(); i++) {
			TotemAreas.Area a = areas.get(i);
			net.minecraft.world.phys.AABB b = a.box();
			if (!b.contains(pos)) {
				continue;
			}
			double d = b.getCenter().distanceToSqr(pos);
			if (best == null || d < bestDist || (d == bestDist && compareBoxes(b, best.box()) < 0)) {
				best = a;
				bestDist = d;
			}
		}
		return best;
	}

	private static int compareBoxes(net.minecraft.world.phys.AABB a, net.minecraft.world.phys.AABB b) {
		int c;
		if ((c = Double.compare(a.minX, b.minX)) != 0) return c;
		if ((c = Double.compare(a.minY, b.minY)) != 0) return c;
		if ((c = Double.compare(a.minZ, b.minZ)) != 0) return c;
		if ((c = Double.compare(a.maxX, b.maxX)) != 0) return c;
		if ((c = Double.compare(a.maxY, b.maxY)) != 0) return c;
		return Double.compare(a.maxZ, b.maxZ);
	}
}
