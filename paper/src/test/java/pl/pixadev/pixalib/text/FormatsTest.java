package pl.pixadev.pixalib.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import pl.pixadev.pixalib.FakePlugin;
import pl.pixadev.pixalib.config.Messages;

final class FormatsTest {

	private static final String TEXTS = """
			Format:
			  Group: " "
			  Decimal: ","
			  Thousand: "{number} tys."
			  Million: "{number} mln"
			  Billion: "{number} mld"
			  Trillion: "{number} bln"
			  Day: "{number} dzień"
			  Days: "{number} dni"
			  Hours: "{number} godz."
			  Minutes: "{number} min"
			  Seconds: "{number} s"
			""";

	@TempDir
	private static Path folder;
	private static Formats formats;

	@BeforeAll
	static void load() {
		formats = Formats.of(Messages.load(FakePlugin.create(folder, Map.of("lang/pl.yml", TEXTS)), "pl", "pl"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { "0|0", "999|999", "1000|1 000", "-1250000|-1 250 000", "-9223372036854775808|-9 223 372 036 854 775 808" })
	void wholeNumbers(long value, String expected) {
		assertEquals(expected, formats.number(value));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { "1250.5|1 250,5", "100|100", "0.005|0,01", "-0.001|0", "999.999|1 000", "1e15|1 000 000 000 000 000" })
	void decimals(double value, String expected) {
		assertEquals(expected, formats.number(value));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { "999|999", "1000|1 tys.", "1259999|1,25 mln", "999999|999,99 tys.", "-1500|-1,5 tys.", "1000000000|1 mld",
			"5000000000000000|5 000 bln" })
	void compactNeverRoundsUp(long value, String expected) {
		assertEquals(expected, formats.compact(value));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { "PT0S|0 s", "PT0.001S|1 s", "PT59.5S|1 min", "PT1H1M1S|1 godz. 1 min", "PT24H5M|1 dzień", "PT51H|2 dni 3 godz." })
	void times(Duration duration, String expected) {
		assertEquals(expected, formats.time(duration));
	}

	@Test
	void wrongValuesThrow() {
		assertThrows(NumberFormatException.class, () -> formats.number(Double.NaN));
		assertThrows(IllegalArgumentException.class, () -> formats.time(Duration.ofSeconds(-1)));
	}
}
