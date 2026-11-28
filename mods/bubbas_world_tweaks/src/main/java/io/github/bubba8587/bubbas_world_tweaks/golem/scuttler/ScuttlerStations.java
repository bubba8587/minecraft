// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Placeholder stations: what counts as a pickup and a drop-off, when a barrel is ready, where the golem stands,
 * and the click-click-click route setup.
 */
public final class ScuttlerStations {
	private static final Map<UUID, Link> LINKS = new HashMap<>();

	private ScuttlerStations() {
	}

	/** A route being set: which golem, the pickup once clicked, and when the setup lapses. */
	private record Link(UUID golem, ResourceKey<Level> dimension, @Nullable BlockPos pickup, long expires) {
	}

	// --- Stations ---

	/** Pickup: a barrel standing on a sculk block (the barrel's position). */
	public static boolean isPickup(Level level, BlockPos barrel) {
		return level.getBlockState(barrel).is(Blocks.BARREL) && level.getBlockState(barrel.below()).is(Blocks.SCULK);
	}

	/** Drop-off: a bare sculk block with air above (the sculk's position). */
	public static boolean isDropoff(Level level, BlockPos sculk) {
		return level.getBlockState(sculk).is(Blocks.SCULK) && level.getBlockState(sculk.above()).isAir();
	}

	/** The pickup's barrel is ready to go: full (comparator 15) or powered. */
	public static boolean isReady(Level level, BlockPos barrel) {
		if (!(level.getBlockEntity(barrel) instanceof BarrelBlockEntity be)) {
			return false;
		}
		return level.hasNeighborSignal(barrel) || AbstractContainerMenu.getRedstoneSignalFromContainer(be) >= 15;
	}

	/** Where a barrel sits at a drop-off. */
	public static BlockPos barrelSpot(BlockPos dropoff) {
		return dropoff.above();
	}

	/** A free spot beside a station's barrel (level with it, then one lower, then one higher), or above it. */
	public static BlockPos standSpot(Level level, BlockPos barrel) {
		for (int dy : new int[] {0, -1, 1}) {
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos spot = barrel.relative(dir).above(dy);
				if (canStand(level, spot)) {
					return spot;
				}
			}
		}
		return barrel.above();
	}

	private static boolean canStand(Level level, BlockPos spot) {
		BlockState at = level.getBlockState(spot);
		BlockState below = level.getBlockState(spot.below());
		return at.getCollisionShape(level, spot).isEmpty() && at.getFluidState().isEmpty()
				&& below.isFaceSturdy(level, spot.below(), Direction.UP);
	}

	// --- Route setup ---

	/** Right-click on the golem: the next two block clicks set its pickup and drop-off. */
	public static void startLink(ServerLevel level, Player player, ScuttlerGolem golem) {
		LINKS.put(player.getUUID(), new Link(golem.getUUID(), level.dimension(), null,
				level.getGameTime() + WorldTweaksTuning.SCUTTLER_LINK_TICKS));
		tell(level, player, "pick_pickup", false, SoundEvents.SCULK_CLICKING, 1.0F);
	}

	/** Block clicks while a route is being set. */
	public static InteractionResult onUseBlock(Player player, Level world, InteractionHand hand, BlockHitResult hit) {
		if (!(world instanceof ServerLevel level) || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		Link link = LINKS.get(player.getUUID());
		if (link == null) {
			return InteractionResult.PASS;
		}
		if (level.getGameTime() > link.expires()) {
			LINKS.remove(player.getUUID());
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		if (!state.is(Blocks.BARREL) && !state.is(Blocks.SCULK)) {
			tell(level, player, link.pickup() == null ? "not_pickup" : "not_dropoff", true, SoundEvents.SCULK_CLICKING_STOP, 0.8F);
			return InteractionResult.PASS;
		}
		if (!level.dimension().equals(link.dimension())) {
			tell(level, player, "other_dimension", true, SoundEvents.SCULK_CLICKING_STOP, 0.8F);
			return InteractionResult.SUCCESS;
		}
		if (link.pickup() == null) {
			if (!isPickup(level, pos)) {
				tell(level, player, "not_pickup", true, SoundEvents.SCULK_CLICKING_STOP, 0.8F);
				return InteractionResult.SUCCESS;
			}
			LINKS.put(player.getUUID(), new Link(link.golem(), link.dimension(), pos.immutable(), link.expires()));
			tell(level, player, "pick_dropoff", false, SoundEvents.SCULK_CLICKING, 1.3F);
			return InteractionResult.SUCCESS;
		}
		if (!isDropoff(level, pos)) {
			tell(level, player, "not_dropoff", true, SoundEvents.SCULK_CLICKING_STOP, 0.8F);
			return InteractionResult.SUCCESS;
		}
		LINKS.remove(player.getUUID());
		if (!(level.getEntity(link.golem()) instanceof ScuttlerGolem golem)) {
			tell(level, player, "golem_gone", true, SoundEvents.SCULK_CLICKING_STOP, 0.8F);
			return InteractionResult.SUCCESS;
		}
		golem.setRoute(link.pickup(), pos.immutable());
		tell(level, player, "route_set", false, SoundEvents.SCULK_CATALYST_BLOOM, 1.0F);
		return InteractionResult.SUCCESS;
	}

	private static void tell(ServerLevel level, Player player, String key, boolean warn, SoundEvent sound, float pitch) {
		Component text = Component.translatable("message.bubbas_world_tweaks.scuttler." + key);
		player.sendOverlayMessage(warn ? text.copy().withStyle(ChatFormatting.RED) : text);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
	}
}
