package com.example.shop;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;
import pl.pixadev.pixalib.menu.Confirmation;
import pl.pixadev.pixalib.menu.Icons;
import pl.pixadev.pixalib.menu.Menu;
import pl.pixadev.pixalib.menu.Pages;
import pl.pixadev.pixalib.text.Text;

/**
 * The list of offers and the question after a click on one of them.
 */
record ShopMenu(Plugin plugin, Supplier<ShopSettings> current, BiConsumer<Player, Offer> onBuy) {

	void open(Player player) {
		final Menu menu = new Menu(settings().rows(), text("Menu.Title"));
		final ItemStack background = icon(settings().background(), Component.empty());

		final Pages<Offer> pages = new Pages<>(menu, settings().offerSlots(), background, (slot, offer) -> menu.set(slot, icon(offer), event -> openNextTick(player, offer)));
		pages.previousButton(settings().previousSlot(), page -> icon("arrow", text("Menu.Page", "page", String.valueOf(page))));
		pages.nextButton(settings().nextSlot(), page -> icon("arrow", text("Menu.Page", "page", String.valueOf(page))));
		pages.show(settings().offers());

		menu.fillEmpty(background);
		menu.open(player);
	}

	// Bukkit does not allow opening an inventory inside a click
	private void openNextTick(Player player, Offer offer) {
		plugin.getServer().getScheduler().runTask(plugin, () -> confirm(player, offer));
	}

	private void confirm(Player player, Offer offer) {
		if (!player.isOnline())
			return;

		final Menu menu = new Menu(settings().rows(), text("Menu.Confirm-Title", variables(offer)));
		menu.set(settings().confirmedOfferSlot(), icon(offer));

		final Confirmation confirmation = new Confirmation(menu)
				.yes(settings().yesSlots(), icon(settings().yesIcon(), text("Menu.Accept", variables(offer))), buyer -> onBuy.accept(buyer, offer))
				.no(settings().noSlots(), icon(settings().noIcon(), text("Menu.Decline")), this::open);

		menu.fillEmpty(icon(settings().background(), Component.empty()));
		confirmation.open(player);
	}

	// Asked for every time, the settings can be reloaded while a menu is open
	private ShopSettings settings() {
		return current.get();
	}

	private String[] variables(Offer offer) {
		return new String[] { "name", offer.name(), "amount", String.valueOf(offer.amount()), "price", settings().formats().number(offer.price()) };
	}

	private ItemStack icon(Offer offer) {
		final List<Component> lore = Arrays.stream(settings().messages().template("Menu.Offer-Lore").split("\n")).map(line -> Text.menu(line, variables(offer))).toList();

		return Icons.decorate(Icons.create(plugin, offer.item()), text("Menu.Offer-Name", variables(offer)), lore, false);
	}

	private ItemStack icon(String item, Component name) {
		return Icons.decorate(Icons.create(plugin, item), name, List.of(), false);
	}

	private Component text(String key, String... variables) {
		return Text.menu(settings().messages().template(key), variables);
	}
}
