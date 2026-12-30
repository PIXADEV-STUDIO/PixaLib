package pl.pixadev.pixalib.text;

import java.util.function.BiFunction;

import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;

final class PlaceholderHook extends PlaceholderExpansion {

	private final Plugin plugin;
	private final String identifier;
	private final BiFunction<OfflinePlayer, String, String> values;

	PlaceholderHook(Plugin plugin, String identifier, BiFunction<OfflinePlayer, String, String> values) {
		this.plugin = plugin;
		this.identifier = identifier;
		this.values = values;
	}

	static String value(OfflinePlayer player, String placeholder) {
		return PlaceholderAPI.setPlaceholders(player, placeholder);
	}

	@Override
	public @NotNull String getIdentifier() {
		return identifier;
	}

	@Override
	public @NotNull String getAuthor() {
		return String.join(", ", plugin.getPluginMeta().getAuthors());
	}

	@Override
	public @NotNull String getVersion() {
		return plugin.getPluginMeta().getVersion();
	}

	// PlaceholderAPI removes the placeholders when this plugin is disabled
	@Override
	public String getRequiredPlugin() {
		return plugin.getName();
	}

	// Without it they are gone after /papi reload
	@Override
	public boolean persist() {
		return true;
	}

	@Override
	public String onRequest(OfflinePlayer player, @NotNull String name) {
		return values.apply(player, name);
	}
}
