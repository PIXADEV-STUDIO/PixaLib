package pl.pixadev.pixalib.menu;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Slots {

	private static final Pattern SLOT_OR_RANGE = Pattern.compile("(\\d{1,2})(?:\\s*-\\s*(\\d{1,2}))?");

	private Slots() {
	}

	/**
	 * Reads 22, "0,1,2", "9-12", "9-11,18-20" or a list of those. Slots count from 0.
	 *
	 * @throws IllegalArgumentException when the value has another format or a slot outside the menu
	 */
	public static Set<Integer> parse(Object value, int menuSize) {
		final Set<Integer> slots = new LinkedHashSet<>();

		if (value instanceof List<?> list)
			for (final Object entry : list)
				collect(entry, menuSize, slots);
		else
			collect(value, menuSize, slots);

		return Collections.unmodifiableSet(slots);
	}

	private static void collect(Object value, int menuSize, Set<Integer> slots) {
		for (final String part : String.valueOf(value).split(",", -1)) {
			final Matcher matcher = SLOT_OR_RANGE.matcher(part.trim());

			if (!matcher.matches())
				throw new IllegalArgumentException("has '" + part.trim() + "' which is not a slot or a range such as 9-12");

			final int from = Integer.parseInt(matcher.group(1));
			final int to = matcher.group(2) == null ? from : Integer.parseInt(matcher.group(2));

			if (from > to)
				throw new IllegalArgumentException("has the range '" + part.trim() + "' which must go from the lower to the higher slot");

			if (to >= menuSize)
				throw new IllegalArgumentException("has slot " + to + " but the last slot of this menu is " + (menuSize - 1));

			for (int slot = from; slot <= to; slot++)
				slots.add(slot);
		}
	}
}
