package pl.pixadev.pixalib.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class ArgumentTest {

	@Test
	void readsValues() {
		assertEquals(64L, Argument.integer("amount", 1, 64).parse("64"));
		assertEquals(2.5, Argument.decimal("price", 0, 10).parse("2.5"));
		assertEquals("Coins", Argument.choice("currency", () -> List.of("Coins", "Gems")).parse("coins"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "65", "1.5", "NaN", "Infinity", "1e999999999", "x", "" })
	void rejectsWrongNumbers(String input) {
		assertThrows(CommandFailure.class, () -> Argument.integer("amount", 1, 64).parse(input));
	}

	@Test
	void rejectsUnknownOptions() {
		assertThrows(CommandFailure.class, () -> Argument.choice("currency", () -> List.of("Coins")).parse("Gems"));
	}

	@Test
	void rejectsMistakesOfTheAuthor() {
		assertThrows(IllegalArgumentException.class, () -> Argument.word(" "));
		assertThrows(IllegalArgumentException.class, () -> Argument.integer("amount", 5, 1));
		assertThrows(IllegalArgumentException.class,
				() -> new CommandTree("shop", List.of()).on("", call -> { }, Argument.word("a").optional(), Argument.word("b")));
		assertThrows(IllegalArgumentException.class, () -> new CommandTree("shop", List.of()).on("", call -> { }, Argument.text("a"), Argument.word("b")));
		assertThrows(IllegalArgumentException.class, () -> new CommandTree("/shop", List.of()));
	}
}
