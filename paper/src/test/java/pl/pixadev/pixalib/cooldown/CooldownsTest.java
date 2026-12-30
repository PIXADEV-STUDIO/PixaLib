package pl.pixadev.pixalib.cooldown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;

final class CooldownsTest {

	private static final UUID PLAYER = new UUID(1, 2);
	private static final Duration LONG = Duration.ofHours(1);

	private final Cooldowns cooldowns = new Cooldowns();

	@Test
	void waitsPerPlayerAndAction() {
		assertTrue(cooldowns.start(PLAYER, "repair", LONG));
		assertFalse(cooldowns.start(PLAYER, "repair", LONG));
		assertTrue(cooldowns.start(PLAYER, "feed", LONG));
		assertTrue(cooldowns.start(new UUID(3, 4), "repair", LONG));
		assertTrue(cooldowns.left(PLAYER, "repair").compareTo(Duration.ofMinutes(59)) > 0);
	}

	@Test
	void endsByItself() throws InterruptedException {
		cooldowns.start(PLAYER, "repair", Duration.ofMillis(1));
		Thread.sleep(5);

		assertEquals(Duration.ZERO, cooldowns.left(PLAYER, "repair"));
		assertTrue(cooldowns.start(PLAYER, "repair", LONG));
	}

	@Test
	void canBeCleared() {
		cooldowns.start(PLAYER, "repair", LONG);
		cooldowns.clear(PLAYER, "repair");

		assertTrue(cooldowns.start(PLAYER, "repair", LONG));
	}

	@Test
	void rejectsNegativeWaits() {
		assertThrows(IllegalArgumentException.class, () -> cooldowns.start(PLAYER, "repair", Duration.ofSeconds(-1)));
	}
}
