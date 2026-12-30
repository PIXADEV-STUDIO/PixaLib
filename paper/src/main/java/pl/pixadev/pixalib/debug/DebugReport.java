package pl.pixadev.pixalib.debug;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import pl.pixadev.pixalib.PixaLib;
import pl.pixadev.pixalib.command.Argument;
import pl.pixadev.pixalib.command.CommandCall;
import pl.pixadev.pixalib.command.CommandTree;
import pl.pixadev.pixalib.database.SqlDatabase;
import pl.pixadev.pixalib.item.CustomItems;
import pl.pixadev.pixalib.menu.Icons;
import pl.pixadev.pixalib.sync.PlayerSync;

/**
 * What a plugin author needs to know about a server when something does not work, in one command. It never contains the address or the password of the
 * database.
 */
public final class DebugReport {

	private final Plugin plugin;
	private final List<String> topics = new ArrayList<>(List.of(DebugLog.MENUS, DebugLog.DATABASE, DebugLog.SYNC, DebugLog.COMMANDS));
	private final Map<String, Supplier<String>> lines = new LinkedHashMap<>();
	private Supplier<SqlDatabase> database;

	public DebugReport(Plugin plugin) {
		this.plugin = plugin;
	}

	/**
	 * Adds the kind of the database and how fast it answers.
	 *
	 * @param database the current one, asked for on the main thread every time. Null means that it is not connected
	 */
	public DebugReport database(Supplier<SqlDatabase> database) {
		this.database = database;

		return this;
	}

	/**
	 * Adds a line of your own.
	 *
	 * @param value read on the main thread every time. Never return passwords
	 */
	public DebugReport line(String name, Supplier<String> value) {
		lines.put(name, value);

		return this;
	}

	/**
	 * Adds a topic of your own that you use with {@link DebugLog#log}.
	 */
	public DebugReport topic(String topic) {
		topics.add(topic);

		return this;
	}

	/**
	 * Adds the subcommands {@code debug}, which shows the report, and {@code debug log <topic>}, which turns detailed logs on and off.
	 */
	public void addTo(CommandTree command, String permission) {
		command.on("debug", permission, call -> send(call.sender()));
		command.on("debug log", permission, this::toggle, Argument.choice("topic", () -> topics));
	}

	private void toggle(CommandCall call) {
		final String topic = call.text("topic");
		final boolean enabled = DebugLog.toggle(plugin, topic);

		call.sender().sendMessage(Component.text("Detailed logs of " + topic + " are " + (enabled ? "on, see the console" : "off")));
	}

	private void send(CommandSender sender) {
		final List<String> report = collect();

		if (database == null) {
			show(sender, report);
			return;
		}

		final SqlDatabase current = database.get();

		if (current == null) {
			report.add("Database: not connected");
			show(sender, report);
			return;
		}

		Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
			report.add("Database: " + describe(current));

			if (plugin.isEnabled())
				Bukkit.getScheduler().runTask(plugin, () -> show(sender, report));
		});
	}

	private static void show(CommandSender sender, List<String> report) {
		final String text = String.join("\n", report);

		sender.sendMessage(Component.text(text).clickEvent(ClickEvent.copyToClipboard(text)).hoverEvent(Component.text("Click to copy")));
	}

	private List<String> collect() {
		final List<String> report = new ArrayList<>();

		report.add(plugin.getName() + " " + plugin.getPluginMeta().getVersion() + ", PixaLib " + PixaLib.version());
		report.add("Server: " + Bukkit.getName() + " " + Bukkit.getVersion());
		report.add("Java: " + System.getProperty("java.version") + ", " + System.getProperty("os.name"));
		report.add("Players: " + Bukkit.getOnlinePlayers().size());
		report.add("Item plugins: " + listed(CustomItems.plugins().stream().map(source -> source.getName() + " " + source.getPluginMeta().getVersion()).toList()));
		report.add("Missing icons: " + listed(Icons.missing()));

		if (Bukkit.getMessenger().getIncomingChannels(plugin).contains(PlayerSync.CHANNEL))
			report.add("Sync: " + PlayerSync.describe());

		lines.forEach((name, value) -> report.add(name + ": " + value.get()));

		return report;
	}

	private static String describe(SqlDatabase database) {
		final String kind = database.isSqlite() ? "SQLite" : "MySQL";

		try {
			return kind + ", answers in " + database.pingMillis() + " ms";
		} catch (final SQLException ex) {
			// Not the message, it can contain the address
			return kind + ", does not answer (" + ex.getClass().getSimpleName() + ", SQL state " + ex.getSQLState() + ")";
		}
	}

	private static String listed(List<String> values) {
		return values.isEmpty() ? "none" : String.join(", ", values);
	}
}
