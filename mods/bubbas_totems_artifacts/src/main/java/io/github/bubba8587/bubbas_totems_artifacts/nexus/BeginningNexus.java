// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import java.util.Iterator;
import java.util.Optional;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger;
import io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Event wiring and portal transitions for The Beginning dimension (specs/totems-artifacts/the-beginning.md). */
public final class BeginningNexus {
	public static final StructureType<RuinedBeginningGateStructure> RUINED_GATE_TYPE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasTotemsArtifacts.id("ruined_beginning_gate"), () -> RuinedBeginningGateStructure.CODEC);
	public static final StructurePieceType RUINED_GATE_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE,
			BubbasTotemsArtifacts.id("ruined_beginning_gate"), (StructurePieceType.ContextlessType) RuinedBeginningGatePiece::new);

	private BeginningNexus() {
	}

	public static void initialize() {
		RuneCarvings.CARVED.register((level, player, pos, face) -> BeginningGates.onRuneCarved(level, pos, face));
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(level instanceof ServerLevel serverLevel)) {
				return true;
			}
			if (serverLevel.dimension().equals(BeginningTuning.THE_BEGINNING)) {
				return BeginningSanctuary.onSanctuaryBlockBreak(serverLevel, pos, state);
			}
			return true;
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && !serverLevel.dimension().equals(BeginningTuning.THE_BEGINNING)) {
				BeginningGates.extinguishInvalidAround(serverLevel, pos, DimensionSlot.forDimension(serverLevel.dimension()));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(BeginningNexus::tickServer);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			BeginningState.clearRuntime();
			BeginningSanctuary.clearRuntime();
		});
	}

	/** Called after a player places a regular block in The Beginning so it returns to them after SELF_HEAL_TICKS. */
	public static void onPlayerPlacedBlock(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack placedSingle) {
		if (!level.dimension().equals(BeginningTuning.THE_BEGINNING)) {
			return;
		}
		if (level.getBlockState(pos).is(ModBlocks.TOTEM_STATUE)) {
			return;
		}
		BeginningSanctuary.schedulePlacedRevert(level, pos, player, placedSingle);
	}

	/** Handles a player stepping into a pure-white Beginning Portal pane. */
	public static void onPortalTouch(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
		MinecraftServer server = level.getServer();
		long now = server.overworld().getGameTime();
		if (BeginningState.onPortalCooldown(player.getUUID(), now)) {
			return;
		}
		ServerLevel beginning = server.getLevel(BeginningTuning.THE_BEGINNING);
		if (beginning == null) {
			return;
		}
		BeginningSanctuary.ensureReady(beginning);
		if (level.dimension().equals(BeginningTuning.THE_BEGINNING)) {
			DimensionSlot slot = BeginningSanctuary.gateSlotAt(pos);
			if (slot == null) {
				return;
			}
			teleportOut(server, beginning, slot, player, now);
			return;
		}
		DimensionSlot slot = DimensionSlot.forDimension(level.dimension());
		if (slot == null) {
			return;
		}
		boolean temp = BeginningState.isTempGateCell(slot, pos);
		if (temp) {
			BeginningState.setReturnAnchor(player.getUUID(), slot, player.position());
		} else {
			Direction.Axis axis = state.getValue(BeginningPortalBlock.AXIS);
			Optional<BeginningGates.Frame> frame = BeginningGates.findFrameForPortal(level, pos, axis);
			BlockPos anchor = frame.map(BeginningGates.Frame::center).orElse(pos);
			BeginningState.setLink(server, slot, anchor, axis);
			BeginningSanctuary.syncGates(beginning);
			if (slot != DimensionSlot.OVERWORLD) {
				EventTrigger.award(player, "link_another_dimension");
			}
		}
		BeginningState.setPortalCooldown(player.getUUID(), now);
		Vec3 dest = BeginningSanctuary.arrivalPos(slot);
		float yaw = BeginningSanctuary.arrivalYaw(slot);
		portalEffects(level, player.position());
		player.teleport(new TeleportTransition(beginning, dest, Vec3.ZERO, yaw, 0.0F, TeleportTransition.DO_NOTHING));
		player.resetFallDistance();
		portalEffects(beginning, dest);
		EventTrigger.award(player, "enter_the_beginning");
	}

	private static void teleportOut(MinecraftServer server, ServerLevel beginning, DimensionSlot slot, ServerPlayer player, long now) {
		ServerLevel target = slot.level(server);
		if (target == null) {
			return;
		}
		BeginningState.ReturnAnchor anchor = BeginningState.consumeReturnAnchor(player.getUUID(), slot);
		Vec3 dest;
		if (anchor != null) {
			dest = anchor.pos();
		} else {
			Optional<BeginningState.GateLink> link = BeginningState.link(server, slot);
			if (link.isEmpty()) {
				return;
			}
			BlockPos center = link.get().pos();
			Direction out = link.get().axis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
			BlockPos stand = center.below().relative(out, 2);
			if (!target.getBlockState(stand).getCollisionShape(target, stand).isEmpty()) {
				stand = center.below().relative(out.getOpposite(), 2);
			}
			dest = new Vec3(stand.getX() + 0.5, stand.getY() + 0.1, stand.getZ() + 0.5);
		}
		BeginningState.setPortalCooldown(player.getUUID(), now);
		portalEffects(beginning, player.position());
		player.teleport(new TeleportTransition(target, dest, Vec3.ZERO, 0.0F, 0.0F, Relative.ROTATION, TeleportTransition.DO_NOTHING));
		player.resetFallDistance();
		portalEffects(target, dest);
	}

	private static void tickServer(MinecraftServer server) {
		// Track first visits to Nether, End, and Sift so their 14-rune blueprints appear in The Beginning.
		boolean newlyVisited = false;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			DimensionSlot slot = DimensionSlot.forDimension(player.level().dimension());
			if (slot != null && slot != DimensionSlot.OVERWORLD && BeginningState.markVisited(server, slot)) {
				newlyVisited = true;
			}
		}
		ServerLevel beginning = server.getLevel(BeginningTuning.THE_BEGINNING);
		if (beginning != null) {
			if (newlyVisited && BeginningState.read(server).sanctuaryBuilt()) {
				BeginningSanctuary.syncGates(beginning);
			}
			if (!beginning.players().isEmpty()) {
				BeginningSanctuary.ensureReady(beginning);
				BeginningSanctuary.tick(beginning);
			}
		}
		// Expire temporary pocket Beginning Gates summoned by the Totem of Unending.
		long now = server.overworld().getGameTime();
		if (!BeginningState.tempGates().isEmpty()) {
			Iterator<BeginningState.TempGate> it = BeginningState.tempGates().iterator();
			while (it.hasNext()) {
				BeginningState.TempGate gate = it.next();
				if (now < gate.expiresAt()) {
					continue;
				}
				it.remove();
				ServerLevel level = gate.slot().level(server);
				if (level != null) {
					for (BlockPos p : gate.cells()) {
						if (level.getBlockState(p).is(ModBlocks.BEGINNING_PORTAL)) {
							level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
						}
					}
				}
			}
		}
	}

	public static void portalEffects(ServerLevel level, Vec3 at) {
		level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0, at.z, 28, 0.4, 0.8, 0.4, 0.04);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.8F, 1.4F);
	}
}
