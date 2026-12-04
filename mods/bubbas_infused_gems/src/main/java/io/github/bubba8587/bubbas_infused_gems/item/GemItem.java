// dte:C4
package io.github.bubba8587.bubbas_infused_gems.item;

import io.github.bubba8587.bubbas_infused_gems.advancement.GemAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The one finished gem item. */
public class GemItem extends Item {
	public GemItem(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (owner instanceof ServerPlayer player) {
			GemAdvancements.held(player, stack);
		}
	}
}
