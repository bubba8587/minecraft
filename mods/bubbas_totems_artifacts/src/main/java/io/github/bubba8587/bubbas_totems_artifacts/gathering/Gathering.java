// dte:C6,B17,B18
package io.github.bubba8587.bubbas_totems_artifacts.gathering;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.mixin.ItemEntityAccessor;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.jspecify.annotations.Nullable;

/** The Totem of Gathering. */
public final class Gathering {
	private Gathering() {
	}

	/** Whether item may be pulled toward holder. */
	static boolean pullable(ItemEntity item, @Nullable LivingEntity holder) {
		if (!item.isAlive() || item.getItem().isEmpty()) {
			return false;
		}
		int delay = ((ItemEntityAccessor) item).bta$pickupDelay();
		if (delay >= 32767) {
			return false;
		}
		return holder == null || delay <= 0 || item.getOwner() != holder;
	}

	/** One tick of a held totem: marks the items in reach as pulled by holder; GatherMotion moves them on both sides. */
	public static int pull(ServerLevel level, LivingEntity holder) {
		double r = TotemsTuning.GATHER_RADIUS;
		List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, holder.getBoundingBox().inflate(r),
				EntitySelector.withinDistance(holder.getX(), holder.getY(), holder.getZ(), r)
						.and(e -> !e.hasAttached(ModAttachments.RING_SLOT) && pullable((ItemEntity) e, holder)));
		int pulled = 0;
		for (ItemEntity item : items) {
			if (pulled >= TotemsTuning.GATHER_MAX_ITEMS_PER_TICK) {
				break;
			}
			pulled++;
			if (!item.hasAttached(ModAttachments.PULLED_BY)) {
				item.setAttached(ModAttachments.PULLED_BY, holder.getId());
			}
		}
		return pulled;
	}
}
