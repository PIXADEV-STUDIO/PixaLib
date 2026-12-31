package pl.pixadev.pixalib.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

final class YamlNodeTest {

	@Test
	void errorsNameTheFileAndThePath() throws InvalidConfigurationException {
		final YamlConfiguration yaml = new YamlConfiguration();
		yaml.loadFromString("Menu:\n  Size: big\n  Title: \"\"\n  Slots: \"0-99\"\n  Lore: [1]\n");
		final YamlNode menu = YamlNode.of("config.yml", yaml).child("Menu");

		assertProblem("config.yml: Menu.Size must be a whole number", () -> menu.integer("Size"));
		assertProblem("config.yml: Menu.Title must not be blank", () -> menu.text("Title"));
		assertProblem("config.yml: Menu.Nope must be true or false", () -> menu.bool("Nope"));
		assertProblem("config.yml: Menu.Slots has slot 99 but the last slot of this menu is 26", () -> menu.slots("Slots", 27));
		assertProblem("config.yml: Menu.Lore contains '1' which is not a text in quotes", () -> menu.lines("Lore"));
	}

	@Test
	void decimalsAreOrdinaryNumbers() throws InvalidConfigurationException {
		final YamlConfiguration yaml = new YamlConfiguration();
		yaml.loadFromString("Price: 17.50\nLoss: -3\nNaN: .NaN\nMore: .inf\nLess: -.inf\n");
		final YamlNode config = YamlNode.of("config.yml", yaml);

		assertEquals(17.5, config.decimal("Price"));
		assertEquals(-3, config.decimal("Loss"));

		for (final String key : new String[] { "NaN", "More", "Less" })
			assertProblem("config.yml: " + key + " must be a number that is not NaN or infinite", () -> config.decimal(key));
	}

	private static void assertProblem(String message, Executable read) {
		assertEquals(message, assertThrows(IllegalStateException.class, read).getMessage());
	}
}
