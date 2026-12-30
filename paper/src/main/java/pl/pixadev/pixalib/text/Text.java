package pl.pixadev.pixalib.text;

import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * MiniMessage templates with {name} variables, given as pairs: {@code Text.chat("Hi {player}", "player", name)}.
 */
public final class Text {

	private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
	private static final Pattern VARIABLE = Pattern.compile("\\{([^{}]+)}");

	private Text() {
	}

	/**
	 * Tags inside the values are shown as plain text. Do not use values written by players inside a tag, such as a click command. To insert a formatted value, put it in the template with {@link #replace} first.
	 */
	public static Component chat(String template, String... variables) {
		return parse(MINI_MESSAGE, template, variables);
	}

	/**
	 * Like {@link #chat}, for menu titles and items: understands Nexo tags when Nexo is enabled and is not italic by default.
	 */
	public static Component menu(String template, String... variables) {
		return parse(NexoTags.isAvailable() ? NexoTags.miniMessage() : MINI_MESSAGE, template, variables)
				.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
	}

	/**
	 * Replaces the variables and nothing else. Unknown ones stay as they are.
	 */
	public static String replace(String template, String... variables) {
		return replace(UnaryOperator.identity(), template, variables);
	}

	private static Component parse(MiniMessage miniMessage, String template, String... variables) {
		return miniMessage.deserialize(replace(Text::escape, template, variables));
	}

	// MiniMessage.escapeTags leaves backslashes alone, so a value ending with one would escape the next tag of the template
	private static String escape(String value) {
		return value.replace("\\", "\\\\").replace("<", "\\<");
	}

	private static String replace(UnaryOperator<String> valueMapper, String template, String... variables) {
		if (variables.length % 2 != 0)
			throw new IllegalArgumentException("Variables must be name and value pairs");

		final Map<String, String> values = new HashMap<>();

		for (int i = 0; i < variables.length; i += 2)
			values.put(variables[i], valueMapper.apply(variables[i + 1]));

		return VARIABLE.matcher(template).replaceAll(match ->
				Matcher.quoteReplacement(values.containsKey(match.group(1)) ? values.get(match.group(1)) : match.group()));
	}
}
