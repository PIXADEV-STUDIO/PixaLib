package pl.pixadev.pixalib.cooldown;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How long players must wait before they do something again. Leaving the server does not reset it, a restart does, so save long ones such as a daily reward
 * yourself. Safe to use from any thread.
 *
 * <pre>{@code
 * if (!cooldowns.start(player.getUniqueId(), "repair", Duration.ofSeconds(30))) {
 * 	messages.send(player, "Wait", "time", formats.time(cooldowns.left(player.getUniqueId(), "repair")));
 * 	return;
 * }
 * }</pre>
 */
public final class Cooldowns {

	// System.nanoTime of the end
	private final Map<Key, Long> ends = new ConcurrentHashMap<>();

	/**
	 * Starts the wait, unless the player still has to wait for the same action.
	 *
	 * @return whether the player may do it now
	 */
	public boolean start(UUID player, String action, Duration wait) {
		if (wait.isNegative())
			throw new IllegalArgumentException("The wait must not be negative: " + wait);

		final long now = System.nanoTime();
		final Key key = new Key(player, action);
		final Long running = ends.get(key);

		// Clicking again and again must not go through the waits of all players
		if (running != null && running - now > 0)
			return false;

		ends.values().removeIf(other -> other - now <= 0);

		// The wait starts after the cleaning, which can take longer than a short wait
		return ends.putIfAbsent(key, System.nanoTime() + wait.toNanos()) == null;
	}

	/**
	 * @return zero when the player does not have to wait
	 */
	public Duration left(UUID player, String action) {
		final Long end = ends.get(new Key(player, action));

		return end == null ? Duration.ZERO : Duration.ofNanos(Math.max(0, end - System.nanoTime()));
	}

	/**
	 * Lets the player do it again right away, for example when the action failed.
	 */
	public void clear(UUID player, String action) {
		ends.remove(new Key(player, action));
	}

	private record Key(UUID player, String action) {
	}
}
