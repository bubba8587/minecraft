// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Furnace burn and cook timers, and a fuel's burn time, for the Stoker Golem. */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceStokerAccessor {
	@Accessor("litTimeRemaining")
	int bubbas_world_tweaks$litTimeRemaining();

	@Accessor("cookingTimer")
	int bubbas_world_tweaks$cookingTimer();

	@Accessor("cookingTotalTime")
	int bubbas_world_tweaks$cookingTotalTime();

	@Invoker("getBurnDuration")
	int bubbas_world_tweaks$burnDuration(ServerLevel level, ItemStack fuel);
}
