package pl.pixadev.pixalib.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pl.pixadev.pixalib.FakePlugin;

final class MessagesTest {

	@TempDir
	private Path folder;
	private Plugin plugin;

	@BeforeEach
	void createPlugin() {
		plugin = FakePlugin.create(folder, Map.of(
				"lang/en.yml", "Prefix: \"&6Shop \"\nBought: \"{prefix}Bought\"\nLines: [\"a\", \"b\"]\n",
				"lang/pl.yml", "Prefix: \"Sklep \"\nBought: \"{prefix}Kupiono\"\n"));
	}

	@Test
	void missingTextsComeFromTheMainLanguage() {
		final Messages messages = Messages.load(plugin, "pl", "en");

		assertEquals("Sklep Kupiono", messages.template("Bought"));
		assertEquals("a\nb", messages.template("Lines"));
	}

	@Test
	void ownersCanAddLanguages() throws IOException {
		FakePlugin.write(folder.resolve("lang/de.yml"), "Bought: \"Gekauft\" # mine\n");

		assertEquals("Gekauft", Messages.load(plugin, "de", "en").template("Bought"));
		assertTrue(Files.readString(folder.resolve("lang/de.yml")).contains("Bought: \"Gekauft\" # mine\n"));
		assertTrue(Files.isDirectory(folder.resolve("backups")));
	}

	@Test
	void wrongNamesThrow() {
		assertThrows(IllegalStateException.class, () -> Messages.load(plugin, "xx", "en"));
		assertThrows(IllegalStateException.class, () -> Messages.load(plugin, "../en", "en"));
		assertThrows(IllegalArgumentException.class, () -> Messages.load(plugin, "en", "en").get("Nope"));
	}
}
