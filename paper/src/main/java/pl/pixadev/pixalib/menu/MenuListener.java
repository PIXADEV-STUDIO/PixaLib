package pl.pixadev.pixalib.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

import pl.pixadev.pixalib.debug.DebugLog;

public final class MenuListener implements Listener {

	private static boolean registered;

	private final Map<UUID, Long> lastClick = new HashMap<>();
	private final Plugin plugin;
	private final long cooldownNanos;
	private boolean disabling;

	private MenuListener(Plugin plugin, long cooldownNanos) {
		this.plugin = plugin;
		this.cooldownNanos = cooldownNanos;
	}

	/**
	 * Makes the menus of this plugin work. Call once in {@code onEnable}, not on reload.
	 *
	 * @param clickCooldownMillis clicks of one player that come faster are cancelled without running the handler, 0 turns it off
	 */
	public static void register(Plugin plugin, long clickCooldownMillis) {
		Bukkit.getPluginManager().registerEvents(new MenuListener(plugin, TimeUnit.MILLISECONDS.toNanos(clickCooldownMillis)), plugin);
		registered = true;
	}

	static void requireRegistered() {
		if (!registered)
			throw new IllegalStateException("Call MenuListener.register in onEnable first, without it players can take items out of menus");
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onClick(InventoryClickEvent event) {
		if (!(holder(event.getInventory()) instanceof Menu menu))
			return;

		event.setCancelled(true);

		final Consumer<InventoryClickEvent> handler = menu.handler(event);

		final boolean run = handler != null && !tooFast(event.getWhoClicked().getUniqueId());

		DebugLog.log(DebugLog.MENUS, () -> event.getWhoClicked().getName() + " clicked slot " + event.getRawSlot() + " with " + event.getClick()
				+ (run ? "" : handler == null ? ", nothing is there" : ", too fast"));

		if (run)
			handler.accept(event);
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onDrag(InventoryDragEvent event) {
		if (holder(event.getInventory()) instanceof Menu)
			event.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onClose(InventoryCloseEvent event) {
		if (disabling || event.getReason() == InventoryCloseEvent.Reason.OPEN_NEW)
			return;

		// Not right away: opening an inventory during this event closes the same menu again, without end
		if (event.getPlayer() instanceof Player player && holder(event.getInventory()) instanceof Menu menu)
			Bukkit.getScheduler().runTask(plugin, () -> menu.closed(player));
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onQuit(PlayerQuitEvent event) {
		lastClick.remove(event.getPlayer().getUniqueId());
	}

	/**
	 * Without this listener items could be taken out of a menu that is still open.
	 */
	@EventHandler
	public void onDisable(PluginDisableEvent event) {
		if (!event.getPlugin().equals(plugin))
			return;

		disabling = true;

		for (final Player player : List.copyOf(Bukkit.getOnlinePlayers()))
			if (openMenu(player) instanceof Menu menu) {
				player.closeInventory();

				// One broken handler must not leave the menus of the other players open
				try {
					menu.closed(player);
				} catch (final RuntimeException ex) {
					plugin.getLogger().log(Level.SEVERE, "The close handler of a menu failed while the plugin was disabled", ex);
				}

				// The close handler may have opened another one
				if (openMenu(player) instanceof Menu)
					player.closeInventory();
			}
	}

	private static Object openMenu(Player player) {
		return holder(player.getOpenInventory().getTopInventory());
	}

	private boolean tooFast(UUID player) {
		final long now = System.nanoTime();
		final Long previous = lastClick.get(player);

		if (previous != null && now - previous < cooldownNanos)
			return true;

		lastClick.put(player, now);
		return false;
	}

	// false: do not copy the whole block state when the inventory belongs to a block
	private static Object holder(Inventory inventory) {
		return inventory.getHolder(false);
	}
}
