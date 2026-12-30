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

	private static void assertProblem(String message, Executable read) {
		assertEquals(message, assertThrows(IllegalStateException.class, read).getMessage());
	}
}
