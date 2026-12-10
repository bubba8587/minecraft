package io.github.bubba8587.shared.test;

import com.mojang.brigadier.context.ContextChain;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.execution.ExecutionContext;

/** Commands in game tests: parse and run as a source, with the command's result value. */
public final class TestCommands {
	private TestCommands() {
	}

	/** Parses only; throws when the command is unknown or not allowed for this source. */
	public static ContextChain<CommandSourceStack> parse(CommandSourceStack source, String command) throws CommandSyntaxException {
		return source.getServer().getCommands().parseBox().parse(command, ParseContext.of(source)).unpack();
	}

	/** Runs the command and returns its result value (0 on failure). */
	public static int run(CommandSourceStack source, String command) throws CommandSyntaxException {
		int[] result = {0};
		CommandSourceStack counted = source.withCallback((success, value) -> result[0] = success ? value : 0);
		ContextChain<CommandSourceStack> chain = parse(counted, command);
		Commands.executeCommandInContext(counted, ec -> ExecutionContext.queueInitialCommandExecution(ec, command, chain, counted, CommandResultCallback.EMPTY));
		return result[0];
	}
}
