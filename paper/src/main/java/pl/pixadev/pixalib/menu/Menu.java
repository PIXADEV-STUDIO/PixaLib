package pl.pixadev.pixalib.menu;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import net.kyori.adventure.text.Component;

/**
 * A chest menu. Every click and drag in it is cancelled, so items cannot be taken out or put in. Call {@link MenuListener#register} once first.
 */
public final class Menu implements InventoryHolder {

	private static final int ROW_WIDTH = 9;

	private final Map<Integer, Consumer<InventoryClickEvent>> handlers = new HashMap<>();
	private Inventory inventory;
	private Consumer<InventoryClickEvent> bottomHandler;
	private Consumer<Player> closeHandler;

	/**
	 * @param rows from 1 to 6
	 */
	public Menu(int rows, Component title) {
		inventory = Bukkit.createInventory(this, rows * ROW_WIDTH, title);
	}

	/**
	 * Sets an item that does nothing when clicked.
	 */
	public void set(int slot, ItemStack item) {
		inventory.setItem(slot, item);
		handlers.remove(slot);
	}

	public void set(int slot, ItemStack item, Consumer<InventoryClickEvent> handler) {
		inventory.setItem(slot, item);
		handlers.put(slot, handler);
	}

	/**
	 * Puts the item in every slot that is still empty and has no handler. Call it last.
	 */
	public void fillEmpty(ItemStack item) {
		for (int slot = 0; slot < size(); slot++)
			if (inventory.getItem(slot) == null && !handlers.containsKey(slot))
				inventory.setItem(slot, item);
	}

	/**
	 * Runs when the player clicks their own inventory below the menu.
	 */
	public void onBottomClick(Consumer<InventoryClickEvent> handler) {
		bottomHandler = handler;
	}

	/**
	 * Runs one tick after the player closed the menu, so it may open another one. The player can be offline by then. It does not run when another
	 * inventory replaces this one.
	 */
	public void onClose(Consumer<Player> handler) {
		closeHandler = handler;
	}

	/**
	 * Removes the items and their handlers. The bottom click and close handlers stay.
	 */
	public void clear() {
		inventory.clear();
		handlers.clear();
	}

	/**
	 * Starts an empty inventory with another title. Fill it and call {@link #open} again.
	 */
	public void retitle(Component title) {
		inventory = Bukkit.createInventory(this, size(), title);
		handlers.clear();
	}

	public int size() {
		return inventory.getSize();
	}

	/**
	 * @throws IllegalStateException when {@link MenuListener#register} was not called
	 */
	public void open(Player player) {
		MenuListener.requireRegistered();
		player.openInventory(inventory);
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inventory;
	}

	/**
	 * @return null when the click does nothing
	 */
	Consumer<InventoryClickEvent> handler(InventoryClickEvent event) {
		// An inventory replaced by retitle can stay open for a moment
		if (event.getClickedInventory() == null || !event.getInventory().equals(inventory))
			return null;

		return event.getClickedInventory().equals(inventory) ? handlers.get(event.getSlot()) : bottomHandler;
	}

	void closed(Player player) {
		if (closeHandler != null)
			closeHandler.accept(player);
	}
}
