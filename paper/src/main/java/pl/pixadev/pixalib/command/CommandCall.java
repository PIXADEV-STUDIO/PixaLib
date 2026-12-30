package pl.pixadev.pixalib.command;

import java.util.Map;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * One use of a command: who sent it and the values of its arguments. Asking for an argument under a wrong name or as a wrong type throws.
 */
public final class CommandCall {

	private final CommandSender sender;
	private final Map<String, Object> values;

	CommandCall(CommandSender sender, Map<String, Object> values) {
		this.sender = sender;
		this.values = values;
	}

	public CommandSender sender() {
		return sender;
	}

	/**
	 * The sender as a player. For the console the command ends here with the text Command.Players-Only, so call it before you change anything.
	 */
	public Player player() {
		if (sender instanceof Player player)
			return player;

		throw new CommandFailure(CommandTexts.PLAYERS_ONLY);
	}

	/**
	 * @return whether an optional argument was given
	 */
	public boolean has(String argument) {
		return values.containsKey(argument);
	}

	public Player player(String argument) {
		return value(argument, Player.class);
	}

	/**
	 * @throws ArithmeticException when the limits of the argument allow numbers that do not fit, use {@link #longInteger} for those
	 */
	public int integer(String argument) {
		return Math.toIntExact(longInteger(argument));
	}

	public long longInteger(String argument) {
		return value(argument, Long.class);
	}

	public double decimal(String argument) {
		return value(argument, Double.class);
	}

	/**
	 * The value of a word, text or choice.
	 */
	public String text(String argument) {
		return value(argument, String.class);
	}

	private <T> T value(String argument, Class<T> type) {
		final Object value = values.get(argument);

		if (!type.isInstance(value))
			throw new IllegalArgumentException("Argument '" + argument + "' " + (value == null ? "was not given" : "is not a " + type.getSimpleName()));

		return type.cast(value);
	}
}
