package pl.pixadev.pixalib.item;

import java.util.Optional;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import io.th0rgal.oraxen.api.OraxenItems;
import io.th0rgal.oraxen.api.events.OraxenItemsLoadedEvent;
import io.th0rgal.oraxen.items.ItemBuilder;

record OraxenHook(Runnable callback) implements Listener {

	static Optional<ItemStack> find(String id) {
		return Optional.ofNullable(OraxenItems.getItemById(id)).map(ItemBuilder::build);
	}

	@EventHandler
	public void onItemsLoaded(OraxenItemsLoadedEvent event) {
		callback.run();
	}
}
