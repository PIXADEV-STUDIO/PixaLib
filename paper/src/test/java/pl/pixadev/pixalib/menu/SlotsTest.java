package pl.pixadev.pixalib.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class SlotsTest {

	@Test
	void readsEveryFormat() {
		assertEquals(List.of(22), slots(22));
		assertEquals(List.of(9, 10, 11, 2), slots("9-11, 2"));
		assertEquals(List.of(0, 1, 2, 26), slots(List.of("0-2", 26)));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "a", "-1", "27", "5-3", "1,,2", "20-30" })
	void rejectsWrongSlots(String value) {
		assertThrows(IllegalArgumentException.class, () -> slots(value));
	}

	private static List<Integer> slots(Object value) {
		return Slots.parse(value, 27).stream().toList();
	}
}
