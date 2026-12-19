// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Beginning can't be changed by a player outside creative, as in Adventure mode (vanilla's own checks:
 * mixin/PlayerBeginningUntouchableMixin, ItemStackBeginningUntouchableMixin, ProjectileBeginningUntouchableMixin). Only totem
 * statues go on and off, and nothing spawns but its own (ServerLevelBeginningSpawnMixin).
 */
public final class BeginningUntouchable {
	private BeginningUntouchable() {
	}

	/** Whether {@code player} in {@code level} is held to it. */
	public static boolean applies(Player player, Level level) {
		return BeginningTuning.isBeginning(level) && !player.getAbilities().instabuild && !player.isSpectator();
	}

	/** Whether a held player may still break {@code state}: a totem statue, but not the Sifting statue that belongs there. */
	public static boolean mayBreak(BlockState state) {
		return state.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(state) != TotemType.SIFTING;
	}

	/** Whether a held player may still use {@code stack} on a block: a totem, to set its statue on its plinth. */
	public static boolean mayUseOnBlocks(ItemStack stack) {
		return TotemType.forItem(stack.getItem()) != null;
	}

	/** Whether {@code entity} may not appear in {@code level}: in The Beginning, any mob but an Echo or a Glimmer, and any boat or minecart. */
	public static boolean refusesSpawn(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Entity entity) {
		if (!BeginningTuning.isBeginning(level)) {
			return false;
		}
		if (entity instanceof net.minecraft.world.entity.vehicle.VehicleEntity) {
			return true;
		}
		return entity instanceof net.minecraft.world.entity.Mob && !(entity instanceof EchoEntity)
				&& entity.getType() != io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers.GLIMMER;
	}
}
