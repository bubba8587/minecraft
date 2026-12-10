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

	/** A command's result value and everything it said back (successes and failures), for a test's failure message. */
	public record Said(int value, java.util.List<String> lines) {
		@Override
		public String toString() {
			return "result " + value + (lines.isEmpty() ? ", said nothing" : ", said: " + String.join(" / ", lines));
		}
	}

	/** Runs the command, keeping what it says (unlike a suppressed source), so a failing test can say why. */
	public static Said runSaying(CommandSourceStack source, String command) {
		java.util.List<String> lines = new java.util.ArrayList<>();
		CommandSourceStack listening = source.withSource(new net.minecraft.commands.CommandSource() {
			@Override
			public void sendSystemMessage(net.minecraft.network.chat.Component message) {
				lines.add(message.getString());
			}

			@Override
			public boolean acceptsSuccess() {
				return true;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		});
		try {
			return new Said(run(listening, command), lines);
		} catch (CommandSyntaxException e) {
			lines.add(e.getMessage());
			return new Said(0, lines);
		}
	}
}
