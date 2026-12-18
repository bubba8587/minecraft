// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** Wiring for The Beginning dimension, 14-rune gates, Weathered Gates, Finality, and Echoes. */
public final class TheBeginning {
	public static final StructureType<WeatheredGateStructure> WEATHERED_GATE_TYPE = Registry.register(
			BuiltInRegistries.STRUCTURE_TYPE, BubbasTotemsArtifacts.id("weathered_gate"), () -> WeatheredGateStructure.CODEC);
	public static final StructurePieceType WEATHERED_GATE_PIECE = Registry.register(
			BuiltInRegistries.STRUCTURE_PIECE, BubbasTotemsArtifacts.id("weathered_gate"),
			(StructurePieceType.ContextlessType) WeatheredGatePiece::new);

	private TheBeginning() {
	}

	/** Items that would leave something in the sanctuary that self-healing can't take back. */
	public static boolean refusedInBeginning(Level level, ItemStack stack) {
		if (!BeginningTuning.isBeginning(level)) {
			return false;
		}
		Item item = stack.getItem();
		if (item instanceof BucketItem || item instanceof SpawnEggItem || item instanceof BoatItem
				|| item instanceof MinecartItem || item instanceof ArmorStandItem || item instanceof EndCrystalItem
				|| item instanceof HangingEntityItem || item instanceof FlintAndSteelItem || item instanceof FireChargeItem
				|| stack.is(Items.BONE_MEAL)) {
			return true;
		}
		// Blocks that summon (Wither, golems), move or drop other blocks, or fall
		if (item instanceof BlockItem blockItem) {
			Block block = blockItem.getBlock();
			return block instanceof Fallable || block instanceof PistonBaseBlock || block instanceof DispenserBlock
					|| block instanceof TntBlock || block instanceof CarvedPumpkinBlock || stack.is(Items.WITHER_SKELETON_SKULL);
		}
		return false;
	}

	public static void initialize() {
		// The sky: white void before Finality, the galaxy after
		BeginningSky.initialize();

		// 14-rune white gate detection and glowing runes inside The Beginning
		RuneCarvings.CARVED.register(BeginningGates::onRuneCarved);

		// Weathered gates: their rune zones cleared again once a new chunk's neighbours have all decorated
		ServerChunkEvents.CHUNK_LOAD.register(WeatheredGatePiece::onChunkLoad);

		// Dimension visits reveal patterns in The Beginning; entering The Beginning ensures sanctuary is built
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {
			if (BeginningTuning.isBeginning(destination)) {
				BeginningSanctuary.ensureReady(destination);
				BeginningSanctuary.awardFinalityIfReached(player);
			} else {
				BeginningSanctuary.onDimensionVisited(destination.getServer(), destination.dimension().identifier());
			}
		});

		// Echoes (EchoSpawner): the entity type and ghostly kills charging the totem
		EchoSpawner.initialize();
		EchoStrike.initialize();
		EchoArmor.initialize();

		// Per-world tick: self-healing, void rescue, the SIFT title and the Finality Echo in The Beginning, temporary portal expiry, Echo spawns
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			EchoSpawner.tick(level);
			if (BeginningTuning.isBeginning(level)) {
				if (level.getGameTime() % BeginningTuning.SANCTUARY_SWEEP_TICKS == 0) {
					BeginningSky.tick(level.getServer());
				}
				BeginningSelfHeal.tick(level);
				BeginningGlimmers.tick(level);
				BeginningSiftHint.tick(level);
				EchoSpawner.tickFinality(level);
			} else {
				BeginningState state = BeginningState.get(level.getServer());
				state.removeExpiredTempPortals(level.dimension().identifier(), level.getGameTime(), level::isLoaded, pos -> {
					if (level.getBlockState(pos).is(ModBlocks.BEGINNING_PORTAL)) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
					}
				});
			}
		});

		// Self-healing sanctuary breaks: intercept drops and schedule ripple restore
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, blockState, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && BeginningSelfHeal.onPlayerBreaking(serverLevel, pos, blockState)) {
				// No shape updates: a lantern, dripstone or chain hanging from it stays put (and drops nothing) until it heals
				serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				return false;
			}
			return true;
		});

		// Collapse non-temporary Beginning Portals when a frame block is broken outside The Beginning
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, blockState, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && !BeginningTuning.isBeginning(serverLevel)) {
				BeginningGates.collapseBrokenPortalsNear(serverLevel, pos);
			}
		});

		// The sanctuary takes no fluids, fire, vehicles, mobs or decorations: those items do nothing there
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> refusedInBeginning(level, player.getItemInHand(hand))
				? InteractionResult.FAIL : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) -> refusedInBeginning(level, player.getItemInHand(hand))
				? InteractionResult.FAIL : InteractionResult.PASS);

		// A save cooldown still running when a player logs back in shows as the item's sweep again
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			TotemOfUnendingItem.restoreCooldownSweep(handler.player);
			BeginningSanctuary.awardFinalityIfReached(handler.player);
		});

		// The one Totem of Unending is never lost: a dropped one never despawns (fire, lava, cactus and explosions: its damage_resistant)
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> TotemOfUnendingItem.keepDropped(entity));

		// Right-clicking a plinth in The Beginning without sneaking tells the player which totem belongs there
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.isSecondaryUseActive()
					|| !(level instanceof ServerLevel serverLevel) || !BeginningTuning.isBeginning(serverLevel)) {
				return InteractionResult.PASS;
			}
			BeginningSanctuaryBuilder.Plinth plinth = BeginningSanctuaryBuilder.plinthForBlock(hit.getBlockPos());
			if (plinth != null && player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.plinth_hint",
						new ItemStack(plinth.type().item()).getHoverName()));
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});

		// Flush self-heal restores and clear transient timers on server stop
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			BeginningSelfHeal.flushAndClear(BeginningSanctuary.level(server));
			EchoSpawner.clear();
			BeginningSiftHint.clear();
		});
	}
}
