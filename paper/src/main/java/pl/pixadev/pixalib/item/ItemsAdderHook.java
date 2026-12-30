package pl.pixadev.pixalib.item;

import java.util.Optional;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import dev.lone.itemsadder.api.CustomStack;
import dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent;

record ItemsAdderHook(Runnable callback) implements Listener {

	static Optional<ItemStack> find(String id) {
		return Optional.ofNullable(CustomStack.getInstance(id)).map(CustomStack::getItemStack);
	}

	@EventHandler
	public void onItemsLoaded(ItemsAdderLoadDataEvent event) {
		callback.run();
	}
}
