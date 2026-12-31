package pl.pixadev.pixalib.config;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import pl.pixadev.pixalib.menu.Slots;

/**
 * Strict reader of one yml section: every missing or wrong value throws with the file and the full path.
 */
public final class YamlNode {

	private final String file;
	private final String path;
	private final ConfigurationSection section;

	private YamlNode(String file, String path, ConfigurationSection section) {
		this.file = file;
		this.path = path;
		this.section = section;
	}

	/**
	 * Loads a file from the plugin folder, copying it from the jar when it does not exist yet. Existing files are never changed.
	 */
	public static YamlNode load(Plugin plugin, String fileName) {
		final File file = new File(plugin.getDataFolder(), fileName);

		if (!file.exists())
			plugin.saveResource(fileName, false);

		final YamlConfiguration yaml = new YamlConfiguration();

		try {
			yaml.load(file);
		} catch (final IOException | InvalidConfigurationException ex) {
			throw new IllegalStateException(fileName + " cannot be read: " + ex.getMessage(), ex);
		}

		return of(fileName, yaml);
	}

	/**
	 * Like {@link #load}, but first adds the options that are new in this version of the plugin, with their comments. What the server owner wrote is never
	 * changed or removed. The old file is copied to the backups folder and options that the plugin does not know are named in the log.
	 *
	 * @param ownerSections paths of sections where the owner adds and removes entries, e.g. "Shops". Nothing is added inside them, so deleted examples
	 *                      do not come back. A missing one is added empty
	 */
	public static YamlNode loadUpdated(Plugin plugin, String fileName, String... ownerSections) {
		if (new File(plugin.getDataFolder(), fileName).exists())
			YamlFiles.update(plugin, fileName, List.of(fileName), Set.of(ownerSections));

		return load(plugin, fileName);
	}

	/**
	 * @param file name shown in error messages
	 */
	public static YamlNode of(String file, ConfigurationSection section) {
		return new YamlNode(file, section.getCurrentPath(), section);
	}

	public boolean has(String key) {
		return section.contains(key);
	}

	public List<String> keys() {
		return List.copyOf(section.getKeys(false));
	}

	public YamlNode child(String key) {
		require(section.isConfigurationSection(key), key, "must be a section");

		return new YamlNode(file, pathOf(key), section.getConfigurationSection(key));
	}

	public String text(String key) {
		final String text = rawText(key);

		require(!text.isBlank(), key, "must not be blank");

		return text;
	}

	/**
	 * Like {@link #text} but may be blank.
	 */
	public String rawText(String key) {
		require(section.isString(key), key, "must be a text in quotes");

		return section.getString(key);
	}

	public boolean bool(String key) {
		require(section.isBoolean(key), key, "must be true or false");

		return section.getBoolean(key);
	}

	public int integer(String key) {
		require(section.isInt(key), key, "must be a whole number");

		return section.getInt(key);
	}

	public long longInteger(String key) {
		require(section.isInt(key) || section.isLong(key), key, "must be a whole number");

		return section.getLong(key);
	}

	public double decimal(String key) {
		require(section.get(key) instanceof Number, key, "must be a number");
		require(Double.isFinite(section.getDouble(key)), key, "must be a number that is not NaN or infinite");

		return section.getDouble(key);
	}

	/**
	 * A list of texts, for example a lore. Blank lines are allowed.
	 */
	public List<String> lines(String key) {
		require(section.isList(key), key, "must be a list of texts");

		final List<String> lines = new ArrayList<>();

		for (final Object entry : section.getList(key)) {
			require(entry instanceof String, key, "contains '" + entry + "' which is not a text in quotes");
			lines.add((String) entry);
		}

		return List.copyOf(lines);
	}

	/**
	 * Slots in the format of {@link Slots#parse}.
	 */
	public Set<Integer> slots(String key, int menuSize) {
		require(section.contains(key), key, "is missing");

		try {
			return Slots.parse(section.get(key), menuSize);
		} catch (final IllegalArgumentException ex) {
			throw invalid(key, ex.getMessage());
		}
	}

	/**
	 * The exception for a value your own code rejects, with the same format as the ones thrown here.
	 */
	public IllegalStateException invalid(String key, String problem) {
		return new IllegalStateException(file + ": " + pathOf(key) + " " + problem);
	}

	void collectTexts(String prefix, Map<String, String> texts) {
		for (final String key : keys())
			if (section.isConfigurationSection(key))
				child(key).collectTexts(prefix + key + ".", texts);
			else
				texts.put(prefix + key, section.isList(key) ? String.join("\n", lines(key)) : rawText(key));
	}

	private void require(boolean valid, String key, String problem) {
		if (!valid)
			throw invalid(key, problem);
	}

	private String pathOf(String key) {
		return path.isEmpty() ? key : path + "." + key;
	}
}
