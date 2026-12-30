package pl.pixadev.servertest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import pl.pixadev.pixalib.command.Argument;
import pl.pixadev.pixalib.command.CommandTree;
import pl.pixadev.pixalib.config.Messages;
import pl.pixadev.pixalib.database.MySqlLogin;
import pl.pixadev.pixalib.database.SqlDatabase;
import pl.pixadev.pixalib.menu.Confirmation;
import pl.pixadev.pixalib.menu.Icons;
import pl.pixadev.pixalib.menu.Menu;
import pl.pixadev.pixalib.menu.MenuListener;
import pl.pixadev.pixalib.menu.Pages;
import pl.pixadev.pixalib.text.Placeholders;
import pl.pixadev.pixalib.text.Text;

/**
 * Checks what needs a real server, writes the result to a file and stops the server. See run.sh.
 */
public final class ServerTest extends JavaPlugin {

	private static final String MYSQL_PORT = System.getenv("MYSQL_PORT");
	private static final int SECOND = 20;

	private final List<String> problems = new ArrayList<>();
	private int checks;

	@Override
	public void onEnable() {
		check("a menu without the listener throws", throwsIllegalState(() -> new Menu(1, Component.text("x")).open(new FakePlayer().player())), true);
		MenuListener.register(this, 0);

		runLater(SECOND, () -> {
			testExample();
			testCommands();
			testPlaceholders();
			testMenus();
			testConfirmations();
			testMySql();
		});
		runLater(8 * SECOND, this::finish);
	}

	private void testExample() {
		check("the example is enabled", Bukkit.getPluginManager().isPluginEnabled("ExampleShop"), true);
		check("the example asks for a player", run("exampleshop").contains("Only players can do this."), true);
		check("the example reloads", run("eshop reload").contains("Reloaded."), true);
		check("its placeholder needs a player", Placeholders.raw(null, "%exampleshop_total%"), "%exampleshop_total%");

		final List<String> report = new ArrayList<>();
		Bukkit.dispatchCommand(sender(report), "exampleshop debug");
		final FakePlayer buyer = new FakePlayer();
		Bukkit.getCommandMap().getCommand("exampleshop").execute(buyer.player(), "exampleshop", new String[0]);
		buyer.click(10, ClickType.LEFT);
		runLater(5, () -> {
			check("a click on an offer asks for confirmation", buyer.top().getItem(10).getType(), Material.LIME_DYE);
			buyer.close();
		});

		runLater(3 * SECOND, () -> check("the report shows SQLite: " + report, report.toString().contains("Database: SQLite, answers in"), true));
	}

	private void testCommands() {
		final Messages messages = Messages.load(this, "en", "en");

		new CommandTree("servertest", List.of("stest"))
				.on("add", "servertest.admin", call -> call.sender().sendMessage("sum " + (call.integer("a") + call.integer("b"))),
						Argument.integer("a", 0, 9), Argument.integer("b", 0, 9).optional())
				.on("pick", call -> call.sender().sendMessage(call.text("color")), Argument.choice("color", () -> List.of("Red", "Blue")))
				.register(this, () -> messages);

		check("arguments", run("stest add 2 3"), "[sum 5]");
		check("wrong number", run("servertest add 2 x"), "[x must be a number from 0 to 9.]");
		check("usage", run("servertest add"), "[/servertest add <a> [b]]");
		check("choice", run("servertest pick blue"), "[Blue]");
		check("suggestions", Bukkit.getCommandMap().tabComplete(Bukkit.getConsoleSender(), "servertest pick b"), List.of("Blue"));
	}

	private void testPlaceholders() {
		Placeholders.register(this, "servertest", (player, name) -> switch (name) {
			case "color" -> "§cRed &lbold";
			case "hostile" -> "<click:run_command:'/op me'>x</click>§";
			default -> null;
		});

		check("colors work", Text.chat(Placeholders.fill(null, "%servertest_color%")), Text.chat("<red>Red <bold>bold"));

		final Component hostile = Text.chat(Placeholders.fill(null, "\\%servertest_hostile%"));
		check("tags do not", isClickable(hostile), false);
		check("they are shown", plain(hostile), "\\<click:run_command:'/op me'>x</click>");
		check("the rest stays", Placeholders.fill(null, "&c50% off 100% %servertest_no% %nope%"), "&c50% off 100% %servertest_no% %nope%");
	}

