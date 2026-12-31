package pl.pixadev.servertest;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

/**
 * Opens menus and clicks in them without a client, with the same events a real player causes.
 */
final class FakePlayer {

	private static final int BOTTOM_SIZE = 36;

	private final UUID id = UUID.randomUUID();
	private final Inventory bottom = Bukkit.createInventory(null, BOTTOM_SIZE);
	private final Player player = create(Player.class, (proxy, method, arguments) -> switch (method.getName()) {
		case "getUniqueId" -> id;
		case "getName" -> "Tester";
		case "isOnline" -> true;
		case "isDead" -> false;
		case "hasPermission" -> true;
		case "openInventory" -> open((Inventory) arguments[0]);
		case "closeInventory" -> {
			close();
			yield null;
		}
		default -> throw new UnsupportedOperationException("Player." + method.getName());
	});
	private final InventoryView view = create(InventoryView.class, (proxy, method, arguments) -> switch (method.getName()) {
		case "getPlayer" -> player;
		case "getTopInventory" -> top();
		case "getBottomInventory" -> bottom;
		case "getInventory" -> (int) arguments[0] < top().getSize() ? top() : bottom;
		case "convertSlot" -> (int) arguments[0] < top().getSize() ? arguments[0] : (int) arguments[0] - top().getSize();
		default -> throw new UnsupportedOperationException("InventoryView." + method.getName());
	});
	private Inventory top;

	Player player() {
		return player;
	}

	/**
	 * @return the open menu, null when nothing is open
	 */
	Inventory top() {
		return top;
	}

	/**
	 * @return whether the server would let the item move
	 */
	boolean click(int rawSlot, ClickType type) {
		final InventoryClickEvent event = new InventoryClickEvent(view, SlotType.CONTAINER, rawSlot, type,
				type.isShiftClick() ? InventoryAction.MOVE_TO_OTHER_INVENTORY : InventoryAction.PICKUP_ALL);

		return event.callEvent();
	}

	boolean drag(int rawSlot) {
		final ItemStack item = new ItemStack(Material.STONE);

		return new InventoryDragEvent(view, null, item, false, Map.of(rawSlot, item)).callEvent();
	}

	void close() {
		new InventoryCloseEvent(view, InventoryCloseEvent.Reason.PLAYER).callEvent();
		top = null;
	}

	private InventoryView open(Inventory inventory) {
		top = inventory;

		return view;
	}

	private static <T> T create(Class<T> type, InvocationHandler handler) {
		return type.cast(Proxy.newProxyInstance(FakePlayer.class.getClassLoader(), new Class<?>[] { type },
				(proxy, method, arguments) -> switch (method.getName()) {
					case "hashCode" -> System.identityHashCode(proxy);
					case "equals" -> proxy == arguments[0];
					case "toString" -> type.getSimpleName();
					default -> handler.invoke(proxy, method, arguments);
				}));
	}
}
