package pl.pixadev.pixalib.debug;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Logger;

import org.bukkit.plugin.Plugin;

/**
 * Detailed logs that are off until somebody turns on their topic, usually with the command of {@link DebugReport}. Can be used on every thread.
 */
public final class DebugLog {

	public static final String MENUS = "menus";
	public static final String DATABASE = "database";
	public static final String SYNC = "sync";
	public static final String COMMANDS = "commands";

	// Static is fine here: every plugin has its own relocated copy of this class
	private static final Map<String, Logger> ENABLED = new ConcurrentHashMap<>();

	private DebugLog() {
	}

	/**
	 * @param topic one of the constants or a name of your own, e.g. "purchases"
	 * @return true when the topic is on now
	 */
	public static synchronized boolean toggle(Plugin plugin, String topic) {
		if (ENABLED.remove(topic) != null)
			return false;

		ENABLED.put(topic, plugin.getLogger());

		return true;
	}

	/**
	 * @param message created only when the topic is on. Never put passwords in it
	 */
	public static void log(String topic, Supplier<String> message) {
		final Logger logger = ENABLED.get(topic);

		if (logger != null)
			logger.info("[debug " + topic + "] " + message.get());
	}
}
