package pl.pixadev.pixalib.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.bukkit.plugin.Plugin;

final class YamlFiles {

	private static final DateTimeFormatter BACKUP_NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

	private YamlFiles() {
	}

	/**
	 * @param resources files in the jar to take missing options from, the last one has to contain every option
	 */
	static void update(Plugin plugin, String fileName, List<String> resources, Set<String> ownerSections) {
		final Path file = plugin.getDataFolder().toPath().resolve(fileName);

		try {
			final String current = Files.readString(file);
			final List<String> added = new ArrayList<>();
			List<String> unknown = List.of();
			String updated = current;

			for (final String resource : resources) {
				final YamlUpdate update = YamlUpdate.of(fileName, updated, resource(plugin, resource), ownerSections);
				updated = update.apply();
				added.addAll(update.added());
				unknown = update.unknown();
			}

			if (!unknown.isEmpty())
				plugin.getLogger().warning(fileName + " has options that do nothing: " + String.join(", ", unknown));

			if (added.isEmpty())
				return;

			final Path backup = backup(plugin, fileName);
			Files.createDirectories(backup.getParent());
			Files.copy(file, backup);
			Files.writeString(file, updated);

			plugin.getLogger().info("Added new options to " + fileName + ": " + String.join(", ", added) + ". The old file is in "
					+ plugin.getDataFolder().toPath().relativize(backup).toString().replace(File.separatorChar, '/'));
		} catch (final IOException ex) {
			throw new UncheckedIOException(fileName + " cannot be updated: " + ex, ex);
		}
	}

	static boolean isInJar(Plugin plugin, String name) {
		try (InputStream in = plugin.getResource(name)) {
			return in != null;
		} catch (final IOException ex) {
			throw new UncheckedIOException(name + " in the jar cannot be closed: " + ex, ex);
		}
	}

	private static Path backup(Plugin plugin, String fileName) {
		final Path backups = plugin.getDataFolder().toPath().resolve("backups");
		final String time = LocalDateTime.now().format(BACKUP_NAME);
		Path backup = backups.resolve(time).resolve(fileName);

		for (int number = 2; Files.exists(backup); number++)
			backup = backups.resolve(time + "_" + number).resolve(fileName);

		return backup;
	}

	private static String resource(Plugin plugin, String name) throws IOException {
		try (InputStream in = plugin.getResource(name)) {
			if (in == null)
				throw new IllegalArgumentException("The jar of " + plugin.getName() + " has no " + name);

			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
