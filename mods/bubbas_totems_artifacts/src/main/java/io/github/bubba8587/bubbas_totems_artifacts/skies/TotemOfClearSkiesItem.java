// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.skies;

import io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Totem of Clear Skies. */
public class TotemOfClearSkiesItem extends StatueTotemItem {
	public TotemOfClearSkiesItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) {
			return level.isRaining() ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (!StormEnding.byHand(server, serverPlayer)) {
			return InteractionResult.PASS;
		}
		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResult.SUCCESS;
	}
}
