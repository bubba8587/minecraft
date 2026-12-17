// dte:C6,B19
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Totem of Unending: temporary gate on use and fatal-blow Far Shore rescue (specs/totems-artifacts/the-beginning.md). */
public class TotemOfUnendingItem extends StatueTotemItem {
	public TotemOfUnendingItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (BeginningTuning.isBeginning(level)) {
			return InteractionResult.PASS;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}
		Identifier dimId = serverLevel.dimension().identifier();
		BeginningState state = BeginningState.get(serverLevel.getServer());
		if (!state.isLinked(dimId)) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.unending_not_linked"));
			}
			return InteractionResult.FAIL;
		}

		// Open a temporary 2x3 pure-white Beginning Gate 3 blocks ahead of the player
		Direction facing = player.getDirection();
		Direction.Axis portalAxis = facing.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
		BlockPos base = player.blockPosition().relative(facing, 3);
		BlockState portalState = ModBlocks.BEGINNING_PORTAL.defaultBlockState().setValue(BeginningPortalBlock.AXIS, portalAxis);

		List<BlockPos> placed = new ArrayList<>(6);
		for (int u = 0; u <= 1; u++) {
			for (int v = 0; v <= 2; v++) {
				BlockPos p = portalAxis == Direction.Axis.X ? base.offset(u, v, 0) : base.offset(0, v, u);
				if (serverLevel.getBlockState(p).isAir()) {
					placed.add(p.immutable());
				}
			}
		}
		if (placed.size() < 2) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.unending_no_room"));
			}
			return InteractionResult.FAIL;
		}

		for (BlockPos p : placed) {
			serverLevel.setBlock(p, portalState, Block.UPDATE_ALL);
		}
		state.addTempPortal(dimId, placed, serverLevel.getGameTime() + BeginningTuning.TEMP_GATE_DURATION_TICKS);
		state.setReturnGate(dimId, player.blockPosition());
		player.getCooldowns().addCooldown(stack, BeginningTuning.UNENDING_PORTAL_COOLDOWN_TICKS);

		serverLevel.sendParticles(ParticleTypes.END_ROD, base.getX() + 0.5, base.getY() + 1.5, base.getZ() + 0.5,
				36, 0.8, 1.2, 0.8, 0.05);
		serverLevel.playSound(null, base, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.35F);
		return InteractionResult.SUCCESS;
	}

	/** Finds a Totem of Unending anywhere in the player's inventory (main, offhand, hotbar), or null. */
	public static @Nullable ItemStack findInInventory(Player player) {
		if (player.getOffhandItem().is(ModItems.TOTEM_OF_UNENDING)) {
			return player.getOffhandItem();
		}
		var inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.is(ModItems.TOTEM_OF_UNENDING)) {
				return stack;
			}
		}
		return null;
	}

	/**
	 * Passive "Unending": intercepts a fatal blow without consuming the totem,
	 * puts it on a visible cooldown sweep, and whisks the player to The Beginning.
	 */
	public static boolean trySaveFromDeath(ServerPlayer player) {
		if (BeginningTuning.isBeginning(player.level())) {
			return false;
		}
		ItemStack totem = findInInventory(player);
		if (totem == null || player.getCooldowns().isOnCooldown(totem)) {
			return false;
		}
		ServerLevel beginning = BeginningSanctuary.level(player.level().getServer());
		if (beginning == null) {
			return false;
		}
		BeginningSanctuary.ensureReady(beginning);

		// Restore minimal health, clear fire and harmful effects, and start the visible cooldown sweep
		player.setHealth(BeginningTuning.UNENDING_SAVE_HEALTH);
		player.clearFire();
		player.resetFallDistance();
		List<MobEffectInstance> active = List.copyOf(player.getActiveEffects());
		for (MobEffectInstance effect : active) {
			if (!effect.getEffect().value().isBeneficial()) {
				player.removeEffect(effect.getEffect());
			}
		}
		player.getCooldowns().addCooldown(totem, BeginningTuning.UNENDING_SAVE_COOLDOWN_TICKS);

		// Flash of white light at departure
		ServerLevel from = (ServerLevel) player.level();
		from.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.6, 0.9, 0.6, 0.12);
		from.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.8, 0.5, 0.35);
		from.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.2F);

		// Whisk straight to The Beginning's central plaza
		BlockPos spawn = BeginningSanctuaryBuilder.PLAZA_SPAWN;
		Vec3 dest = new Vec3(spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5);
		player.teleport(new TeleportTransition(beginning, dest, Vec3.ZERO, 180.0F, 0.0F,
				TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)));
		beginning.sendParticles(ParticleTypes.END_ROD, dest.x, dest.y + 1.0, dest.z, 60, 0.8, 1.0, 0.8, 0.08);
		player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.unending_saved"));
		io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.award(player, "unending_saved");
		return true;
	}
}
