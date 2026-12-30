package pl.pixadev.pixalib.command;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * One value a command takes. Read it in the handler by its name, see {@link CommandCall}.
 */
public final class Argument {

	private final String name;
	private final Parser parser;
	private final Function<CommandSender, Collection<String>> suggestions;
	private final boolean optional;
	private final boolean rest;

	private Argument(String name, Parser parser, Function<CommandSender, Collection<String>> suggestions, boolean optional, boolean rest) {
		if (name.isBlank())
			throw new IllegalArgumentException("An argument needs a name");

		this.name = name;
		this.parser = parser;
		this.suggestions = suggestions;
		this.optional = optional;
		this.rest = rest;
	}

	/**
	 * A player on this server, by the exact name.
	 */
	public static Argument player(String name) {
		return new Argument(name, Argument::parsePlayer, Argument::visiblePlayers, false, false);
	}

	public static Argument integer(String name, long min, long max) {
		return number(name, BigDecimal.valueOf(min), BigDecimal.valueOf(max), true, BigDecimal::longValueExact);
	}

	public static Argument decimal(String name, double min, double max) {
		return number(name, BigDecimal.valueOf(min), BigDecimal.valueOf(max), false, BigDecimal::doubleValue);
	}

	/**
	 * One of the options, upper and lower case do not matter. The options are read every time, so they may change on reload.
	 */
	public static Argument choice(String name, Supplier<Collection<String>> options) {
		return new Argument(name, input -> parseChoice(input, options.get()), sender -> options.get(), false, false);
	}

	/**
	 * Any text without spaces.
	 */
	public static Argument word(String name) {
		return new Argument(name, input -> input, sender -> List.of(), false, false);
	}

	/**
	 * Everything until the end of the command. Has to be the last argument.
	 */
	public static Argument text(String name) {
		return new Argument(name, input -> input, sender -> List.of(), false, true);
	}

	/**
	 * Only optional arguments may follow an optional one.
	 */
	public Argument optional() {
		return new Argument(name, parser, suggestions, true, rest);
	}

	String name() {
		return name;
	}

	boolean isOptional() {
		return optional;
	}

	boolean isRest() {
		return rest;
	}

	String usage() {
		return optional ? "[" + name + "]" : "<" + name + ">";
	}

	Object parse(String input) {
		return parser.parse(input);
	}

	Collection<String> suggest(CommandSender sender) {
		return suggestions.apply(sender);
	}

	private static Argument number(String name, BigDecimal min, BigDecimal max, boolean whole, Function<BigDecimal, Object> converter) {
		if (min.compareTo(max) > 0)
			throw new IllegalArgumentException("Argument " + name + " goes from " + min + " to " + max + ", the lower limit must come first");

		return new Argument(name, input -> converter.apply(parseNumber(input, min, max, whole)), sender -> List.of(), false, false);
	}

	private static Player parsePlayer(String input) {
		final Player player = Bukkit.getPlayerExact(input);

		if (player == null)
			throw new CommandFailure(CommandTexts.UNKNOWN_PLAYER, "value", input);

		return player;
	}

	// BigDecimal, because Double.parseDouble also takes NaN and Infinity
	private static BigDecimal parseNumber(String input, BigDecimal min, BigDecimal max, boolean whole) {
		try {
			final BigDecimal number = new BigDecimal(input);

			if (number.compareTo(min) >= 0 && number.compareTo(max) <= 0 && (!whole || number.scale() == 0))
				return number;
		} catch (final NumberFormatException ex) {
			// Reported below together with numbers out of range
		}

		throw new CommandFailure(CommandTexts.WRONG_NUMBER, "value", input, "min", min.toPlainString(), "max", max.toPlainString());
	}

	private static String parseChoice(String input, Collection<String> options) {
		for (final String option : options)
			if (option.equalsIgnoreCase(input))
				return option;

		throw new CommandFailure(CommandTexts.UNKNOWN_OPTION, "value", input, "options", String.join(", ", options));
	}

	private static Collection<String> visiblePlayers(CommandSender sender) {
		return Bukkit.getOnlinePlayers().stream()
				.filter(player -> !(sender instanceof Player viewer) || viewer.canSee(player))
				.map(player -> player.getName())
				.toList();
	}

	@FunctionalInterface
	private interface Parser {

		Object parse(String input);
	}
}
