// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.item.ItemEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** An item's thrower, kept even while they're offline. */
@Mixin(ItemEntity.class)
public interface ItemThrowerAccessor {
	@Accessor("thrower")
	@Nullable EntityReference<Entity> bubbas$thrower();
}
