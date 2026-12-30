package pl.pixadev.pixalib.item;

import java.util.Optional;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import com.phoenixplugins.phoenixpack.api.PhoenixPackAPI;
import com.phoenixplugins.phoenixpack.api.events.ContentReloadEvent;

record PhoenixPackHook(Runnable callback) implements Listener {

	PhoenixPackHook {
		// The event is only for reloads, the first load is announced here
		PhoenixPackAPI.find().ifPresent(api -> api.whenLoaded(callback));
	}

	static Optional<ItemStack> find(String id) {
		return PhoenixPackAPI.find().flatMap(api -> api.items().stack(id, 1));
	}

	@EventHandler
	public void onItemsLoaded(ContentReloadEvent event) {
		callback.run();
	}
}
