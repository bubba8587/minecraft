// dte:C6,B17,B19
package io.github.bubba8587.bubbas_totems_artifacts.unending;

import io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningNexus;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningSanctuary;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningState;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningTuning;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Passive Totem of Unending protection: fatal blows blink the carrier safely to The Beginning without consuming the totem. */
public final class Unending {
	private Unending() {
	}

	/** Returns the carried Totem of Unending stack, or null if the player does not carry one. */
	public static @Nullable ItemStack findCarried(Player player) {
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.is(ModItems.TOTEM_OF_UNENDING)) {
				return stack;
			}
		}
		return null;
	}

	/** Attempts to rescue a dying player to The Beginning; returns true if death is prevented. */
	public static boolean trySaveToBeginning(ServerLevel level, ServerPlayer player) {
		if (player.isSpectator()) {
			return false;
		}
		ItemStack stack = findCarried(player);
		if (stack == null || player.getCooldowns().isOnCooldown(stack)) {
			return false;
		}
		MinecraftServer server = level.getServer();
		ServerLevel beginning = server.getLevel(BeginningTuning.THE_BEGINNING);
		if (beginning == null) {
			return false;
		}
		BeginningSanctuary.ensureReady(beginning);
		player.setHealth(2.0F);
		player.removeAllEffects();
		player.clearFire();
		player.resetFallDistance();
		player.getCooldowns().addCooldown(stack, BeginningTuning.UNENDING_SAVE_COOLDOWN_TICKS);
		BeginningState.setPortalCooldown(player.getUUID(), server.overworld().getGameTime());

		level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.5, 0.8, 0.5, 0.08);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9F, 1.35F);

		Vec3 dest = BeginningSanctuary.centerSpawn();
		player.teleport(new TeleportTransition(beginning, dest, Vec3.ZERO, 0.0F, 0.0F, Relative.ROTATION, TeleportTransition.DO_NOTHING));
		player.resetFallDistance();
		BeginningNexus.portalEffects(beginning, dest);
		EventTrigger.award(player, "unending_saved");
		return true;
	}
}
