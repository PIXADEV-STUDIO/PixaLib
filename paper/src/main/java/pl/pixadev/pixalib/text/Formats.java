package pl.pixadev.pixalib.text;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import pl.pixadev.pixalib.config.Messages;

/**
 * Numbers and times as players read them, in the language of the {@link Messages}. Immutable, create it again after loading other messages.
 */
public final class Formats {

	private static final int DECIMALS = 2;
	private static final int GROUP = 3;
	private static final List<String> SCALES = List.of("Thousand", "Million", "Billion", "Trillion");

	private final Messages messages;

	private Formats(Messages messages) {
		this.messages = messages;
	}

	/**
	 * @param messages need Group, Decimal, Thousand, Million, Billion, Trillion, Day, Days, Hours, Minutes and Seconds in the section Format
	 * @throws IllegalArgumentException when one of them is missing
	 */
	public static Formats of(Messages messages) {
		for (final String key : List.of("Group", "Decimal", "Day", "Days", "Hours", "Minutes", "Seconds"))
			messages.template("Format." + key);

		SCALES.forEach(key -> messages.template("Format." + key));

		return new Formats(messages);
	}

	/**
	 * 1250000 as "1 250 000".
	 */
	public String number(long value) {
		return grouped(BigDecimal.valueOf(value));
	}

	/**
	 * 1250.5 as "1 250,5", rounded to two decimals.
	 *
	 * @throws NumberFormatException when the value is infinite or not a number
	 */
	public String number(double value) {
		return grouped(BigDecimal.valueOf(value).setScale(DECIMALS, RoundingMode.HALF_UP));
	}

	/**
	 * 1250000 as "1,25 mln". Cut to two decimals, so nobody sees more than they have.
	 */
	public String compact(long value) {
		return compact(BigDecimal.valueOf(value));
	}

	/**
	 * @throws NumberFormatException when the value is infinite or not a number
	 * @see #compact(long)
	 */
	public String compact(double value) {
		return compact(BigDecimal.valueOf(value));
	}

	/**
	 * The two largest units, e.g. "2 dni 3 godz.". Started seconds count as whole, so a time that is left never shows as 0.
	 */
	public String time(Duration duration) {
		if (duration.isNegative())
			throw new IllegalArgumentException("The time must not be negative: " + duration);

		final Duration whole = duration.getNano() == 0 ? duration : Duration.ofSeconds(duration.getSeconds()).plusSeconds(1);
		final long days = whole.toDays();

		if (days > 0)
			return joined(unit(days == 1 ? "Day" : "Days", days), "Hours", whole.toHoursPart());

		if (whole.toHours() > 0)
			return joined(unit("Hours", whole.toHours()), "Minutes", whole.toMinutesPart());

		if (whole.toMinutes() > 0)
			return joined(unit("Minutes", whole.toMinutes()), "Seconds", whole.toSecondsPart());

		return unit("Seconds", whole.toSeconds());
	}

	private String compact(BigDecimal value) {
		for (int i = SCALES.size(); i > 0; i--) {
			final BigDecimal scaled = value.movePointLeft(i * GROUP);

			if (scaled.abs().compareTo(BigDecimal.ONE) >= 0)
				return Text.replace(messages.template("Format." + SCALES.get(i - 1)), "number", grouped(scaled.setScale(DECIMALS, RoundingMode.DOWN)));
		}

		return grouped(value.setScale(DECIMALS, RoundingMode.DOWN));
	}

	private String grouped(BigDecimal value) {
		final String[] parts = value.abs().stripTrailingZeros().toPlainString().split("\\.");
		final StringBuilder result = new StringBuilder(parts[0]);

		for (int i = result.length() - GROUP; i > 0; i -= GROUP)
			result.insert(i, messages.template("Format.Group"));

		if (value.signum() < 0)
			result.insert(0, "-");

		return parts.length == 1 ? result.toString() : result + messages.template("Format.Decimal") + parts[1];
	}

	private String joined(String first, String key, long count) {
		return count == 0 ? first : first + " " + unit(key, count);
	}

	private String unit(String key, long count) {
		return Text.replace(messages.template("Format." + key), "number", String.valueOf(count));
	}
}
