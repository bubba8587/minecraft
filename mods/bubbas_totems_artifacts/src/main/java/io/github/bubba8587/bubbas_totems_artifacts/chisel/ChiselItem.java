// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The Chisel: each use on a full block's face carves the next rune, the picked one, or with None clears it; sneak-use in the air picks. */
public class ChiselItem extends Item {
	public ChiselItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction face = context.getClickedFace();
		Player player = context.getPlayer();
		BlockState state = level.getBlockState(pos);
		if (!Runes.carvable(level, pos, state) || (player != null && !player.mayUseItemAt(pos.relative(face), face, context.getItemInHand()))) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			boolean back = player != null && player.isSecondaryUseActive();
			Runes.set(level, pos, face, Runes.click(Runes.at(level, pos, face), ChiselPick.chosen(context.getItemInHand()), back));
			if (player != null && level instanceof net.minecraft.server.level.ServerLevel server) {
				io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel.carved(server, player, pos, face);
			}
			if (level instanceof net.minecraft.server.level.ServerLevel server) {
				io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.CARVED.invoker().carved(server, player, pos, face);
			}
			var sound = state.getSounds(level);
			sound.hitSound().ifPresent(hit -> level.playSound(null, pos, hit.value(), SoundSource.BLOCKS, sound.volume() * 0.6F, sound.pitch() * 1.2F));
		}
		return InteractionResult.SUCCESS;
	}

	/** Sneak-use in the air: the client opens the rune picker (client/chisel/RunePickerScreen). */
	@Override
	public InteractionResult use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
		return player.isSecondaryUseActive() ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display,
			java.util.function.Consumer<net.minecraft.network.chat.Component> builder, net.minecraft.world.item.TooltipFlag flag) {
		int rune = ChiselPick.chosen(stack);
		if (rune == ChiselPick.CYCLE) {
			builder.accept(net.minecraft.network.chat.Component.translatable("item.bubbas_totems_artifacts.chisel.cycles")
					.withStyle(net.minecraft.ChatFormatting.GRAY));
		} else if (rune == ChiselPick.NONE) {
			builder.accept(net.minecraft.network.chat.Component.translatable("item.bubbas_totems_artifacts.chisel.clears")
					.withStyle(net.minecraft.ChatFormatting.GRAY));
		} else {
			builder.accept(net.minecraft.network.chat.Component.translatable("item.bubbas_totems_artifacts.chisel.carves",
					net.minecraft.network.chat.Component.literal(String.valueOf((char) ('a' + rune)))
							.withStyle(s -> s.withFont(new net.minecraft.network.chat.FontDescription.Resource(
									net.minecraft.resources.Identifier.withDefaultNamespace("alt"))).withColor(net.minecraft.ChatFormatting.WHITE)))
					.withStyle(net.minecraft.ChatFormatting.GRAY));
		}
		builder.accept(net.minecraft.network.chat.Component.translatable("item.bubbas_totems_artifacts.chisel.pick_hint")
				.withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
	}
}
