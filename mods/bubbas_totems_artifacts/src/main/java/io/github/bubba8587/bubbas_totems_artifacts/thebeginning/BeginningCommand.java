// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import com.mojang.brigadier.context.CommandContext;
import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

/** Creative shortcuts for The Beginning: {@code beginning_gate} (this dimension's lit gate), {@code fill_plinths} and {@code finality}. */
public final class BeginningCommand {
	private BeginningCommand() {
	}

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
				Commands.literal(BubbasTotemsArtifacts.MOD_ID).requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.literal("beginning_gate").executes(BeginningCommand::gate))
						.then(Commands.literal("fill_plinths").executes(BeginningCommand::fillPlinths))
						.then(Commands.literal("finality").executes(BeginningCommand::finality))));
	}

	/** Builds this dimension's 14-rune gate 3 blocks in front of the player, carved and lit, facing them. */
	private static int gate(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		ServerLevel level = c.getSource().getLevel();
		if (BeginningTuning.isBeginning(level) || !BeginningPatterns.isLinkableDimension(level.dimension().identifier())) {
			c.getSource().sendFailure(Component.literal("Gates are built in the Overworld, the Nether or the End."));
			return 0;
		}
		Direction facing = player.getDirection();
		Direction.Axis axis = facing.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
		BlockPos center = player.blockPosition().relative(facing, 3);
		BlockPos origin = axis == Direction.Axis.X ? center.offset(-2, 0, 0) : center.offset(0, 0, -2);
		Direction face = facing.getOpposite();
		for (BlockPos fp : BeginningPatterns.allFramePositions(origin, axis)) {
			level.setBlock(fp, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
		}
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, axis)) {
			level.setBlock(ip, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		int[] pattern = BeginningPatterns.pattern(level.getServer().overworld().getSeed(), level.dimension().identifier());
		var frame = BeginningPatterns.framePositions(origin, axis);
		for (int i = 0; i < frame.size(); i++) {
			Runes.set(level, frame.get(i), face, pattern[i]);
			BeginningGates.onRuneCarved(level, player, frame.get(i), face);
		}
		boolean lit = level.getBlockState(BeginningPatterns.center(origin, axis)).is(ModBlocks.BEGINNING_PORTAL);
		c.getSource().sendSuccess(() -> Component.literal(lit ? "Built this dimension's Beginning Gate." : "Built the gate, but it didn't light (blocked?)."), true);
		return lit ? 1 : 0;
	}

	/** Sets every player-filled plinth's statue (all but the Heart Altar's Totem of the Beginning). */
	private static int fillPlinths(CommandContext<CommandSourceStack> c) {
		ServerLevel beginning = BeginningSanctuary.level(c.getSource().getServer());
		if (beginning == null) {
			c.getSource().sendFailure(Component.literal("The Beginning isn't loaded."));
			return 0;
		}
		int placed = fill(beginning);
		c.getSource().sendSuccess(() -> Component.literal("Set " + placed + " plinth statues."), true);
		return placed;
	}

	/** Links every dimension, fills the plinths and crowns the Heart Altar, so Finality happens as it does in play. */
	private static int finality(CommandContext<CommandSourceStack> c) {
		var server = c.getSource().getServer();
		ServerLevel beginning = BeginningSanctuary.level(server);
		if (beginning == null) {
			c.getSource().sendFailure(Component.literal("The Beginning isn't loaded."));
			return 0;
		}
		if (BeginningState.get(server).isFinalityUnlocked()) {
			c.getSource().sendFailure(Component.literal("This world has already reached Finality."));
			return 0;
		}
		for (var dim : java.util.List.of(BeginningTuning.OVERWORLD_ID, BeginningTuning.NETHER_ID, BeginningTuning.END_ID)) {
			BeginningSanctuary.onDimensionLinked(server, dim, BlockPos.ZERO, null, true);
		}
		fill(beginning);
		BlockPos altar = BeginningSanctuaryBuilder.HEART_ALTAR_STATUE;
		beginning.setBlock(altar, TotemStatueBlock.stateFor(TotemType.BEGINNING).setValue(TotemStatueBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
		BeginningSanctuary.onStatuePlaced(beginning, altar, TotemType.BEGINNING);
		boolean reached = BeginningState.get(server).isFinalityUnlocked();
		if (!reached) {
			c.getSource().sendFailure(Component.literal("Finality didn't trigger."));
			return 0;
		}
		c.getSource().sendSuccess(() -> Component.literal("Reached Finality."), true);
		return 1;
	}

	/** Places each empty player-filled plinth's statue; how many it set. */
	private static int fill(ServerLevel beginning) {
		BeginningSanctuary.ensureReady(beginning);
		int set = 0;
		for (BeginningSanctuaryBuilder.Plinth plinth : BeginningSanctuaryBuilder.PLINTHS) {
			if (plinth.type() == TotemType.SIFTING || beginning.getBlockState(plinth.statuePos()).is(ModBlocks.TOTEM_STATUE)) {
				continue;
			}
			beginning.setBlock(plinth.statuePos(), TotemStatueBlock.stateFor(plinth.type()).setValue(TotemStatueBlock.FACING, plinth.runeFace()),
					Block.UPDATE_ALL);
			BeginningSanctuary.onStatuePlaced(beginning, plinth.statuePos(), plinth.type());
			set++;
		}
		return set;
	}
}
