// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.herding;

import java.util.function.Consumer;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents;
import io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Totem of Herding, held in either hand; used on a mount it binds it, used otherwise it whistles for it. */
public class TotemOfHerdingItem extends StatueTotemItem {
	public TotemOfHerdingItem(Properties properties) {
		super(properties);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		HerdingWhistle.BoundMount bound = stack.get(ModComponents.BOUND_MOUNT);
		builder.accept((bound == null
				? Component.translatable("item.bubbas_totems_artifacts.totem_of_herding.unbound")
				: Component.translatable("item.bubbas_totems_artifacts.totem_of_herding.bound", bound.name())).withStyle(ChatFormatting.GRAY));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
			boolean heard = HerdingWhistle.whistle(server, serverPlayer, stack);
			player.getCooldowns().addCooldown(stack, heard ? TotemsTuning.WHISTLE_COOLDOWN_TICKS : TotemsTuning.WHISTLE_MISS_COOLDOWN_TICKS);
			if (heard) {
				player.awardStat(Stats.ITEM_USED.get(this));
			}
		}
		return InteractionResult.SUCCESS;
	}
}
