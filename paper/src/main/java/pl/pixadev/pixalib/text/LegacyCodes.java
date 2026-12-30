package pl.pixadev.pixalib.text;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class LegacyCodes {

	// Tags come first, so an address such as ?a=1&b=2 inside <click:...> is not a color
	private static final Pattern TAG_OR_CODE = Pattern.compile(
			"<[a-zA-Z/!?#](?:'[^']*'|\"[^\"]*\"|[^<>'\"])*>|[&§]x(?<spread>(?:[&§][0-9a-fA-F]){6})|[&§]#(?<hex>[0-9a-fA-F]{6})|[&§](?<code>[0-9a-fk-or])");

	private static final Map<Character, String> COLORS = Map.ofEntries(
			Map.entry('0', "black"), Map.entry('1', "dark_blue"), Map.entry('2', "dark_green"), Map.entry('3', "dark_aqua"),
			Map.entry('4', "dark_red"), Map.entry('5', "dark_purple"), Map.entry('6', "gold"), Map.entry('7', "gray"),
			Map.entry('8', "dark_gray"), Map.entry('9', "blue"), Map.entry('a', "green"), Map.entry('b', "aqua"),
			Map.entry('c', "red"), Map.entry('d', "light_purple"), Map.entry('e', "yellow"), Map.entry('f', "white"));

	private static final Map<Character, String> DECORATIONS = Map.of(
			'k', "obfuscated", 'l', "bold", 'm', "strikethrough", 'n', "underlined", 'o', "italic");

	private LegacyCodes() {
	}

	static String toMiniMessage(String template) {
		final Set<String> decorations = new LinkedHashSet<>();

		return TAG_OR_CODE.matcher(template).replaceAll(match -> Matcher.quoteReplacement(tag(match, decorations)));
	}

	private static String tag(MatchResult match, Set<String> decorations) {
		if (match.group("spread") != null)
			return color("#" + match.group("spread").replaceAll("[&§]", ""), decorations);

		if (match.group("hex") != null)
			return color("#" + match.group("hex"), decorations);

		if (match.group("code") == null)
			return match.group();

		final char code = match.group("code").charAt(0);

		if (DECORATIONS.containsKey(code)) {
			decorations.add(DECORATIONS.get(code));
			return "<" + DECORATIONS.get(code) + ">";
		}

		if (code == 'r') {
			decorations.clear();
			return "<reset>";
		}

		return color(COLORS.get(code), decorations);
	}

	// An old color code also ends bold and the rest. Not <reset>, that would end <click> and <hover> too
	private static String color(String color, Set<String> decorations) {
		final StringBuilder tags = new StringBuilder("<" + color + ">");

		for (final String decoration : decorations)
			tags.append("<!").append(decoration).append(">");

		decorations.clear();

		return tags.toString();
	}
}
