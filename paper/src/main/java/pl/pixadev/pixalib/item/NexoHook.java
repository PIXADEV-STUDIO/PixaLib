package pl.pixadev.pixalib.item;

import java.util.Optional;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import com.nexomc.nexo.items.ItemBuilder;

record NexoHook(Runnable callback) implements Listener {

	static Optional<ItemStack> find(String id) {
		return Optional.ofNullable(NexoItems.itemFromId(id)).map(ItemBuilder::build);
	}

	@EventHandler
	public void onItemsLoaded(NexoItemsLoadedEvent event) {
		callback.run();
	}
}
