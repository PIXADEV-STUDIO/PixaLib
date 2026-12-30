package pl.pixadev.pixalib.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import pl.pixadev.pixalib.config.Messages;
import pl.pixadev.pixalib.debug.DebugLog;

/**
 * A command with subcommands, permissions, checked arguments and tab completion. Do not list it in plugin.yml.
 *
 * <pre>{@code
 * new CommandTree("shop", config.lines("Aliases"))
 * 		.on("", "shop.use", call -> openShop(call.player()))
 * 		.on("give", "shop.admin", call -> give(call.player("player"), call.integer("amount")), Argument.player("player"), Argument.integer("amount", 1, 64))
 * 		.register(this, () -> messages);
 * }</pre>
 */
public final class CommandTree {

	private final String name;
	private final List<String> aliases;
	private final List<Route> routes = new ArrayList<>();

	/**
	 * @param aliases other names of the command, can be empty
	 */
	public CommandTree(String name, Collection<String> aliases) {
		this.name = commandName(name);
		this.aliases = aliases.stream().map(CommandTree::commandName).toList();
	}

	/**
	 * Adds what the command does for one subcommand.
	 *
	 * @param path       subcommand such as "give" or "admin give", "" for the command without one
	 * @param permission who does not have it cannot use or see the subcommand
	 * @param handler    runs on the main thread after the permission and all arguments were checked
	 */
	public CommandTree on(String path, String permission, Consumer<CommandCall> handler, Argument... arguments) {
		if (permission.isBlank())
			throw new IllegalArgumentException("The permission of '" + path + "' must not be blank");

		return add(new Route(words(path), permission, handler, List.of(arguments)));
	}

	/**
	 * Like the other one, for a subcommand that everybody may use.
	 */
	public CommandTree on(String path, Consumer<CommandCall> handler, Argument... arguments) {
		return add(new Route(words(path), null, handler, List.of(arguments)));
	}

	/**
	 * Call once in {@code onEnable}, not on reload.
	 *
	 * @param messages the current texts, asked for every time. They need No-Permission, Players-Only, Usage, Unknown-Player, Wrong-Number and
	 *                 Unknown-Option in the section Command
	 */
	public void register(Plugin plugin, Supplier<Messages> messages) {
		if (routes.isEmpty())
			throw new IllegalStateException("/" + name + " does nothing, add something with on");

		CommandTexts.ALL.forEach(messages.get()::template);

		if (!Bukkit.getCommandMap().register(name, plugin.getName().toLowerCase(Locale.ROOT), new Registered(messages)))
			plugin.getLogger().warning("Another plugin already has /" + name + ", use /" + plugin.getName().toLowerCase(Locale.ROOT) + ":" + name);
	}

	private CommandTree add(Route route) {
		boolean optional = false;
		final Set<String> names = new HashSet<>();

		for (final Argument argument : route.arguments) {
			if (!names.add(argument.name()))
				throw new IllegalArgumentException("/" + route.usage(name) + " has two arguments named " + argument.name());

			if (optional && !argument.isOptional())
				throw new IllegalArgumentException("/" + route.usage(name) + " has a required argument after an optional one");

			if (argument.isRest() && argument != route.arguments.getLast())
				throw new IllegalArgumentException("/" + route.usage(name) + " has an argument after a text, which takes everything until the end");

			optional = argument.isOptional();
		}

		if (routes.stream().anyMatch(other -> other.path.equals(route.path)))
			throw new IllegalArgumentException("/" + name + " already has '" + String.join(" ", route.path) + "'");

		routes.add(route);

		return this;
	}

