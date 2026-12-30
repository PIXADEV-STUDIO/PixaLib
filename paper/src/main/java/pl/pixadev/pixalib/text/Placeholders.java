package pl.pixadev.pixalib.text;

import java.util.Locale;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Placeholders of PlaceholderAPI, such as {@code %player_name%}. Everything here is safe to call when PlaceholderAPI is not installed. Add it to
 * softdepend in plugin.yml.
 */
public final class Placeholders {

	private static final Pattern IDENTIFIER = Pattern.compile("[a-z0-9-]+");
	private static final Pattern PLACEHOLDER = Pattern.compile("%[^%\\s_]+(?:_[^%]*)?%");
	private static final Pattern UPPER_CASE_CODE = Pattern.compile("§[A-FK-ORX]");

	// What a value may do to the text. Never click or hover, the value can be a name written by a player
	private static final Pattern OTHER_TAG = Pattern.compile("<(?!(?:/|!)?(?:" + String.join("|", NamedTextColor.NAMES.keys()) + "|grey|dark_grey|"
			+ String.join("|", TextDecoration.NAMES.keys()) + "|b|i|em|u|st|obf|reset|#[0-9a-f]{6}|(?:gradient|rainbow|color|colour|c)(?::[a-z0-9_#:.!-]*)?)>)",
			Pattern.CASE_INSENSITIVE);

	private Placeholders() {
	}

	public static boolean isAvailable() {
		return Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
	}

	/**
	 * Adds {@code %identifier_name%} for other plugins. Call once in {@code onEnable}, not on reload. Does nothing without PlaceholderAPI.
	 *
	 * @param identifier usually the plugin name in lower case, only a-z, 0-9 and -
	 * @param values     gets the player, who can be offline or null, and the name after the identifier. Returns null when there is no such placeholder.
	 *                   It can run on any thread and many times a second, so only read values that are already in memory
	 */
	public static void register(Plugin plugin, String identifier, BiFunction<@Nullable OfflinePlayer, String, @Nullable String> values) {
		if (!IDENTIFIER.matcher(identifier).matches())
			throw new IllegalArgumentException("'" + identifier + "' is not an identifier, use only a-z, 0-9 and -");

		if (isAvailable() && !new PlaceholderHook(plugin, identifier, values).register())
			plugin.getLogger().warning("PlaceholderAPI did not accept the placeholders %" + identifier + "_...%");
	}

	/**
	 * Fills placeholders in a MiniMessage template from a file, before {@link Text#chat} or {@link Text#menu}. Colors in the values work, as tags and as
	 * old codes, all other tags in them are shown as plain text. Unknown placeholders stay as they are.
	 *
	 * @param player null for placeholders that are not about a player
	 */
	public static String fill(@Nullable OfflinePlayer player, String template) {
		return replace(player, template, (value, start) -> Text.afterBackslash(template, start, onlyColors(value)));
	}

	/**
	 * The values as they are, for example to compare them. Do not use the result as a template.
	 *
	 * @param player null for placeholders that are not about a player
	 */
	public static String raw(@Nullable OfflinePlayer player, String text) {
		return replace(player, text, (value, start) -> value);
	}

	private static String replace(OfflinePlayer player, String text, BiFunction<String, Integer, String> valueMapper) {
		if (!isAvailable())
			return text;

		// One by one, because PlaceholderAPI also rewrites & codes in the text around them
		return PLACEHOLDER.matcher(text).replaceAll(match -> {
			final String value = PlaceholderHook.value(player, match.group());

			return Matcher.quoteReplacement(value.equals(match.group()) ? value : valueMapper.apply(value, match.start()));
		});
	}

	private static String onlyColors(String value) {
		final String escaped = OTHER_TAG.matcher(value.replace("\\", "\\\\")).replaceAll("\\\\<");
		final String codes = UPPER_CASE_CODE.matcher(escaped).replaceAll(match -> match.group().toLowerCase(Locale.ROOT));

		// MiniMessage throws when a § is left
		return Text.legacy(codes).replace("§", "");
	}
}
