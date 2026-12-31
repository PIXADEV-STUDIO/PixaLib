package pl.pixadev.pixalib.config;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.bukkit.plugin.Plugin;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import pl.pixadev.pixalib.text.Text;

/**
 * The texts of one language from {@code lang/<language>.yml}. Immutable, load it again to reload.
 *
 * <p>Texts are MiniMessage and may also use old color codes such as {@code &c}. A list becomes one text with several lines. When the file has a text
 * named Prefix, {prefix} works in all the others.
 */
public final class Messages {

	private static final Pattern LANGUAGE = Pattern.compile("[A-Za-z0-9_-]+");
	private static final String PREFIX = "Prefix";

	private final String file;
	private final Map<String, String> templates;

	private Messages(String file, Map<String, String> templates) {
		this.file = file;
		this.templates = Map.copyOf(templates);
	}

	/**
	 * Copies the file from the jar when it does not exist yet and adds texts that are new in this version of the plugin, like
	 * {@link YamlNode#loadUpdated}. Server owners may add languages of their own, texts they lack are added in the main language.
	 *
	 * @param language     file name without .yml, usually from the config
	 * @param mainLanguage the language in the jar that has every text, e.g. "en"
	 * @throws IllegalStateException when the language does not exist or one of the values is not a text
	 */
	public static Messages load(Plugin plugin, String language, String mainLanguage) {
		final String file = file(language);
		final String mainFile = file(mainLanguage);
		final boolean inJar = YamlFiles.isInJar(plugin, file);

		if (!new File(plugin.getDataFolder(), file).exists()) {
			if (!inJar)
				throw new IllegalStateException("There is no language '" + language + "'. Create " + file + " in the folder of the plugin or choose another one");

			plugin.saveResource(file, false);
		}

		YamlFiles.update(plugin, file, inJar && !file.equals(mainFile) ? List.of(file, mainFile) : List.of(mainFile), Set.of());

		final Map<String, String> templates = new HashMap<>();
		YamlNode.load(plugin, file).collectTexts("", templates);
		templates.replaceAll((key, template) -> Text.legacy(template));

		if (templates.containsKey(PREFIX)) {
			final String prefix = templates.get(PREFIX);
			templates.replaceAll((key, template) -> Text.replace(template, "prefix", prefix));
		}

		return new Messages(file, templates);
	}

	/**
	 * @param key       full path, e.g. "Shop.Bought"
	 * @param variables name and value pairs as in {@link Text#chat}
	 */
	public Component get(String key, String... variables) {
		return Text.chat(template(key), variables);
	}

	/**
	 * Sends nothing when the text is blank, so server owners can turn a message off with "".
	 */
	public void send(Audience target, String key, String... variables) {
		if (!template(key).isBlank())
			target.sendMessage(get(key, variables));
	}

	/**
	 * The MiniMessage text before its variables are replaced, for example for {@link Text#menu}.
	 */
	public String template(String key) {
		if (!templates.containsKey(key))
			throw new IllegalArgumentException(file + " has no text " + key);

		return templates.get(key);
	}

	private static String file(String language) {
		if (!LANGUAGE.matcher(language).matches())
			throw new IllegalStateException("'" + language + "' is not a language name such as en");

		return "lang/" + language + ".yml";
	}
}