	private void run(CommandSender sender, String label, List<String> input, Messages messages) {
		// A subcommand the sender may not use counts as an ordinary word, it can be the value of an argument
		final Optional<Route> found = route(input, route -> route.isAllowed(sender));
		final List<String> values = found.isEmpty() ? input : input.subList(found.get().path.size(), input.size());

		if (found.isEmpty() || !found.get().accepts(values.size())) {
			final boolean forbidden = route(input, route -> true).filter(route -> !route.isAllowed(sender)).isPresent();

			if (forbidden || routes.stream().noneMatch(route -> route.isAllowed(sender))) {
				messages.send(sender, CommandTexts.NO_PERMISSION);
				return;
			}

			final List<String> path = found.isEmpty() ? List.of() : found.get().path;

			for (final Route route : routes)
				if (route.isAllowed(sender) && startsWith(route.path, path))
					messages.send(sender, CommandTexts.USAGE, "usage", "/" + route.usage(label));

			return;
		}

		DebugLog.log(DebugLog.COMMANDS, () -> sender.getName() + " used /" + label + " " + String.join(" ", input));

		try {
			found.get().handler.accept(new CommandCall(sender, found.get().parse(values)));
		} catch (final CommandFailure failure) {
			messages.send(sender, failure.key(), failure.variables());
		}
	}

	private List<String> complete(CommandSender sender, List<String> input) {
		final List<String> before = input.subList(0, input.size() - 1);
		final String typed = input.getLast().toLowerCase(Locale.ROOT);
		final Set<String> options = new HashSet<>();

		for (final Route route : routes)
			if (route.isAllowed(sender) && route.path.size() > before.size() && startsWith(route.path, before))
				options.add(route.path.get(before.size()));

		route(before, route -> route.isAllowed(sender)).flatMap(route -> route.argument(before.size() - route.path.size()))
				.ifPresent(argument -> options.addAll(argument.suggest(sender)));

		return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(typed)).sorted(String.CASE_INSENSITIVE_ORDER).toList();
	}

	private Optional<Route> route(List<String> input, Predicate<Route> condition) {
		return routes.stream().filter(condition).filter(route -> startsWith(input, route.path)).max(Comparator.comparingInt(route -> route.path.size()));
	}

	private static boolean startsWith(List<String> words, List<String> start) {
		if (words.size() < start.size())
			return false;

		for (int i = 0; i < start.size(); i++)
			if (!words.get(i).equalsIgnoreCase(start.get(i)))
				return false;

		return true;
	}

	private static List<String> words(String path) {
		return path.isBlank() ? List.of() : List.of(path.trim().toLowerCase(Locale.ROOT).split("\\s+"));
	}

	private static String commandName(String name) {
		if (!name.matches("[^\\s/:]+"))
			throw new IllegalArgumentException("'" + name + "' is not a command name, write it without / and spaces");

		return name.toLowerCase(Locale.ROOT);
	}

	private record Route(List<String> path, String permission, Consumer<CommandCall> handler, List<Argument> arguments) {

		private boolean isAllowed(CommandSender sender) {
			return permission == null || sender.hasPermission(permission);
		}

		private boolean accepts(int values) {
			final long required = arguments.stream().filter(argument -> !argument.isOptional()).count();
			final boolean endless = !arguments.isEmpty() && arguments.getLast().isRest();

			return values >= required && (endless || values <= arguments.size());
		}

		private Map<String, Object> parse(List<String> input) {
			final Map<String, Object> values = new HashMap<>();

			for (int i = 0; i < arguments.size() && i < input.size(); i++) {
				final Argument argument = arguments.get(i);
				values.put(argument.name(), argument.parse(argument.isRest() ? String.join(" ", input.subList(i, input.size())) : input.get(i)));
			}

			return values;
		}

		private Optional<Argument> argument(int index) {
			return index < arguments.size() ? Optional.of(arguments.get(index)) : Optional.empty();
		}

		private String usage(String label) {
			final StringBuilder usage = new StringBuilder(label);
			path.forEach(word -> usage.append(" ").append(word));
			arguments.forEach(argument -> usage.append(" ").append(argument.usage()));

			return usage.toString();
		}
	}

	private final class Registered extends Command {

		private final Supplier<Messages> messages;

		private Registered(Supplier<Messages> messages) {
			super(name, "", "/" + name, aliases);
			this.messages = messages;
		}

		@Override
		public boolean execute(CommandSender sender, String label, String[] args) {
			run(sender, label, Arrays.asList(args), messages.get());

			return true;
		}

		@Override
		public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
			return complete(sender, Arrays.asList(args));
		}

		// The server hides the command from players for whom this is false
		@Override
		public boolean testPermissionSilent(CommandSender sender) {
			return routes.stream().anyMatch(route -> route.isAllowed(sender));
		}
	}
}
