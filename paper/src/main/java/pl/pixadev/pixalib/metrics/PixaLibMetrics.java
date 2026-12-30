package pl.pixadev.pixalib.metrics;

import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.plugin.Plugin;

import pl.pixadev.pixalib.PixaLib;

/**
 * Optional: counts the server as one that uses PixaLib on <a href="https://bstats.org/plugin/bukkit/PixaLib/36370">bStats</a>.
 *
 * <p>Nothing is sent unless you call {@link #start}. It does not touch the bStats of your own plugin, set that up as usual with your own id. Server
 * owners turn off all bStats statistics in plugins/bStats/config.yml.
 */
public final class PixaLibMetrics {

	private static final int BSTATS_ID = 36370;
	private static final String STARTED = "pixalib.metrics";

	private PixaLibMetrics() {
	}

	/**
	 * Call once in {@code onEnable}. When several plugins on the server call it, only the first one sends anything.
	 */
	public static void start(Plugin plugin) {
		// A system property, because relocated copies of PixaLib do not share classes
		if (System.getProperties().putIfAbsent(STARTED, plugin.getName()) == null)
			new Metrics(plugin, BSTATS_ID).addCustomChart(new SimplePie("pixalib_version", PixaLib::version));
	}
}
