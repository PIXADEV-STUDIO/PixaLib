package pl.pixadev.pixalib.item;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Items of other plugins by one id: {@code nexo:id}, {@code oraxen:id}, {@code itemsadder:namespace:id} and {@code phoenixpack:id}.
 *
 * <p>Every plugin is optional. Add the ones you support to {@code softdepend}, so they are enabled before yours.
 */
public final class CustomItems {

	private enum Source {

		NEXO("Nexo"),
		ORAXEN("Oraxen"),
		ITEMSADDER("ItemsAdder"),
		PHOENIXPACK("PhoenixPack");

		private final String plugin;
		private final String prefix = name().toLowerCase(Locale.ROOT) + ":";

		Source(String plugin) {
			this.plugin = plugin;
		}

		private boolean isEnabled() {
			return Bukkit.getPluginManager().isPluginEnabled(plugin);
		}
	}

	private CustomItems() {
	}

	/**
	 * @return true when the id starts with a known prefix, even if that plugin is not on the server
	 */
	public static boolean isCustom(String id) {
		return source(id).isPresent();
	}

	/**
	 * The item plugins that are enabled on this server.
	 */
	public static List<Plugin> plugins() {
		return Arrays.stream(Source.values()).filter(Source::isEnabled).map(source -> Bukkit.getPluginManager().getPlugin(source.plugin)).toList();
	}

	/**
	 * @return a new item, empty when its plugin is not enabled, has not loaded its items yet or does not know the id
	 */
	public static Optional<ItemStack> find(String id) {
		final Source source = source(id).orElseThrow(() -> new IllegalArgumentException("'" + id + "' does not start with a known item plugin such as nexo:"));

		if (!source.isEnabled())
			return Optional.empty();

		final String itemId = id.substring(source.prefix.length());

		return switch (source) {
			case NEXO -> NexoHook.find(itemId);
			case ORAXEN -> OraxenHook.find(itemId);
			case ITEMSADDER -> ItemsAdderHook.find(itemId);
			case PHOENIXPACK -> PhoenixPackHook.find(itemId);
		};
	}

	/**
	 * Runs the callback on the main thread every time an item plugin finishes loading or reloading its items. Build menu items there again, because many
	 * item plugins load after your {@code onEnable}. It does not run when no item plugin is enabled. Call once in {@code onEnable}.
	 */
	public static void onLoad(Plugin plugin, Runnable callback) {
		final Runnable onMainThread = () -> {
			if (plugin.isEnabled())
				Bukkit.getScheduler().runTask(plugin, callback);
		};

		for (final Source source : Source.values())
			if (source.isEnabled())
				Bukkit.getPluginManager().registerEvents(listener(source, onMainThread), plugin);
	}

	private static Listener listener(Source source, Runnable callback) {
		return switch (source) {
			case NEXO -> new NexoHook(callback);
			case ORAXEN -> new OraxenHook(callback);
			case ITEMSADDER -> new ItemsAdderHook(callback);
			case PHOENIXPACK -> new PhoenixPackHook(callback);
		};
	}

	private static Optional<Source> source(String id) {
		for (final Source source : Source.values())
			if (id.startsWith(source.prefix))
				return Optional.of(source);

		return Optional.empty();
	}
}
