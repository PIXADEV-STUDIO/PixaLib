package pl.pixadev.pixalib.text;

import org.bukkit.Bukkit;

import com.nexomc.nexo.utils.AdventureUtils;

import net.kyori.adventure.text.minimessage.MiniMessage;

final class NexoTags {

	private NexoTags() {
	}

	static boolean isAvailable() {
		return Bukkit.getPluginManager().isPluginEnabled("Nexo");
	}

	/**
	 * Nexo's own MiniMessage, which understands {@code <glyph:name>} and {@code <shift:-8>}. Call only when {@link #isAvailable()}.
	 */
	static MiniMessage miniMessage() {
		return AdventureUtils.INSTANCE.getMINI_MESSAGE();
	}
}
