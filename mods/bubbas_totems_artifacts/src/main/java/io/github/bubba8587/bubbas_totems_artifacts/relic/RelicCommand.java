// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.relic;

import net.minecraft.commands.suggestions.SuggestionContext;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

/** {@code relic_map}, {@code relic_shred} and {@code relic_vault} commands (specs/totems-artifacts/relics.md). */
public final class RelicCommand {
	private RelicCommand() {
	}

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
				Commands.literal(BubbasTotemsArtifacts.MOD_ID).requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.literal("relic_map").then(name().then(Commands.argument("size", net.minecraft.commands.arguments.IntegerArgument.integer(4, 9))
								.executes(c -> give(c, IntegerArgumentType.getInteger(c, "size"))))))
						.then(Commands.literal("relic_shred").then(name().then(Commands.argument("size", net.minecraft.commands.arguments.IntegerArgument.integer(4, 9))
								.then(Commands.argument("count", net.minecraft.commands.arguments.IntegerArgument.integer(1, 9)).executes(c -> giveShred(c))))))
						.then(Commands.literal("relic_vault").then(Commands.argument("kind", net.minecraft.commands.arguments.StringArgument.word())
								.suggests(net.minecraft.commands.suggestions.SuggestLiteralString.suggestLiteral("small", "grand", "crypt"))
								.executes(RelicCommand::vault)))));
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> name() {
		return Commands.argument("name", net.minecraft.commands.arguments.StringArgument.word()).suggests(((net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion) (server, c, b) -> SuggestionContext.suggest(RelicNames.ALL, b)).toBrigadier());
	}

	private static int give(CommandContext<CommandSourceStack> c, int size) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		ItemStack map = RelicMaps.map(c.getSource().getLevel(), new RelicShred(StringArgumentType.getString(c, "name"), size, size));
		if (map.isEmpty()) {
			c.getSource().sendFailure(Component.literal("No such relic (names: adjective_noun, sizes 4 or 9)."));
			return 0;
		}
		player.getInventory().add(map);
		return 1;
	}

	private static int giveShred(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		player.getInventory().add(RelicMaps.shred(StringArgumentType.getString(c, "name"), IntegerArgumentType.getInteger(c, "size"),
				IntegerArgumentType.getInteger(c, "count")));
		return 1;
	}

	private static int vault(CommandContext<CommandSourceStack> c) {
		String kind = StringArgumentType.getString(c, "kind");
		RelicVaultPiece.Kind k = switch (kind) {
			case "grand" -> RelicVaultPiece.Kind.GRAND;
			case "crypt" -> RelicVaultPiece.Kind.CRYPT;
			default -> RelicVaultPiece.Kind.SMALL;
		};
		BlockPos door = BlockPos.containing(c.getSource().getPosition());
		RelicVaultPiece piece = new RelicVaultPiece(k, k == RelicVaultPiece.Kind.CRYPT ? "" : RelicNames.ALL.get(0), door, c.getSource().getLevel().getRandom().nextLong());
		piece.buildNow(c.getSource().getLevel());
		io.github.bubba8587.bubbas_totems_artifacts.shared.world.BuiltStructures.record(c.getSource().getLevel(), Relics.VAULT_STRUCTURE,
				net.minecraft.world.level.ChunkPos.containing(door), java.util.List.of(piece));
		c.getSource().sendSuccess(() -> Component.literal("Built a " + kind + " relic vault, door at " + door.toShortString() + "."), true);
		return 1;
	}
}
