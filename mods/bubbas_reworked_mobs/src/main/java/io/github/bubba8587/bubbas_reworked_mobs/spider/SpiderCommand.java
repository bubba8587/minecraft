// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;

/** {@code /bubbas_reworked_mobs spider nest|giant}: builds a nest in the room above, or a giant spider with its webs. */
public final class SpiderCommand {
	private SpiderCommand() {
	}

	public static LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("spider")
				.then(Commands.literal("nest").executes(SpiderCommand::nest))
				.then(Commands.literal("giant").executes(SpiderCommand::giant))
				.then(Commands.literal("lair").executes(c -> lair(c, LairPiece.Wood.JUNGLE))
						.then(Commands.literal("jungle").executes(c -> lair(c, LairPiece.Wood.JUNGLE)))
						.then(Commands.literal("spruce").executes(c -> lair(c, LairPiece.Wood.SPRUCE)))
						.then(Commands.literal("pine").executes(c -> lair(c, LairPiece.Wood.PINE))));
	}

	private static int nest(CommandContext<CommandSourceStack> c) {
		ServerLevel level = c.getSource().getLevel();
		BlockPos at = BlockPos.containing(c.getSource().getPosition());
		int drop = SpiderNestFeature.findCeiling(level, at.getX(), at.getZ(), at.getY() + 40, at.getY(), level.getRandom());
		if (drop == Integer.MIN_VALUE) {
			c.getSource().sendFailure(Component.literal("No ceiling with a tall enough room above " + at.toShortString() + "."));
			return 0;
		}
		c.getSource().sendSuccess(() -> Component.literal("Built a spider nest above " + at.toShortString() + " (drop " + drop + ")."), true);
		return 1;
	}

	private static int giant(CommandContext<CommandSourceStack> c) {
		ServerLevel level = c.getSource().getLevel();
		BlockPos at = BlockPos.containing(c.getSource().getPosition());
		GiantSpider giant = Spiders.GIANT_SPIDER.create(level, EntitySpawnReason.COMMAND);
		if (giant == null) {
			c.getSource().sendFailure(Component.literal("Couldn't make a giant spider."));
			return 0;
		}
		giant.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		giant.setPersistenceRequired();
		level.addFreshEntity(giant);
		int strands = 0;
		for (int i = 0; i < 4; i++) {
			strands += giant.spin(level);
		}
		int total = strands;
		c.getSource().sendSuccess(() -> Component.literal("Giant spider at " + at.toShortString() + ", " + total + " web strands spun."), true);
		return 1;
	}

	private static int lair(CommandContext<CommandSourceStack> c, LairPiece.Wood wood) {
		ServerLevel level = c.getSource().getLevel();
		BlockPos at = BlockPos.containing(c.getSource().getPosition());
		LairPiece piece = build(level, at, wood, level.getRandom().nextLong());
		c.getSource().sendSuccess(() -> Component.literal("Built a giant spider lair round " + piece.centre().toShortString() + "."), true);
		return 1;
	}

	/** Builds and registers a lair centred at {@code at}, its trees on the ground there (the command, tests). */
	public static LairPiece build(ServerLevel level, BlockPos at, LairPiece.Wood wood, long seed) {
		int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1;
		BlockPos centre = new BlockPos(at.getX(), y, at.getZ());
		java.util.function.IntBinaryOperator footing = (x, z) -> level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
		var trees = LairPiece.plan(seed, centre, footing);
		LairPiece piece = new LairPiece(seed, centre, wood, trees, LairPiece.extras(seed, centre, footing), (int) Math.floorMod(seed >>> 7, trees.size()));
		io.github.bubba8587.bubbas_reworked_mobs.worldgen.ClippedBuild.buildNow(level, piece, centre);
		SpiderLairs.register(level, piece);
		return piece;
	}
}