	private void testMenus() {
		final FakePlayer viewer = new FakePlayer();
		final List<String> clicked = new ArrayList<>();
		final Menu menu = new Menu(2, Text.menu("<gold>Menu"));
		final ItemStack background = Icons.decorate(Icons.create(this, "gray_stained_glass_pane"), Component.empty(), List.of(), false);
		final Pages<String> pages = new Pages<>(menu, List.of(0, 1), background,
				(slot, name) -> menu.set(slot, Icons.decorate(new ItemStack(Material.DIAMOND_SWORD), Component.text(name), List.of(), true), event -> clicked.add(name)));

		pages.nextButton(8, page -> new ItemStack(Material.ARROW, page));
		pages.show(List.of("a", "b", "c"));
		menu.onBottomClick(event -> clicked.add("bottom " + event.getSlot()));
		menu.fillEmpty(background);
		menu.open(viewer.player());

		for (final ClickType type : ClickType.values())
			check("no item can be taken with " + type, viewer.click(5, type), false);

		check("nor put in by shift", viewer.click(18, ClickType.SHIFT_LEFT), false);
		check("nor by dragging", viewer.drag(5), false);

		viewer.click(1, ClickType.LEFT);
		viewer.click(8, ClickType.LEFT);
		viewer.click(0, ClickType.LEFT);
		check("handlers and pages", clicked, List.of("bottom 0", "b", "c"));
		check("last page", pages.page(), 2);
		check("a missing custom item is a barrier", Icons.create(this, "nexo:nope").getType(), Material.BARRIER);
		viewer.close();
	}

	private void testConfirmations() {
		final List<String> given = new ArrayList<>();
		final FakePlayer yes = confirm(given, "yes");
		final FakePlayer no = confirm(given, "no");
		final FakePlayer closed = confirm(given, "closed");

		yes.click(0, ClickType.LEFT);
		check("a click right after opening is ignored", yes.top() != null, true);

		// Longer than the ignored half a second, also when the server catches up on ticks
		runLater(3 * SECOND, () -> {
			yes.click(0, ClickType.LEFT);
			no.click(8, ClickType.LEFT);
			closed.close();
			check("the answer closes the menu", yes.top() == null && no.top() == null, true);

			runLater(5, () -> check("one answer each", given, List.of("yes: true", "no: false", "closed: false")));
		});
	}

	private FakePlayer confirm(List<String> given, String name) {
		final FakePlayer viewer = new FakePlayer();
		final ItemStack icon = new ItemStack(Material.STONE);

		new Confirmation(new Menu(1, Component.text("Sure?")))
				.yes(List.of(0), icon, player -> given.add(name + ": true"))
				.no(List.of(8), icon, player -> given.add(name + ": false"))
				.open(viewer.player());

		return viewer;
	}

	private void testMySql() {
		if (MYSQL_PORT == null) {
			getLogger().warning("MySQL is not tested, MYSQL_PORT is not set");
			return;
		}

		try (SqlDatabase database = SqlDatabase.mysql("ServerTest", new MySqlLogin("127.0.0.1", Integer.parseInt(MYSQL_PORT), "test", "root", "test", false, 2))) {
			try (Connection connection = database.connection(); Statement statement = connection.createStatement()) {
				statement.executeUpdate("DROP TABLE IF EXISTS players");
				statement.executeUpdate("CREATE TABLE players (id " + database.autoIncrementKey() + ", name VARCHAR(16))");
				statement.executeUpdate("INSERT INTO players (name) VALUES ('zażółć')");
			}

			database.addColumnIfMissing("players", "coins", "BIGINT NOT NULL DEFAULT 7");
			database.addColumnIfMissing("players", "coins", "BIGINT NOT NULL DEFAULT 7");

			try (Connection connection = database.connection(); Statement statement = connection.createStatement();
					ResultSet rows = statement.executeQuery("SELECT * FROM players")) {
				rows.next();
				check("MySQL", rows.getInt("id") + rows.getString("name") + rows.getLong("coins"), "1zażółć7");
			}
		} catch (final SQLException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private void finish() {
		final String result = problems.isEmpty() ? "passed " + checks : "failed\n" + String.join("\n", problems);

		try {
			Files.createDirectories(getDataFolder().toPath());
			Files.writeString(getDataFolder().toPath().resolve("result.txt"), result);
		} catch (final IOException ex) {
			throw new UncheckedIOException(ex);
		}

		Bukkit.shutdown();
	}

	private void check(String name, Object actual, Object expected) {
		checks++;

		if (!Objects.equals(actual, expected))
			problems.add(name + ": expected " + expected + " but was " + actual);
	}

	private void runLater(int ticks, Runnable test) {
		Bukkit.getScheduler().runTaskLater(this, () -> {
			try {
				test.run();
			} catch (final RuntimeException | LinkageError ex) {
				problems.add(ex.toString());
				getLogger().log(Level.SEVERE, "A test failed", ex);
			}
		}, ticks);
	}

	private String run(String command) {
		final List<String> answers = new ArrayList<>();
		Bukkit.dispatchCommand(sender(answers), command);

		return answers.toString();
	}

	private static CommandSender sender(List<String> answers) {
		final Consumer<Component> receiver = message -> answers.add(plain(message));

		return Bukkit.createCommandSender(receiver);
	}

	private static String plain(Component text) {
		return PlainTextComponentSerializer.plainText().serialize(text);
	}

	private static boolean isClickable(Component text) {
		return text.clickEvent() != null || text.children().stream().anyMatch(ServerTest::isClickable);
	}

	private static boolean throwsIllegalState(Runnable code) {
		try {
			code.run();
			return false;
		} catch (final IllegalStateException ex) {
			return true;
		}
	}
}
