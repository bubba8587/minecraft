// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.herding;

import io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Totem of Herding, held in either hand; used, it whistles for the player's mounts. */
public class TotemOfHerdingItem extends StatueTotemItem {
	public TotemOfHerdingItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
			boolean coming = HerdingWhistle.whistle(server, serverPlayer);
			player.getCooldowns().addCooldown(stack, coming ? TotemsTuning.WHISTLE_COOLDOWN_TICKS : TotemsTuning.WHISTLE_MISS_COOLDOWN_TICKS);
			if (coming) {
				player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
			}
		}
		return InteractionResult.SUCCESS;
	}
}
