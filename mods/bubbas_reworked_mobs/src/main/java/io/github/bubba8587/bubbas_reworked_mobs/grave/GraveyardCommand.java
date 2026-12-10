// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.grave;

import io.github.bubba8587.bubbas_reworked_mobs.worldgen.ClippedBuild;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** {@code /bubbas_reworked_mobs graveyard place} (ops; specs/graveyards.md "Commands"). */
public final class GraveyardCommand {
	private GraveyardCommand() {
	}

	public static LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("graveyard")
				.then(Commands.literal("place")
						.executes(c -> place(c, true, c.getSource().getLevel().getRandom().nextLong()))
						.then(Commands.literal("crypt").executes(c -> place(c, true, c.getSource().getLevel().getRandom().nextLong()))
								.then(Commands.argument("seed", net.minecraft.commands.arguments.LongArgument.longArg()).executes(c -> place(c, true, LongArgumentType.getLong(c, "seed")))))
						.then(Commands.literal("nocrypt").executes(c -> place(c, false, c.getSource().getLevel().getRandom().nextLong()))
								.then(Commands.argument("seed", net.minecraft.commands.arguments.LongArgument.longArg()).executes(c -> place(c, false, LongArgumentType.getLong(c, "seed"))))))
				.then(Commands.literal("build").then(kinds()));
	}

	/** {@code build <lone|small|medium|large> <kept|overgrown|sunken|collapsed|nearly_gone> <none|pauper|family|noble>}. */
	private static com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> kinds() {
		var sizeArg = Commands.argument("size", net.minecraft.commands.arguments.StringArgument.word());
		var stateArg = Commands.argument("state", net.minecraft.commands.arguments.StringArgument.word());
		var cryptArg = Commands.argument("crypt", net.minecraft.commands.arguments.StringArgument.word()).executes(GraveyardCommand::buildKinds);
		return sizeArg.then(stateArg.then(cryptArg));
	}

	private static int buildKinds(CommandContext<CommandSourceStack> c) {
		try {
			YardKinds.Size size = YardKinds.Size.valueOf(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "size").toUpperCase(java.util.Locale.ROOT));
			YardKinds.State state = YardKinds.State.valueOf(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "state").toUpperCase(java.util.Locale.ROOT));
			String cryptName = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "crypt").toUpperCase(java.util.Locale.ROOT);
			boolean crypt = !cryptName.equals("NONE");
			YardKinds.Wealth wealth = crypt ? YardKinds.Wealth.valueOf(cryptName) : YardKinds.Wealth.FAMILY;
			ServerLevel level = c.getSource().getLevel();
			long seed = level.getRandom().nextLong();
			CryptYardPiece piece = build(level, BlockPos.containing(c.getSource().getPosition()), seed, size.maxSize(), size.maxSize(), crypt, state, wealth);
			recordYard(level, piece);
			BoundingBox box = piece.getBoundingBox();
			c.getSource().sendSuccess(() -> Component.literal("Built a %s %s yard%s (seed %d), %d %d %d to %d %d %d.".formatted(size.name().toLowerCase(java.util.Locale.ROOT),
					state.name().toLowerCase(java.util.Locale.ROOT), crypt ? " with a " + wealth.name().toLowerCase(java.util.Locale.ROOT) + " crypt" : "", seed,
					box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())), true);
			return 1;
		} catch (IllegalArgumentException e) {
			c.getSource().sendFailure(Component.literal("Sizes: lone, small, medium, large. States: kept, overgrown, sunken, collapsed, nearly_gone. Crypts: none, pauper, family, noble."));
			return 0;
		}
	}

	private static int place(CommandContext<CommandSourceStack> c, boolean crypt, long seed) {
		ServerLevel level = c.getSource().getLevel();
		BlockPos at = BlockPos.containing(c.getSource().getPosition());
		CryptYardPiece built = build(level, at, crypt, seed);
		recordYard(level, built);
		BoundingBox box = built.getBoundingBox();
		c.getSource().sendSuccess(() -> Component.literal("Built a crypt yard%s from %d %d %d to %d %d %d (seed %d).".formatted(
				crypt ? " with a crypt" : "", box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ(), seed)), true);
		return 1;
	}

	/** A command-built yard (and its crypt's attachments) recorded as a crypt_yard structure, as worldgen records one. */
	private static void recordYard(ServerLevel level, CryptYardPiece piece) {
		java.util.List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces = new java.util.ArrayList<>();
		pieces.add(piece);
		pieces.addAll(io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.attachments(piece));
		io.github.bubba8587.bubbas_reworked_mobs.shared.world.BuiltStructures.record(level, Graveyards.CRYPT_YARD_KEY, net.minecraft.world.level.ChunkPos.containing(piece.gate()), pieces);
	}

	/** As {@link #build}, returning the box. */
	public static BoundingBox placeAt(ServerLevel level, BlockPos gate, boolean crypt, long seed) {
		return build(level, gate, crypt, seed).getBoundingBox();
	}

	/** Builds a yard whose gate is at {@code gate} (its ground there), size from the seed; returns its piece. */
	public static CryptYardPiece build(ServerLevel level, BlockPos gate, boolean crypt, long seed) {
		net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(seed);
		return build(level, gate, crypt, seed, 15 + 2 * random.nextInt(3), 15 + 2 * random.nextInt(3));
	}

	/** As above with a given size (tests fit a yard into their field). */
	public static CryptYardPiece build(ServerLevel level, BlockPos gate, boolean crypt, long seed, int width, int depth) {
		return build(level, gate, seed, width, depth, crypt, YardKinds.State.OVERGROWN, YardKinds.Wealth.FAMILY);
	}

	/** Builds a yard of the given size, state and crypt with its gate at {@code gate}. */
	public static CryptYardPiece build(ServerLevel level, BlockPos gate, long seed, int width, int depth, boolean crypt, YardKinds.State state,
			YardKinds.Wealth wealth) {
		int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gate.getX(), gate.getZ()) - 1;
		BlockPos origin = new BlockPos(gate.getX() - width / 2, ground, gate.getZ());
		CryptYardPiece piece = new CryptYardPiece(seed, origin, width, depth, crypt, YardTrees.forBiome(level.getBiome(origin)), state, wealth,
				YardKinds.Climate.of(level.getBiome(origin)));
		ClippedBuild.buildNow(level, piece, gate);
		for (var extra : io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.attachments(piece)) {
			ClippedBuild.buildNow(level, extra, gate);
		}
		Wisps.register(level, piece);
		return piece;
	}
}
