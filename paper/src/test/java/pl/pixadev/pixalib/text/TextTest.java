package pl.pixadev.pixalib.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

final class TextTest {

	private static final String HOSTILE = "<click:run_command:'/op me'>x</click>";

	@ParameterizedTest
	@ValueSource(strings = { "{a}", "\\{a}", "\\\\{a}", "\\{empty}{a}", "C:\\{a}\\{a}", "<red>{a}</red>" })
	void valuesCannotCreateTags(String template) {
		final Component text = Text.chat(template, "a", HOSTILE, "empty", "");

		assertFalse(isClickable(text));
		assertEquals(template.contains("C:") ? 2 : 1, plain(text).split("<click", -1).length - 1);
	}

	@Test
	void valuesAreShownAsTheyAre() {
		assertEquals("back\\slash $1 {b} <red>", plain(Text.chat("{a}", "a", "back\\slash $1 {b} <red>", "b", "no")));
		assertEquals("Hi {unknown}", plain(Text.chat("Hi {unknown}")));
	}

	@Test
	void variablesComeInPairs() {
		assertThrows(IllegalArgumentException.class, () -> Text.chat("{a}", "a"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"&cRed|<red>Red",
			"§4Red|<dark_red>Red",
			"&#FF8800x|<#FF8800>x",
			"&x&f&f&8&8&0&0y|<#ff8800>y",
			"&l&cx|<bold><red><!bold>x",
			"&la&rb|<bold>a<reset>b",
			"Q&A R&D|Q&A R&D",
			"<click:open_url:'https://x?a=1&b=2'>&ego</click>|<click:open_url:'https://x?a=1&b=2'><yellow>go</click>",
			"5 < 6 &cred > x|5 < 6 <red>red > x" })
	void oldCodesBecomeTags(String old, String expected) {
		assertEquals(expected, Text.legacy(old));
	}

	private static boolean isClickable(Component text) {
		return text.clickEvent() != null || text.children().stream().anyMatch(TextTest::isClickable);
	}

	private static String plain(Component text) {
		return PlainTextComponentSerializer.plainText().serialize(text);
	}
}
