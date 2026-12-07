// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The Chisel: each use on a full block's face carves the next rune there (sneaking, the one before); past the last, the face is blank again. */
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
		if (!Runes.carvable(level, pos, state) || (player != null && !player.mayUseItemAt(pos, face, context.getItemInHand()))) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			boolean back = player != null && player.isSecondaryUseActive();
			Runes.set(level, pos, face, Runes.next(Runes.at(level, pos, face), back));
			if (player != null && level instanceof net.minecraft.server.level.ServerLevel server) {
				io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel.carved(server, player, pos, face);
			}
			var sound = state.getSoundType();
			level.playSound(null, pos, sound.getHitSound(), SoundSource.BLOCKS, sound.getVolume() * 0.6F, sound.getPitch() * 1.2F);
		}
		return InteractionResult.SUCCESS;
	}
}
