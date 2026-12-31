package com.example.shop;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.plugin.Plugin;

import pl.pixadev.pixalib.config.Messages;
import pl.pixadev.pixalib.config.YamlNode;
import pl.pixadev.pixalib.item.CustomItems;
import pl.pixadev.pixalib.text.Formats;

/**
 * Everything from the files. It is read as a whole, so a mistake in a file never leaves half of the old and half of the new settings.
 */
record ShopSettings(Messages messages, Formats formats, Duration waitTime, int rows, Collection<Integer> offerSlots, int previousSlot, int nextSlot, String background,
		int confirmedOfferSlot, Collection<Integer> yesSlots, String yesIcon, Collection<Integer> noSlots, String noIcon, List<Offer> offers) {

	static ShopSettings load(Plugin plugin) {
		// Owners add and remove offers, so new versions of the plugin add nothing there
		final YamlNode config = YamlNode.loadUpdated(plugin, "config.yml", "Offers");
		final YamlNode menu = config.child("Menu");
		final YamlNode confirmation = config.child("Confirmation");
		final YamlNode offers = config.child("Offers");
		final Messages messages = Messages.load(plugin, config.text("Language"), "en");
		final int rows = menu.integer("Rows");

		if (rows < 1 || rows > 6)
			throw menu.invalid("Rows", "must be from 1 to 6");

		final int waitSeconds = config.integer("Wait-Seconds");

		if (waitSeconds < 0)
			throw config.invalid("Wait-Seconds", "must not be negative");

		final int size = rows * 9;

		return new ShopSettings(messages, Formats.of(messages), Duration.ofSeconds(waitSeconds),
				rows, slots(menu, "Offer-Slots", size), slot(menu, "Previous-Slot", size), slot(menu, "Next-Slot", size), item(menu, "Background"),
				slot(confirmation, "Offer-Slot", size), slots(confirmation, "Yes-Slots", size), item(confirmation, "Yes-Icon"),
				slots(confirmation, "No-Slots", size), item(confirmation, "No-Icon"),
				offers.keys().stream().map(name -> Offer.read(name, offers.child(name))).toList());
	}

	/**
	 * Finds mistakes in materials while loading. Custom items cannot be checked here, their plugin may load them later.
	 */
	static String item(YamlNode node, String key) {
		final String item = node.text(key);

		if (CustomItems.isCustom(item))
			return item;

		final Material material = Material.matchMaterial(item);

		if (material == null || material.isAir() || !material.isItem())
			throw node.invalid(key, "is not an item");

		return item;
	}

	private static Collection<Integer> slots(YamlNode node, String key, int size) {
		final Collection<Integer> slots = node.slots(key, size);

		if (slots.isEmpty())
			throw node.invalid(key, "must have at least one slot");

		return slots;
	}

	private static int slot(YamlNode node, String key, int size) {
		final int slot = node.integer(key);

		if (slot < 0 || slot >= size)
			throw node.invalid(key, "must be from 0 to " + (size - 1));

		return slot;
	}
}
