package pl.pixadev.pixalib.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.DumperOptions.FlowStyle;
import org.yaml.snakeyaml.Yaml;

final class YamlUpdateTest {

	private static final Set<String> OWNER_SECTIONS = Set.of("Shops");
	private static final String DEFAULTS = """
			# Language of the plugin
			Language: "en"

			Menu:
			  # Shown at the top
			  Title: '<gold>Shop'   # inline
			  Lore:
			  - "a # not a comment"
			  - 'b'
			  Long: |
			    line one
			      # still text

			    line two
			  Deep:
			      Four: 4

			      # About five
			      Five:
			        - k: 1
			          v: "two"
			Shops:
			  one:
			    Price: 5
			Last: true
			""";

	@Test
	void addsOptionsWithTheirComments() {
		final YamlUpdate update = update("# my server\nLast: false # keep\nMenu:\n    Title: 'Sklep'\n    Deep:\n        Four: 44\nOld: 3\n");

		assertEquals(List.of("Old"), update.unknown());
		assertTrue(update.added().containsAll(List.of("Language", "Menu.Lore", "Menu.Long", "Menu.Deep.Five", "Shops")), update.added().toString());

		final String updated = update.apply();
		assertTrue(updated.startsWith("# my server\n"), updated);
		assertTrue(updated.contains("Last: false # keep\n"), updated);
		assertTrue(updated.contains("        # About five\n        Five:\n"), updated);
	}

	@Test
	void doesNotBringBackDeletedExamples() {
		assertEquals("Shops:\n  mine:\n    Price: 1\n", YamlUpdate.of("t.yml", "Shops:\n  mine:\n    Price: 1\n", "Shops:\n  one:\n    Price: 5\n", OWNER_SECTIONS).apply());
	}

	@Test
	void addsMissingOwnerSectionsWithoutExamples() {
		assertEquals("Title: A\n# Your shops\nShops: {} # by id\n",
				YamlUpdate.of("t.yml", "Title: A\n", "Title: B\n# Your shops\nShops: # by id\n  # Cheap\n  one:\n    Price: 5\n", OWNER_SECTIONS).apply());
		assertEquals("Title: A\nMenu:\n  Size: 1\n  # Yours\n  \"My shops\": {}\n  Last: 2\n",
				YamlUpdate.of("t.yml", "Title: A\n", "Title: B\nMenu:\n  Size: 1\n  # Yours\n  \"My shops\":\n    one:\n      Price: 5\n  Last: 2\n", Set.of("Menu.My shops")).apply());
		assertEquals("Shops: {} # mine\n", YamlUpdate.of("t.yml", "", "Shops: &shops # mine\n  one: 5\n", OWNER_SECTIONS).apply());
		assertEquals("Shops: {}\n", YamlUpdate.of("t.yml", "", "Shops: {one: 5}\n", OWNER_SECTIONS).apply());
	}

	@Test
	void addsOptionsNextToMergedOnes() {
		final YamlUpdate update = YamlUpdate.of("t.yml", "Base: &base\n  A: 1\nShop:\n  <<: *base\n  Cost: 2\n", "Shop:\n  A: 9\n  Cost: 9\n  Cooldown: 30\n", OWNER_SECTIONS);

		assertEquals(List.of("Shop.Cooldown"), update.added());
		assertEquals(List.of("Base"), update.unknown());
		assertEquals(Map.of("A", 1, "Cost", 2, "Cooldown", 30), new Yaml().<Map<String, Object>>load(update.apply()).get("Shop"));
	}

	@Test
	void quotedMergeKeyIsAnOrdinaryName() {
		final YamlUpdate update = YamlUpdate.of("t.yml", "Base: &base\n  A: 1\nShop:\n  \"<<\": *base\n", "Shop:\n  A: 9\n", OWNER_SECTIONS);

		assertEquals(List.of("Shop.A"), update.added());
		assertEquals(List.of("Shop.<<", "Base"), update.unknown());
	}

	@Test
	void readsMergedOptionsOfSeveralAnchors() {
		final String own = "One: &one\n  A: 1\nTwo: &two\n  <<: *one\n  B: 2\nThree: &three\n  C: 3\nShop:\n  <<: [*two, *three]\n";

		assertEquals(List.of("Shop.D"), YamlUpdate.of("t.yml", own, "Shop:\n  A: 9\n  B: 9\n  C: 9\n  D: 9\n", OWNER_SECTIONS).added());
	}

	@ParameterizedTest
	@ValueSource(strings = { "- a\n", "a: [\n", "Menu: {Title: x}\n", "!custom foo: 1\n", "!!int x: 1\n", "!!seq x: 1\n" })
	void unreadableFilesNameTheFile(String text) {
		assertTrue(assertThrows(IllegalStateException.class, () -> update(text)).getMessage().startsWith("t.yml"));
	}

	/**
	 * Random files of server owners. The seed is in the message, so a failure can be repeated.
	 */
	@Test
	void keepsEverythingTheOwnerWrote() {
		for (int seed = 0; seed < 3000; seed++) {
			final Random random = new Random(seed);
			final String own = ownFile(random);
			final String updated = update(own).apply();
			final String message = "Seed " + seed + "\n" + own + "\n--- became ---\n" + updated;

			assertContains(updated, own.split("(?<=\n)"), message);
			assertValuesKept(new Yaml().load(own), new Yaml().load(updated), message);
			assertTrue(update(updated).added().isEmpty(), message);
		}
	}

	private static YamlUpdate update(String text) {
		return YamlUpdate.of("t.yml", text, DEFAULTS, OWNER_SECTIONS);
	}

	private static String ownFile(Random random) {
		final DumperOptions options = new DumperOptions();
		options.setDefaultFlowStyle(FlowStyle.BLOCK);
		options.setIndent(2 + random.nextInt(4));

		final Map<String, Object> values = changed(new Yaml().load(DEFAULTS), random);
		final String text = values.isEmpty() ? "" : new Yaml(options).dump(values);

		return random.nextInt(3) == 0 ? text.replace("\n", "\r\n") : text;
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> changed(Map<String, Object> values, Random random) {
		final List<String> keys = new ArrayList<>(values.keySet());
		final Map<String, Object> result = new LinkedHashMap<>();
		Collections.shuffle(keys, random);

		for (final String key : keys) {
			if (random.nextInt(4) == 0)
				continue;

			if (values.get(key) instanceof Map<?, ?> section) {
				final Map<String, Object> inner = changed((Map<String, Object>) section, random);
				result.put(key, inner.isEmpty() ? null : inner);
			} else
				result.put(key, random.nextInt(3) == 0 ? List.of("own: x", "# hash", 12, "two\nlines\n\n", "zażółć").get(random.nextInt(5)) : values.get(key));
		}

		if (random.nextInt(4) == 0)
			result.put("Mine", "z");

		return result;
	}

	private static void assertContains(String text, String[] lines, String message) {
		int position = 0;

		for (final String line : lines) {
			final int found = text.indexOf(line, position);
			assertTrue(found >= 0, "Lost the line " + line + message);
			position = found + line.length();
		}
	}

	private static void assertValuesKept(Object before, Object after, String message) {
		if (before instanceof Map<?, ?> old && after instanceof Map<?, ?> current)
			old.forEach((key, value) -> assertValuesKept(value, current.get(key), message));
		else if (before != null)
			assertEquals(before, after, message);
	}
}
